package pk.outsy.app.domain.recommendation

import pk.outsy.app.domain.model.ActivityCategory
import pk.outsy.app.domain.model.EnergyLevel
import pk.outsy.app.domain.model.EnvironmentType
import pk.outsy.app.domain.model.ImFreeQuery
import pk.outsy.app.domain.model.OutsyActivity
import pk.outsy.app.domain.model.SkillLevel
import pk.outsy.app.domain.model.SocialPreference
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleBasedRecommendationEngineTest {

    private val engine = RuleBasedRecommendationEngine()

    @Test
    fun lowEnergySoloThirtyMinutesDoesNotRecommendCricketOrLongActivities() = runBlocking {
        val query = ImFreeQuery(
            availableMinutes = 30,
            maxBudgetPkr = 0,
            energyLevel = EnergyLevel.LOW,
            socialPreference = SocialPreference.SOLO,
            environmentType = EnvironmentType.EITHER,
            city = "Lahore"
        )
        val cricket = activity(
            id = "cricket",
            category = ActivityCategory.CRICKET,
            title = "Cricket match",
            duration = 30,
            energy = EnergyLevel.HIGH,
            solo = false
        )
        val longReading = activity(
            id = "long-reading",
            category = ActivityCategory.BOOK_CLUBS,
            title = "Reading session",
            duration = 45,
            energy = EnergyLevel.LOW,
            solo = true
        )
        val suitable = activity(
            id = "short-reading",
            category = ActivityCategory.BOOK_CLUBS,
            title = "Read a short article",
            duration = 20,
            energy = EnergyLevel.LOW,
            solo = true
        )

        val results = engine.recommend(query, listOf(cricket, longReading, suitable))

        assertEquals(listOf("short-reading"), results.map { it.activity.id })
    }

    @Test
    fun excludesActivitiesOverBudgetOrInAnotherCity() = runBlocking {
        val query = ImFreeQuery(
            availableMinutes = 60,
            maxBudgetPkr = 100,
            energyLevel = EnergyLevel.MEDIUM,
            socialPreference = SocialPreference.EITHER,
            environmentType = EnvironmentType.EITHER,
            city = "Lahore"
        )
        val expensive = activity("expensive", cost = 101)
        val otherCity = activity("other-city", city = "Karachi")

        assertTrue(engine.recommend(query, listOf(expensive, otherCity)).isEmpty())
    }

    @Test
    fun excludesFullAndCancelledActivities() = runBlocking {
        val query = ImFreeQuery(
            availableMinutes = 60,
            maxBudgetPkr = 500,
            energyLevel = EnergyLevel.MEDIUM,
            socialPreference = SocialPreference.EITHER,
            environmentType = EnvironmentType.EITHER,
            city = "All Cities"
        )
        val full = activity("full", current = 4, capacity = 4)
        val cancelled = activity("cancelled", cancelled = true)

        assertTrue(engine.recommend(query, listOf(full, cancelled)).isEmpty())
    }

    @Test
    fun returnsNoInventedFallbackWhenNothingMatches() = runBlocking {
        val query = ImFreeQuery(
            availableMinutes = 30,
            maxBudgetPkr = 0,
            energyLevel = EnergyLevel.LOW,
            socialPreference = SocialPreference.SOLO,
            environmentType = EnvironmentType.OUTDOOR,
            city = "Lahore"
        )

        val results = engine.recommend(query, emptyList())

        assertTrue(results.isEmpty())
    }

    @Test
    fun scheduledSearchMatchesRealCricketAndFootballWithoutHiddenDefaultFilters() {
        val now = FreeTimePlans.start("2030-05-10", "10:00 AM")!!
        val start = FreeTimePlans.start("2030-05-10", "3:00 PM")!!
        val query = ImFreeQuery.eventSearchDefaults().copy(
            availableMinutes = 120,
            startAtEpochMs = start,
            selectedInterests = setOf("Cricket"),
            city = "Lahore"
        )
        val cricket = activity("cricket", ActivityCategory.CRICKET, "Tape-ball practice",
            duration = 60, energy = EnergyLevel.HIGH, cost = 800, solo = false)
            .copy(date = "2030-05-10", time = "3:30 PM", isOutdoor = true)
        val football = cricket.copy(id = "football", category = ActivityCategory.FOOTBALL, title = "Football match")
        val later = cricket.copy(id = "later", time = "6:00 PM")
        val finishesLate = cricket.copy(id = "long", time = "4:30 PM")
        val previous = cricket.copy(id = "past", time = "9:00 AM")
        val otherCity = cricket.copy(id = "other-city", city = "Karachi")
        val full = cricket.copy(id = "full", currentParticipants = cricket.maxParticipants)
        val cancelled = cricket.copy(id = "cancelled", isCancelled = true)
        val listings = listOf(cricket, football, later, finishesLate, previous, otherCity, full, cancelled)

        assertEquals(listOf("cricket"), engine.rankForWindow(query, listings, now).map { it.activity.id })
        assertEquals(listOf("football"), engine.rankForWindow(query.copy(selectedInterests = setOf("Football")), listings, now).map { it.activity.id })
        assertEquals(setOf("later", "long", "full"), engine.otherListedEvents(query, listings, setOf("cricket"), now).map { it.id }.toSet())
        assertTrue(engine.rankForWindow(query.copy(startAtEpochMs = null), listings, now).isEmpty())
    }

    @Test
    fun eventMustFitExactlyAndCannotAlreadyHaveStarted() {
        val start = FreeTimePlans.start("2030-05-10", "3:00 PM")!!
        val query = ImFreeQuery.eventSearchDefaults().copy(availableMinutes = 60, startAtEpochMs = start)
        val event = activity("boundary", duration = 60).copy(date = "2030-05-10", time = "15:00")
        assertTrue(FreeTimePlans.fitsSelectedWindow(event, query, start))
        assertTrue(!FreeTimePlans.fitsSelectedWindow(event, query, start + 1))
        assertTrue(!FreeTimePlans.fitsSelectedWindow(event.copy(time = "15:01"), query, start))
    }

    private fun activity(
        id: String,
        category: ActivityCategory = ActivityCategory.SKETCHING,
        title: String = "Quiet sketching",
        duration: Int = 20,
        energy: EnergyLevel = EnergyLevel.LOW,
        solo: Boolean = true,
        cost: Int = 0,
        city: String = "Lahore",
        current: Int = 1,
        capacity: Int = 4,
        cancelled: Boolean = false
    ) = OutsyActivity(
        id = id,
        title = title,
        category = category,
        description = "A simple activity",
        date = "Today",
        time = "Any time",
        venue = "User selected location",
        city = city,
        hostId = "host",
        hostName = "Host",
        hostUsername = "host",
        maxParticipants = capacity,
        currentParticipants = current,
        skillLevel = SkillLevel.ALL_LEVELS,
        estimatedCostPkr = cost,
        durationMinutes = duration,
        energyLevel = energy,
        isOutdoor = false,
        isSoloFriendly = solo,
        isCancelled = cancelled
    )
}
