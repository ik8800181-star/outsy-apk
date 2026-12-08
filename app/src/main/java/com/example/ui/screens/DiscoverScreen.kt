package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExploreOff
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.DemoSeedData
import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityGroup
import com.example.domain.model.DiscoverFilter
import com.example.domain.model.EnvironmentType
import com.example.domain.model.SkillLevel
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OutsyActivityCard
import com.example.ui.theme.OutsyLime
import com.example.ui.theme.OutsyNavyDeep
import com.example.ui.viewmodel.OutsyUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiscoverScreen(
    state: OutsyUiState,
    onUpdateFilter: ((DiscoverFilter) -> DiscoverFilter) -> Unit,
    onSelectCategory: (ActivityCategory?) -> Unit,
    onSelectGroup: (ActivityGroup?) -> Unit,
    onResetFilter: () -> Unit,
    onDetectLocation: () -> Unit,
    onOpenActivity: (String) -> Unit,
    onToggleSave: (String) -> Unit,
    onOpenCreate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showFilterSheet by remember { mutableStateOf(false) }
    var showCitySheet by remember { mutableStateOf(false) }
    var fallbackFeeling by remember { mutableStateOf("") }
    var fallbackIdea by remember { mutableStateOf<Pair<String, String>?>(null) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onDetectLocation()
    }

    val filter = state.discoverFilter
    val filtered = state.filteredDiscoverActivities
    val categoriesForDisplay = remember(filter.group) {
        if (filter.group == null) ActivityCategory.entries
        else ActivityCategory.entries.filter { it.group == filter.group }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Header + Search + City Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Discover Activities",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .testTag("discover_city_selector")
                        .clickable { showCitySheet = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = "Selected city",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = filter.city,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = filter.query,
                    onValueChange = { q -> onUpdateFilter { it.copy(query = q) } },
                    placeholder = { Text("Search sports, cafes, workshops...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (filter.query.isNotEmpty()) {
                            IconButton(onClick = { onUpdateFilter { it.copy(query = "") } }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("discover_search_input")
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("discover_filters_button")
                        .clickable { showFilterSheet = true }
                ) {
                    Icon(
                        imageVector = Icons.Filled.FilterList,
                        contentDescription = "Open filters",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // Activity Groups row
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filter.group == null && filter.category == null,
                        onClick = { onSelectGroup(null) },
                        label = { Text("All") }
                    )
                }
                items(ActivityGroup.entries) { group ->
                    FilterChip(
                        selected = filter.group == group,
                        onClick = {
                            onSelectGroup(if (filter.group == group) null else group)
                        },
                        label = { Text(group.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OutsyLime,
                            selectedLabelColor = OutsyNavyDeep
                        )
                    )
                }
            }

            // Specific Sub-Categories row
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categoriesForDisplay) { cat ->
                    FilterChip(
                        selected = filter.category == cat,
                        onClick = {
                            onSelectCategory(if (filter.category == cat) null else cat)
                        },
                        label = { Text(cat.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.session.isDemoSession || !state.isSupabaseConfigured) {
                item { DemoModeBanner() }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${filtered.size} activities found",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (filter != DiscoverFilter()) {
                        TextButton(onClick = onResetFilter) {
                            Text("Reset filters")
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.ExploreOff,
                        title = "No matching activities yet",
                        subtitle = "Try broadening your city, budget, or category filters — or host the first meetup yourself!",
                        actionLabel = "Create an Activity",
                        onAction = onOpenCreate
                    )
                }
            } else {
                items(filtered, key = { it.id }) { activity ->
                    OutsyActivityCard(
                        activity = activity,
                        isSaved = activity.id in state.savedActivityIds,
                        isJoined = activity.id in state.joinedActivityIds,
                        onCardClick = { onOpenActivity(activity.id) },
                        onSaveClick = { onToggleSave(activity.id) }
                    )
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Nothing here for you?", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Tell Outsy what you feel like doing and get a simple idea, even when no local meetup fits.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = fallbackFeeling,
                            onValueChange = { fallbackFeeling = it },
                            modifier = Modifier.fillMaxWidth().testTag("discover_fallback_input"),
                            label = { Text("I'm bored / tired / want to move...") },
                            minLines = 2,
                            maxLines = 3
                        )
                        Button(
                            onClick = {
                                val feeling = fallbackFeeling.lowercase()
                                fallbackIdea = when {
                                    listOf("tired", "relax", "stress", "calm").any { it in feeling } ->
                                        "Take a 10-minute reset" to "Drink some water, stretch gently, and take a quiet break."
                                    listOf("run", "exercise", "fitness", "active").any { it in feeling } ->
                                        "Go for a gentle walk or jog" to "Choose a familiar, well-lit route and go at a comfortable pace."
                                    listOf("movie", "film", "watch").any { it in feeling } ->
                                        "Plan a movie night" to "Pick a film you have wanted to see, make a snack, and relax."
                                    listOf("friend", "social", "lonely", "people").any { it in feeling } ->
                                        "Reach out to a friend" to "Invite someone you trust for a call, tea, or a walk in a public place."
                                    listOf("learn", "creative", "draw", "make").any { it in feeling } ->
                                        "Try a 20-minute creative challenge" to "Draw, write, cook, or take photos. Keep it simple and fun."
                                    else ->
                                        "Try a 20-minute neighbourhood explorer" to "Walk a familiar route and notice five things you usually pass by."
                                }
                            },
                            enabled = fallbackFeeling.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Give me an idea")
                        }
                        fallbackIdea?.let { (title, detail) ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(title, style = MaterialTheme.typography.titleMedium)
                                    Text(detail, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showCitySheet) {
        ModalBottomSheet(onDismissRequest = { showCitySheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Select City", style = MaterialTheme.typography.headlineSmall)
                OutlinedButton(
                    onClick = {
                        val hasPermission = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPermission) {
                            onDetectLocation()
                        } else {
                            locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        }
                        showCitySheet = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.MyLocation, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Detect My City (Optional Location)")
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DemoSeedData.supportedCities.forEach { city ->
                        FilterChip(
                            selected = filter.city == city,
                            onClick = {
                                onUpdateFilter { it.copy(city = city) }
                                showCitySheet = false
                            },
                            label = { Text(city) }
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showFilterSheet) {
        val dateOptions = listOf("Any Date", "Today", "Tomorrow", "Friday", "Saturday", "Sunday")
        val budgetOptions = listOf(null to "Any", 0 to "Free", 300 to "≤ 300 PKR", 500 to "≤ 500 PKR", 1000 to "≤ 1000 PKR")

        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Filter Activities", style = MaterialTheme.typography.headlineSmall)

                Text("Date", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    dateOptions.forEach { option ->
                        FilterChip(
                            selected = filter.dateFilter == option,
                            onClick = { onUpdateFilter { it.copy(dateFilter = option) } },
                            label = { Text(option) }
                        )
                    }
                }

                Text("Maximum Budget", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    budgetOptions.forEach { (budget, label) ->
                        FilterChip(
                            selected = filter.maxBudgetPkr == budget,
                            onClick = { onUpdateFilter { it.copy(maxBudgetPkr = budget) } },
                            label = { Text(label) }
                        )
                    }
                }

                Text("Skill Level", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SkillLevel.entries.forEach { level ->
                        FilterChip(
                            selected = filter.skillLevel == level,
                            onClick = {
                                onUpdateFilter {
                                    it.copy(skillLevel = if (it.skillLevel == level) null else level)
                                }
                            },
                            label = { Text(level.label) }
                        )
                    }
                }

                Text("Environment", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EnvironmentType.entries.forEach { env ->
                        FilterChip(
                            selected = filter.environmentType == env,
                            onClick = { onUpdateFilter { it.copy(environmentType = env) } },
                            label = { Text(env.label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onResetFilter()
                            showFilterSheet = false
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reset")
                    }
                    Button(
                        onClick = { showFilterSheet = false },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Apply")
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
