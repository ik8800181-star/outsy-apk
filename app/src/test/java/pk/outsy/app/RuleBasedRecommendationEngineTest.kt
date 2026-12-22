package pk.outsy.app

import pk.outsy.app.data.local.DemoSeedData
import pk.outsy.app.domain.model.EnergyLevel
import pk.outsy.app.domain.model.EnvironmentType
import pk.outsy.app.domain.model.ImFreeQuery
import pk.outsy.app.domain.model.SocialPreference
import pk.outsy.app.domain.recommendation.RuleBasedRecommendationEngine
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleBasedRecommendationEngineTest {

    private val engine = RuleBasedRecommendationEngine()

    @Test
    fun `matches 2 hours 500 PKR medium energy outdoor social query in Lahore`() = runTest {
        val query = ImFreeQuery(
            availableMinutes = 120,
            maxBudgetPkr = 500,
            energyLevel = EnergyLevel.MEDIUM,
            socialPreference = SocialPreference.SOCIAL,
            environmentType = EnvironmentType.OUTDOOR,
            selectedInterests = setOf("Cricket", "Badminton", "Photography"),
            city = "Lahore"
        )

        val recommendations = engine.recommend(query, DemoSeedData.demoActivities)
        assertTrue(recommendations.isNotEmpty())
        val top = recommendations.first()
        assertEquals("Lahore", top.activity.city)
        assertTrue(top.activity.isOutdoor)
        assertTrue(top.activity.estimatedCostPkr <= 500)
        assertFalse(top.isIdeaFallback)
        assertTrue(top.reason.isNotBlank())
    }

    @Test
    fun `returns no invented ideas when no live activity matches city`() = runTest {
        val query = ImFreeQuery(
            availableMinutes = 60,
            maxBudgetPkr = 0,
            energyLevel = EnergyLevel.LOW,
            socialPreference = SocialPreference.SOLO,
            environmentType = EnvironmentType.INDOOR,
            selectedInterests = setOf("Sketching"),
            city = "Tokyo"
        )

        val recommendations = engine.recommend(query, emptyList())
        assertTrue(recommendations.isEmpty())
    }
}
