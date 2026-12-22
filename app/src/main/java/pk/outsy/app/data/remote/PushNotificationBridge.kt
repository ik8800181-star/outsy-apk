package pk.outsy.app.data.remote

import pk.outsy.app.domain.model.NotificationType
import pk.outsy.app.domain.model.OutsyNotification

/**
 * Push notification abstraction structured for Firebase Cloud Messaging (FCM).
 * Wire a `FirebaseMessagingService` subclass into `registerDeviceToken` and
 * `onRemotePushReceived` once `google-services.json` is configured for push delivery.
 */
interface PushNotificationBridge {
    suspend fun registerDeviceToken(userId: String, fcmToken: String)
    fun mapPayloadToInAppNotification(payload: Map<String, String>): OutsyNotification
}

class DefaultPushNotificationBridge : PushNotificationBridge {
    override suspend fun registerDeviceToken(userId: String, fcmToken: String) {
        // Requires a configured delivery service.
    }

    override fun mapPayloadToInAppNotification(payload: Map<String, String>): OutsyNotification {
        val type = payload["type"]?.let { raw ->
            NotificationType.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
        } ?: NotificationType.ACTIVITY_REMINDER

        return OutsyNotification(
            id = payload["id"] ?: "push_${System.currentTimeMillis()}",
            type = type,
            title = payload["title"] ?: "Outsy Update",
            message = payload["body"] ?: "You have a new activity update.",
            activityId = payload["activity_id"],
            isRead = false,
            createdAtLabel = "Just now"
        )
    }
}
