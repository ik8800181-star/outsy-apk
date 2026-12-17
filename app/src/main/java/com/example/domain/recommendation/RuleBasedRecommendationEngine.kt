package com.example.domain.recommendation

import com.example.domain.model.ActivityRecommendation
import com.example.domain.model.EnvironmentType
import com.example.domain.model.ImFreeQuery
import com.example.domain.model.OutsyActivity
import com.example.domain.model.SocialPreference

/**
 * Constraint-first recommendation engine.
 *
 * User-stated limits (time, budget, city, energy, environment and participation
 * preference) are eligibility rules, not soft scoring bonuses. Only eligible
 * activities are ranked. This engine does not invent venues, dates, prices or
 * availability when no activity qualifies.
 */
class RuleBasedRecommendationEngine : RecommendationProvider {

    override suspend fun recommend(
        query: ImFreeQuery,
        availableActivities: List<OutsyActivity>
    ): List<ActivityRecommendation> = rank(query, availableActivities)

    fun rank(query: ImFreeQuery, availableActivities: List<OutsyActivity>): List<ActivityRecommendation> {
        if (query.availableMinutes <= 0 || query.maxBudgetPkr < 0) return emptyList()

        return availableActivities
            .asSequence()
            .filter { isEligible(it, query) }
            .map { activity -> score(activity, query) }
            .sortedWith(
                compareByDescending<ActivityRecommendation> { it.matchScore }
                    .thenBy { it.activity.durationMinutes }
                    .thenBy { it.activity.estimatedCostPkr }
            )
            .take(MAX_RECOMMENDATIONS)
            .toList()
    }

    private fun isEligible(activity: OutsyActivity, query: ImFreeQuery): Boolean {
        if (activity.isCancelled) return false
        if (activity.durationMinutes <= 0 || activity.durationMinutes > query.availableMinutes) return false
        if (activity.estimatedCostPkr < 0 || activity.estimatedCostPkr > query.maxBudgetPkr) return false
        if (activity.spotsLeft <= 0) return false

        val cityIsUnrestricted = query.city.isBlank() || query.city.equals("All Cities", ignoreCase = true)
        if (!cityIsUnrestricted &&
            !activity.city.contains(query.city, ignoreCase = true) &&
            !activity.venue.contains(query.city, ignoreCase = true)
        ) return false

        when (query.environmentType) {
            EnvironmentType.INDOOR -> if (activity.isOutdoor) return false
            EnvironmentType.OUTDOOR -> if (!activity.isOutdoor) return false
            EnvironmentType.EITHER -> Unit
        }

        // Energy is treated conservatively: a low-energy request must not be
        // overridden by a merely lower-scoring high-intensity activity.
        if (activity.energyLevel != query.energyLevel) return false

        when (query.socialPreference) {
            SocialPreference.SOLO -> if (!activity.isSoloFriendly) return false
            SocialPreference.SOCIAL -> if (activity.maxParticipants <= 1) return false
            SocialPreference.EITHER -> Unit
        }

        return true
    }

    private fun score(activity: OutsyActivity, query: ImFreeQuery): ActivityRecommendation {
        var score = 0
        val reasons = mutableListOf<String>()

        score += 20
        reasons += "fits your ${formatMinutes(query.availableMinutes)} time limit"

        score += 20
        reasons += if (activity.estimatedCostPkr == 0) "free" else "within your budget"

        score += 15
        reasons += "matches your ${query.energyLevel.label.lowercase()} energy"

        score += 10
        reasons += when (query.environmentType) {
            EnvironmentType.INDOOR -> "indoors"
            EnvironmentType.OUTDOOR -> "outdoors"
            EnvironmentType.EITHER -> "matches an available setting"
        }

        score += 10
        reasons += when (query.socialPreference) {
            SocialPreference.SOLO -> "can be done solo"
            SocialPreference.SOCIAL -> "has a social/group format"
            SocialPreference.EITHER -> "participation preference is flexible"
        }

        if (query.city.isNotBlank() && !query.city.equals("All Cities", ignoreCase = true)) {
            score += 15
            reasons += "in ${activity.city}"
        }

        val interestHits = query.selectedInterests.count { interest ->
            activity.category.displayName.contains(interest, ignoreCase = true) ||
                activity.category.group.label.contains(interest, ignoreCase = true) ||
                activity.title.contains(interest, ignoreCase = true) ||
                activity.description.contains(interest, ignoreCase = true)
        }
        if (interestHits > 0) {
            score += 10
            reasons += "matches your interests"
        }

        // This is a transparent ranking score, not a probability or a
        // statistically calibrated percentage chance of user satisfaction.
        return ActivityRecommendation(
            activity = activity,
            matchScore = score.coerceIn(0, 100),
            reason = reasons.distinct().take(4).joinToString(" • ").replaceFirstChar { it.uppercase() },
            isIdeaFallback = false
        )
    }

    private fun formatMinutes(minutes: Int): String =
        if (minutes < 60) "${minutes}m"
        else if (minutes % 60 == 0) "${minutes / 60}h"
        else "${minutes / 60}h ${minutes % 60}m"

    private companion object {
        const val MAX_RECOMMENDATIONS = 6
    }
}
