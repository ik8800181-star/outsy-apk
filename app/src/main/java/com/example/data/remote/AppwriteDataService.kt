package com.example.data.remote

import com.example.domain.model.ActivityCategory
import com.example.domain.quest.DayQuestUserState
import com.example.domain.quest.DayQuestCatalog
import com.example.domain.model.ActivityMember
import com.example.domain.model.EnergyLevel
import com.example.domain.model.JoinRequest
import com.example.domain.model.JoinRequestStatus
import com.example.domain.model.OutsyActivity
import com.example.domain.model.OutsyNotification
import com.example.domain.model.UserProfile
import com.example.domain.model.NotificationType
import com.example.domain.model.SkillLevel
import io.appwrite.ID
import io.appwrite.Permission
import io.appwrite.Query
import io.appwrite.Role
import io.appwrite.services.TablesDB
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Authenticated Appwrite persistence for Outsy's social activity features.
 * Table-level create permission is required; each created row receives narrow
 * read/update/delete permissions so private records are not made public.
 */
class AppwriteDataService {
    private val db: TablesDB get() = AppwriteClientProvider.tablesDB

    // Read a stable sequence of pages before replacing any cached data.
    private suspend fun allRows(table: String): List<io.appwrite.models.Row<Map<String, Any>>> {
        val rows = mutableListOf<io.appwrite.models.Row<Map<String, Any>>>()
        var cursor: String? = null
        do {
            val queries = mutableListOf(Query.orderAsc("\$id"), Query.limit(100))
            cursor?.let { queries.add(Query.cursorAfter(it)) }
            val page = db.listRows(DATABASE_ID, table, queries).rows
            rows.addAll(page)
            val next = if (page.size == 100) page.last().id else null
            check(next == null || cursor != next)
            cursor = next
        } while (cursor != null)
        return rows
    }

    suspend fun publishPublicProfile(profile: UserProfile) {
        if (!profile.profilePublic) {
            try { db.deleteRow(DATABASE_ID, PUBLIC_PROFILES, profile.id) } catch (e: io.appwrite.exceptions.AppwriteException) { if (e.code != 404) throw e }
            return
        }
        val owner = Role.user(profile.id)
        val data = mapOf(
            "userId" to profile.id,
            "username" to profile.username,
            "fullName" to profile.name,
            "bio" to profile.bio,
            "avatarUrl" to safeUrl(profile.avatarUrl),
            "city" to if (profile.shareLocation) profile.city else "",
            "interestsJson" to org.json.JSONArray(profile.interests).toString(),
            "shareLocation" to profile.shareLocation,
            "profilePublic" to true,
            "hostedCount" to profile.hostedCount,
            "joinedCount" to profile.joinedCount,
            "updatedAt" to timestamp(System.currentTimeMillis())
        )
        try {
            db.updateRow(DATABASE_ID, PUBLIC_PROFILES, profile.id, data)
        } catch (e: io.appwrite.exceptions.AppwriteException) {
            if (e.code != 404) throw e
            db.createRow(
                DATABASE_ID, PUBLIC_PROFILES, profile.id, data,
                listOf(Permission.read(Role.users()), Permission.update(owner), Permission.delete(owner))
            )
        }
    }

    suspend fun listPublicProfiles(): List<UserProfile> {
        return allRows(PUBLIC_PROFILES).map { row ->
            val d = row.data
            val interests = try {
                val json = org.json.JSONArray(d["interestsJson"] as? String ?: "[]")
                (0 until json.length()).map { json.getString(it) }
            } catch (_: Exception) { emptyList() }
            UserProfile(
                id = row.id,
                name = d["fullName"] as? String ?: "",
                username = d["username"] as? String ?: "",
                city = if (d["shareLocation"] == true) d["city"] as? String ?: "" else "",
                bio = d["bio"] as? String ?: "",
                avatarUrl = d["avatarUrl"] as? String,
                interests = interests,
                shareLocation = d["shareLocation"] as? Boolean ?: false,
                profilePublic = true,
                hostedCount = (d["hostedCount"] as? Number)?.toInt() ?: 0,
                joinedCount = (d["joinedCount"] as? Number)?.toInt() ?: 0
            )
        }
    }

    suspend fun listActivities(): List<OutsyActivity> {
        return allRows(ACTIVITIES).mapNotNull { row ->
            val d = row.data
            val id = row.id
            val hostId = d["hostId"] as? String ?: d["creatorId"] as? String ?: return@mapNotNull null
            OutsyActivity(
                id = id,
                title = d["title"] as? String ?: "",
                category = ActivityCategory.fromName(d["category"] as? String ?: ""),
                description = d["description"] as? String ?: "",
                date = d["activityDate"] as? String ?: "",
                time = d["activityTime"] as? String ?: "",
                venue = d["venue"] as? String ?: d["locationName"] as? String ?: "",
                city = d["city"] as? String ?: "",
                hostId = hostId,
                hostName = d["hostName"] as? String ?: "Outsy Host",
                hostUsername = d["hostUsername"] as? String ?: "host",
                hostAvatarUrl = d["hostAvatarUrl"] as? String,
                maxParticipants = (d["maxParticipants"] as? Number)?.toInt() ?: 1,
                currentParticipants = (d["participantCount"] as? Number)?.toInt()
                    ?: (d["currentParticipants"] as? Number)?.toInt() ?: 1,
                skillLevel = SkillLevel.entries.firstOrNull { it.name.equals(d["skillLevel"] as? String, true) }
                    ?: SkillLevel.ALL_LEVELS,
                estimatedCostPkr = (d["estimatedCostPkr"] as? Number)?.toInt()
                    ?: (d["budget"] as? Number)?.toInt() ?: 0,
                durationMinutes = (d["durationMinutes"] as? Number)?.toInt() ?: 60,
                energyLevel = EnergyLevel.entries.firstOrNull { it.name.equals(d["energyLevel"] as? String, true) }
                    ?: EnergyLevel.MEDIUM,
                isOutdoor = d["isOutdoor"] as? Boolean ?: false,
                isSoloFriendly = d["isSoloFriendly"] as? Boolean ?: false,
                imageUrl = d["imageUrl"] as? String,
                isDemo = false,
                isCancelled = d["isCancelled"] as? Boolean ?: (d["status"] == "cancelled"),
                isTrending = d["isTrending"] as? Boolean ?: false,
                isPopular = d["isPopular"] as? Boolean ?: false,
                createdAtEpochMs = parseEpoch(d["createdAt"] as? String)
            )
        }
    }

    suspend fun saveActivity(activity: OutsyActivity, isEdit: Boolean) {
        val owner = Role.user(activity.hostId)
        val permissions = listOf(
            Permission.read(Role.users()),
            Permission.update(owner),
            Permission.delete(owner)
        )
        val payload = mapOf(
            "creatorId" to activity.hostId,
            "hostId" to activity.hostId,
            "title" to activity.title,
            "description" to activity.description,
            "category" to activity.category.name,
            "locationName" to activity.venue,
            "activityDate" to activity.date,
            "activityTime" to activity.time,
            "venue" to activity.venue,
            "city" to activity.city,
            "hostName" to activity.hostName,
            "hostUsername" to activity.hostUsername,
            "hostAvatarUrl" to safeUrl(activity.hostAvatarUrl),
            "maxParticipants" to activity.maxParticipants,
            "participantCount" to activity.currentParticipants,
            "skillLevel" to activity.skillLevel.name,
            "estimatedCostPkr" to activity.estimatedCostPkr,
            "budget" to activity.estimatedCostPkr.toDouble(),
            "durationMinutes" to activity.durationMinutes,
            "energyLevel" to activity.energyLevel.name,
            "isOutdoor" to activity.isOutdoor,
            "isSoloFriendly" to activity.isSoloFriendly,
            "imageUrl" to safeUrl(activity.imageUrl),
            "status" to if (activity.isCancelled) "cancelled" else "active",
            "isCancelled" to activity.isCancelled,
            "isTrending" to activity.isTrending,
            "isPopular" to activity.isPopular,
            "createdAt" to timestamp(activity.createdAtEpochMs),
            "updatedAt" to timestamp(System.currentTimeMillis())
        )
        if (isEdit) {
            db.updateRow(DATABASE_ID, ACTIVITIES, activity.id, payload)
        } else {
            db.createRow(DATABASE_ID, ACTIVITIES, activity.id, payload, permissions)
        }
    }

    suspend fun saveActivityForUser(userId: String, activityId: String) {
        val ids = profileStringList(userId, "savedActivitiesJson").toMutableSet()
        ids.add(activityId)
        db.updateRow(DATABASE_ID, PROFILES, userId, mapOf("savedActivitiesJson" to org.json.JSONArray(ids).toString()))
    }

    suspend fun unsaveActivityForUser(userId: String, activityId: String) {
        val ids = profileStringList(userId, "savedActivitiesJson").toMutableSet()
        ids.remove(activityId)
        db.updateRow(DATABASE_ID, PROFILES, userId, mapOf("savedActivitiesJson" to org.json.JSONArray(ids).toString()))
    }

    suspend fun listSavedActivityIds(userId: String): Set<String> =
        profileStringList(userId, "savedActivitiesJson").toSet()

    suspend fun addParticipant(activityId: String, member: ActivityMember, hostId: String) {
        val participant = Role.user(member.userId)
        val host = Role.user(hostId)
        val attendeeId = java.util.UUID.nameUUIDFromBytes(
            "${activityId}:${member.userId}".toByteArray(Charsets.UTF_8)
        ).toString()
        // Stable IDs make repeated joins idempotent; this lookup also recognizes
        // older attendee rows that used randomly generated IDs.
        val existing = db.listRows(
            DATABASE_ID, ATTENDEES,
            listOf(Query.equal("activityId", activityId), Query.equal("userId", member.userId), Query.limit(1))
        )
        if (existing.rows.isNotEmpty()) return
        db.createRow(
            DATABASE_ID, ATTENDEES, attendeeId,
            mapOf(
                "activityId" to activityId,
                "userId" to member.userId,
                "userName" to member.userName,
                "username" to member.username,
                "avatarUrl" to safeUrl(member.avatarUrl),
                "role" to member.role,
                "createdAt" to timestamp(System.currentTimeMillis())
            ),
            listOf(
                Permission.read(Role.users()),
                Permission.update(participant),
                Permission.delete(participant),
                Permission.delete(host)
            )
        )
    }

    suspend fun removeParticipant(activityId: String, userId: String) {
        val rows = db.listRows(
            DATABASE_ID, ATTENDEES,
            listOf(Query.equal("activityId", activityId), Query.equal("userId", userId), Query.limit(100))
        )
        rows.rows.forEach { db.deleteRow(DATABASE_ID, ATTENDEES, it.id) }
    }

    suspend fun blockUser(ownerId: String, userId: String, userName: String) {
        val rows = profileObjectList(ownerId, "blockedUsersJson").toMutableList()
        rows.removeAll { it.optString("userId") == userId }
        rows.add(org.json.JSONObject().put("userId", userId).put("userName", userName))
        db.updateRow(DATABASE_ID, PROFILES, ownerId, mapOf("blockedUsersJson" to org.json.JSONArray(rows).toString()))
    }

    suspend fun listBlockedUsers(ownerId: String): List<Pair<String, String>> =
        profileObjectList(ownerId, "blockedUsersJson").mapNotNull { obj ->
            val id = obj.optString("userId").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            id to obj.optString("userName")
        }

    suspend fun unblockUser(ownerId: String, userId: String) {
        val rows = profileObjectList(ownerId, "blockedUsersJson").filterNot { it.optString("userId") == userId }
        db.updateRow(DATABASE_ID, PROFILES, ownerId, mapOf("blockedUsersJson" to org.json.JSONArray(rows).toString()))
    }

    suspend fun submitReport(reporterId: String, targetType: String, targetId: String, reason: String, details: String) {
        db.createRow(
            DATABASE_ID, REPORTS, ID.unique(),
            mapOf(
                "reporterId" to reporterId,
                "targetType" to targetType,
                "targetId" to targetId,
                "reason" to reason,
                "details" to details,
                "status" to "open",
                "createdAt" to timestamp(System.currentTimeMillis())
            )
        )
    }

    suspend fun submitFeedback(userId: String, rating: Int, message: String) {
        db.createRow(
            DATABASE_ID, FEEDBACK, ID.unique(),
            mapOf(
                "userId" to userId,
                "rating" to rating,
                "message" to message,
                "createdAt" to timestamp(System.currentTimeMillis())
            )
        )
    }

    suspend fun createNotification(userId: String, notification: OutsyNotification) {
        val owner = Role.user(userId)
        db.createRow(
            DATABASE_ID, NOTIFICATIONS, notification.id,
            mapOf(
                "userId" to userId,
                "type" to notification.type.name,
                "title" to notification.title,
                "body" to notification.message,
                "message" to notification.message,
                "relatedId" to (notification.activityId ?: ""),
                "activityId" to (notification.activityId ?: ""),
                "isRead" to notification.isRead,
                "createdAt" to timestamp(notification.createdAtEpochMs)
            ),
            listOf(Permission.read(owner), Permission.update(owner), Permission.delete(owner))
        )
        val indexId = "idx_notif_" + userId
        val ids = try {
            val raw = db.getRow(DATABASE_ID, NOTIFICATIONS, indexId).data["body"] as? String ?: "[]"
            val json = org.json.JSONArray(raw)
            (0 until json.length()).map { json.getString(it) }.toMutableSet()
        } catch (_: Exception) { mutableSetOf() }
        ids.add(notification.id)
        val indexData = mapOf(
            "userId" to userId,
            "type" to "INDEX",
            "title" to "Notification index",
            "body" to org.json.JSONArray(ids).toString(),
            "message" to "",
            "isRead" to false,
            "createdAt" to timestamp(System.currentTimeMillis())
        )
        try {
            db.updateRow(DATABASE_ID, NOTIFICATIONS, indexId, indexData)
        } catch (_: Exception) {
            db.createRow(
                DATABASE_ID, NOTIFICATIONS, indexId, indexData,
                listOf(Permission.read(Role.user(userId)), Permission.update(Role.user(userId)))
            )
        }
    }

    suspend fun listNotifications(userId: String): List<OutsyNotification> {
        val ids = try {
            val raw = db.getRow(DATABASE_ID, NOTIFICATIONS, "idx_notif_" + userId).data["body"] as? String ?: "[]"
            val json = org.json.JSONArray(raw)
            (0 until json.length()).map { json.getString(it) }
        } catch (_: Exception) { emptyList() }
        return ids.mapNotNull { id ->
            try {
                val row = db.getRow(DATABASE_ID, NOTIFICATIONS, id)
                val d = row.data
                OutsyNotification(
                    id = row.id,
                    type = NotificationType.entries.firstOrNull { it.name.equals(d["type"] as? String, true) } ?: NotificationType.ACTIVITY_REMINDER,
                    title = d["title"] as? String ?: "",
                    message = d["message"] as? String ?: d["body"] as? String ?: "",
                    activityId = (d["activityId"] as? String)?.takeIf { it.isNotBlank() },
                    isRead = d["isRead"] as? Boolean ?: false,
                    createdAtEpochMs = parseEpoch(d["createdAt"] as? String)
                )
            } catch (_: Exception) { null }
        }
    }

    suspend fun markNotificationRead(userId: String, id: String) {
        db.updateRow(DATABASE_ID, NOTIFICATIONS, id, mapOf("isRead" to true))
    }

    suspend fun listParticipants(): List<ActivityMember> {
        return allRows(ATTENDEES).map { row ->
            val d = row.data
            ActivityMember(
                activityId = d["activityId"] as? String ?: "",
                userId = d["userId"] as? String ?: "",
                userName = d["userName"] as? String ?: "",
                username = d["username"] as? String ?: "",
                avatarUrl = d["avatarUrl"] as? String,
                role = d["role"] as? String ?: "member"
            )
        }
    }

    suspend fun createJoinRequest(request: JoinRequest, hostId: String) {
        val requester = Role.user(request.requesterId)
        val host = Role.user(hostId)
        db.createRow(
            DATABASE_ID, JOIN_REQUESTS, request.id,
            mapOf(
                "activityId" to request.activityId,
                "requesterId" to request.requesterId,
                "creatorId" to hostId,
                "status" to request.status.name,
                "message" to request.note,
                "requesterName" to request.requesterName,
                "requesterUsername" to request.requesterUsername,
                "requesterAvatarUrl" to safeUrl(request.requesterAvatarUrl),
                "activityTitle" to request.activityTitle,
                "createdAt" to timestamp(request.createdAtEpochMs),
                "updatedAt" to timestamp(System.currentTimeMillis())
            ),
            listOf(Permission.read(requester), Permission.read(host), Permission.update(host), Permission.delete(requester), Permission.delete(host))
        )
        val indexId = "idx_${request.activityId}"
        val requestIds = try {
            val raw = db.getRow(DATABASE_ID, JOIN_REQUESTS, indexId).data["message"] as? String ?: "[]"
            val json = org.json.JSONArray(raw)
            (0 until json.length()).map { json.getString(it) }.toMutableSet()
        } catch (_: Exception) {
            mutableSetOf()
        }
        requestIds.add(request.id)
        val indexData = mapOf(
            "activityId" to request.activityId,
            "requesterId" to "",
            "creatorId" to hostId,
            "status" to "INDEX",
            "message" to org.json.JSONArray(requestIds).toString(),
            "requestIdsJson" to org.json.JSONArray(requestIds).toString(),
            "activityTitle" to request.activityTitle
        )
        try {
            db.updateRow(DATABASE_ID, JOIN_REQUESTS, indexId, indexData)
        } catch (_: Exception) {
            db.createRow(
                DATABASE_ID, JOIN_REQUESTS, indexId, indexData,
                listOf(Permission.read(Role.user(hostId)), Permission.update(Role.user(hostId)))
            )
        }
    }

    suspend fun updateJoinRequest(requestId: String, status: JoinRequestStatus) {
        db.updateRow(
            DATABASE_ID, JOIN_REQUESTS, requestId,
            mapOf("status" to status.name, "updatedAt" to timestamp(System.currentTimeMillis()))
        )
    }

    suspend fun listJoinRequests(hostId: String): List<JoinRequest> {
        val hostedActivities = listActivities().filter { it.hostId == hostId }
        val result = mutableListOf<JoinRequest>()
        for (activity in hostedActivities) {
            val indexId = "idx_${activity.id}"
            val requestIds = try {
                val raw = db.getRow(DATABASE_ID, JOIN_REQUESTS, indexId).data["message"] as? String ?: "[]"
                val json = org.json.JSONArray(raw)
                (0 until json.length()).map { json.getString(it) }
            } catch (_: Exception) { emptyList() }
            for (requestId in requestIds) {
                try {
                    val row = db.getRow(DATABASE_ID, JOIN_REQUESTS, requestId)
                    val d = row.data
                    result.add(JoinRequest(
                        id = row.id,
                        activityId = d["activityId"] as? String ?: activity.id,
                        activityTitle = d["activityTitle"] as? String ?: activity.title,
                        requesterId = d["requesterId"] as? String ?: "",
                        requesterName = d["requesterName"] as? String ?: "",
                        requesterUsername = d["requesterUsername"] as? String ?: "",
                        requesterAvatarUrl = d["requesterAvatarUrl"] as? String,
                        note = d["message"] as? String ?: "",
                        status = JoinRequestStatus.entries.firstOrNull { it.name.equals(d["status"] as? String, true) } ?: JoinRequestStatus.PENDING,
                        createdAtEpochMs = parseEpoch(d["createdAt"] as? String)
                    ))
                } catch (_: Exception) { }
            }
        }
        return result
    }

    suspend fun submitTeamMissionContribution(userId: String, roleId: String, contribution: String) {
        val mission = DayQuestCatalog.starterTeamMission
        try {
            db.getRow(DATABASE_ID, TEAM_MISSIONS, mission.id)
        } catch (_: Exception) {
            try {
                val owner = Role.user(userId)
                db.createRow(
                    DATABASE_ID, TEAM_MISSIONS, mission.id,
                    mapOf(
                        "creatorId" to userId,
                        "title" to mission.title,
                        "description" to mission.brief,
                        "status" to "active",
                        "maxParticipants" to mission.roles.size,
                        "createdAt" to timestamp(System.currentTimeMillis())
                    ),
                    listOf(Permission.read(Role.users()), Permission.update(owner), Permission.delete(owner))
                )
            } catch (_: Exception) { }
        }
        val owner = Role.user(userId)
        db.createRow(
            DATABASE_ID, TEAM_CONTRIBUTIONS, ID.unique(),
            mapOf(
                "missionId" to mission.id,
                "userId" to userId,
                "role" to roleId,
                "contribution" to contribution.trim(),
                "status" to "submitted",
                "submittedAt" to timestamp(System.currentTimeMillis())
            ),
            listOf(Permission.read(Role.users()), Permission.update(owner), Permission.delete(owner))
        )
    }

    suspend fun loadDayQuestState(userId: String): DayQuestUserState {
        return try {
            val raw = db.getRow(DATABASE_ID, PROFILES, userId).data["dayQuestStateJson"] as? String ?: "{}"
            val json = org.json.JSONObject(raw)
            val completedJson = json.optJSONArray("completedQuestIds") ?: org.json.JSONArray()
            val levelsJson = json.optJSONObject("skillLevels") ?: org.json.JSONObject()
            val scoresJson = json.optJSONObject("questScores") ?: org.json.JSONObject()
            val responsesJson = json.optJSONObject("questResponses") ?: org.json.JSONObject()
            val completed = (0 until completedJson.length()).map { completedJson.getString(it) }.toSet()
            val levels = levelsJson.keys().asSequence().associateWith { levelsJson.optInt(it, 1) }
            val scores = scoresJson.keys().asSequence().associateWith { scoresJson.optInt(it, 0) }
            val responses = responsesJson.keys().asSequence().associateWith { responsesJson.optString(it) }
            DayQuestUserState(
                completedQuestIds = completed,
                skillLevels = levels,
                questScores = scores,
                questResponses = responses,
                xp = json.optInt("xp", 0),
                assessmentCompleted = json.optBoolean("assessmentCompleted", false)
            )
        } catch (_: Exception) { DayQuestUserState() }
    }

    suspend fun saveDayQuestState(userId: String, state: DayQuestUserState) {
        val completed = org.json.JSONArray(state.completedQuestIds.toList())
        val levels = org.json.JSONObject()
        state.skillLevels.forEach { (key, value) -> levels.put(key, value) }
        val scores = org.json.JSONObject()
        state.questScores.forEach { (key, value) -> scores.put(key, value) }
        val responses = org.json.JSONObject()
        state.questResponses.forEach { (key, value) -> responses.put(key, value) }
        val json = org.json.JSONObject()
            .put("completedQuestIds", completed)
            .put("skillLevels", levels)
            .put("questScores", scores)
            .put("questResponses", responses)
            .put("xp", state.xp)
            .put("assessmentCompleted", state.assessmentCompleted)
        db.updateRow(DATABASE_ID, PROFILES, userId, mapOf("dayQuestStateJson" to json.toString(), "xp" to state.xp, "level" to (state.xp / 100 + 1)))
    }

    private suspend fun rowStringList(tableId: String, rowId: String, key: String): List<String> =
        try {
            val raw = db.getRow(DATABASE_ID, tableId, rowId).data[key] as? String ?: "[]"
            val json = org.json.JSONArray(raw)
            (0 until json.length()).map { json.getString(it) }
        } catch (_: Exception) { emptyList() }

    // A failed read must not be mistaken for an empty list during a write.
    private suspend fun profileStringList(userId: String, key: String): List<String> {
        val raw = db.getRow(DATABASE_ID, PROFILES, userId).data[key] as? String
        val json = org.json.JSONArray(raw?.takeIf { it.isNotBlank() } ?: "[]")
        return (0 until json.length()).map { json.getString(it) }
    }

    private suspend fun profileObjectList(userId: String, key: String): List<org.json.JSONObject> {
        val raw = db.getRow(DATABASE_ID, PROFILES, userId).data[key] as? String
        val json = org.json.JSONArray(raw?.takeIf { it.isNotBlank() } ?: "[]")
        return (0 until json.length()).map { json.getJSONObject(it) }
    }

    private fun safeUrl(value: String?): String? =
        value?.takeIf { it.startsWith("https://") || it.startsWith("http://") }

    private fun timestamp(epoch: Long): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(epoch))

    private fun parseEpoch(value: String?): Long = try {
        if (value.isNullOrBlank()) System.currentTimeMillis()
        else SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(value)?.time ?: System.currentTimeMillis()
    } catch (_: Exception) { System.currentTimeMillis() }

    companion object {
        private const val DATABASE_ID = "6b1bff0100392814c7eb"
        private const val ACTIVITIES = "activities"
        private const val PROFILES = "profiles"
        private const val PUBLIC_PROFILES = "public_profiles"
        private const val SAVED_ACTIVITIES = "saved_activities"
        private const val JOIN_REQUESTS = "join_requests"
        private const val ATTENDEES = "outsy_activity_attendees"
        private const val NOTIFICATIONS = "notifications"
        private const val BLOCKED_USERS = "blocked_users"
        private const val REPORTS = "reports"
        private const val FEEDBACK = "feedback"
        private const val TEAM_MISSIONS = "team_missions"
        private const val TEAM_CONTRIBUTIONS = "team_mission_contributions"
    }
}
