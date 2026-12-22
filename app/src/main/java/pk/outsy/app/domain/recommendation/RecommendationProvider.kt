package pk.outsy.app.domain.recommendation

import pk.outsy.app.domain.model.ActivityRecommendation
import pk.outsy.app.domain.model.ImFreeQuery
import pk.outsy.app.domain.model.OutsyActivity

/**
 * Abstraction for Outsy's "I'm Free" recommendation engine.
 * Currently backed by [RuleBasedRecommendationEngine]; swap in an AI-powered
 * implementation (e.g., LLM/cloud recommender) without changing ViewModels or UI.
 */
interface RecommendationProvider {
    suspend fun recommend(
        query: ImFreeQuery,
        availableActivities: List<OutsyActivity>
    ): List<ActivityRecommendation>
}
