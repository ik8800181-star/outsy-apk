package pk.outsy.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Roofing
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pk.outsy.app.domain.model.OutsyActivity
import pk.outsy.app.ui.components.ActivityCoverImage
import pk.outsy.app.ui.components.DemoBadge
import pk.outsy.app.ui.components.InfoPill
import pk.outsy.app.ui.components.ReportDialog
import pk.outsy.app.ui.components.UserAvatar
import pk.outsy.app.ui.theme.OutsyCoral
import pk.outsy.app.ui.theme.OutsyEmerald
import pk.outsy.app.ui.theme.OutsyLime
import pk.outsy.app.ui.theme.OutsyNavy
import pk.outsy.app.ui.theme.OutsyNavyDeep
import pk.outsy.app.ui.viewmodel.OutsyUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivityDetailScreen(
    activity: OutsyActivity?,
    state: OutsyUiState,
    onBack: () -> Unit,
    onToggleSave: (String) -> Unit,
    onJoinInstant: (OutsyActivity) -> Unit,
    onWithdraw: (pk.outsy.app.domain.model.JoinRequest) -> Unit,
    onRequestJoin: (OutsyActivity, String) -> Unit,
    onLeaveActivity: (OutsyActivity) -> Unit,
    onOpenManage: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onReportActivity: (String, String, String) -> Unit,
    onBlockHost: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (activity == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Activity not found")
                TextButton(onClick = onBack) { Text("Go back") }
            }
        }
        return
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val isHost = activity.hostId == state.currentUser.id
    val isJoined = activity.id in state.joinedActivityIds
    val isSaved = activity.id in state.savedActivityIds
    val activityMembers = state.members.filter { it.activityId == activity.id }
    val hasPendingRequest = state.joinRequests.any {
        it.activityId == activity.id && it.requesterId == state.currentUser.id &&
            it.status == pk.outsy.app.domain.model.JoinRequestStatus.PENDING
    }

    var confirmBlock by remember(activity.id) { mutableStateOf(false) }
    if (confirmBlock) AlertDialog(onDismissRequest = { confirmBlock = false },
        title = { Text("Block this host?") }, text = { Text("Their listings will disappear from your feed.") },
        confirmButton = { TextButton(onClick = { confirmBlock = false; onBlockHost(activity.hostId, activity.hostName) }) { Text("Block") } },
        dismissButton = { TextButton(onClick = { confirmBlock = false }) { Text("Cancel") } })
    var confirmLeave by remember(activity.id) { mutableStateOf(false) }
    var showJoinRequestDialog by remember { mutableStateOf(false) }
    var joinNote by remember { mutableStateOf("") }
    var showReportDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (activity.imageUrl.isNullOrBlank()) 200.dp else 250.dp)
            ) {
                ActivityCoverImage(
                    imageUrl = activity.imageUrl,
                    category = activity.category,
                    contentDescription = activity.title,
                    modifier = Modifier.fillMaxSize(),
                    artworkModifier = Modifier.padding(bottom = 72.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.38f to Color.Transparent,
                                0.72f to OutsyNavyDeep.copy(alpha = 0.74f),
                                1f to OutsyNavyDeep.copy(alpha = 0.94f)
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = { onToggleSave(activity.id) },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.5f))
                                .testTag("detail_save_button")
                        ) {
                            Icon(
                                imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = if (isSaved) "Remove bookmark" else "Save activity",
                                tint = if (isSaved) OutsyLime else Color.White
                            )
                        }
                        if (!isHost) {
                            IconButton(
                                onClick = { showReportDialog = true },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.5f))
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Flag,
                                    contentDescription = "Report activity",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(shape = RoundedCornerShape(8.dp), color = OutsyLime) {
                            Text(
                                text = activity.category.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = OutsyNavyDeep,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (activity.isDemo) DemoBadge()
                        if (activity.isCancelled) {
                            Surface(shape = RoundedCornerShape(8.dp), color = OutsyCoral) {
                                Text(
                                    text = "CANCELLED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = activity.title, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InfoPill("${activity.date} • ${activity.time}", Icons.Filled.CalendarToday)
                    InfoPill(activity.durationLabel, Icons.Filled.Schedule)
                    InfoPill(
                        text = activity.costLabel,
                        icon = Icons.Filled.Payments,
                        containerColor = OutsyEmerald.copy(alpha = 0.14f),
                        contentColor = OutsyEmerald
                    )
                    InfoPill(
                        text = if (activity.isOutdoor) "Outdoor" else "Indoor",
                        icon = if (activity.isOutdoor) Icons.Rounded.Park else Icons.Rounded.Roofing
                    )
                    InfoPill(activity.skillLevel.label)
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Column {
                                Text(activity.venue, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    activity.city,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = activity.description.removePrefix("[Host approval] "),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }

                if (!activity.isCancelled) {
                    FlowRow {
                        val address = "${activity.venue}, ${activity.city}"
                        TextButton(onClick = {
                            val uri = android.net.Uri.parse("geo:0,0?q=" + android.net.Uri.encode(address))
                            launchExternal(context, android.content.Intent(android.content.Intent.ACTION_VIEW, uri))
                        }) { Text("Directions") }
                        TextButton(onClick = {
                            val info = (if (activity.isDemo) "Sample event · " else "") +
                                "${activity.title} · ${activity.date} at ${activity.time} PKT\n$address · ${activity.costLabel}\nFind it in Outsy."
                            val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(android.content.Intent.EXTRA_TEXT, info)
                            }
                            launchExternal(context, android.content.Intent.createChooser(send, "Share activity"))
                        }) { Text("Share") }
                        val plans = pk.outsy.app.domain.recommendation.FreeTimePlans
                        val start = plans.start(plans.eventDay(activity), activity.time)
                        if (start != null && !activity.isDemo) TextButton(onClick = {
                            launchExternal(context, android.content.Intent(android.content.Intent.ACTION_INSERT,
                                android.provider.CalendarContract.Events.CONTENT_URI).apply {
                                putExtra(android.provider.CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
                                putExtra(android.provider.CalendarContract.EXTRA_EVENT_END_TIME, start + activity.durationMinutes * 60000L)
                                putExtra(android.provider.CalendarContract.Events.TITLE, activity.title)
                                putExtra(android.provider.CalendarContract.Events.EVENT_LOCATION, address)
                            })
                        }) { Text("Calendar") }
                    }
                }
                // Action Buttons
                if (isHost) {
                    Button(
                        onClick = { onOpenManage(activity.id) },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OutsyNavy,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("detail_manage_button")
                    ) {
                        Icon(Icons.Filled.ManageAccounts, contentDescription = null, tint = OutsyLime)
                        Spacer(Modifier.size(8.dp))
                        Text("Manage activity", fontWeight = FontWeight.Bold)
                    }
                } else if (!activity.isCancelled) {
                    if (isJoined) {
                        OutlinedButton(
                            onClick = { confirmLeave = true },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("detail_leave_button")
                        ) {
                            Text("Leave Activity", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                        }
                    } else if (hasPendingRequest) {
                        OutlinedButton(
                            onClick = { state.joinRequests.firstOrNull { it.activityId == activity.id && it.requesterId == state.currentUser.id && it.status == pk.outsy.app.domain.model.JoinRequestStatus.PENDING }?.let(onWithdraw) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text(if (state.joinRequests.any { it.activityId == activity.id && it.requesterId == state.currentUser.id &&
                                it.note == "[Waitlist]" && it.status == pk.outsy.app.domain.model.JoinRequestStatus.PENDING }) "Leave waitlist" else "Withdraw pending request")
                        }
                    } else if (pk.outsy.app.domain.recommendation.FreeTimePlans.past(activity)) {
                        Text("This activity has ended.")
                    } else if (activity.spotsLeft == 0) {
                        Text("Full · the host reviews the waitlist when a place opens.")
                        Button(onClick = { onRequestJoin(activity, "[Waitlist]") }) { Text("Join waitlist") }
                    } else {
                        val approval = activity.description.startsWith("[Host approval] ")
                        Text(if (approval) "Host approval required" else "Join instantly or ask the host first.",
                            style = MaterialTheme.typography.bodyMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!approval) Button(
                                onClick = { onJoinInstant(activity) },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OutsyLime,
                                    contentColor = OutsyNavyDeep
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("detail_join_button")
                            ) {
                                Text("Join Activity", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { showJoinRequestDialog = true },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                            ) {
                                Text("Send Request")
                            }
                        }
                    }
                }
                // Host card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenProfile(activity.hostId) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        UserAvatar(
                            name = activity.hostName,
                            avatarUrl = activity.hostAvatarUrl,
                            size = 48.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hosted by ${activity.hostName}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "@${activity.hostUsername} • Tap to view profile",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!isHost) {
                            IconButton(
                                onClick = { confirmBlock = true }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Block,
                                    contentDescription = "Block host",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Participants Section
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.People, contentDescription = null)
                                Text(
                                    text = "Participants (${activity.currentParticipants}/${activity.maxParticipants})",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = when { activity.isCancelled -> "Cancelled"; activity.spotsLeft == 0 -> "Full"; activity.spotsLeft == 1 -> "1 spot left"; else -> "${activity.spotsLeft} spots left" },
                                style = MaterialTheme.typography.labelLarge,
                                color = OutsyEmerald
                            )
                        }

                        if (!activity.isCancelled && activityMembers.size < activity.currentParticipants) {
                            Text("Showing ${activityMembers.size} of ${activity.currentParticipants} participants")
                        }
                        if (activityMembers.isEmpty()) {
                            Text(
                                text = "No participant names available.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                activityMembers.forEach { member ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.clickable { onOpenProfile(member.userId) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            UserAvatar(
                                                name = member.userName,
                                                avatarUrl = member.avatarUrl,
                                                size = 24.dp
                                            )
                                            Text(
                                                text = member.userName,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }


            }
        }
    }

    if (confirmLeave) {
        AlertDialog(onDismissRequest = { confirmLeave = false },
            title = { Text("Leave this activity?") },
            text = { Text("Leaving ${activity.title} releases your place for another person.") },
            confirmButton = { TextButton({ confirmLeave = false; onLeaveActivity(activity) }) { Text("Leave") } },
            dismissButton = { TextButton({ confirmLeave = false }) { Text("Stay") } })
    }

    if (showJoinRequestDialog) {
        AlertDialog(
            onDismissRequest = { showJoinRequestDialog = false },
            title = { Text("Request to Join") },
            text = {
                OutlinedTextField(
                    value = joinNote,
                    onValueChange = { joinNote = it },
                    label = { Text("Say hello to ${activity.hostName} (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRequestJoin(activity, joinNote)
                        showJoinRequestDialog = false
                        joinNote = ""
                    }
                ) {
                    Text("Send Request")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJoinRequestDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showReportDialog) {
        ReportDialog(
            targetLabel = "Activity",
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                onReportActivity(activity.id, reason, details)
                showReportDialog = false
            }
        )
    }
}

private fun launchExternal(context: android.content.Context, intent: android.content.Intent) {
    try { context.startActivity(intent) }
    catch (_: android.content.ActivityNotFoundException) {
        android.widget.Toast.makeText(context, "No compatible app installed.", android.widget.Toast.LENGTH_SHORT).show()
    }
}
