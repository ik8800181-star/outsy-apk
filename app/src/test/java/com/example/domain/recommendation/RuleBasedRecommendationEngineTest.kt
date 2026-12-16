package com.example.domain.recommendation

import com.example.domain.model.ActivityCategory
import com.example.domain.model.EnergyLevel
import com.example.domain.model.EnvironmentType
import com.example.domain.model.ImFreeQuery
import com.example.domain.model.OutsyActivity
import com.example.domain.model.SkillLevel
import com.example.domain.model.SocialPreference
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
