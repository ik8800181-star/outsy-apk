package com.example.domain.recommendation

import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityRecommendation
import com.example.domain.model.EnergyLevel
import com.example.domain.model.EnvironmentType
import com.example.domain.model.ImFreeQuery
import com.example.domain.model.OutsyActivity
import com.example.domain.model.SkillLevel
import com.example.domain.model.SocialPreference

class RuleBasedRecommendationEngine : RecommendationProvider {

    override suspend fun recommend(
        query: ImFreeQuery,
        availableActivities: List<OutsyActivity>
    ): List<ActivityRecommendation> {
        val activePool = availableActivities.filter { !it.isCancelled }

        val scored = activePool.map { activity ->
            var score = 0
            val reasons = mutableListOf<String>()

            // 1. City match (+25)
            if (query.city.isBlank() ||
                query.city.equals("All Cities", ignoreCase = true) ||
                activity.city.equals(query.city, ignoreCase = true)
            ) {
                score += 25
                if (query.city.isNotBlank() && !query.city.equals("All Cities", true)) {
                    reasons += "Happening in ${activity.city}"
                }
            }

            // 2. Duration fit (+20)
            if (activity.durationMinutes <= query.availableMinutes) {
                score += 20
                reasons += "fits your ${formatMinutes(query.availableMinutes)} window"
            } else if (activity.durationMinutes <= query.availableMinutes + 30) {
                score += 8
            }

            // 3. Budget fit (+20)
            if (activity.estimatedCostPkr <= query.maxBudgetPkr) {
                score += 20
                reasons += if (activity.estimatedCostPkr == 0) {
                    "completely free"
                } else {
                    "within your ${query.maxBudgetPkr} PKR budget"
                }
            } else if (activity.estimatedCostPkr <= query.maxBudgetPkr + 300) {
                score += 5
            }

            // 4. Energy match (+15)
            if (activity.energyLevel == query.energyLevel) {
                score += 15
                reasons += "matches your ${query.energyLevel.label.lowercase()} energy"
            } else if (kotlin.math.abs(activity.energyLevel.ordinal - query.energyLevel.ordinal) == 1) {
                score += 7
            }

            // 5. Environment preference (+15)
            when (query.environmentType) {
                EnvironmentType.INDOOR -> if (!activity.isOutdoor) {
                    score += 15
                    reasons += "indoor setting"
                }
                EnvironmentType.OUTDOOR -> if (activity.isOutdoor) {
                    score += 15
                    reasons += "fresh outdoor setting"
                }
                EnvironmentType.EITHER -> score += 10
            }

            // 6. Social preference (+15)
            when (query.socialPreference) {
                SocialPreference.SOLO -> if (activity.isSoloFriendly) {
                    score += 15
                    reasons += "great to enjoy solo"
                }
                SocialPreference.SOCIAL -> if (!activity.isSoloFriendly || activity.maxParticipants > 2) {
                    score += 15
                    reasons += "ideal for meeting ${activity.currentParticipants}+ people"
                }
                SocialPreference.EITHER -> score += 10
            }

            // 7. Interest overlap (+20)
            val interestHits = query.selectedInterests.count { interest ->
                activity.category.displayName.contains(interest, ignoreCase = true) ||
                    activity.category.group.label.contains(interest, ignoreCase = true) ||
                    activity.title.contains(interest, ignoreCase = true) ||
                    activity.description.contains(interest, ignoreCase = true)
            }
            if (interestHits > 0) {
                score += (interestHits * 15).coerceAtMost(25)
                reasons += "aligned with your interests"
            }

            // Spots available bonus
            if (activity.spotsLeft > 0) {
                score += 5
            }

            val reasonSummary = if (reasons.isEmpty()) {
                "Balanced ${activity.category.displayName.lowercase()} pick for your free time"
            } else {
                reasons.distinct().take(3).joinToString(" • ").replaceFirstChar { it.uppercase() }
            }

            ActivityRecommendation(
                activity = activity,
                matchScore = score.coerceIn(0, 100),
                reason = reasonSummary,
                isIdeaFallback = false
            )
        }.sortedByDescending { it.matchScore }

        val topMatches = scored.take(6)
        return if (topMatches.isNotEmpty() && topMatches.first().matchScore >= 45) {
            topMatches
        } else {
            (topMatches + buildSmartFallbackIdeas(query)).distinctBy { it.activity.title }.take(6)
        }
    }

    private fun buildSmartFallbackIdeas(query: ImFreeQuery): List<ActivityRecommendation> {
        val city = query.city.ifBlank { "Your City" }
        val outdoor = query.environmentType != EnvironmentType.INDOOR
        val isSolo = query.socialPreference == SocialPreference.SOLO
        val ideas = mutableListOf<OutsyActivity>()

        if (outdoor) {
            ideas += OutsyActivity(
                id = "idea_photo_walk",
                title = "Golden Hour Photography Walk",
                category = ActivityCategory.PHOTOGRAPHY,
                description = "Grab your phone or camera for a relaxed walk around scenic streets or a nearby park and capture 10 candid frames.",
                date = "Today",
                time = "5:00 PM",
                venue = "Nearest Public Park",
                city = city,
                hostId = "outsy_guide",
                hostName = "Outsy Smart Guide",
                hostUsername = "outsy_guide",
                maxParticipants = if (isSolo) 1 else 6,
                currentParticipants = 1,
                skillLevel = SkillLevel.ALL_LEVELS,
                estimatedCostPkr = 0,
                durationMinutes = query.availableMinutes.coerceIn(45, 120),
                energyLevel = query.energyLevel,
                isOutdoor = true,
                isSoloFriendly = true,
                isDemo = true
            )
            ideas += OutsyActivity(
                id = "idea_park_badminton",
                title = "Open Park Badminton Rally",
                category = ActivityCategory.BADMINTON,
                description = "Head to a local park court or bring a racket set for fast-paced doubles or casual rallies.",
                date = "Today",
                time = "5:30 PM",
                venue = "Community Park Lawn",
                city = city,
                hostId = "outsy_guide",
                hostName = "Outsy Smart Guide",
                hostUsername = "outsy_guide",
                maxParticipants = 4,
                currentParticipants = 2,
                skillLevel = SkillLevel.BEGINNER,
                estimatedCostPkr = query.maxBudgetPkr.coerceAtMost(300),
                durationMinutes = 90,
                energyLevel = EnergyLevel.MEDIUM,
                isOutdoor = true,
                isSoloFriendly = false,
                isDemo = true
            )
        } else {
            ideas += OutsyActivity(
                id = "idea_cafe_sketch",
                title = "Specialty Cafe Sketch & Read Session",
                category = ActivityCategory.SKETCHING,
                description = "Settle into a quiet corner cafe with a notebook and drink for focused creative flow or deep reading.",
                date = "Today",
                time = "4:00 PM",
                venue = "Local Roastery Cafe",
                city = city,
                hostId = "outsy_guide",
                hostName = "Outsy Smart Guide",
                hostUsername = "outsy_guide",
                maxParticipants = if (isSolo) 1 else 4,
                currentParticipants = 1,
                skillLevel = SkillLevel.ALL_LEVELS,
                estimatedCostPkr = query.maxBudgetPkr.coerceAtMost(500),
                durationMinutes = query.availableMinutes.coerceIn(60, 120),
                energyLevel = EnergyLevel.LOW,
                isOutdoor = false,
                isSoloFriendly = true,
                isDemo = true
            )
        }

        return ideas.map { idea ->
            ActivityRecommendation(
                activity = idea,
                matchScore = 88,
                reason = "Custom ${if (idea.isOutdoor) "outdoor" else "indoor"} suggestion tailored to ${formatMinutes(query.availableMinutes)} & ${query.maxBudgetPkr} PKR",
                isIdeaFallback = true
            )
        }
    }

    private fun formatMinutes(minutes: Int): String =
        if (minutes < 60) "${minutes}m"
        else if (minutes % 60 == 0) "${minutes / 60}h"
        else "${minutes / 60}h ${minutes % 60}m"
}
