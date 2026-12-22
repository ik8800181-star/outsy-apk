package pk.outsy.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pk.outsy.app.domain.model.NotificationType
import pk.outsy.app.ui.components.EmptyStateCard
import pk.outsy.app.ui.theme.OutsyCoral
import pk.outsy.app.ui.theme.OutsyEmerald
import pk.outsy.app.ui.theme.OutsyLime
import pk.outsy.app.ui.viewmodel.OutsyUiState

@Composable
fun NotificationsScreen(
    state: OutsyUiState,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenActivity: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var now by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(System.currentTimeMillis()) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) { kotlinx.coroutines.delay(60000); now = System.currentTimeMillis() }
    }
    val plans = pk.outsy.app.domain.recommendation.FreeTimePlans
    val upcoming = state.visibleActivities.mapNotNull { event ->
        if (event.isDemo || event.isCancelled || (event.id !in state.joinedActivityIds && event.hostId != state.currentUser.id)) return@mapNotNull null
        val start = plans.start(plans.eventDay(event), event.time) ?: return@mapNotNull null
        if (start <= now || start - now > 7200000L) null else event to start
    }.sortedBy { it.second }
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text("Notifications", style = MaterialTheme.typography.headlineSmall)
                }
                if (state.unreadNotificationCount > 0) {
                    TextButton(onClick = onMarkAllRead) {
                        Text("Mark all read")
                    }
                }
            }
        }

        items(upcoming) { (event, start) ->
            TextButton(onClick = { onOpenActivity(event.id) }) {
                Text("Starts in ${(start - now + 59999) / 60000} min · ${event.title} · ${event.venue}")
            }
        }
        if (state.notifications.isEmpty() && upcoming.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.NotificationsNone,
                    title = "All caught up",
                    subtitle = "Join requests, activity reminders, and updates appear here."
                )
            }
        } else {
            items(state.notifications.sortedWith(compareBy<pk.outsy.app.domain.model.OutsyNotification> { it.isRead }.thenByDescending { it.createdAtEpochMs }), key = { it.id }) { notif ->
                val icon = when (notif.type) {
                    NotificationType.JOIN_REQUEST_RECEIVED,
                    NotificationType.NEW_PARTICIPANT -> Icons.Filled.PersonAdd
                    NotificationType.JOIN_REQUEST_ACCEPTED -> Icons.Filled.CheckCircle
                    NotificationType.JOIN_REQUEST_REJECTED,
                    NotificationType.ACTIVITY_CANCELLED -> Icons.Filled.Cancel
                    NotificationType.ACTIVITY_UPDATED -> Icons.Filled.Update
                    NotificationType.ACTIVITY_REMINDER -> Icons.Filled.Schedule
                }
                val tint = when (notif.type) {
                    NotificationType.JOIN_REQUEST_ACCEPTED,
                    NotificationType.NEW_PARTICIPANT -> OutsyEmerald
                    NotificationType.JOIN_REQUEST_REJECTED,
                    NotificationType.ACTIVITY_CANCELLED -> OutsyCoral
                    else -> MaterialTheme.colorScheme.secondary
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onMarkRead(notif.id)
                            notif.activityId?.takeIf { id -> state.visibleActivities.any { it.id == id } }?.let(onOpenActivity)
                        },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (notif.isRead) {
                            MaterialTheme.colorScheme.surface
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                        }
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (notif.isRead) MaterialTheme.colorScheme.outlineVariant else OutsyLime
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = tint.copy(alpha = 0.14f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(notif.title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (notif.isRead) notif.createdAtLabel else "Unread · ${notif.createdAtLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = notif.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
