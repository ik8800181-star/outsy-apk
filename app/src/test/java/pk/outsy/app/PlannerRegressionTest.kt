package pk.outsy.app
import pk.outsy.app.domain.model.*
import pk.outsy.app.domain.search.*
import pk.outsy.app.domain.recommendation.*
import org.junit.Assert.*
import org.junit.Test

class PlannerRegressionTest {
    @Test fun searchAndSchedule() {
        val start = FreeTimePlans.start("2030-01-01", "16:00")!!
        val event = pk.outsy.app.data.local.DemoSeedData.demoActivities.first().copy(
            category = ActivityCategory.CRICKET, isDemo = false, isCancelled = false,
            city = "Nowshera", title = "کرکٹ", date = "2030-01-01", time = "4:30 PM",
            durationMinutes = 60, currentParticipants = 1, maxParticipants = 5)
        val q = ImFreeQuery.eventSearchDefaults().copy(city = "Nowshehra", startAtEpochMs = start,
            selectedInterests = setOf("Cricket"))
        assertTrue(ActivitySearch.matches(event, "کرکٹ"))
        assertFalse(ActivitySearch.matches(event, "فٹبال"))
        assertEquals(event, RuleBasedRecommendationEngine().rankForWindow(q, listOf(event), start).single().activity)
        assertEquals("Ends after your break", FreeTimePlans.mismatch(event, q.copy(availableMinutes = 60), start))
        assertEquals("Full", FreeTimePlans.mismatch(event.copy(currentParticipants = 5), q, start))
    }
}
