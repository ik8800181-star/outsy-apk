package pk.outsy.app.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import pk.outsy.app.data.local.ActivityMemberEntity
import pk.outsy.app.data.local.BlockedUserEntity
import pk.outsy.app.data.local.DemoSeedData
import pk.outsy.app.data.local.FeedbackEntity
import pk.outsy.app.data.local.OutsyDatabase
import pk.outsy.app.data.local.SafetyReportEntity
import pk.outsy.app.data.local.SavedActivityEntity
import pk.outsy.app.data.local.UserPreferencesManager
import pk.outsy.app.data.local.UserSessionPrefs
import pk.outsy.app.data.local.toDomain
import pk.outsy.app.data.local.toEntity
import pk.outsy.app.data.remote.AppwriteAuthService
import pk.outsy.app.data.remote.AppwriteClientProvider
import pk.outsy.app.data.remote.AppwriteConfig
import pk.outsy.app.data.remote.AppwriteDataService
import pk.outsy.app.data.remote.SupabaseActivityDto
import pk.outsy.app.data.remote.SupabaseActivityMemberDto
import pk.outsy.app.data.remote.SupabaseApi
import pk.outsy.app.data.remote.SupabaseAuthRequest
import pk.outsy.app.data.remote.SupabaseClientFactory
import pk.outsy.app.data.remote.SupabaseConfig
import pk.outsy.app.data.remote.SupabaseFeedbackDto
import pk.outsy.app.data.remote.SupabaseJoinRequestDto
import pk.outsy.app.data.remote.SupabaseProfileDto
import pk.outsy.app.data.remote.SupabaseReportDto
import pk.outsy.app.data.remote.SupabaseSavedActivityDto
import pk.outsy.app.domain.model.ActivityCategory
import pk.outsy.app.domain.model.ActivityMember
import pk.outsy.app.domain.model.BackendMode
import pk.outsy.app.domain.model.EnergyLevel
import pk.outsy.app.domain.model.JoinRequest
import pk.outsy.app.domain.model.JoinRequestStatus
import pk.outsy.app.domain.model.NotificationType
import pk.outsy.app.domain.model.OutsyActivity
import pk.outsy.app.domain.model.OutsyNotification
import pk.outsy.app.domain.model.SkillLevel
import pk.outsy.app.domain.model.UserProfile
import pk.outsy.app.domain.quest.DayQuestUserState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID
import io.appwrite.ID
import io.appwrite.Permission
import io.appwrite.Role
import io.appwrite.models.InputFile

sealed class AuthResult {
    data class Success(val userId: String, val mode: BackendMode) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

class OutsyRepository(
    private val context: Context,
    private val db: OutsyDatabase = OutsyDatabase.getInstance(context),
    private val prefs: UserPreferencesManager = UserPreferencesManager(context),
    private val supabaseApi: SupabaseApi? = SupabaseClientFactory.createApi(),
    private val appwriteAuth: AppwriteAuthService = AppwriteAuthService(),
    private val appwriteData: AppwriteDataService = AppwriteDataService()
) {
    private suspend fun attendance(action: String, id: String, request: String? = null, peer: String? = null) {
        val body = org.json.JSONObject().put("action", action).put("id", id)
        request?.let { body.put("request", it) }
        peer?.let { body.put("peer", it) }
        val result = io.appwrite.services.Functions(pk.outsy.app.data.remote.AppwriteClientProvider.client)
            .createExecution(functionId = "outsy-attendance", body = body.toString(), async = false)
        check(result.responseStatusCode == 200L) { "The change was declined. Refresh the event." }
        try { refreshListings() } catch (_: Exception) {
            error("Change accepted. Refresh to confirm the new attendance.")
        }
    }

    private val dao = db.outsyDao()

    val isSupabaseConfigured: Boolean
        get() = false // Appwrite is the only live backend; Supabase is retained for migration reference.

    val isAppwriteConfigured: Boolean
        get() = appwriteAuth.isConfigured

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
        if (dao.getActivityCount() == 0) {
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
        if (!isAppwriteConfigured) {
            return@withContext AuthResult.Error("Outsy's Appwrite connection is not configured. Please check the app setup.")
        }
        try {
            val (user, remoteProfile) = appwriteAuth.signIn(email, password)
            val profile = remoteProfile ?: UserProfile(
                id = user.id, name = user.name.ifBlank { email.substringBefore("@") },
                username = email.substringBefore("@").lowercase(), email = user.email,
                city = prefs.sessionPrefs.first().selectedCity, bio = "Welcome to Outsy!"
            )
            try { appwriteData.publishPublicProfile(profile) } catch (_: Exception) { }
            db.clearAllTables()
            prefs.resetDemoSeeded()
            dao.upsertProfile(profile.toEntity())
            prefs.saveSession(userId = user.id, accessToken = "", isDemo = false)
            prefs.setSelectedCity(profile.city)
            AuthResult.Success(user.id, BackendMode.APPWRITE_LIVE)
        } catch (e: Exception) {
            AuthResult.Error("Sign in failed: ${e.localizedMessage ?: "Please check your email and password."}")
        }
    }

    suspend fun register(name: String, username: String, city: String, email: String, password: String): AuthResult =
        withContext(Dispatchers.IO) {
            if (!isAppwriteConfigured) {
                return@withContext AuthResult.Error("Outsy's Appwrite connection is not configured. Please check the app setup.")
            }
            try {
                val (user, profile) = appwriteAuth.register(name, username, city, email, password)
                try { appwriteData.publishPublicProfile(profile) } catch (_: Exception) { }
                db.clearAllTables()
                prefs.resetDemoSeeded()
                dao.upsertProfile(profile.toEntity())
                prefs.saveSession(userId = user.id, accessToken = "", isDemo = false)
                prefs.setSelectedCity(profile.city)
                AuthResult.Success(user.id, BackendMode.APPWRITE_LIVE)
            } catch (e: Exception) {
                AuthResult.Error("Registration failed: ${e.localizedMessage ?: "Please try again."}")
            }
        }

    suspend fun logout() = withContext(Dispatchers.IO) {
        if (isAppwriteConfigured) {
            try { appwriteAuth.signOut() } catch (_: Exception) { /* Clear local session even if network is unavailable. */ }
        }
        prefs.clearSession()
        db.clearAllTables()
        prefs.resetDemoSeeded()
    }
    suspend fun refreshListings() = withContext(Dispatchers.IO) {
        syncFromSupabase(strict = true)
    }

    suspend fun syncFromSupabase(strict: Boolean = false) = withContext(Dispatchers.IO) {
        val session = prefs.sessionPrefs.first()
        if (isAppwriteConfigured && !session.isDemoSession) {
            try {
                check(pk.outsy.app.data.remote.AppwriteClientProvider.account.get().id == session.currentUserId)
                // Fetch first; only replace the local cache after the remote reads succeed.
                val publicProfiles = appwriteData.listPublicProfiles()
                val listings = appwriteData.listActivities()
                val remoteRequests = appwriteData.listJoinRequests(session.currentUserId)
                val remoteMembers = appwriteData.listParticipants()
                val roster = remoteMembers.groupBy { it.activityId }
                val remoteActivities = listings.map { event ->
                    val ids = roster[event.id].orEmpty().map { it.userId }.filter { it.isNotBlank() }.toSet()
                    if (event.hostId in ids) event.copy(currentParticipants = ids.size) else event
                }
                val remoteNotifications = appwriteData.listNotifications(session.currentUserId)
                val blockedUsers = appwriteData.listBlockedUsers(session.currentUserId)
                val saved = appwriteData.listSavedActivityIds(session.currentUserId)

                if (prefs.sessionPrefs.first().currentUserId != session.currentUserId) return@withContext
                db.withTransaction {
                    dao.clearOtherProfiles(session.currentUserId)
                    dao.clearLiveActivities()
                    dao.insertProfiles(publicProfiles.filterNot { it.id == session.currentUserId }.map { it.toEntity() })
                    dao.clearDemoActivities()
                    if (remoteActivities.isNotEmpty()) dao.insertActivities(remoteActivities.map { it.toEntity() })
                    dao.clearJoinRequests()
                    if (remoteRequests.isNotEmpty()) dao.insertJoinRequests(remoteRequests.map { it.toEntity() })
                    dao.clearMembers()
                    if (remoteMembers.isNotEmpty()) {
                        dao.insertMembers(remoteMembers.map { it.toEntity() })
                    }
                    dao.clearNotifications()
                    if (remoteNotifications.isNotEmpty()) dao.insertNotifications(remoteNotifications.map { it.toEntity() })
                    dao.clearBlockedUsers()
                    blockedUsers.forEach { (blockedId, blockedName) ->
                        dao.blockUser(BlockedUserEntity(userId = blockedId, userName = blockedName))
                    }
                    dao.clearSavedActivities()
                    saved.forEach { dao.saveActivity(SavedActivityEntity(it)) }
                }
            } catch (error: Exception) {
                if (error is io.appwrite.exceptions.AppwriteException && error.code == 401 &&
                    prefs.sessionPrefs.first().currentUserId == session.currentUserId) {
                    prefs.clearSession()
                    db.clearAllTables()
                }
                if (strict) throw IllegalStateException("Could not synchronize your account.")
            }
            return@withContext
        }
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
                if (remoteActivities.isNotEmpty()) {
                    dao.clearDemoActivities()
                    dao.insertActivities(remoteActivities)
                }
            }
        } catch (_: Exception) {
            // Keep cached Room data on transient network errors
        }
    }

    suspend fun uploadImageIfRemote(bucket: String, uri: Uri, ownerId: String): String = withContext(Dispatchers.IO) {
        val session = prefs.sessionPrefs.first()
        if (session.isDemoSession) return@withContext uri.toString()
        check(isAppwriteConfigured) { "Live image storage is unavailable." }
        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                check(output.size() + count <= 10 * 1024 * 1024) { "Image exceeds 10 MB." }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        } ?: error("Could not read the selected image.")
        val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
        check(mimeType in setOf("image/jpeg", "image/png", "image/webp")) { "Select a JPEG, PNG or WebP image." }
        val extension = when {
            mimeType.contains("png", ignoreCase = true) -> "png"
            mimeType.contains("webp", ignoreCase = true) -> "webp"
            else -> "jpg"
        }
        if (isAppwriteConfigured && !session.isDemoSession) {
            return@withContext try {
                val fileName = "outsy_${UUID.randomUUID()}.$extension"
                val file = AppwriteClientProvider.storage.createFile(
                    bucketId = "outsy-media",
                    fileId = ID.unique(),
                    file = InputFile.fromBytes(bytes, fileName, mimeType),
                    permissions = listOf(
                        Permission.read(Role.any()),
                        Permission.update(Role.user(ownerId)),
                        Permission.delete(Role.user(ownerId))
                    )
                )
                "${AppwriteConfig.endpoint}/storage/buckets/outsy-media/files/${file.id}/view?project=${AppwriteConfig.projectId}"
            } catch (error: Exception) {
                throw error
            }
        }
        if (!isSupabaseConfigured || session.isDemoSession || session.accessToken.isBlank()) {
            return@withContext uri.toString()
        }
        return@withContext try {
            val objectPath = "$ownerId/${UUID.randomUUID()}.$extension"
            val body = bytes.toRequestBody(mimeType.toMediaTypeOrNull())
            val resp = supabaseApi!!.uploadImage(
                apiKey = SupabaseConfig.supabaseAnonKey,
                bearer = "Bearer ${session.accessToken}",
                bucket = bucket,
                objectPath = objectPath,
                fileBody = body
            )
            if (resp.isSuccessful) SupabaseConfig.publicStorageUrl(bucket, objectPath) else uri.toString()
        } catch (_: Exception) {
            uri.toString()
        }
    }

    suspend fun saveOrUpdateActivity(activity: OutsyActivity, isEdit: Boolean): Result<OutsyActivity> =
        withContext(Dispatchers.IO) {
            try {
                val session = prefs.sessionPrefs.first()
                val finalActivity = activity.copy(
                    isDemo = session.isDemoSession || (!isAppwriteConfigured && !isSupabaseConfigured)
                )

                // Commit to the configured backend before changing the Room cache.
                if (isAppwriteConfigured && !session.isDemoSession) {
                    appwriteData.saveActivity(finalActivity, isEdit)
                    if (!isEdit) {
                        try {
                            appwriteData.addParticipant(
                                finalActivity.id,
                                ActivityMember(
                                    finalActivity.id, finalActivity.hostId, finalActivity.hostName,
                                    finalActivity.hostUsername, finalActivity.hostAvatarUrl, "host"
                                ),
                                finalActivity.hostId
                            )
                        } catch (_: Exception) {
                            // The activity itself is saved; attendee repair can be retried independently.
                        }
                    }
                } else if (isSupabaseConfigured && !session.isDemoSession && session.accessToken.isNotBlank()) {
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
                    if (isEdit) {
                        supabaseApi!!.updateActivity(
                            SupabaseConfig.supabaseAnonKey, bearer, "eq.${finalActivity.id}",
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
                    persistNotification(
                        OutsyNotification(
                            id = "notif_${UUID.randomUUID().toString().take(8)}",
                            type = NotificationType.ACTIVITY_REMINDER,
                            title = "Activity Published",
                            message = " ${finalActivity.title} is now visible in Discover for ${finalActivity.city}.",
                            activityId = finalActivity.id, isRead = false, createdAtLabel = "Just now"
                        ),
                        finalActivity.hostId
                    )
                } else {
                    persistNotification(
                        OutsyNotification(
                            id = "notif_${UUID.randomUUID().toString().take(8)}",
                            type = NotificationType.ACTIVITY_UPDATED,
                            title = "Activity Updated",
                            message = "Details for ${finalActivity.title} were updated.",
                            activityId = finalActivity.id, isRead = false, createdAtLabel = "Just now"
                        ),
                        finalActivity.hostId
                    )
                }
                if (isEdit && !finalActivity.isCancelled && !session.isDemoSession && isAppwriteConfigured) {
                    dao.observeMembers().first().filter { it.activityId == finalActivity.id && it.userId != finalActivity.hostId }.forEach { person ->
                        runCatching { appwriteData.createNotification(person.userId, OutsyNotification(
                            id = UUID.randomUUID().toString(), type = NotificationType.ACTIVITY_UPDATED,
                            title = "Plan updated", message = "${finalActivity.title} · ${finalActivity.date} ${finalActivity.time} · ${finalActivity.venue}",
                            activityId = finalActivity.id)) }
                    }
                }
                Result.success(finalActivity)
            } catch (error: Exception) {
                Result.failure(error)
            }
        }

    suspend fun cancelActivity(activity: OutsyActivity) = withContext(Dispatchers.IO) {
        if (pk.outsy.app.BuildConfig.OUTSY_ATTENDANCE && !prefs.sessionPrefs.first().isDemoSession) {
            attendance("cancel", activity.id)
            return@withContext
        }
        val updated = activity.copy(isCancelled = true)
        saveOrUpdateActivity(updated, isEdit = true).getOrThrow()
        persistNotification(OutsyNotification(
            id = "notif_${UUID.randomUUID().toString().take(8)}",
            type = NotificationType.ACTIVITY_CANCELLED,
            title = "Activity Cancelled",
            message = "${activity.title} has been cancelled by the host.",
            activityId = activity.id,
            isRead = false,
            createdAtLabel = "Just now"
        ), activity.hostId)
        val session = prefs.sessionPrefs.first()
        if (isAppwriteConfigured && !session.isDemoSession) {
            dao.observeMembers().first()
                .filter { it.activityId == activity.id && it.userId != activity.hostId }
                .forEach { member ->
                    try {
                        appwriteData.createNotification(
                            member.userId,
                            OutsyNotification(
                                id = "notif_" + UUID.randomUUID().toString().take(8),
                                type = NotificationType.ACTIVITY_CANCELLED,
                                title = "Activity Cancelled",
                                message = activity.title + " has been cancelled by the host.",
                                activityId = activity.id
                            )
                        )
                    } catch (_: Exception) {
                        // Activity cancellation is committed; a notification can be retried separately.
                    }
                }
        }
    }

        suspend fun toggleSaveActivity(activityId: String, currentlySaved: Boolean) = withContext(Dispatchers.IO) {
        val session = prefs.sessionPrefs.first()
        // Persist remotely first for signed-in users so a rejected write cannot
        // leave the local UI claiming the item was saved.
        if (isAppwriteConfigured && !session.isDemoSession) {
            if (currentlySaved) appwriteData.unsaveActivityForUser(session.currentUserId, activityId)
            else appwriteData.saveActivityForUser(session.currentUserId, activityId)
        } else if (isSupabaseConfigured && !session.isDemoSession && session.accessToken.isNotBlank()) {
            val bearer = "Bearer ${session.accessToken}"
            if (currentlySaved) {
                supabaseApi!!.unsaveActivity(
                    SupabaseConfig.supabaseAnonKey, bearer,
                    "eq.${session.currentUserId}", "eq.$activityId"
                )
            } else {
                supabaseApi!!.saveActivity(
                    SupabaseConfig.supabaseAnonKey, bearer,
                    SupabaseSavedActivityDto(session.currentUserId, activityId)
                )
            }
        }
        if (currentlySaved) dao.unsaveActivity(activityId)
        else dao.saveActivity(SavedActivityEntity(activityId))
    }

        suspend fun joinActivityInstant(activity: OutsyActivity, user: UserProfile) = withContext(Dispatchers.IO) {
        require(!activity.isCancelled) { "This activity has been cancelled." }
        require(activity.spotsLeft > 0) { "This activity is full." }
        val existingMembers = dao.observeMembers().first()
        if (existingMembers.any { it.activityId == activity.id && it.userId == user.id }) return@withContext
        val session = prefs.sessionPrefs.first()
        val member = ActivityMember(activity.id, user.id, user.name, user.username, user.avatarUrl, "member")
        // Do not mutate the local roster until the authoritative write succeeds.
        if (isAppwriteConfigured && !session.isDemoSession) {
            if (pk.outsy.app.BuildConfig.OUTSY_ATTENDANCE) {
                attendance("join", activity.id)
                return@withContext
            }
            appwriteData.addParticipant(activity.id, member, activity.hostId)
        } else if (isSupabaseConfigured && !session.isDemoSession && session.accessToken.isNotBlank()) {
            supabaseApi!!.addMember(
                SupabaseConfig.supabaseAnonKey,
                "Bearer ${session.accessToken}",
                SupabaseActivityMemberDto(activity.id, user.id, "member")
            )
        }
        dao.upsertMember(
            ActivityMemberEntity(
                activityId = activity.id, userId = user.id, userName = user.name,
                username = user.username, avatarUrl = user.avatarUrl, role = "member"
            )
        )
        dao.upsertActivity(
            activity.copy(currentParticipants = (activity.currentParticipants + 1).coerceAtMost(activity.maxParticipants)).toEntity()
        )
        persistNotification(OutsyNotification(
            id = "notif_${UUID.randomUUID().toString().take(8)}",
            type = NotificationType.NEW_PARTICIPANT,
            title = "Joined Activity",
            message = "You joined ${activity.title} in ${activity.city}.",
            activityId = activity.id, isRead = false, createdAtLabel = "Just now"
        ), user.id)
        if (isAppwriteConfigured && !session.isDemoSession) {
            try {
                appwriteData.createNotification(
                    activity.hostId,
                    OutsyNotification(
                        id = "notif_" + UUID.randomUUID().toString().take(8),
                        type = NotificationType.NEW_PARTICIPANT,
                        title = "New participant",
                        message = user.name + " joined " + activity.title + ".",
                        activityId = activity.id
                    )
                )
            } catch (_: Exception) { }
        }
    }

        suspend fun requestToJoin(activity: OutsyActivity, user: UserProfile, note: String) = withContext(Dispatchers.IO) {
        require(!activity.isCancelled) { "This activity has been cancelled." }
        require(activity.spotsLeft > 0) { "This activity is full." }
        val session = prefs.sessionPrefs.first()
        val req = JoinRequest(
            id = "req_${UUID.randomUUID().toString().take(8)}",
            activityId = activity.id, activityTitle = activity.title,
            requesterId = user.id, requesterName = user.name,
            requesterUsername = user.username, requesterAvatarUrl = user.avatarUrl,
            note = note.trim(), status = JoinRequestStatus.PENDING
        )
        if (isAppwriteConfigured && !session.isDemoSession) {
            appwriteData.createJoinRequest(req, activity.hostId)
            try {
                appwriteData.createNotification(
                    activity.hostId,
                    OutsyNotification(
                        id = "notif_" + UUID.randomUUID().toString().take(8),
                        type = NotificationType.JOIN_REQUEST_RECEIVED,
                        title = "New join request",
                        message = user.name + " asked to join " + activity.title + ".",
                        activityId = activity.id
                    )
                )
            } catch (_: Exception) { }
        } else if (isSupabaseConfigured && !session.isDemoSession && session.accessToken.isNotBlank()) {
            supabaseApi!!.createJoinRequest(
                SupabaseConfig.supabaseAnonKey,
                "Bearer ${session.accessToken}",
                SupabaseJoinRequestDto(req.id, req.activityId, req.requesterId, req.note)
            )
        }
        dao.upsertJoinRequest(req.toEntity())
        persistNotification(
            OutsyNotification(
                id = "notif_${UUID.randomUUID().toString().take(8)}",
                type = NotificationType.JOIN_REQUEST_RECEIVED,
                title = "Join Request Sent",
                message = "Your request to join ${activity.title} was sent to ${activity.hostName}.",
                activityId = activity.id, isRead = false, createdAtLabel = "Just now"
            ),
            user.id
        )
    }

        suspend fun withdraw(request: JoinRequest) {
        val session = prefs.sessionPrefs.first()
        check(request.requesterId == session.currentUserId && request.status == JoinRequestStatus.PENDING)
        if (!session.isDemoSession) appwriteData.withdraw(request.id)
        dao.withdraw(request.id)
    }

    suspend fun leaveActivity(activity: OutsyActivity, userId: String) = withContext(Dispatchers.IO) {
        require(userId != activity.hostId) { "The host cannot leave their own activity." }
        val members = dao.observeMembers().first()
        if (members.none { it.activityId == activity.id && it.userId == userId }) return@withContext
        val session = prefs.sessionPrefs.first()
        if (isAppwriteConfigured && !session.isDemoSession) {
            if (pk.outsy.app.BuildConfig.OUTSY_ATTENDANCE) {
                attendance("leave", activity.id)
                return@withContext
            }
            appwriteData.removeParticipant(activity.id, userId)
        } else if (isSupabaseConfigured && !session.isDemoSession && session.accessToken.isNotBlank()) {
            supabaseApi!!.removeMember(
                SupabaseConfig.supabaseAnonKey, "Bearer ${session.accessToken}",
                "eq.${activity.id}", "eq.$userId"
            )
        }
        dao.removeMember(activity.id, userId)
        dao.upsertActivity(
            activity.copy(currentParticipants = (activity.currentParticipants - 1).coerceAtLeast(1)).toEntity()
        )
    }

        suspend fun resolveJoinRequest(
        request: JoinRequest,
        activity: OutsyActivity,
        accept: Boolean
    ) = withContext(Dispatchers.IO) {
        val session = prefs.sessionPrefs.first()
        if (pk.outsy.app.BuildConfig.OUTSY_ATTENDANCE && !session.isDemoSession) {
            attendance(if (accept) "approve" else "decline", activity.id, request.id)
            return@withContext
        }
        val newStatus = if (accept) JoinRequestStatus.ACCEPTED else JoinRequestStatus.REJECTED
        if (accept) {
            require(!activity.isCancelled && activity.spotsLeft > 0) { "This activity has no remaining spots." }
            val member = ActivityMember(
                activity.id, request.requesterId, request.requesterName,
                request.requesterUsername, request.requesterAvatarUrl, "member"
            )
            if (isAppwriteConfigured && !session.isDemoSession) {
                appwriteData.addParticipant(activity.id, member, activity.hostId)
                appwriteData.updateJoinRequest(request.id, newStatus)
            } else if (isSupabaseConfigured && !session.isDemoSession && session.accessToken.isNotBlank()) {
                val bearer = "Bearer ${session.accessToken}"
                supabaseApi!!.addMember(
                    SupabaseConfig.supabaseAnonKey, bearer,
                    SupabaseActivityMemberDto(activity.id, request.requesterId, "member")
                )
                supabaseApi.updateJoinRequestStatus(
                    SupabaseConfig.supabaseAnonKey, bearer, "eq.${request.id}",
                    mapOf("status" to newStatus.name)
                )
            }
            dao.upsertMember(
                ActivityMemberEntity(
                    activityId = activity.id, userId = request.requesterId,
                    userName = request.requesterName, username = request.requesterUsername,
                    avatarUrl = request.requesterAvatarUrl, role = "member"
                )
            )
            dao.upsertActivity(
                activity.copy(currentParticipants = (activity.currentParticipants + 1).coerceAtMost(activity.maxParticipants)).toEntity()
            )
        } else {
            if (isAppwriteConfigured && !session.isDemoSession) {
                appwriteData.updateJoinRequest(request.id, newStatus)
            } else if (isSupabaseConfigured && !session.isDemoSession && session.accessToken.isNotBlank()) {
                supabaseApi!!.updateJoinRequestStatus(
                    SupabaseConfig.supabaseAnonKey, "Bearer ${session.accessToken}",
                    "eq.${request.id}", mapOf("status" to newStatus.name)
                )
            }
        }
        dao.upsertJoinRequest(request.copy(status = newStatus).toEntity())
        persistNotification(OutsyNotification(
            id = "notif_${UUID.randomUUID().toString().take(8)}",
            type = if (accept) NotificationType.JOIN_REQUEST_ACCEPTED else NotificationType.JOIN_REQUEST_REJECTED,
            title = if (accept) "Request Accepted" else "Request Declined",
            message = if (accept) "${request.requesterName} was added to ${activity.title}."
                else "Join request from ${request.requesterName} for ${activity.title} was declined.",
            activityId = activity.id, isRead = false, createdAtLabel = "Just now"
        ), request.requesterId)
    }

        suspend fun removeParticipant(activity: OutsyActivity, memberUserId: String) = withContext(Dispatchers.IO) {
        if (memberUserId == activity.hostId) return@withContext
        val members = dao.observeMembers().first()
        if (members.none { it.activityId == activity.id && it.userId == memberUserId }) return@withContext
        val session = prefs.sessionPrefs.first()
        if (isAppwriteConfigured && !session.isDemoSession) {
            if (pk.outsy.app.BuildConfig.OUTSY_ATTENDANCE) {
                attendance("remove", activity.id, peer = memberUserId)
                return@withContext
            }
            appwriteData.removeParticipant(activity.id, memberUserId)
        } else if (isSupabaseConfigured && !session.isDemoSession && session.accessToken.isNotBlank()) {
            supabaseApi!!.removeMember(
                SupabaseConfig.supabaseAnonKey, "Bearer ${session.accessToken}",
                "eq.${activity.id}", "eq.$memberUserId"
            )
        }
        dao.removeMember(activity.id, memberUserId)
        dao.upsertActivity(
            activity.copy(currentParticipants = (activity.currentParticipants - 1).coerceAtLeast(1)).toEntity()
        )
    }

    suspend fun updateProfile(profile: UserProfile) = withContext(Dispatchers.IO) {
        val session = prefs.sessionPrefs.first()
        check(session.currentUserId == profile.id)
        if (isAppwriteConfigured && !session.isDemoSession) {
            appwriteAuth.saveProfile(profile)
            appwriteData.publishPublicProfile(profile)
        } else if (isSupabaseConfigured && !session.isDemoSession && session.accessToken.isNotBlank()) {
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
        dao.upsertProfile(profile.toEntity())
        prefs.setSelectedCity(profile.city)
        prefs.setShareLocation(profile.shareLocation)
    }

    private suspend fun persistNotification(notification: OutsyNotification, recipientId: String) {
        val session = prefs.sessionPrefs.first()
        if (recipientId == session.currentUserId) dao.upsertNotification(notification.toEntity())
        if (isAppwriteConfigured && !session.isDemoSession) {
            try { appwriteData.createNotification(recipientId, notification) } catch (_: Exception) { }
        }
    }

    suspend fun markNotificationRead(id: String) = withContext(Dispatchers.IO) {
        dao.markNotificationRead(id)
        val session = prefs.sessionPrefs.first()
        if (isAppwriteConfigured && !session.isDemoSession) {
            appwriteData.markNotificationRead(session.currentUserId, id)
        }
    }

    suspend fun markAllNotificationsRead() = withContext(Dispatchers.IO) {
        dao.markAllNotificationsRead()
        val session = prefs.sessionPrefs.first()
        if (isAppwriteConfigured && !session.isDemoSession) {
            appwriteData.listNotifications(session.currentUserId).filter { !it.isRead }
                .forEach { appwriteData.markNotificationRead(session.currentUserId, it.id) }
        }
    }

    suspend fun blockUser(userId: String, userName: String) = withContext(Dispatchers.IO) {
        val session = prefs.sessionPrefs.first()
        if (isAppwriteConfigured && !session.isDemoSession) {
            appwriteData.blockUser(session.currentUserId, userId, userName)
        }
        dao.blockUser(BlockedUserEntity(userId = userId, userName = userName))
    }

    suspend fun unblockUser(userId: String) = withContext(Dispatchers.IO) {
        val session = prefs.sessionPrefs.first()
        if (isAppwriteConfigured && !session.isDemoSession) {
            appwriteData.unblockUser(session.currentUserId, userId)
        }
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
        if (isAppwriteConfigured && !session.isDemoSession) {
            appwriteData.submitReport(reporterId, targetType, targetId, reason, details)
        } else if (isSupabaseConfigured && !session.isDemoSession && session.accessToken.isNotBlank()) {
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
        if (isAppwriteConfigured && !session.isDemoSession) {
            appwriteData.submitFeedback(userId, rating, message)
        } else if (isSupabaseConfigured && !session.isDemoSession && session.accessToken.isNotBlank()) {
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

    suspend fun submitDayQuestTeamContribution(roleId: String, contribution: String) = withContext(Dispatchers.IO) {
        val session = prefs.sessionPrefs.first()
        if (isAppwriteConfigured && !session.isDemoSession) {
            appwriteData.submitTeamMissionContribution(session.currentUserId, roleId, contribution)
        } else {
            throw IllegalStateException("Sign in with an Appwrite account to submit a shared team contribution.")
        }
    }

    suspend fun loadDayQuestState(): DayQuestUserState = withContext(Dispatchers.IO) {
        val session = prefs.sessionPrefs.first()
        if (isAppwriteConfigured && !session.isDemoSession) {
            try { return@withContext appwriteData.loadDayQuestState(session.currentUserId) } catch (_: Exception) { }
        }
        DayQuestUserState()
    }

    suspend fun saveDayQuestState(state: DayQuestUserState) = withContext(Dispatchers.IO) {
        val session = prefs.sessionPrefs.first()
        if (isAppwriteConfigured && !session.isDemoSession) {
            appwriteData.saveDayQuestState(session.currentUserId, state)
        }
    }

    suspend fun setSelectedCity(city: String) = prefs.setSelectedCity(city)
    suspend fun setDarkTheme(enabled: Boolean) = prefs.setDarkTheme(enabled)
    suspend fun setShareLocation(enabled: Boolean) = prefs.setShareLocation(enabled)
}
