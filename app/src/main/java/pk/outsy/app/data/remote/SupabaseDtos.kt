package pk.outsy.app.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SupabaseAuthRequest(
    val email: String,
    val password: String,
    val data: Map<String, String>? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthUser(
    val id: String,
    val email: String? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthResponse(
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "token_type") val tokenType: String? = null,
    @Json(name = "expires_in") val expiresIn: Long? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    val user: SupabaseAuthUser? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseProfileDto(
    val id: String,
    val name: String,
    val username: String,
    val city: String = "Lahore",
    val bio: String = "",
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    val interests: List<String> = emptyList(),
    @Json(name = "share_location") val shareLocation: Boolean = false,
    @Json(name = "profile_public") val profilePublic: Boolean = true
)

@JsonClass(generateAdapter = true)
data class SupabaseActivityDto(
    val id: String? = null,
    val title: String,
    val category: String,
    val description: String,
    @Json(name = "activity_date") val activityDate: String,
    @Json(name = "activity_time") val activityTime: String,
    val venue: String,
    val city: String,
    @Json(name = "host_id") val hostId: String,
    @Json(name = "host_name") val hostName: String = "",
    @Json(name = "host_username") val hostUsername: String = "",
    @Json(name = "max_participants") val maxParticipants: Int,
    @Json(name = "current_participants") val currentParticipants: Int = 1,
    @Json(name = "skill_level") val skillLevel: String,
    @Json(name = "estimated_cost_pkr") val estimatedCostPkr: Int,
    @Json(name = "duration_minutes") val durationMinutes: Int = 90,
    @Json(name = "energy_level") val energyLevel: String = "MEDIUM",
    @Json(name = "is_outdoor") val isOutdoor: Boolean,
    @Json(name = "is_solo_friendly") val isSoloFriendly: Boolean = false,
    @Json(name = "image_url") val imageUrl: String? = null,
    @Json(name = "is_cancelled") val isCancelled: Boolean = false
)

@JsonClass(generateAdapter = true)
data class SupabaseSavedActivityDto(
    @Json(name = "user_id") val userId: String,
    @Json(name = "activity_id") val activityId: String
)

@JsonClass(generateAdapter = true)
data class SupabaseJoinRequestDto(
    val id: String? = null,
    @Json(name = "activity_id") val activityId: String,
    @Json(name = "requester_id") val requesterId: String,
    val note: String = "",
    val status: String = "PENDING"
)

@JsonClass(generateAdapter = true)
data class SupabaseActivityMemberDto(
    @Json(name = "activity_id") val activityId: String,
    @Json(name = "user_id") val userId: String,
    val role: String = "member"
)

@JsonClass(generateAdapter = true)
data class SupabaseReportDto(
    @Json(name = "reporter_id") val reporterId: String,
    @Json(name = "target_type") val targetType: String,
    @Json(name = "target_id") val targetId: String,
    val reason: String,
    val details: String
)

@JsonClass(generateAdapter = true)
data class SupabaseFeedbackDto(
    @Json(name = "user_id") val userId: String,
    val rating: Int,
    val message: String
)
