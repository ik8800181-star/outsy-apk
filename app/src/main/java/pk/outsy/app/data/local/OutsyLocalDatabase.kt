package pk.outsy.app.data.local

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import pk.outsy.app.domain.model.ActivityCategory
import pk.outsy.app.domain.model.ActivityMember
import pk.outsy.app.domain.model.EnergyLevel
import pk.outsy.app.domain.model.JoinRequest
import pk.outsy.app.domain.model.JoinRequestStatus
import pk.outsy.app.domain.model.NotificationType
import pk.outsy.app.domain.model.OutsyActivity
import pk.outsy.app.domain.model.OutsyNotification
import pk.outsy.app.domain.model.SkillLevel
import pk.outsy.app.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "activities")
data class ActivityEntity(
    @PrimaryKey val id: String,
    val title: String,
    val categoryName: String,
    val description: String,
    val date: String,
    val time: String,
    val venue: String,
    val city: String,
    val hostId: String,
    val hostName: String,
    val hostUsername: String,
    val hostAvatarUrl: String?,
    val maxParticipants: Int,
    val currentParticipants: Int,
    val skillLevelName: String,
    val estimatedCostPkr: Int,
    val durationMinutes: Int,
    val energyLevelName: String,
    val isOutdoor: Boolean,
    val isSoloFriendly: Boolean,
    val imageUrl: String?,
    val isDemo: Boolean,
    val isCancelled: Boolean,
    val isTrending: Boolean,
    val isPopular: Boolean,
    val createdAtEpochMs: Long
)

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val username: String,
    val email: String,
    val city: String,
    val bio: String,
    val avatarUrl: String?,
    val interestsCsv: String,
    val shareLocation: Boolean,
    val profilePublic: Boolean,
    val hostedCount: Int,
    val joinedCount: Int
)

@Entity(tableName = "saved_activities")
data class SavedActivityEntity(
    @PrimaryKey val activityId: String,
    val savedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "activity_members", primaryKeys = ["activityId", "userId"])
data class ActivityMemberEntity(
    val activityId: String,
    val userId: String,
    @ColumnInfo(name = "display_name") val userName: String,
    val username: String,
    val avatarUrl: String?,
    val role: String
)

@Entity(tableName = "join_requests")
data class JoinRequestEntity(
    @PrimaryKey val id: String,
    val activityId: String,
    val activityTitle: String,
    val requesterId: String,
    val requesterName: String,
    val requesterUsername: String,
    val requesterAvatarUrl: String?,
    val note: String,
    val statusName: String,
    val createdAtEpochMs: Long
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val typeName: String,
    val title: String,
    val message: String,
    val activityId: String?,
    val isRead: Boolean,
    val createdAtLabel: String,
    val createdAtEpochMs: Long
)

@Entity(tableName = "blocked_users")
data class BlockedUserEntity(
    @PrimaryKey val userId: String,
    val userName: String,
    val blockedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "safety_reports")
data class SafetyReportEntity(
    @PrimaryKey val id: String,
    val targetType: String,
    val targetId: String,
    val reason: String,
    val details: String,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_feedback")
data class FeedbackEntity(
    @PrimaryKey val id: String,
    val rating: Int,
    val message: String,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Dao
interface OutsyDao {
    @Query("SELECT * FROM activities ORDER BY createdAtEpochMs DESC")
    fun observeActivities(): Flow<List<ActivityEntity>>

    @Query("SELECT COUNT(*) FROM activities")
    suspend fun getActivityCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivities(items: List<ActivityEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivity(item: ActivityEntity)

    @Query("SELECT * FROM profiles")
    fun observeProfiles(): Flow<List<ProfileEntity>>

    @Query("DELETE FROM profiles WHERE id LIKE 'demo_%' OR id LIKE 'host_%'")
    suspend fun clearDemoProfiles()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfiles(items: List<ProfileEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(item: ProfileEntity)

    @Query("SELECT activityId FROM saved_activities")
    fun observeSavedActivityIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveActivity(item: SavedActivityEntity)

    @Query("DELETE FROM saved_activities WHERE activityId = :activityId")
    suspend fun unsaveActivity(activityId: String)

    @Query("DELETE FROM saved_activities")
    suspend fun clearSavedActivities()

    @Query("SELECT * FROM activity_members")
    fun observeMembers(): Flow<List<ActivityMemberEntity>>

    @Query("DELETE FROM activity_members")
    suspend fun clearMembers()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMembers(items: List<ActivityMemberEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMember(item: ActivityMemberEntity)

    @Query("DELETE FROM activity_members WHERE activityId = :activityId AND userId = :userId")
    suspend fun removeMember(activityId: String, userId: String)

    @Query("SELECT * FROM join_requests ORDER BY createdAtEpochMs DESC")
    fun observeJoinRequests(): Flow<List<JoinRequestEntity>>

    @Query("DELETE FROM join_requests")
    suspend fun clearJoinRequests()
    @Query("DELETE FROM join_requests WHERE id = :id")
    suspend fun withdraw(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJoinRequests(items: List<JoinRequestEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJoinRequest(item: JoinRequestEntity)

    @Query("SELECT * FROM notifications ORDER BY createdAtEpochMs DESC")
    fun observeNotifications(): Flow<List<NotificationEntity>>

    @Query("DELETE FROM notifications")
    suspend fun clearNotifications()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotifications(items: List<NotificationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotification(item: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllNotificationsRead()

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationRead(id: String)

    @Query("SELECT * FROM blocked_users")
    fun observeBlockedUsers(): Flow<List<BlockedUserEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun blockUser(item: BlockedUserEntity)

    @Query("DELETE FROM blocked_users WHERE userId = :userId")
    suspend fun unblockUser(userId: String)

    @Query("DELETE FROM blocked_users")
    suspend fun clearBlockedUsers()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(item: SafetyReportEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeedback(item: FeedbackEntity)

    @Query("DELETE FROM activities WHERE isDemo = 1")
    suspend fun clearDemoActivities()

    @Query("DELETE FROM activities WHERE isDemo = 0")
    suspend fun clearLiveActivities()

    @Query("DELETE FROM profiles WHERE id != :owner")
    suspend fun clearOtherProfiles(owner: String)
}

@Database(
    entities = [
        ActivityEntity::class,
        ProfileEntity::class,
        SavedActivityEntity::class,
        ActivityMemberEntity::class,
        JoinRequestEntity::class,
        NotificationEntity::class,
        BlockedUserEntity::class,
        SafetyReportEntity::class,
        FeedbackEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class OutsyDatabase : RoomDatabase() {
    abstract fun outsyDao(): OutsyDao

    companion object {
        @Volatile
        private var INSTANCE: OutsyDatabase? = null

        fun getInstance(context: Context): OutsyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    OutsyDatabase::class.java,
                    "outsy_local_db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

fun ActivityEntity.toDomain(): OutsyActivity = OutsyActivity(
    id = id,
    title = title,
    category = ActivityCategory.fromName(categoryName),
    description = description,
    date = date,
    time = time,
    venue = venue,
    city = city,
    hostId = hostId,
    hostName = hostName,
    hostUsername = hostUsername,
    hostAvatarUrl = hostAvatarUrl,
    maxParticipants = maxParticipants,
    currentParticipants = currentParticipants,
    skillLevel = SkillLevel.entries.firstOrNull { it.name == skillLevelName } ?: SkillLevel.ALL_LEVELS,
    estimatedCostPkr = estimatedCostPkr,
    durationMinutes = durationMinutes,
    energyLevel = EnergyLevel.entries.firstOrNull { it.name == energyLevelName } ?: EnergyLevel.MEDIUM,
    isOutdoor = isOutdoor,
    isSoloFriendly = isSoloFriendly,
    imageUrl = imageUrl,
    isDemo = isDemo,
    isCancelled = isCancelled,
    isTrending = isTrending,
    isPopular = isPopular,
    createdAtEpochMs = createdAtEpochMs
)

fun OutsyActivity.toEntity(): ActivityEntity = ActivityEntity(
    id = id,
    title = title,
    categoryName = category.name,
    description = description,
    date = date,
    time = time,
    venue = venue,
    city = city,
    hostId = hostId,
    hostName = hostName,
    hostUsername = hostUsername,
    hostAvatarUrl = hostAvatarUrl,
    maxParticipants = maxParticipants,
    currentParticipants = currentParticipants,
    skillLevelName = skillLevel.name,
    estimatedCostPkr = estimatedCostPkr,
    durationMinutes = durationMinutes,
    energyLevelName = energyLevel.name,
    isOutdoor = isOutdoor,
    isSoloFriendly = isSoloFriendly,
    imageUrl = imageUrl,
    isDemo = isDemo,
    isCancelled = isCancelled,
    isTrending = isTrending,
    isPopular = isPopular,
    createdAtEpochMs = createdAtEpochMs
)

fun ProfileEntity.toDomain(): UserProfile = UserProfile(
    id = id,
    name = name,
    username = username,
    email = email,
    city = city,
    bio = bio,
    avatarUrl = avatarUrl,
    interests = interestsCsv.split("|").map { it.trim() }.filter { it.isNotEmpty() },
    shareLocation = shareLocation,
    profilePublic = profilePublic,
    hostedCount = hostedCount,
    joinedCount = joinedCount
)

fun UserProfile.toEntity(): ProfileEntity = ProfileEntity(
    id = id,
    name = name,
    username = username,
    email = email,
    city = city,
    bio = bio,
    avatarUrl = avatarUrl,
    interestsCsv = interests.joinToString("|"),
    shareLocation = shareLocation,
    profilePublic = profilePublic,
    hostedCount = hostedCount,
    joinedCount = joinedCount
)

fun ActivityMemberEntity.toDomain() = ActivityMember(
    activityId = activityId,
    userId = userId,
    userName = userName,
    username = username,
    avatarUrl = avatarUrl,
    role = role
)

fun ActivityMember.toEntity() = ActivityMemberEntity(
    activityId = activityId,
    userId = userId,
    userName = userName,
    username = username,
    avatarUrl = avatarUrl,
    role = role
)

fun JoinRequestEntity.toDomain() = JoinRequest(
    id = id,
    activityId = activityId,
    activityTitle = activityTitle,
    requesterId = requesterId,
    requesterName = requesterName,
    requesterUsername = requesterUsername,
    requesterAvatarUrl = requesterAvatarUrl,
    note = note,
    status = JoinRequestStatus.entries.firstOrNull { it.name == statusName } ?: JoinRequestStatus.PENDING,
    createdAtEpochMs = createdAtEpochMs
)

fun JoinRequest.toEntity() = JoinRequestEntity(
    id = id,
    activityId = activityId,
    activityTitle = activityTitle,
    requesterId = requesterId,
    requesterName = requesterName,
    requesterUsername = requesterUsername,
    requesterAvatarUrl = requesterAvatarUrl,
    note = note,
    statusName = status.name,
    createdAtEpochMs = createdAtEpochMs
)

fun NotificationEntity.toDomain() = OutsyNotification(
    id = id,
    type = NotificationType.entries.firstOrNull { it.name == typeName } ?: NotificationType.ACTIVITY_REMINDER,
    title = title,
    message = message,
    activityId = activityId,
    isRead = isRead,
    createdAtLabel = createdAtLabel,
    createdAtEpochMs = createdAtEpochMs
)

fun OutsyNotification.toEntity() = NotificationEntity(
    id = id,
    typeName = type.name,
    title = title,
    message = message,
    activityId = activityId,
    isRead = isRead,
    createdAtLabel = createdAtLabel,
    createdAtEpochMs = createdAtEpochMs
)
