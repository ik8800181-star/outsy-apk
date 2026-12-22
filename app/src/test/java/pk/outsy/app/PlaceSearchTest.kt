package pk.outsy.app

import pk.outsy.app.data.local.DemoSeedData
import pk.outsy.app.domain.model.*
import pk.outsy.app.domain.recommendation.FreeTimePlans
import pk.outsy.app.domain.recommendation.RuleBasedRecommendationEngine
import pk.outsy.app.domain.search.PlaceSearch
import org.junit.Test
import org.junit.Assert.*

class PlaceSearchTest {
    @Test fun cityAndAreaAreFreeTextAndIgnoreExtraSpaces() {
        val activity = DemoSeedData.demoActivities.first().copy(city = "Peshawar", venue = "University   Town")
        val query = ImFreeQuery(availableMinutes = 480, maxBudgetPkr = 10000, energyLevel = activity.energyLevel,
            environmentType = EnvironmentType.EITHER, socialPreference = SocialPreference.EITHER)
        fun eligible(place: String) = RuleBasedRecommendationEngine().rank(query.copy(city = place), listOf(activity)).isNotEmpty()
        for (value in listOf(" PeshAWar ", "university town", "", "All Cities")) assertTrue(value, eligible(value))
        assertFalse(eligible("Nowshera"))
        assertEquals(listOf("Peshawar"), PlaceSearch.suggestions(listOf("Peshawar", " peshawar ", "Lahore"), "pesh"))
        assertTrue(PlaceSearch.matches("نوشہرہ", "", "نوشہرہ"))
        assertEquals(listOf("Peshawar"), PlaceSearch.suggestions(listOf("Peshawar", "Lahore"), "Peshawr"))
    }

    @Test fun calendarFiltersFollowActualDayInsteadOfReusingYesterday() {
        val now = FreeTimePlans.start("2026-12-17", "10:00")!!
        val event = DemoSeedData.demoActivities.first().copy(date = "2026-12-18", isDemo = false)
        assertTrue(FreeTimePlans.matchesDate(event, "Tomorrow", now))
        assertTrue(FreeTimePlans.matchesDate(event, "Friday", now))
        assertFalse(FreeTimePlans.matchesDate(event, "Weekend", now))
        assertTrue(FreeTimePlans.matchesDate(event.copy(date = "2026-12-19"), "Weekend", now))
        assertFalse(FreeTimePlans.matchesDate(event.copy(date = "Today", createdAtEpochMs = now - 86400000), "Today", now))
    }
}
