package pk.outsy.app.ui.screens
import kotlinx.coroutines.launch

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pk.outsy.app.data.local.DemoSeedData
import pk.outsy.app.domain.model.OutsyActivity
import pk.outsy.app.ui.components.EmptyStateCard
import pk.outsy.app.ui.components.FeedbackDialog
import pk.outsy.app.ui.components.OutsyActivityCard
import pk.outsy.app.ui.components.UserAvatar
import pk.outsy.app.ui.theme.OutsyCoral
import pk.outsy.app.ui.theme.OutsyLime
import pk.outsy.app.ui.theme.OutsyNavyDeep
import pk.outsy.app.ui.viewmodel.OutsyUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    state: OutsyUiState,
    onOpenActivity: (String) -> Unit,
    onManageActivity: (String) -> Unit,
    onToggleSave: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onUpdateProfile: (
        name: String,
        username: String,
        city: String,
        bio: String,
        interests: List<String>,
        profilePublic: Boolean,
        shareLocation: Boolean,
        avatarUri: Uri?
    ) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleShareLocation: (Boolean) -> Unit,
    onUnblockUser: (String) -> Unit,
    onSubmitFeedback: (Int, String) -> Unit,
    onLogout: () -> Unit,
    onFriends: () -> Unit = {},
    onPoints: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var settings by remember { mutableStateOf(false) }
    val user = state.currentUser
    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUpdateProfile(
                user.name,
                user.username,
                user.city,
                user.bio,
                user.interests,
                user.profilePublic,
                user.shareLocation,
                uri
            )
        }
    }

    androidx.activity.compose.BackHandler(enabled = settings) { settings = false }
    val tabActivities: List<OutsyActivity> = when (selectedTab) {
        0 -> state.joinedActivities
        1 -> state.hostedActivities
        2 -> state.savedActivities
        else -> (state.joinedActivities + state.hostedActivities).distinctBy { it.id }.filter { it.isCancelled || pk.outsy.app.domain.recommendation.FreeTimePlans.past(it) }
    }

    LazyColumn(
        modifier = modifier
            .testTag("profile_list")
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (!settings) {
        // Profile Header Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        UserAvatar(
                            name = user.name,
                            avatarUrl = user.avatarUrl,
                            size = 68.dp,
                            modifier = Modifier
                                .testTag("profile_avatar_picker")
                                .clickable {
                                    avatarPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user.name, style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = "@${user.username} • ${user.city}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Tap photo to change it",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        IconButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier.testTag("profile_edit_button")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit profile")
                        }
                    }

                    Text(
                        text = user.bio.ifBlank { "Add a short bio to introduce yourself to activity hosts." },
                        style = MaterialTheme.typography.bodyMedium
                    )

                    if (user.interests.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            user.interests.forEach { interest ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = OutsyLime.copy(alpha = 0.25f)
                                ) {
                                    Text(
                                        text = interest,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatMetric("Joined", state.joinedActivities.size.toString())
                        StatMetric("Hosted", state.hostedActivities.size.toString())
                        StatMetric("Saved", state.savedActivities.size.toString())
                    }
                }
            }
        }

        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                androidx.compose.material3.OutlinedButton(onClick = onPoints) { Text("My points") }
                if (state.session.isDemoSession || pk.outsy.app.BuildConfig.OUTSY_SOCIAL)
                    androidx.compose.material3.OutlinedButton(onClick = onFriends) { Text("Friends") }
            }
        }
        }
        // Settings & Safety Quick Panel
        item { androidx.compose.material3.TextButton(onClick = { settings = !settings }) { Text(if (settings) "Back to profile" else "Settings & privacy") } }
        if (settings) {
        if (!state.session.isDemoSession) item { Column { ChangePasswordPanel() } }
        item {
            var policy by remember { mutableStateOf("") }
            FlowRow {
                listOf("Privacy", "Terms").forEach { title ->
                    TextButton(onClick = { policy = title }) { Text(title) }
                }
            }
            if (policy.isNotBlank()) AlertDialog(onDismissRequest = { policy = "" },
                title = { Text("$policy · review draft") },
                text = { Text(if (policy == "Privacy") "Appwrite handles sign-in and stores profiles, events and participation. Signed-in users can see published venues and host information. GPS is optional. Daily coach progress is stored on this device. Avoid posting private addresses."
                    else "Use accurate event details and public meeting places. Respect other participants and report unsafe listings. Confirm the venue and any costs with the host. Points are self-reported and have no cash value.") },
                confirmButton = { TextButton(onClick = { policy = "" }) { Text("Close") } })
        }
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.DarkMode, contentDescription = null)
                            Text("Dark Theme", style = MaterialTheme.typography.titleSmall)
                        }
                        Switch(
                            checked = state.session.darkThemeEnabled,
                            onCheckedChange = onToggleDarkTheme
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null)
                            Text("Show city on profile", style = MaterialTheme.typography.titleSmall)
                        }
                        Switch(
                            checked = user.shareLocation,
                            onCheckedChange = onToggleShareLocation
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenNotifications)
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Notifications, contentDescription = null)
                            Text("Notifications", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            text = "${state.unreadNotificationCount} unread",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showPrivacyDialog = true }
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = null)
                            Text("Privacy & Blocked Users", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            text = "${state.blockedUsers.size} blocked",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showFeedbackDialog = true }
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Feedback, contentDescription = null)
                            Text("Send App Feedback", style = MaterialTheme.typography.titleSmall)
                        }
                    }

                    OutlinedButton(
                        onClick = onLogout,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .testTag("profile_logout_button")
                    ) {
                        Icon(Icons.Filled.Logout, contentDescription = null, tint = OutsyCoral)
                        Spacer(Modifier.size(8.dp))
                        Text("Sign out", color = OutsyCoral, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        }
        if (!settings) {
        // Activities Tabs
        item {
            androidx.compose.material3.ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Joined") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Hosted") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Saved") })
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("History") })
            }
        }

        if (tabActivities.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Bookmark,
                    title = listOf("No activities joined", "No activities hosted", "No bookmarks yet", "No past activities")[selectedTab],
                    subtitle = listOf("Find a meetup in Discover.", "Choose Create to organise your first activity.", "Tap the bookmark on an activity to keep it here.", "Finished and cancelled events appear here.")[selectedTab]
                )
            }
        } else {
            items(tabActivities, key = { it.id }) { activity ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutsyActivityCard(
                        activity = activity,
                        isSaved = activity.id in state.savedActivityIds,
                        isJoined = activity.id in state.joinedActivityIds,
                        onCardClick = { onOpenActivity(activity.id) },
                        onSaveClick = { onToggleSave(activity.id) }
                    )
                    if (selectedTab == 1 && activity.hostId == user.id) {
                        OutlinedButton(
                            onClick = { onManageActivity(activity.id) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.ManageAccounts, contentDescription = null)
                            Spacer(Modifier.size(6.dp))
                            Text("Manage activity")
                        }
                    }
                }
            }
        }

        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(user.name) }
        var username by remember { mutableStateOf(user.username) }
        var city by remember { mutableStateOf(user.city) }
        var bio by remember { mutableStateOf(user.bio) }
        var selectedInterests by remember { mutableStateOf(user.interests.toSet()) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile") },
            text = {
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("Username") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it },
                            label = { Text("City") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it },
                            label = { Text("Bio") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Text("Interests", style = MaterialTheme.typography.titleSmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pk.outsy.app.domain.model.ActivityCategory.entries.map { it.displayName }.forEach { interest ->
                                val isSel = interest in selectedInterests
                                FilterChip(
                                    selected = isSel,
                                    onClick = {
                                        selectedInterests = if (isSel) selectedInterests - interest
                                        else selectedInterests + interest
                                    },
                                    label = { Text(interest) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(
                            name,
                            username,
                            city,
                            bio,
                            selectedInterests.toList(),
                            user.profilePublic,
                            user.shareLocation,
                            null
                        )
                        showEditDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy & Blocked Users") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Show city controls your profile city. Events you host still show their venue and city. Blocking someone hides their listings on this device.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (state.blockedUsers.isEmpty()) {
                        Text("No blocked users.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        state.blockedUsers.forEach { blocked ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(blocked.userName, style = MaterialTheme.typography.bodyMedium)
                                TextButton(onClick = { onUnblockUser(blocked.userId) }) {
                                    Text("Unblock")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Done") }
            }
        )
    }

    if (showFeedbackDialog) {
        FeedbackDialog(
            onDismiss = { showFeedbackDialog = false },
            onSubmit = { rating, msg ->
                onSubmitFeedback(rating, msg)
                showFeedbackDialog = false
            }
        )
    }
}

@Composable
private fun StatMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ChangePasswordPanel() {
    var expanded by remember { mutableStateOf(false) }
    var old by remember { mutableStateOf("") }
    var replacement by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    TextButton(enabled = !busy, onClick = {
        expanded = !expanded
        old = ""; replacement = ""; message = ""
    }) { Text(if (expanded) "Cancel password change" else "Change password") }
    if (expanded) {
        val mask = androidx.compose.ui.text.input.PasswordVisualTransformation()
        OutlinedTextField(old, { old = it }, label = { Text("Current password") }, enabled = !busy,
            singleLine = true, visualTransformation = mask)
        OutlinedTextField(replacement, { replacement = it }, label = { Text("New password · 8+ characters") },
            enabled = !busy, singleLine = true, visualTransformation = mask)
        OutlinedButton(enabled = !busy && old.isNotBlank() && replacement.length >= 8 && old != replacement, onClick = {
            busy = true
            scope.launch {
                try {
                    pk.outsy.app.data.remote.AppwriteClientProvider.account.updatePassword(password = replacement, oldPassword = old)
                    message = "Password changed."
                    expanded = false
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Exception) {
                    message = "Check your current password and connection, then retry."
                } finally {
                    old = ""; replacement = ""; busy = false
                }
            }
        }) { Text(if (busy) "Updating…" else "Update password") }
    }
    if (message.isNotEmpty()) Text(message)
}
