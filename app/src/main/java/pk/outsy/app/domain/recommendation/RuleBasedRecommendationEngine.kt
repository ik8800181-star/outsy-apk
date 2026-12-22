package pk.outsy.app.domain.recommendation

import pk.outsy.app.domain.model.ActivityRecommendation
import pk.outsy.app.domain.model.EnvironmentType
import pk.outsy.app.domain.model.ImFreeQuery
import pk.outsy.app.domain.model.OutsyActivity
import pk.outsy.app.domain.model.SocialPreference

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
            .toList()
    }

    fun rankForWindow(query: ImFreeQuery, activities: List<OutsyActivity>, now: Long = System.currentTimeMillis()): List<ActivityRecommendation> =
        rank(query, activities.filter { it.isDemo || FreeTimePlans.fitsSelectedWindow(it, query, now) })

    /** Related published events, never presented as fitting the selected window. */
    fun otherListedEvents(query: ImFreeQuery, activities: List<OutsyActivity>, matchedIds: Set<String>, now: Long = System.currentTimeMillis()): List<OutsyActivity> =
        activities.filter {
            !it.isCancelled && !it.isDemo && it.id !in matchedIds &&
                pk.outsy.app.domain.search.PlaceSearch.matches(it.city, it.venue, query.city) &&
                (query.selectedInterests.isEmpty() || matchesSelectedInterest(it, query.selectedInterests)) &&
                (FreeTimePlans.start(FreeTimePlans.eventDay(it), it.time) ?: Long.MIN_VALUE) >= now
        }.sortedBy { FreeTimePlans.start(FreeTimePlans.eventDay(it), it.time) }.take(12)

    private fun isEligible(activity: OutsyActivity, query: ImFreeQuery): Boolean {
        if (activity.isCancelled) return false
        if (activity.durationMinutes <= 0 || activity.durationMinutes > query.availableMinutes) return false
        if (activity.estimatedCostPkr < 0 || activity.estimatedCostPkr > query.maxBudgetPkr) return false
        if (activity.spotsLeft <= 0) return false

        if (!pk.outsy.app.domain.search.PlaceSearch.matches(activity.city, activity.venue, query.city)) return false

        // Selecting an interest is an explicit user constraint in I Am Free.
        // Previously it only increased the ranking score, so a cricket search
        // could still show unrelated activities first and hide the cricket event.
        if (query.selectedInterests.isNotEmpty() && !matchesSelectedInterest(activity, query.selectedInterests)) return false

        when (query.environmentType) {
            EnvironmentType.INDOOR -> if (activity.isOutdoor) return false
            EnvironmentType.OUTDOOR -> if (!activity.isOutdoor) return false
            EnvironmentType.EITHER -> Unit
        }

        // Energy is treated conservatively: a low-energy request must not be
        // overridden by a merely lower-scoring high-intensity activity.
        if (query.matchEnergy && activity.energyLevel != query.energyLevel) return false

        when (query.socialPreference) {
            SocialPreference.SOLO -> if (!activity.isSoloFriendly) return false
            SocialPreference.SOCIAL -> if (activity.maxParticipants <= 1) return false
            SocialPreference.EITHER -> Unit
        }

        return true
    }

    private fun matchesSelectedInterest(activity: OutsyActivity, interests: Set<String>): Boolean =
        interests.any { interest ->
            val wanted = interest.trim()
            val category = pk.outsy.app.domain.model.ActivityCategory.entries.firstOrNull {
                it.displayName.equals(wanted, true) || it.name.equals(wanted, true)
            }
            wanted.isNotEmpty() && (if (category != null) activity.category == category ||
                pk.outsy.app.domain.search.ActivitySearch.matches(activity, wanted)
                else pk.outsy.app.domain.search.ActivitySearch.matches(activity, wanted))
        }

    private fun score(activity: OutsyActivity, query: ImFreeQuery): ActivityRecommendation {
        var score = 0
        val reasons = mutableListOf<String>()

        // Prefer more useful activity time once the round trip is covered.
        val usable = (query.availableMinutes - 2 * query.travelMinutes).coerceAtLeast(1)
        score += 10 + (10L * activity.durationMinutes / usable).coerceAtMost(10L).toInt()
        reasons += "fits your ${formatMinutes(query.availableMinutes)} time limit"

        score += 20
        reasons += if (activity.estimatedCostPkr == 0) "free" else "within your budget"

        score += 15
        reasons += if (query.matchEnergy) "matches your ${query.energyLevel.label.lowercase()} energy" else "${activity.energyLevel.label.lowercase()} energy activity"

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

}
