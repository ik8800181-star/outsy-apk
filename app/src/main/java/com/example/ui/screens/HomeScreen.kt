package com.example.ui.screens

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
import com.example.domain.model.ActivityGroup
import com.example.domain.model.OutsyActivity
import com.example.ui.components.CompactActivityCard
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.ImFreeHeroCard
import com.example.ui.components.OutsyActivityCard
import com.example.ui.components.UserAvatar
import com.example.ui.theme.OutsyLime
import com.example.ui.theme.OutsyNavyDeep
import com.example.ui.viewmodel.OutsyUiState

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
    modifier: Modifier = Modifier
) {
    val active = state.visibleActivities.filterNot {
        it.isCancelled || com.example.domain.recommendation.FreeTimePlans.past(it)
    }.sortedByDescending { it.createdAtEpochMs }
    val shown = mutableSetOf<String>()
    fun section(limit: Int, include: (OutsyActivity) -> Boolean) =
        active.asSequence().filter(include).filter { shown.add(it.id) }.take(limit).toList()
    val nearby = section(5) { state.currentUser.city.isNotBlank() && it.city.equals(state.currentUser.city.trim(), true) }
    val recommended = section(5) { act ->
        state.currentUser.interests.any { interest ->
            act.category.displayName.contains(interest, true) || act.title.contains(interest, true)
        }
    }
    val popular = section(5) { it.isPopular }
    val trending = section(5) { it.isTrending }
    val upcoming = section(4) { true }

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

        if (state.session.isDemoSession || !state.isSupabaseConfigured) {
            item { DemoModeBanner() }
        }

        // Search bar shortcut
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

        if (state.session.isDemoSession || com.example.BuildConfig.OUTSY_SOCIAL) {
            item {
                androidx.compose.material3.OutlinedButton(onClick = onOpenFriends,
                    modifier = Modifier.fillMaxWidth().testTag("home_friends")) {
                    Text("Friends · Scores, activities & chat")
                }
            }
        }
        // Activity Categories
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "Browse by interest",
                    actionLabel = "All",
                    onAction = onOpenDiscover
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(ActivityGroup.entries) { group ->
                        CategoryGroupTile(
                            group = group,
                            art = when (group) {
                                ActivityGroup.SPORTS_FITNESS -> com.example.R.drawable.activity_badminton
                                ActivityGroup.SOCIAL -> com.example.R.drawable.activity_cafe_meetups
                                ActivityGroup.CREATIVE -> com.example.R.drawable.activity_painting
                                ActivityGroup.LEARNING_EXPLORATION -> com.example.R.drawable.activity_book_clubs
                            },
                            onClick = { onSelectGroup(group) }
                        )
                    }
                }
            }
        }

        // Recommended Activities
        if (recommended.isNotEmpty()) {
            item {
                HorizontalActivitySection(
                    title = "For your interests",
                    activities = recommended,
                    savedIds = state.savedActivityIds,
                    onSeeAll = onOpenDiscover,
                    onActivityClick = onOpenActivity,
                    onSaveClick = onToggleSave
                )
            }
        }

        // Nearby Activities: do not relabel events from another city as nearby.
        if (nearby.isNotEmpty()) {
            item {
                HorizontalActivitySection(
                    title = "In ${state.currentUser.city}",
                    activities = nearby,
                    savedIds = state.savedActivityIds,
                    onSeeAll = onOpenDiscover,
                    onActivityClick = onOpenActivity,
                    onSaveClick = onToggleSave
                )
            }
        }

        // Popular and trending labels are shown only when backed by their flags.
        if (popular.isNotEmpty()) {
            item {
                HorizontalActivitySection(
                    title = "Popular activities",
                    activities = popular,
                    savedIds = state.savedActivityIds,
                    onSeeAll = onOpenDiscover,
                    onActivityClick = onOpenActivity,
                    onSaveClick = onToggleSave
                )
            }
        }

        if (trending.isNotEmpty()) {
            item {
                HorizontalActivitySection(
                    title = "Trending activities",
                    activities = trending,
                    savedIds = state.savedActivityIds,
                    onSeeAll = onOpenDiscover,
                    onActivityClick = onOpenActivity,
                    onSaveClick = onToggleSave
                )
            }
        }

        if (active.isEmpty()) item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Text("No listings to show", style = MaterialTheme.typography.titleMedium)
                    Text("You can still get a personal suggestion for your break.", style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = onOpenImFree) { Text("Pick an idea") }
                }
            }
        }
        if (upcoming.isNotEmpty()) item {
            SectionHeader(
                title = "More activities",
                actionLabel = "Discover All",
                onAction = onOpenDiscover
            )
        }

        items(upcoming, key = { it.id }) { activity ->
            OutsyActivityCard(
                activity = activity,
                isSaved = activity.id in state.savedActivityIds,
                isJoined = activity.id in state.joinedActivityIds,
                onCardClick = { onOpenActivity(activity.id) },
                onSaveClick = { onToggleSave(activity.id) }
            )
        }

        item { Spacer(Modifier.height(12.dp)) }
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
        SectionHeader(title = title, actionLabel = "Discover", onAction = onSeeAll)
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
