package pk.outsy.app.data.remote

import pk.outsy.app.domain.model.UserProfile
import io.appwrite.ID
import io.appwrite.Permission
import io.appwrite.Role
import io.appwrite.models.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Appwrite email authentication and owner-scoped profile persistence. */
class AppwriteAuthService {
    private val account get() = AppwriteClientProvider.account
    private val tablesDB get() = AppwriteClientProvider.tablesDB

    val isConfigured: Boolean
        get() = AppwriteConfig.isConfigured && AppwriteClientProvider.isInitialized()

    suspend fun signIn(email: String, password: String): Pair<User<Map<String, Any>>, UserProfile?> =
        withContext(Dispatchers.IO) {
            account.createEmailPasswordSession(email.trim(), password)
            try {
                val user = account.get()
                var profile = readProfile(user.id)
                if (profile == null) {
                    profile = UserProfile(
                        id = user.id,
                        name = user.name.ifBlank { email.substringBefore("@") },
                        username = email.substringBefore("@").lowercase(),
                        email = user.email,
                        city = "",
                        bio = "Welcome to Outsy!"
                    )
                    val owner = Role.user(user.id)
                    tablesDB.createRow(
                        databaseId = DATABASE_ID,
                        tableId = PROFILES_TABLE_ID,
                        rowId = user.id,
                        data = profileData(profile, nowTimestamp()),
                        permissions = listOf(Permission.read(owner), Permission.update(owner), Permission.delete(owner))
                    )
                }
                user to profile
            } catch (failure: Exception) {
                runCatching { account.deleteSession("current") }
                throw failure
            }
        }

    suspend fun register(name: String, username: String, city: String, email: String, password: String): Pair<User<Map<String, Any>>, UserProfile> =
        withContext(Dispatchers.IO) {
            val cleanUsername = username.trim().lowercase().replace(" ", "_")
            val user = account.create(ID.unique(), email.trim(), password, name.trim())
            account.createEmailPasswordSession(email.trim(), password)
            try {
                val now = nowTimestamp()
                val profile = UserProfile(
                    id = user.id, name = name.trim(), username = cleanUsername,
                    email = email.trim(), city = city.trim(),
                    bio = "Excited to discover activities on Outsy."
                )
                val owner = Role.user(user.id)
                tablesDB.createRow(
                    databaseId = DATABASE_ID, tableId = PROFILES_TABLE_ID, rowId = user.id,
                    data = profileData(profile, now),
                    permissions = listOf(
                        Permission.read(owner),
                        Permission.update(owner),
                        Permission.delete(owner)
                    )
                )
                user to profile
            } catch (failure: Exception) {
                runCatching { account.deleteSession("current") }
                throw failure
            }
        }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        account.deleteSession("current")
    }

    suspend fun saveProfile(profile: UserProfile) = withContext(Dispatchers.IO) {
        val existing = tablesDB.getRow(DATABASE_ID, PROFILES_TABLE_ID, profile.id).data
        val now = nowTimestamp()
        val xp = (existing.get("xp") as? Number)?.toInt() ?: 0
        val level = (existing.get("level") as? Number)?.toInt() ?: 1
        val createdAt = existing.get("createdAt") as? String ?: now
        val owner = Role.user(profile.id)
        tablesDB.upsertRow(
            databaseId = DATABASE_ID, tableId = PROFILES_TABLE_ID, rowId = profile.id,
            data = profileData(profile, now, xp, level, createdAt),
            permissions = listOf(Permission.read(owner), Permission.update(owner), Permission.delete(owner))
        )
    }

    private suspend fun readProfile(userId: String): UserProfile? = try {
        val data = tablesDB.getRow(DATABASE_ID, PROFILES_TABLE_ID, userId).data
        val interests = try {
            val json = org.json.JSONArray(data["interestsJson"] as? String ?: "[]")
            (0 until json.length()).map { json.getString(it) }
        } catch (_: Exception) { emptyList() }
        UserProfile(
            id = userId, name = data["fullName"] as? String ?: "",
            username = data["username"] as? String ?: "", email = data["email"] as? String ?: "",
            city = data["city"] as? String ?: "", bio = data["bio"] as? String ?: "",
            avatarUrl = data["avatarUrl"] as? String, interests = interests,
            shareLocation = data["shareLocation"] as? Boolean ?: false,
            profilePublic = data["profilePublic"] as? Boolean ?: true,
            hostedCount = (data["hostedCount"] as? Number)?.toInt() ?: 0,
            joinedCount = (data["joinedCount"] as? Number)?.toInt() ?: 0
        )
    } catch (e: io.appwrite.exceptions.AppwriteException) {
        if (e.code == 404) null else throw e
    }

    private fun nowTimestamp(): String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date())

    private fun profileData(profile: UserProfile, timestamp: String, xp: Int = 0, level: Int = 1, createdAt: String = timestamp): Map<String, Any?> = mapOf(
        "userId" to profile.id, "username" to profile.username, "fullName" to profile.name,
        "bio" to profile.bio, "avatarUrl" to profile.avatarUrl?.takeIf { it.startsWith("https://") || it.startsWith("http://") }, "xp" to xp, "level" to level,
        "createdAt" to createdAt, "updatedAt" to timestamp, "email" to profile.email,
        "city" to profile.city, "interestsJson" to org.json.JSONArray(profile.interests).toString(),
        "shareLocation" to profile.shareLocation, "profilePublic" to profile.profilePublic,
        "hostedCount" to profile.hostedCount, "joinedCount" to profile.joinedCount
    )

    companion object {
        private const val DATABASE_ID = "6b1bff0100392814c7eb"
        private const val PROFILES_TABLE_ID = "profiles"
    }
}