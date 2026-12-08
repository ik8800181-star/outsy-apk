package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.ActivityMemberEntity
import com.example.data.local.BlockedUserEntity
import com.example.data.local.DemoSeedData
import com.example.data.local.FeedbackEntity
import com.example.data.local.OutsyDatabase
import com.example.data.local.SafetyReportEntity
import com.example.data.local.SavedActivityEntity
import com.example.data.local.UserPreferencesManager
import com.example.data.local.UserSessionPrefs
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.remote.SupabaseActivityDto
import com.example.data.remote.SupabaseActivityMemberDto
import com.example.data.remote.SupabaseApi
import com.example.data.remote.SupabaseAuthRequest
import com.example.data.remote.SupabaseClientFactory
import com.example.data.remote.SupabaseConfig
import com.example.data.remote.SupabaseFeedbackDto
import com.example.data.remote.SupabaseJoinRequestDto
import com.example.data.remote.SupabaseProfileDto
import com.example.data.remote.SupabaseReportDto
import com.example.data.remote.SupabaseSavedActivityDto
import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityMember
import com.example.domain.model.BackendMode
import com.example.domain.model.EnergyLevel
import com.example.domain.model.JoinRequest
import com.example.domain.model.JoinRequestStatus
import com.example.domain.model.NotificationType
import com.example.domain.model.OutsyActivity
import com.example.domain.model.OutsyNotification
import com.example.domain.model.SkillLevel
import com.example.domain.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID

sealed class AuthResult {
    data class Success(val userId: String, val mode: BackendMode) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

class OutsyRepository(
    private val context: Context,
    private val db: OutsyDatabase = OutsyDatabase.getInstance(context),
    private val prefs: UserPreferencesManager = UserPreferencesManager(context),
    private val supabaseApi: SupabaseApi? = SupabaseClientFactory.createApi()
) {
    private val dao = db.outsyDao()

    val isSupabaseConfigured: Boolean
        get() = SupabaseConfig.isConfigured && supabaseApi != null

    val sessionPrefs: Flow<UserSessionPrefs> = prefs.sessionPrefs

    val activities: Flow<List<OutsyActivity>> = dao.observeActivities().map { list ->
        list.map { it.toDomain() }
    }

    val profiles: Flow<List<UserProfile>> = dao.observeProfiles().map { list ->
        list.map { it.toDomain() }
    }

    val savedActivityIds: Flow<Set<String>> = dao.observeSavedActivityIds().map { it.toSet() }

    val members: Flow<List<ActivityMember>> = dao.observeMembers().map { list ->
        list.map { it.toDomain() }
    }

    val joinRequests: Flow<List<JoinRequest>> = dao.observeJoinRequests().map { list ->
        list.map { it.toDomain() }
    }

    val notifications: Flow<List<OutsyNotification>> = dao.observeNotifications().map { list ->
        list.map { it.toDomain() }
    }

    val blockedUsers: Flow<List<BlockedUserEntity>> = dao.observeBlockedUsers()

    suspend fun ensureDemoDataSeeded() = withContext(Dispatchers.IO) {
        val currentPrefs = prefs.sessionPrefs.first()
        if (!currentPrefs.isDemoSeeded && dao.getActivityCount() == 0) {
            dao.insertProfiles(DemoSeedData.demoProfiles.map { it.toEntity() })
            dao.insertActivities(DemoSeedData.demoActivities.map { it.toEntity() })
            dao.insertMembers(DemoSeedData.demoMembers.map { it.toEntity() })
            dao.insertJoinRequests(DemoSeedData.demoJoinRequests.map { it.toEntity() })
            dao.insertNotifications(DemoSeedData.demoNotifications.map { it.toEntity() })
            dao.saveActivity(SavedActivityEntity("demo_act_2"))
            dao.saveActivity(SavedActivityEntity("demo_act_5"))
            prefs.markDemoSeeded()
        }
    }

    suspend fun enterDemoMode(): AuthResult = withContext(Dispatchers.IO) {
        ensureDemoDataSeeded()
        val demoUser = DemoSeedData.demoCurrentUser
        dao.upsertProfile(demoUser.toEntity())
        prefs.saveSession(
            userId = demoUser.id,
            accessToken = "",
            isDemo = true
        )
        AuthResult.Success(demoUser.id, BackendMode.DEMO_LOCAL)
    }

    suspend fun signIn(email: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        if (!isSupabaseConfigured) {
            return@withContext AuthResult.Error(
                "Supabase is not configured yet. Tap 'Continue in Demo Mode' to explore Outsy or add SUPABASE_URL & SUPABASE_ANON_KEY in Secrets."
            )
        }
        try {
            val response = supabaseApi!!.signInWithPassword(
                apiKey = SupabaseConfig.supabaseAnonKey,
                body = SupabaseAuthRequest(email = email.trim(), password = password)
            )
            val body = response.body()
            if (response.isSuccessful && body?.accessToken != null && body.user != null) {
                val bearer = "Bearer ${body.accessToken}"
                // Dashboard-created Auth users may not have an app profile yet.
                // Create a real profile instead of showing the local Demo Ayan fallback.
                val profilesResponse = supabaseApi!!.getProfiles(
                    apiKey = SupabaseConfig.supabaseAnonKey,
                    bearer = bearer
                )
                if (!profilesResponse.isSuccessful) {
                    val detail = profilesResponse.errorBody()?.string()?.take(240).orEmpty()
                    return@withContext AuthResult.Error(
                        "Signed in, but could not load your Outsy profile (HTTP ${profilesResponse.code()}). ${detail}"
                    )
                }
                val existingProfile = profilesResponse.body().orEmpty()
                    .firstOrNull { it.id == body.user.id }
                if (existingProfile == null) {
                    val accountEmail = body.user.email ?: email.trim()
                    val baseName = accountEmail.substringBefore("@").ifBlank { "Outsy User" }
                    val safeBase = baseName.lowercase().replace(Regex("[^a-z0-9_]"), "_").trim('_')
                        .ifBlank { "outsy_user" }.take(18)
                    val profile = SupabaseProfileDto(
                        id = body.user.id,
                        name = baseName,
                        username = "${safeBase}_${body.user.id.take(6)}",
                        city = "Lahore",
                        bio = "Welcome to Outsy."
                    )
                    val profileResponse = supabaseApi.upsertProfile(
                        apiKey = SupabaseConfig.supabaseAnonKey,
                        bearer = bearer,
                        profile = profile
                    )
                    if (!profileResponse.isSuccessful) {
                        val detail = profileResponse.errorBody()?.string()?.take(240).orEmpty()
                        return@withContext AuthResult.Error(
                            "Signed in, but could not create your Outsy profile (HTTP ${profileResponse.code()}). ${detail}"
                        )
                    }
                }
                prefs.saveSession(
                    userId = body.user.id,
                    accessToken = body.accessToken,
                    isDemo = false
                )
                syncFromSupabase()
                AuthResult.Success(body.user.id, BackendMode.SUPABASE_LIVE)
            } else {
                val detail = response.errorBody()?.string()?.take(300).orEmpty()
                AuthResult.Error(
                    "Sign in failed (HTTP ${response.code()}). " +
                        detail.ifBlank { "Check the email/password and confirm the account's email in Supabase." }
                )
            }
        } catch (e: Exception) {
            AuthResult.Error("Network error while signing in: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    suspend fun register(
        name: String,
        username: String,
        city: String,
        email: String,
        password: String
    ): AuthResult = withContext(Dispatchers.IO) {
        if (!isSupabaseConfigured) {
            // Create local demo profile so user can test full registration flow immediately
            ensureDemoDataSeeded()
            val newId = "local_user_${UUID.randomUUID().toString().take(8)}"
            val profile = UserProfile(
                id = newId,
                name = name.trim(),
                username = username.trim().lowercase().replace(" ", "_"),
                email = email.trim(),
                city = city.trim().ifBlank { "Lahore" },
                bio = "New to Outsy! Looking forward to making free time count.",
                interests = listOf("Cricket", "Cafe Meetups", "Photography")
            )
            dao.upsertProfile(profile.toEntity())
            prefs.saveSession(userId = newId, accessToken = "", isDemo = true)
            prefs.setSelectedCity(profile.city)
            return@withContext AuthResult.Success(newId, BackendMode.DEMO_LOCAL)
        }

        try {
            val cleanUsername = username.trim().lowercase().replace(" ", "_")
            val response = supabaseApi!!.signUp(
                apiKey = SupabaseConfig.supabaseAnonKey,
                body = SupabaseAuthRequest(
                    email = email.trim(),
                    password = password,
                    data = mapOf("name" to name.trim(), "username" to cleanUsername, "city" to city.trim())
                )
            )
            val body = response.body()
            val userId = body?.user?.id
            val token = body?.accessToken
            if (response.isSuccessful && userId != null && token != null) {
                val dto = SupabaseProfileDto(
                    id = userId,
                    name = name.trim(),
                    username = cleanUsername,
                    city = city.trim().ifBlank { "Lahore" },
                    bio = "Excited to discover activities on Outsy."
                )
                supabaseApi.upsertProfile(
                    apiKey = SupabaseConfig.supabaseAnonKey,
                    bearer = "Bearer $token",
                    profile = dto
                )
                dao.upsertProfile(
                    UserProfile(
                        id = userId,
                        name = dto.name,
                        username = dto.username,
                        email = email.trim(),
                        city = dto.city,
                        bio = dto.bio
                    ).toEntity()
                )
                prefs.saveSession(userId = userId, accessToken = token, isDemo = false)
                prefs.setSelectedCity(dto.city)
                syncFromSupabase()
                AuthResult.Success(userId, BackendMode.SUPABASE_LIVE)
            } else if (response.isSuccessful && userId != null && token == null) {
                AuthResult.Error(
                    "Account created, but Supabase requires email confirmation before sign-in. " +
                        "Open the verification email, then return to Sign In."
                )
            } else {
                val detail = response.errorBody()?.string()?.take(300).orEmpty()
                AuthResult.Error(
                    "Registration failed (HTTP ${response.code()}). " +
                        detail.ifBlank { "Check the entered details and Supabase Auth settings." }
                )
            }
        } catch (e: Exception) {
            AuthResult.Error("Network error during registration: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        prefs.clearSession()
    }

    suspend fun syncFromSupabase() = withContext(Dispatchers.IO) {
        val session = prefs.sessionPrefs.first()
        if (!isSupabaseConfigured || session.isDemoSession || session.accessToken.isBlank()) return@withContext
        val bearer = "Bearer ${session.accessToken}"
        try {
            val profilesResp = supabaseApi!!.getProfiles(SupabaseConfig.supabaseAnonKey, bearer)
            if (profilesResp.isSuccessful) {
                val remoteProfiles = profilesResp.body().orEmpty().map { dto ->
                    UserProfile(
                        id = dto.id,
                        name = dto.name,
                        username = dto.username,
                        city = dto.city,
                        bio = dto.bio,
                        avatarUrl = dto.avatarUrl,
                        interests = dto.interests,
                        shareLocation = dto.shareLocation,
                        profilePublic = dto.profilePublic
                    ).toEntity()
                }
                if (remoteProfiles.isNotEmpty()) dao.insertProfiles(remoteProfiles)
            }

            val actResp = supabaseApi.getActivities(SupabaseConfig.supabaseAnonKey, bearer)
            if (actResp.isSuccessful) {
                val remoteActivities = actResp.body().orEmpty().mapNotNull { dto ->
                    val id = dto.id ?: return@mapNotNull null
                    OutsyActivity(
                        id = id,
                        title = dto.title,
                        category = ActivityCategory.fromName(dto.category),
                        description = dto.description,
                        date = dto.activityDate,
                        time = dto.activityTime,
                        venue = dto.venue,
                        city = dto.city,
                        hostId = dto.hostId,
                        hostName = dto.hostName.ifBlank { "Outsy Host" },
                        hostUsername = dto.hostUsername.ifBlank { "host" },
                        maxParticipants = dto.maxParticipants,
                        currentParticipants = dto.currentParticipants,
                        skillLevel = SkillLevel.entries.firstOrNull { it.name.equals(dto.skillLevel, true) } ?: SkillLevel.ALL_LEVELS,
                        estimatedCostPkr = dto.estimatedCostPkr,
                        durationMinutes = dto.durationMinutes,
                        energyLevel = EnergyLevel.entries.firstOrNull { it.name.equals(dto.energyLevel, true) } ?: EnergyLevel.MEDIUM,
                        isOutdoor = dto.isOutdoor,
                        isSoloFriendly = dto.isSoloFriendly,
                        imageUrl = dto.imageUrl,
                        isDemo = false,
                        isCancelled = dto.isCancelled
                    ).toEntity()
                }
                // A successful live fetch is authoritative, including an empty feed.
                // Remove seeded demo rows so live accounts never mistake sample content for shared posts.
                dao.clearDemoActivities()
                if (remoteActivities.isNotEmpty()) {
                    dao.insertActivities(remoteActivities)
                }
            }
        } catch (_: Exception) {
            // Keep cached Room data on transient network errors
        }
    }

    suspend fun uploadImageIfRemote(bucket: String, uri: Uri, ownerId: String): String = withContext(Dispatchers.IO) {
        val session = prefs.sessionPrefs.first()
        if (!isSupabaseConfigured || session.isDemoSession || session.accessToken.isBlank()) {
            return@withContext uri.toString()
        }
        return@withContext try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext uri.toString()
            val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
            val ext = if (mimeType.contains("png")) "png" else "jpg"
            val objectPath = "$ownerId/${UUID.randomUUID()}.$ext"
            val body = bytes.toRequestBody(mimeType.toMediaTypeOrNull())
            val resp = supabaseApi!!.uploadImage(
                apiKey = SupabaseConfig.supabaseAnonKey,
                bearer = "Bearer ${session.accessToken}",
                bucket = bucket,
                objectPath = objectPath,
                fileBody = body
            )
            if (resp.isSuccessful) {
                SupabaseConfig.publicStorageUrl(bucket, objectPath)
            } else {
                uri.toString()
            }
        } catch (_: Exception) {
            uri.toString()
        }
    }

    suspend fun saveOrUpdateActivity(activity: OutsyActivity, isEdit: Boolean): Result<OutsyActivity> =
        withContext(Dispatchers.IO) {
            val session = prefs.sessionPrefs.first()
            val isLiveSession = isSupabaseConfigured && !session.isDemoSession &&
                session.accessToken.isNotBlank()
            val finalActivity = activity.copy(isDemo = !isLiveSession)

            // A live publish must be accepted by Supabase before it is shown as published locally.
            if (isSupabaseConfigured && !session.isDemoSession) {
                if (session.accessToken.isBlank()) {
                    return@withContext Result.failure(
                        IllegalStateException("Your session has expired. Please sign in again before publishing.")
                    )
                }
                try {
                    val dto = SupabaseActivityDto(
                        id = finalActivity.id,
                        title = finalActivity.title,
                        category = finalActivity.category.name,
                        description = finalActivity.description,
                        activityDate = finalActivity.date,
                        activityTime = finalActivity.time,
                        venue = finalActivity.venue,
                        city = finalActivity.city,
                        hostId = finalActivity.hostId,
                        hostName = finalActivity.hostName,
                        hostUsername = finalActivity.hostUsername,
                        maxParticipants = finalActivity.maxParticipants,
                        currentParticipants = finalActivity.currentParticipants,
                        skillLevel = finalActivity.skillLevel.name,
                        estimatedCostPkr = finalActivity.estimatedCostPkr,
                        durationMinutes = finalActivity.durationMinutes,
                        energyLevel = finalActivity.energyLevel.name,
                        isOutdoor = finalActivity.isOutdoor,
                        isSoloFriendly = finalActivity.isSoloFriendly,
                        imageUrl = finalActivity.imageUrl,
                        isCancelled = finalActivity.isCancelled
                    )
                    val bearer = "Bearer ${session.accessToken}"
                    val response = if (isEdit) {
                        supabaseApi!!.updateActivity(
                            SupabaseConfig.supabaseAnonKey,
                            bearer,
                            "eq.${finalActivity.id}",
                            mapOf(
                                "title" to dto.title,
                                "description" to dto.description,
                                "activity_date" to dto.activityDate,
                                "activity_time" to dto.activityTime,
                                "venue" to dto.venue,
                                "city" to dto.city,
                                "max_participants" to dto.maxParticipants,
                                "estimated_cost_pkr" to dto.estimatedCostPkr,
                                "is_cancelled" to dto.isCancelled
                            )
                        )
                    } else {
                        supabaseApi!!.createActivity(SupabaseConfig.supabaseAnonKey, bearer, dto)
                    }
                    if (!response.isSuccessful) {
                        val detail = response.errorBody()?.string()?.take(240).orEmpty()
                        return@withContext Result.failure(
                            IllegalStateException("Supabase could not publish this activity (HTTP ${response.code()}). ${detail}")
                        )
                    }
                } catch (e: Exception) {
                    return@withContext Result.failure(
                        IllegalStateException("Could not publish to Supabase: ${e.localizedMessage ?: "network error"}")
                    )
                }
            }

            dao.upsertActivity(finalActivity.toEntity())
            if (!isEdit) {
                dao.upsertMember(
                    ActivityMemberEntity(
                        activityId = finalActivity.id,
                        userId = finalActivity.hostId,
                        userName = finalActivity.hostName,
                        username = finalActivity.hostUsername,
                        avatarUrl = finalActivity.hostAvatarUrl,
                        role = "host"
                    )
                )
                dao.upsertNotification(
                    OutsyNotification(
                        id = "notif_${UUID.randomUUID().toString().take(8)}",
                        type = NotificationType.ACTIVITY_REMINDER,
                        title = "Activity Published",
                        message = "${finalActivity.title} is now visible in Discover for ${finalActivity.city}.",
                        activityId = finalActivity.id,
                        isRead = false,
                        createdAtLabel = "Just now"
                    ).toEntity()
                )
            } else {
                dao.upsertNotification(
                    OutsyNotification(
                        id = "notif_${UUID.randomUUID().toString().take(8)}",
                        type = NotificationType.ACTIVITY_UPDATED,
                        title = "Activity Updated",
                        message = "Details for ${finalActivity.title} were updated.",
                        activityId = finalActivity.id,
                        isRead = false,
                        createdAtLabel = "Just now"
                    ).toEntity()
                )
            }
            Result.success(finalActivity)
        }

    suspend fun cancelActivity(activity: OutsyActivity) = withContext(Dispatchers.IO) {
        val updated = activity.copy(isCancelled = true)
        saveOrUpdateActivity(updated, isEdit = true)
        dao.upsertNotification(
            OutsyNotification(
                id = "notif_${UUID.randomUUID().toString().take(8)}",
                type = NotificationType.ACTIVITY_CANCELLED,
                title = "Activity Cancelled",
                message = "${activity.title} has been cancelled by the host.",
                activityId = activity.id,
                isRead = false,
                createdAtLabel = "Just now"
            ).toEntity()
        )
    }

    suspend fun toggleSaveActivity(activityId: String, currentlySaved: Boolean) = withContext(Dispatchers.IO) {
        val session = prefs.sessionPrefs.first()
        if (currentlySaved) {
            dao.unsaveActivity(activityId)
        } else {
            dao.saveActivity(SavedActivityEntity(activityId))
        }
        if (isSupabaseConfigured && !session.isDemoSession && session.accessToken.isNotBlank()) {
            try {
                val bearer = "Bearer ${session.accessToken}"
                if (currentlySaved) {
                    supabaseApi!!.unsaveActivity(
                        SupabaseConfig.supabaseAnonKey,
                        bearer,
                        "eq.${session.currentUserId}",
                        "eq.$activityId"
                    )
                } else {
                    supabaseApi!!.saveActivity(
                        SupabaseConfig.supabaseAnonKey,
                        bearer,
                        SupabaseSavedActivityDto(session.currentUserId, activityId)
                    )
                }
            } catch (_: Exception) {
            }
        }
    }

    suspend fun joinActivityInstant(activity: OutsyActivity, user: UserProfile) = withContext(Dispatchers.IO) {
        if (activity.spotsLeft <= 0 || activity.isCancelled) return@withContext
        dao.upsertMember(
            ActivityMemberEntity(
                activityId = activity.id,
                userId = user.id,
                userName = user.name,
                username = user.username,
                avatarUrl = user.avatarUrl,
                role = "member"
            )
        )
        dao.upsertActivity(
            activity.copy(currentParticipants = (activity.currentParticipants + 1).coerceAtMost(activity.maxParticipants))
                .toEntity()
        )
        dao.upsertNotification(
            OutsyNotification(
                id = "notif_${UUID.randomUUID().toString().take(8)}",
                type = NotificationType.NEW_PARTICIPANT,
                title = "Joined Activity",
                message = "You joined ${activity.title} in ${activity.city}.",
                activityId = activity.id,
                isRead = false,
                createdAtLabel = "Just now"
            ).toEntity()
        )
    }

    suspend fun requestToJoin(activity: OutsyActivity, user: UserProfile, note: String) =
        withContext(Dispatchers.IO) {
            val req = JoinRequest(
                id = "req_${UUID.randomUUID().toString().take(8)}",
                activityId = activity.id,
                activityTitle = activity.title,
                requesterId = user.id,
                requesterName = user.name,
                requesterUsername = user.username,
                requesterAvatarUrl = user.avatarUrl,
                note = note.trim(),
                status = JoinRequestStatus.PENDING
            )
            dao.upsertJoinRequest(req.toEntity())
            dao.upsertNotification(
                OutsyNotification(
                    id = "notif_${UUID.randomUUID().toString().take(8)}",
                    type = NotificationType.JOIN_REQUEST_RECEIVED,
                    title = "Join Request Sent",
                    message = "Your request to join ${activity.title} was sent to ${activity.hostName}.",
                    activityId = activity.id,
                    isRead = false,
                    createdAtLabel = "Just now"
                ).toEntity()
            )
            val session = prefs.sessionPrefs.first()
            if (isSupabaseConfigured && !session.isDemoSession && session.accessToken.isNotBlank()) {
                try {
                    supabaseApi!!.createJoinRequest(
                        SupabaseConfig.supabaseAnonKey,
                        "Bearer ${session.accessToken}",
                        SupabaseJoinRequestDto(
                            id = req.id,
                            activityId = req.activityId,
                            requesterId = req.requesterId,
                            note = req.note
                        )
                    )
                } catch (_: Exception) {
                }
            }
        }

    suspend fun leaveActivity(activity: OutsyActivity, userId: String) = withContext(Dispatchers.IO) {
        dao.removeMember(activity.id, userId)
        dao.upsertActivity(
            activity.copy(currentParticipants = (activity.currentParticipants - 1).coerceAtLeast(1))
                .toEntity()
        )
        val session = prefs.sessionPrefs.first()
        if (isSupabaseConfigured && !session.isDemoSession && session.accessToken.isNotBlank()) {
            try {
                supabaseApi!!.removeMember(
                    SupabaseConfig.supabaseAnonKey,
                    "Bearer ${session.accessToken}",
                    "eq.${activity.id}",
                    "eq.$userId"
                )
            } catch (_: Exception) {
            }
        }
    }

    suspend fun resolveJoinRequest(
        request: JoinRequest,
        activity: OutsyActivity,
        accept: Boolean
    ) = withContext(Dispatchers.IO) {
        val newStatus = if (accept) JoinRequestStatus.ACCEPTED else JoinRequestStatus.REJECTED
        dao.upsertJoinRequest(request.copy(status = newStatus).toEntity())

        if (accept) {
            dao.upsertMember(
                ActivityMemberEntity(
                    activityId = activity.id,
                    userId = request.requesterId,
                    userName = request.requesterName,
                    username = request.requesterUsername,
                    avatarUrl = request.requesterAvatarUrl,
                    role = "member"
                )
            )
            dao.upsertActivity(
                activity.copy(
                    currentParticipants = (activity.currentParticipants + 1).coerceAtMost(activity.maxParticipants)
                ).toEntity()
            )
        }

        dao.upsertNotification(
            OutsyNotification(
                id = "notif_${UUID.randomUUID().toString().take(8)}",
                type = if (accept) NotificationType.JOIN_REQUEST_ACCEPTED else NotificationType.JOIN_REQUEST_REJECTED,
                title = if (accept) "Request Accepted" else "Request Declined",
                message = if (accept) {
                    "${request.requesterName} was added to ${activity.title}."
                } else {
                    "Join request from ${request.requesterName} for ${activity.title} was declined."
                },
                activityId = activity.id,
                isRead = false,
                createdAtLabel = "Just now"
            ).toEntity()
        )

        val session = prefs.sessionPrefs.first()
        if (isSupabaseConfigured && !session.isDemoSession && session.accessToken.isNotBlank()) {
            try {
                val bearer = "Bearer ${session.accessToken}"
                supabaseApi!!.updateJoinRequestStatus(
                    SupabaseConfig.supabaseAnonKey,
                    bearer,
                    "eq.${request.id}",
                    mapOf("status" to newStatus.name)
                )
                if (accept) {
                    supabaseApi.addMember(
                        SupabaseConfig.supabaseAnonKey,
                        bearer,
                        SupabaseActivityMemberDto(activity.id, request.requesterId, "member")
                    )
                }
            } catch (_: Exception) {
            }
        }
    }

    suspend fun removeParticipant(activity: OutsyActivity, memberUserId: String) = withContext(Dispatchers.IO) {
        if (memberUserId == activity.hostId) return@withContext
        dao.removeMember(activity.id, memberUserId)
        dao.upsertActivity(
            activity.copy(currentParticipants = (activity.currentParticipants - 1).coerceAtLeast(1)).toEntity()
        )
    }

    suspend fun updateProfile(profile: UserProfile) = withContext(Dispatchers.IO) {
        dao.upsertProfile(profile.toEntity())
        prefs.setSelectedCity(profile.city)
        prefs.setShareLocation(profile.shareLocation)
        val session = prefs.sessionPrefs.first()
        if (isSupabaseConfigured && !session.isDemoSession && session.accessToken.isNotBlank()) {
            try {
                supabaseApi!!.upsertProfile(
                    SupabaseConfig.supabaseAnonKey,
                    "Bearer ${session.accessToken}",
                    SupabaseProfileDto(
                        id = profile.id,
                        name = profile.name,
                        username = profile.username,
                        city = profile.city,
                        bio = profile.bio,
                        avatarUrl = profile.avatarUrl,
                        interests = profile.interests,
                        shareLocation = profile.shareLocation,
                        profilePublic = profile.profilePublic
                    )
                )
            } catch (_: Exception) {
            }
        }
    }

    suspend fun markNotificationRead(id: String) = withContext(Dispatchers.IO) {
        dao.markNotificationRead(id)
    }

    suspend fun markAllNotificationsRead() = withContext(Dispatchers.IO) {
        dao.markAllNotificationsRead()
    }

    suspend fun blockUser(userId: String, userName: String) = withContext(Dispatchers.IO) {
        dao.blockUser(BlockedUserEntity(userId = userId, userName = userName))
    }

    suspend fun unblockUser(userId: String) = withContext(Dispatchers.IO) {
        dao.unblockUser(userId)
    }

    suspend fun submitReport(
        reporterId: String,
        targetType: String,
        targetId: String,
        reason: String,
        details: String
    ) = withContext(Dispatchers.IO) {
        dao.insertReport(
            SafetyReportEntity(
                id = "rep_${UUID.randomUUID().toString().take(8)}",
                targetType = targetType,
                targetId = targetId,
                reason = reason,
                details = details
            )
        )
        val session = prefs.sessionPrefs.first()
        if (isSupabaseConfigured && !session.isDemoSession && session.accessToken.isNotBlank()) {
            try {
                supabaseApi!!.submitReport(
                    SupabaseConfig.supabaseAnonKey,
                    "Bearer ${session.accessToken}",
                    SupabaseReportDto(reporterId, targetType, targetId, reason, details)
                )
            } catch (_: Exception) {
            }
        }
    }

    suspend fun submitFeedback(userId: String, rating: Int, message: String) = withContext(Dispatchers.IO) {
        dao.insertFeedback(
            FeedbackEntity(
                id = "fb_${UUID.randomUUID().toString().take(8)}",
                rating = rating,
                message = message
            )
        )
        val session = prefs.sessionPrefs.first()
        if (isSupabaseConfigured && !session.isDemoSession && session.accessToken.isNotBlank()) {
            try {
                supabaseApi!!.submitFeedback(
                    SupabaseConfig.supabaseAnonKey,
                    "Bearer ${session.accessToken}",
                    SupabaseFeedbackDto(userId, rating, message)
                )
            } catch (_: Exception) {
            }
        }
    }

    suspend fun setSelectedCity(city: String) = prefs.setSelectedCity(city)
    suspend fun setDarkTheme(enabled: Boolean) = prefs.setDarkTheme(enabled)
    suspend fun setShareLocation(enabled: Boolean) = prefs.setShareLocation(enabled)
}
