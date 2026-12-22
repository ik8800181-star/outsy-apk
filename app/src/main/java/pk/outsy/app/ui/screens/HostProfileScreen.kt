package pk.outsy.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pk.outsy.app.domain.model.UserProfile
import pk.outsy.app.ui.components.OutsyActivityCard
import pk.outsy.app.ui.components.ReportDialog
import pk.outsy.app.ui.components.UserAvatar
import pk.outsy.app.ui.theme.OutsyCoral
import pk.outsy.app.ui.theme.OutsyLime
import pk.outsy.app.ui.viewmodel.OutsyUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HostProfileScreen(
    userId: String,
    state: OutsyUiState,
    onBack: () -> Unit,
    onOpenActivity: (String) -> Unit,
    onToggleSave: (String) -> Unit,
    onReportUser: (String, String, String) -> Unit,
    onBlockUser: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = state.allProfiles.firstOrNull { it.id == userId && it.profilePublic && it.id !in state.blockedUserIds }
        ?: state.visibleActivities.firstOrNull { it.hostId == userId }?.let { act ->
            UserProfile(
                id = act.hostId,
                name = act.hostName,
                username = act.hostUsername,
                city = "",
                bio = "",
                avatarUrl = act.hostAvatarUrl
            )
        }

    val hostedActivities = state.visibleActivities.filter { it.hostId == userId && !it.isCancelled && !pk.outsy.app.domain.recommendation.FreeTimePlans.past(it) }
    var showReportDialog by remember { mutableStateOf(false) }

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
                Text("Host profile", style = MaterialTheme.typography.headlineSmall)
            }
        }

        if (profile != null) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            UserAvatar(profile.name, profile.avatarUrl, size = 64.dp)
                            Column {
                                Text(profile.name, style = MaterialTheme.typography.headlineSmall)
                                Text(
                                    text = "@${profile.username}" + if (profile.shareLocation && profile.city.isNotBlank()) " · ${profile.city}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(profile.bio, style = MaterialTheme.typography.bodyMedium)

                        if (profile.interests.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                profile.interests.forEach { interest ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = OutsyLime.copy(alpha = 0.25f)
                                    ) {
                                        Text(
                                            text = interest,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (profile.id != state.currentUser.id) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showReportDialog = true },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Report")
                                }
                                OutlinedButton(
                                    onClick = {
                                        onBlockUser(profile.id, profile.name)
                                        onBack()
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Block,
                                        contentDescription = null,
                                        tint = OutsyCoral,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.size(6.dp))
                                    Text("Block", color = OutsyCoral)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Hosted activities (${hostedActivities.size})",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (hostedActivities.isEmpty()) item { Text("No available listings from this host.") }
        items(hostedActivities, key = { it.id }) { activity ->
            OutsyActivityCard(
                activity = activity,
                isSaved = activity.id in state.savedActivityIds,
                isJoined = activity.id in state.joinedActivityIds,
                onCardClick = { onOpenActivity(activity.id) },
                onSaveClick = { onToggleSave(activity.id) }
            )
        }
    }

    if (showReportDialog && profile != null) {
        ReportDialog(
            targetLabel = profile.name,
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                onReportUser(profile.id, reason, details)
                showReportDialog = false
            }
        )
    }
}
