package pk.outsy.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pk.outsy.app.domain.model.ActivityGroup
import pk.outsy.app.domain.model.OutsyActivity
import pk.outsy.app.ui.components.CompactActivityCard
import pk.outsy.app.ui.components.DemoModeBanner
import pk.outsy.app.ui.components.ImFreeHeroCard
import pk.outsy.app.ui.components.OutsyActivityCard
import pk.outsy.app.ui.components.UserAvatar
import pk.outsy.app.ui.theme.OutsyLime
import pk.outsy.app.ui.theme.OutsyNavyDeep
import pk.outsy.app.ui.viewmodel.OutsyUiState

@Composable
fun HomeScreen(
    state: OutsyUiState,
    onOpenImFree: () -> Unit,
    onOpenDiscover: () -> Unit,
    onSelectGroup: (ActivityGroup) -> Unit,
    onOpenActivity: (String) -> Unit,
    onToggleSave: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenFriends: () -> Unit,
    onCity: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val active = state.visibleActivities.filterNot {
        it.isCancelled || pk.outsy.app.domain.recommendation.FreeTimePlans.past(it)
    }.sortedByDescending { it.createdAtEpochMs }
    val city = state.currentUser.city.trim()
    val nearby = active.filter { city.isNotBlank() && pk.outsy.app.domain.search.PlaceSearch.matches(it.city, it.venue, city) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val social = state.session.isDemoSession || pk.outsy.app.BuildConfig.OUTSY_SOCIAL
    val friends = androidx.compose.runtime.produceState<Set<String>>(emptySet(), state.session.currentUserId, social) {
        if (social) value = runCatching {
            pk.outsy.app.data.remote.FriendService(context, state.session.isDemoSession, state.session.currentUserId)
                .call("list").people.filter { it.relation == "friends" }.map { it.id }.toSet()
        }.getOrDefault(emptySet())
    }
    val plans = active.filter { it.hostId in friends.value }
    LazyColumn(
        modifier = modifier.testTag("home_list")
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header: Outsy branding + Greeting + Avatar + Notification Bell
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = OutsyNavyDeep
                        ) {
                            Text(
                                text = "OUTSY",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = OutsyLime,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = state.currentUser.city,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = state.currentUser.name.trim().substringBefore(" ").let { if (it.isEmpty()) "Welcome" else "Hello, $it" },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "What would you like to do?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .testTag("home_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (state.unreadNotificationCount > 0) {
                                    Badge {
                                        Text("${state.unreadNotificationCount}")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = "Notifications"
                            )
                        }
                    }

                    UserAvatar(
                        name = state.currentUser.name,
                        avatarUrl = state.currentUser.avatarUrl,
                        size = 44.dp,
                        modifier = Modifier
                            .testTag("home_profile_avatar")
                            .clickable(onClick = onOpenProfile)
                    )
                }
            }
        }

        if (state.session.isDemoSession || !state.isAppwriteConfigured) {
            item { DemoModeBanner() }
        }

        // Search bar shortcut
        val upcoming = active.filter { it.hostId == state.currentUser.id || it.id in state.joinedActivityIds }
            .sortedBy { pk.outsy.app.domain.recommendation.FreeTimePlans.start(
                pk.outsy.app.domain.recommendation.FreeTimePlans.eventDay(it), it.time) ?: Long.MAX_VALUE }
        if (upcoming.isNotEmpty()) item {
            val next = upcoming.first()
            androidx.compose.material3.Card(onClick = { onOpenActivity(next.id) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(if (next.isDemo) "Sample plan" else "Your next plan", style = MaterialTheme.typography.labelLarge)
                    Text(next.title, style = MaterialTheme.typography.titleMedium)
                    Text("${next.date} · ${next.time} · ${next.venue}")
                }
            }
        }
        item { ImFreeHeroCard(onClick = onOpenImFree) }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_search_bar")
                    .clickable(onClick = onOpenDiscover),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search activities",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Search cricket, cafes, photo walks, coding...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            if (nearby.isEmpty()) {
                SectionHeader(if (city.isBlank()) "Nearby" else "In $city", "See all") { onCity(city) }
                Text(if (city.isBlank()) "Add your city in Profile to see local events." else "No upcoming listings in your city.")
            } else HorizontalActivitySection("In $city", nearby.take(5), state.savedActivityIds, { onCity(city) }, onOpenActivity, onToggleSave)
        }
        item {
            if (social) {
                if (plans.isNotEmpty()) HorizontalActivitySection("Friends’ plans", plans.take(5), state.savedActivityIds, onOpenFriends, onOpenActivity, onToggleSave)

                androidx.compose.material3.OutlinedButton(onClick = onOpenFriends, modifier = Modifier.fillMaxWidth().testTag("home_friends")) { Text("Friends, scores & chat") }
            }
        }
        val sports = nearby.filter { it.category.group == ActivityGroup.SPORTS_FITNESS && it.spotsLeft > 0 }
        if (sports.isNotEmpty()) item {
            HorizontalActivitySection("Looking for players", sports.take(5), state.savedActivityIds,
                { onSelectGroup(ActivityGroup.SPORTS_FITNESS) }, onOpenActivity, onToggleSave)
        }
        val weekend = nearby.filter { pk.outsy.app.domain.recommendation.FreeTimePlans.matchesDate(it, "Weekend") }
        if (weekend.isNotEmpty()) item {
            HorizontalActivitySection("This weekend", weekend.take(5), state.savedActivityIds, { onCity(city) }, onOpenActivity, onToggleSave)
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title, modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        TextButton(onClick = onAction) {
            Text(actionLabel, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun CategoryGroupTile(
    group: ActivityGroup,
    art: Int,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            androidx.compose.foundation.Image(
                androidx.compose.ui.res.painterResource(art), null, Modifier.size(38.dp)
            )
            Text(
                text = group.label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun HorizontalActivitySection(
    title: String,
    activities: List<OutsyActivity>,
    savedIds: Set<String>,
    onSeeAll: () -> Unit,
    onActivityClick: (String) -> Unit,
    onSaveClick: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = title, actionLabel = "See all", onAction = onSeeAll)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(activities, key = { it.id }) { activity ->
                CompactActivityCard(
                    activity = activity,
                    isSaved = activity.id in savedIds,
                    onClick = { onActivityClick(activity.id) },
                    onSaveClick = { onSaveClick(activity.id) }
                )
            }
        }
    }
}
