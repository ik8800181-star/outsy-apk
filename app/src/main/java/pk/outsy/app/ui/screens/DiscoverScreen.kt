package pk.outsy.app.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.imePadding
import pk.outsy.app.domain.model.ActivityCategory
import pk.outsy.app.domain.model.ActivityGroup
import pk.outsy.app.domain.model.DiscoverFilter
import pk.outsy.app.domain.model.EnvironmentType
import pk.outsy.app.domain.model.SkillLevel
import pk.outsy.app.ui.components.DemoModeBanner
import pk.outsy.app.ui.components.EmptyStateCard
import pk.outsy.app.ui.components.OutsyActivityCard
import pk.outsy.app.ui.theme.OutsyLime
import pk.outsy.app.ui.theme.OutsyNavyDeep
import pk.outsy.app.ui.viewmodel.OutsyUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiscoverScreen(
    state: OutsyUiState,
    onUpdateFilter: ((DiscoverFilter) -> DiscoverFilter) -> Unit,
    onSelectCategory: (ActivityCategory?) -> Unit,
    onSelectGroup: (ActivityGroup?) -> Unit,
    onResetFilter: () -> Unit,
    onRefresh: () -> Unit,
    onDetectLocation: () -> Unit,
    onOpenActivity: (String) -> Unit,
    onToggleSave: (String) -> Unit,
    onOpenCreate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showFilterSheet by remember { mutableStateOf(false) }
    var showCitySheet by remember { mutableStateOf(false) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onDetectLocation()
    }

    val filter = state.discoverFilter
    var draft by remember { mutableStateOf(filter) }
    val contextForMap = androidx.compose.ui.platform.LocalContext.current
    val history = remember(state.currentUser.id) { androidx.compose.runtime.mutableStateListOf<String>() }
    val count = listOf(filter.group != null || filter.category != null, filter.maxBudgetPkr != null,
        filter.skillLevel != null, filter.dateFilter != "Any Date", filter.environmentType != pk.outsy.app.domain.model.EnvironmentType.EITHER,
        !pk.outsy.app.domain.search.PlaceSearch.unrestricted(filter.city)).count { it }
    var order by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("Soonest") }
    val listings = state.filteredDiscoverActivities
    val filtered = when (order) {
        "Lowest cost" -> listings.sortedBy { it.estimatedCostPkr }
        "Most joined" -> listings.sortedByDescending { it.currentParticipants }
        else -> listings.sortedBy {
            val plans = pk.outsy.app.domain.recommendation.FreeTimePlans
            plans.start(plans.eventDay(it), it.time) ?: Long.MAX_VALUE
        }
    }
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
                    text = "Discover", modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .weight(1f, fill = false).testTag("discover_city_selector")
                        .clickable { draft = filter; showCitySheet = true }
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
                            text = filter.city, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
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
                    onValueChange = { q ->
                        onUpdateFilter { current ->
                            current.copy(query = q)
                        }
                    },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = {
                        val term = filter.query.trim()
                        if (term.isNotEmpty()) {
                            history.remove(term)
                            history.add(0, term)
                            if (history.size > 5) history.removeAt(history.lastIndex)
                        }
                        defaultKeyboardAction(androidx.compose.ui.text.input.ImeAction.Search)
                    }),
                    placeholder = { Text("Search activities, hosts or places") },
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
                        .clickable { draft = filter; showFilterSheet = true }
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
                        leadingIcon = {
                            androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(
                                pk.outsy.app.ui.components.drawableForCategory(cat)), null, Modifier.size(23.dp))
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
            modifier = Modifier.testTag("discover_list").fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (history.isNotEmpty() && filter.query.isBlank()) item {
                LazyRow {
                    item { TextButton(onClick = { history.clear() }) { Text("Clear recent") } }
                    items(history.toList()) { term ->
                        TextButton(onClick = { onUpdateFilter { it.copy(query = term) } }) { Text(term) }
                    }
                }
            }
            if (state.session.isDemoSession || !state.isAppwriteConfigured) {
                item { DemoModeBanner() }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (filtered.size == 1) "1 activity · $count filters" else "${filtered.size} activities · $count filters", modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!state.session.isDemoSession) {
                        TextButton(onClick = onRefresh, enabled = !state.isLoading) {
                            Text(if (state.isLoading) "Loading…" else "Refresh")
                        }
                    }
                    if (filter != DiscoverFilter()) {
                        TextButton(onClick = onResetFilter) {
                            Text("Reset")
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("Soonest", "Lowest cost", "Most joined")) { label ->
                        FilterChip(order == label, { order = label }, { Text(label) })
                    }
                    items(listOf("Today", "Tomorrow", "Weekend")) { day ->
                        FilterChip(filter.dateFilter == day, {
                            onUpdateFilter { it.copy(dateFilter = if (it.dateFilter == day) "Any Date" else day) }
                        }, { Text(day) })
                    }
                    item {
                        FilterChip(filter.maxBudgetPkr == 0, {
                            onUpdateFilter { it.copy(maxBudgetPkr = if (it.maxBudgetPkr == 0) null else 0) }
                        }, { Text("Free") })
                    }
                }
            }
            if (filtered.isEmpty() && state.isLoading) { item { Text("Checking listings…") } } else if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.ExploreOff,
                        title = "No matching activities yet",
                        subtitle = "No activities match this search and your current filters. Try another keyword, check the selected city, or reset filters.",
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
                TextButton(onClick = {
                    val place = android.net.Uri.encode(activity.venue + ", " + activity.city + ", Pakistan")
                    runCatching { contextForMap.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("geo:0,0?q=$place"))) }
                        .onFailure { android.widget.Toast.makeText(contextForMap, "No map app available", android.widget.Toast.LENGTH_SHORT).show() }
                }) { Text("Open venue in Maps") }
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
                    .imePadding().verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Where do you want to look?", style = MaterialTheme.typography.headlineSmall)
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
                    Text("Use my location for this search")
                }
                pk.outsy.app.ui.components.PlaceField(state, draft.city, "discover_city_input") { city ->
                    draft = draft.let { it.copy(city = city.ifBlank { "All Cities" }) }
                }
                TextButton(onClick = { onUpdateFilter { draft }; showCitySheet = false }) {
                    Text("Apply location") 
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showFilterSheet) {
        val dateOptions = listOf("Any Date", "Today", "Tomorrow", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
        val budgetOptions = listOf(null to "Any", 0 to "Free", 300 to "≤ 300 PKR", 500 to "≤ 500 PKR", 1000 to "≤ 1000 PKR")

        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding().verticalScroll(rememberScrollState())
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
                            selected = draft.dateFilter == option,
                            onClick = { draft = draft.let { it.copy(dateFilter = option) } },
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
                            selected = draft.maxBudgetPkr == budget,
                            onClick = { draft = draft.let { it.copy(maxBudgetPkr = budget) } },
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
                            selected = draft.skillLevel == level,
                            onClick = {
                                draft = draft.let {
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
                            selected = draft.environmentType == env,
                            onClick = { draft = draft.let { it.copy(environmentType = env) } },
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
                        onClick = { onUpdateFilter { draft }; showFilterSheet = false },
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
