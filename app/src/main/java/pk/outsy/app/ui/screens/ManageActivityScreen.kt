package pk.outsy.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pk.outsy.app.domain.model.JoinRequest
import pk.outsy.app.domain.model.JoinRequestStatus
import pk.outsy.app.domain.model.OutsyActivity
import pk.outsy.app.ui.components.UserAvatar
import pk.outsy.app.ui.theme.OutsyCoral
import pk.outsy.app.ui.theme.OutsyEmerald
import pk.outsy.app.ui.theme.OutsyLime
import pk.outsy.app.ui.theme.OutsyNavyDeep
import pk.outsy.app.ui.viewmodel.OutsyUiState

@Composable
fun ManageActivityScreen(
    activity: OutsyActivity?,
    state: OutsyUiState,
    onBack: () -> Unit,
    onEditActivity: (String) -> Unit,
    onCancelActivity: (OutsyActivity) -> Unit,
    onResolveRequest: (JoinRequest, OutsyActivity, Boolean) -> Unit,
    onRemoveParticipant: (OutsyActivity, String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (activity == null || activity.hostId != state.currentUser.id) {
        Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
            Text("This activity is unavailable to manage.")
            TextButton(onClick = onBack) { Text("Back") }
        }
        return
    }

    var showCancelConfirm by remember { mutableStateOf(false) }
    val pendingRequests = state.joinRequests.filter {
        it.activityId == activity.id && it.status == JoinRequestStatus.PENDING
    }.sortedBy { it.createdAtEpochMs }
    val firstWaiting = pendingRequests.firstOrNull { it.note == "[Waitlist]" }
    val members = state.members.filter { it.activityId == activity.id }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Manage Activity", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = activity.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (activity.isCancelled) "Cancelled" else "${activity.currentParticipants} of ${activity.maxParticipants} places taken",
                        style = MaterialTheme.typography.titleMedium
                    )
                    androidx.compose.material3.LinearProgressIndicator(progress = { activity.currentParticipants.toFloat() / activity.maxParticipants.coerceAtLeast(1) }, modifier = Modifier.fillMaxWidth())
                    Text("${activity.date} · ${activity.time} · ${activity.venue}, ${activity.city}")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onEditActivity(activity.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OutsyLime,
                                contentColor = OutsyNavyDeep
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("manage_edit_button")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Edit", fontWeight = FontWeight.Bold)
                        }
                        if (!activity.isCancelled) {
                            OutlinedButton(
                                onClick = { showCancelConfirm = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("manage_cancel_button")
                            ) {
                                Icon(
                                    Icons.Filled.Cancel,
                                    contentDescription = null,
                                    tint = OutsyCoral,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.size(6.dp))
                                Text("Cancel", color = OutsyCoral)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Pending Join Requests (${pendingRequests.size})",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (pendingRequests.isEmpty()) {
            item {
                Text(
                    text = "No pending requests right now.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(pendingRequests, key = { it.id }) { req ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            UserAvatar(req.requesterName, req.requesterAvatarUrl, size = 40.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(req.requesterName, style = MaterialTheme.typography.titleMedium)
                                state.allProfiles.firstOrNull { it.id == req.requesterId && it.profilePublic }?.let { profile ->
                                    if (profile.interests.isNotEmpty()) Text(profile.interests.take(3).joinToString(" · "))
                                }
                                Text(
                                    "@${req.requesterUsername}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (req.note.isNotBlank()) {
                            Text(
                                text = "\"${req.note}\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                enabled = (req.note != "[Waitlist]" || req == firstWaiting) && !activity.isCancelled && activity.spotsLeft > 0 && !pk.outsy.app.domain.recommendation.FreeTimePlans.past(activity),
                                onClick = { onResolveRequest(req, activity, true) },
                                colors = ButtonDefaults.buttonColors(containerColor = OutsyEmerald),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("accept_request_${req.id}")
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(if (activity.spotsLeft == 0) "Full" else "Accept")
                            }
                            OutlinedButton(
                                onClick = { onResolveRequest(req, activity, false) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reject_request_${req.id}")
                            ) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = null,
                                    tint = OutsyCoral,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.size(4.dp))
                                Text("Decline", color = OutsyCoral)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Participants (${members.size})",
                style = MaterialTheme.typography.titleLarge
            )
        }

        items(members, key = { "${it.activityId}_${it.userId}" }) { member ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    UserAvatar(member.userName, member.avatarUrl, size = 38.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(member.userName, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (member.role == "host") "Host" else "Participant",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (member.userId != activity.hostId) {
                        IconButton(onClick = { onRemoveParticipant(activity, member.userId) }) {
                            Icon(
                                imageVector = Icons.Filled.PersonRemove,
                                contentDescription = "Remove participant",
                                tint = OutsyCoral
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showCancelConfirm) {
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            title = { Text("Cancel Activity?") },
            text = { Text("Cancel ${activity.title}? People will no longer be able to join.") },
            confirmButton = {
                Button(
                    onClick = {
                        onCancelActivity(activity)
                        showCancelConfirm = false
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OutsyCoral)
                ) {
                    Text("Cancel Activity")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirm = false }) { Text("Keep Active") }
            }
        )
    }
}
