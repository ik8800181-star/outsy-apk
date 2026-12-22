package pk.outsy.app.domain.model

enum class ActivityGroup(val label: String) {
    SPORTS_FITNESS("Sports & Fitness"),
    SOCIAL("Social"),
    CREATIVE("Creative"),
    LEARNING_EXPLORATION("Learning & Exploration")
}

enum class ActivityCategory(
    val displayName: String,
    val group: ActivityGroup
) {
    // Sports & Fitness
    CRICKET("Cricket", ActivityGroup.SPORTS_FITNESS),
    FOOTBALL("Football", ActivityGroup.SPORTS_FITNESS),
    BASKETBALL("Basketball", ActivityGroup.SPORTS_FITNESS),
    BADMINTON("Badminton", ActivityGroup.SPORTS_FITNESS),
    TENNIS("Tennis", ActivityGroup.SPORTS_FITNESS),
    RUNNING("Running", ActivityGroup.SPORTS_FITNESS),
    CYCLING("Cycling", ActivityGroup.SPORTS_FITNESS),
    HIKING("Hiking", ActivityGroup.SPORTS_FITNESS),
    GYM("Gym", ActivityGroup.SPORTS_FITNESS),
    YOGA("Yoga", ActivityGroup.SPORTS_FITNESS),

    // Social
    BOARD_GAMES("Board Games", ActivityGroup.SOCIAL),
    GROUP_HANGOUTS("Group Hangouts", ActivityGroup.SOCIAL),
    CAFE_MEETUPS("Cafe Meetups", ActivityGroup.SOCIAL),
    COMMUNITY_EVENTS("Community Events", ActivityGroup.SOCIAL),
    FOOD_EXPLORATION("Food Exploration", ActivityGroup.SOCIAL),
    MOVIE_MEETUPS("Movie Meetups", ActivityGroup.SOCIAL),

    // Creative
    PHOTOGRAPHY("Photography", ActivityGroup.CREATIVE),
    PAINTING("Painting", ActivityGroup.CREATIVE),
    SKETCHING("Sketching", ActivityGroup.CREATIVE),
    MUSIC("Music", ActivityGroup.CREATIVE),
    CONTENT_CREATION("Content Creation", ActivityGroup.CREATIVE),

    // Learning & Exploration
    BOOK_CLUBS("Book Clubs", ActivityGroup.LEARNING_EXPLORATION),
    CODING_MEETUPS("Coding Meetups", ActivityGroup.LEARNING_EXPLORATION),
    WORKSHOPS("Workshops", ActivityGroup.LEARNING_EXPLORATION),
    LANGUAGE_EXCHANGE("Language Exchange", ActivityGroup.LEARNING_EXPLORATION),
    EDUCATIONAL_EVENTS("Educational Events", ActivityGroup.LEARNING_EXPLORATION),
    CITY_EXPLORATION("City Exploration", ActivityGroup.LEARNING_EXPLORATION);

    companion object {
        fun fromName(value: String): ActivityCategory =
            entries.firstOrNull { it.name.equals(value.trim(), true) || it.displayName.equals(value.trim(), true) }
                ?: GROUP_HANGOUTS
    }
}

enum class EnergyLevel(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High")
}

enum class EnvironmentType(val label: String) {
    INDOOR("Indoor"),
    OUTDOOR("Outdoor"),
    EITHER("Either")
}

enum class SocialPreference(val label: String) {
    SOLO("Solo"),
    SOCIAL("With Friends / Social"),
    EITHER("Either")
}

enum class SkillLevel(val label: String) {
    ALL_LEVELS("All Levels"),
    BEGINNER("Beginner"),
    INTERMEDIATE("Intermediate"),
    ADVANCED("Advanced")
}

enum class JoinRequestStatus(val label: String) {
    PENDING("Pending"),
    ACCEPTED("Accepted"),
    REJECTED("Rejected")
}

enum class NotificationType(val label: String) {
    JOIN_REQUEST_RECEIVED("Join Request"),
    JOIN_REQUEST_ACCEPTED("Request Accepted"),
    JOIN_REQUEST_REJECTED("Request Declined"),
    ACTIVITY_REMINDER("Reminder"),
    ACTIVITY_UPDATED("Activity Updated"),
    ACTIVITY_CANCELLED("Cancelled"),
    NEW_PARTICIPANT("New Participant")
}

data class UserProfile(
    val id: String,
    val name: String,
    val username: String,
    val email: String = "",
    val city: String,
    val bio: String,
    val avatarUrl: String? = null,
    val interests: List<String> = emptyList(),
    val shareLocation: Boolean = false,
    val profilePublic: Boolean = true,
    val hostedCount: Int = 0,
    val joinedCount: Int = 0
)

data class OutsyActivity(
    val id: String,
    val title: String,
    val category: ActivityCategory,
    val description: String,
    val date: String,
    val time: String,
    val venue: String,
    val city: String,
    val hostId: String,
    val hostName: String,
    val hostUsername: String,
    val hostAvatarUrl: String? = null,
    val maxParticipants: Int,
    val currentParticipants: Int,
    val skillLevel: SkillLevel,
    val estimatedCostPkr: Int,
    val durationMinutes: Int,
    val energyLevel: EnergyLevel,
    val isOutdoor: Boolean,
    val isSoloFriendly: Boolean = false,
    val imageUrl: String? = null,
    val isDemo: Boolean = false,
    val isCancelled: Boolean = false,
    val isTrending: Boolean = false,
    val isPopular: Boolean = false,
    val createdAtEpochMs: Long = System.currentTimeMillis()
) {
    val spotsLeft: Int get() = (maxParticipants - currentParticipants).coerceAtLeast(0)
    val costLabel: String get() = if (estimatedCostPkr <= 0) "Free" else "$estimatedCostPkr PKR"
    val durationLabel: String
        get() = when {
            durationMinutes < 60 -> "${durationMinutes}m"
            durationMinutes % 60 == 0 -> "${durationMinutes / 60}h"
            else -> "${durationMinutes / 60}h ${durationMinutes % 60}m"
        }
}

data class ActivityMember(
    val activityId: String,
    val userId: String,
    val userName: String,
    val username: String,
    val avatarUrl: String? = null,
    val role: String = "member"
)

data class JoinRequest(
    val id: String,
    val activityId: String,
    val activityTitle: String,
    val requesterId: String,
    val requesterName: String,
    val requesterUsername: String,
    val requesterAvatarUrl: String? = null,
    val note: String = "",
    val status: JoinRequestStatus = JoinRequestStatus.PENDING,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

data class OutsyNotification(
    val id: String,
    val type: NotificationType,
    val title: String,
    val message: String,
    val activityId: String? = null,
    val isRead: Boolean = false,
    val createdAtLabel: String = "Just now",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

data class ImFreeQuery(
    val availableMinutes: Int = 120,
    val maxBudgetPkr: Int = 500,
    val energyLevel: EnergyLevel = EnergyLevel.MEDIUM,
    val socialPreference: SocialPreference = SocialPreference.SOCIAL,
    val environmentType: EnvironmentType = EnvironmentType.OUTDOOR,
    val selectedInterests: Set<String> = emptySet(),
    val city: String = "All Cities",
    // null means the current time; a scheduled search stores an explicit local start instant.
    val startAtEpochMs: Long? = null,
    val matchEnergy: Boolean = true,
    val travelMinutes: Int = 0
) {
    companion object {
        fun eventSearchDefaults() = ImFreeQuery(
            maxBudgetPkr = Int.MAX_VALUE,
            socialPreference = SocialPreference.EITHER,
            environmentType = EnvironmentType.EITHER,
            matchEnergy = false
        )
    }
}

data class ActivityRecommendation(
    val activity: OutsyActivity,
    val matchScore: Int,
    val reason: String,
    val isIdeaFallback: Boolean = false
)

data class DiscoverFilter(
    val query: String = "",
    val category: ActivityCategory? = null,
    val group: ActivityGroup? = null,
    val city: String = "All Cities",
    val dateFilter: String = "Any Date",
    val maxBudgetPkr: Int? = null,
    val skillLevel: SkillLevel? = null,
    val environmentType: EnvironmentType = EnvironmentType.EITHER
)

enum class BackendMode {
    DEMO_LOCAL,
    APPWRITE_LIVE,
    SUPABASE_LIVE
}
