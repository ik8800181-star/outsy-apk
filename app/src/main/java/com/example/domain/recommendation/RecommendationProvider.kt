package com.example.domain.recommendation

import com.example.domain.model.ActivityRecommendation
import com.example.domain.model.ImFreeQuery
import com.example.domain.model.OutsyActivity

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
