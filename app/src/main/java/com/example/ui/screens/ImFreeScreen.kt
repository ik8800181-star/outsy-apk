package com.example.ui.screens

import android.Manifest
import androidx.compose.runtime.*
import com.example.ui.components.OutsyActivityCard
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Roofing
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.DemoSeedData
import com.example.domain.model.ActivityCategory
import com.example.domain.model.EnergyLevel
import com.example.domain.model.EnvironmentType
import com.example.domain.model.ImFreeQuery
import com.example.domain.model.SocialPreference
import com.example.domain.recommendation.FreeTimePlans
import com.example.domain.recommendation.RuleBasedRecommendationEngine
import java.util.Calendar
import java.util.TimeZone
import com.example.ui.components.ActivityCoverImage
import com.example.ui.components.DemoBadge
import com.example.ui.components.InfoPill
import com.example.ui.theme.OutsyEmerald
import com.example.ui.theme.OutsyLime
import com.example.ui.theme.OutsyNavy
import com.example.ui.theme.OutsyNavyDeep
import com.example.ui.theme.OutsyNavyLight
import com.example.ui.viewmodel.OutsyUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImFreeScreen(
    state: OutsyUiState,
    onUpdateQuery: ((ImFreeQuery) -> ImFreeQuery) -> Unit,
    onGenerateRecommendations: () -> Unit,
    onNextRecommendation: () -> Unit,
    onTryActivity: (String) -> Unit,
    onSaveActivity: (String) -> Unit,
    onFindPeople: (ActivityCategory) -> Unit,
    onExploreSimilar: (ActivityCategory) -> Unit,
    onDetectLocation: () -> Unit,
    onOpenDayQuest: () -> Unit,
    modifier: Modifier = Modifier,
    onRefreshListings: () -> Unit = {}
) {
    val query = state.imFreeQuery
    var advanced by remember { mutableStateOf(false) }
    var term by remember { mutableStateOf("") }
    var clock by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(30_000)
            clock = System.currentTimeMillis()
            onGenerateRecommendations()
        }
    }
    val context = LocalContext.current
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) onDetectLocation()
    }
    androidx.compose.runtime.LaunchedEffect(Unit) { onRefreshListings() }
    androidx.compose.runtime.LaunchedEffect(state.activities, state.joinedActivityIds, state.blockedUserIds, state.session.currentUserId, query) {
        onGenerateRecommendations()
    }
    val activeRec = state.recommendations.getOrNull(state.activeRecommendationIndex)?.takeIf {
        it.activity.isDemo == state.session.isDemoSession && it.activity.hostId !in state.blockedUserIds &&
            !it.activity.isCancelled
    }

    val timeOptions = listOf(5 to "5 min", 10 to "10 min", 15 to "15 min", 30 to "30 min", 60 to "1 hr", 90 to "90 min", 120 to "2 hrs", 180 to "3 hrs", 240 to "Half day (4h)", 480 to "Full day (8h)")
    val budgetOptions = listOf(Int.MAX_VALUE to "Any budget", 0 to "Free", 300 to "300 PKR", 500 to "500 PKR", 1500 to "1500 PKR")
    val matches = state.recommendations.filter { com.example.domain.search.ActivitySearch.matches(it.activity, term) }
    val otherEvents = RuleBasedRecommendationEngine().otherListedEvents(
        query, state.visibleActivities.filter { com.example.domain.search.ActivitySearch.matches(it, term) }, state.recommendations.map { it.activity.id }.toSet()
    )
    val interestChoices = ActivityCategory.entries.map { it.displayName }

    val plannerList = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(Unit) { plannerList.scrollToItem(0) }
    LazyColumn(
        state = plannerList,
        modifier = modifier
            .fillMaxSize()
            .testTag("im_free_list")
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Text("I’m free", style = MaterialTheme.typography.headlineMedium) }
        // Question Inputs Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("When are you free?", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = query.startAtEpochMs == null,
                            onClick = { onUpdateQuery { it.copy(startAtEpochMs = null) } },
                            label = { Text("Right now") }
                        )
                        FilterChip(
                            selected = query.startAtEpochMs != null,
                            onClick = {
                                val calendar = Calendar.getInstance(TimeZone.getTimeZone("Asia/Karachi"))
                                calendar.timeInMillis = query.startAtEpochMs ?: System.currentTimeMillis()
                                android.app.DatePickerDialog(context, { _, year, month, day ->
                                    android.app.TimePickerDialog(context, { _, hour, minute ->
                                        calendar.set(year, month, day, hour, minute, 0)
                                        calendar.set(Calendar.MILLISECOND, 0)
                                        onUpdateQuery { it.copy(startAtEpochMs = calendar.timeInMillis) }
                                    }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), false).show()
                                }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH))
                                    .apply { datePicker.minDate = System.currentTimeMillis() }.show()
                            },
                            label = { Text("Choose date & time") },
                            modifier = Modifier.testTag("im_free_choose_time")
                        )
                    }
                    val windowStart = query.startAtEpochMs ?: clock
                    Text(
                        "${FreeTimePlans.formatWindow(windowStart)} – ${FreeTimePlans.formatWindow(windowStart + query.availableMinutes * 60_000L)} (PKT)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    if (query.startAtEpochMs?.let { it + query.availableMinutes * 60_000L <= System.currentTimeMillis() } == true) {
                        Text("That free-time window has ended. Choose a new time.", color = MaterialTheme.colorScheme.error)
                    }
                    Text("How long are you free?", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        timeOptions.forEach { (mins, label) ->
                            FilterChip(
                                selected = query.availableMinutes == mins,
                                onClick = {
                                    onUpdateQuery { it.copy(availableMinutes = mins) }
                                    onGenerateRecommendations()
                                },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = OutsyLime,
                                    selectedLabelColor = OutsyNavyDeep
                                )
                            )
                        }
                    }

                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Find an event", style = MaterialTheme.typography.titleLarge)
                    com.example.ui.components.PlaceField(state, query.city, "im_free_city_input") { place ->
                        onUpdateQuery { it.copy(city = place) }
                        onGenerateRecommendations()
                    }
                    OutlinedButton(
                        onClick = {
                            val fineGranted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            val coarseGranted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (fineGranted || coarseGranted) {
                                onDetectLocation()
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Explore, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Use my location for this search")
                    }
                    OutlinedButton(onClick = { advanced = !advanced }) {
                        Text(if (advanced) "Hide preferences" else "Budget, energy & group preferences")
                    }
                    if (advanced) {
                    Text("Travel each way · your estimate")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 10, 15, 30, 45, 60).forEach { mins ->
                            FilterChip(selected = query.travelMinutes == mins, onClick = { onUpdateQuery { it.copy(travelMinutes = mins) } },
                                label = { Text(if (mins == 0) "Ignore" else "$mins min") })
                        }
                    }
                    Text("Maximum budget", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        budgetOptions.forEach { (budget, label) ->
                            FilterChip(
                                selected = query.maxBudgetPkr == budget,
                                onClick = {
                                    onUpdateQuery { it.copy(maxBudgetPkr = budget) }
                                    onGenerateRecommendations()
                                },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = OutsyLime,
                                    selectedLabelColor = OutsyNavyDeep
                                )
                            )
                        }
                    }

                    Text("Energy level (optional)", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !query.matchEnergy,
                            onClick = { onUpdateQuery { it.copy(matchEnergy = false) } },
                            label = { Text("Any") }
                        )
                        EnergyLevel.entries.forEach { energy ->
                            FilterChip(
                                selected = query.matchEnergy && query.energyLevel == energy,
                                onClick = {
                                    onUpdateQuery { it.copy(energyLevel = energy, matchEnergy = true) }
                                    onGenerateRecommendations()
                                },
                                label = { Text(energy.label) }
                            )
                        }
                    }

                    Text("Go solo or with others?", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SocialPreference.entries.forEach { pref ->
                            FilterChip(
                                selected = query.socialPreference == pref,
                                onClick = {
                                    onUpdateQuery { it.copy(socialPreference = pref) }
                                    onGenerateRecommendations()
                                },
                                label = { Text(pref.label) }
                            )
                        }
                    }

                    Text("Indoor or outdoor?", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EnvironmentType.entries.forEach { env ->
                            FilterChip(
                                selected = query.environmentType == env,
                                onClick = {
                                    onUpdateQuery { it.copy(environmentType = env) }
                                    onGenerateRecommendations()
                                },
                                label = { Text(env.label) }
                            )
                        }
                    }

                    }
                    OutlinedTextField(value = term, onValueChange = { term = it },
                        label = { Text("What are you in the mood for?") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("planner_search"))
                    if (query.selectedInterests.isNotEmpty()) Text(query.selectedInterests.joinToString())
                    androidx.compose.material3.TextButton(onClick = {
                        term = ""
                        onUpdateQuery { ImFreeQuery.eventSearchDefaults().copy(availableMinutes = it.availableMinutes, startAtEpochMs = it.startAtEpochMs) }
                    }) { Text("Clear filters") }
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(interestChoices.size) { index ->
                            val interest = interestChoices[index]
                            val selected = interest in query.selectedInterests
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onUpdateQuery {
                                        val next = if (selected) it.selectedInterests - interest
                                        else it.selectedInterests + interest
                                        it.copy(selectedInterests = next)
                                    }
                                    onGenerateRecommendations()
                                },
                                leadingIcon = { androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.example.ui.components.drawableForCategory(ActivityCategory.fromName(interest))), null, Modifier.size(22.dp)) },
                                label = { Text(interest) }
                            )
                        }
                    }

                    Button(
                        onClick = { onGenerateRecommendations(); onRefreshListings() },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OutsyNavy,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("im_free_generate_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = OutsyLime)
                        Spacer(Modifier.size(8.dp))
                        Text("Find activities", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Recommendation Result Card
        if (matches.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("im_free_no_results"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(if (state.isLoading) "Checking listings…" else "No events fit this free-time window", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "An event must start and finish within your chosen time. Try a later start, a longer break, or clear optional filters. Related upcoming events are listed below when available.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        } else {
            item { Text("${matches.size} matching activities", style = MaterialTheme.typography.titleLarge) }
            items(matches.size) { index ->
                val activity = matches[index].activity
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (activity.isDemo) "Sample · schedule illustrative" else "Fits your time and budget · ${query.travelMinutes} min travel each way", style = MaterialTheme.typography.bodySmall)
                    if (activity.hostId == state.currentUser.id) Text("You’re hosting")
                    OutsyActivityCard(activity = activity, isSaved = activity.id in state.savedActivityIds,
                        isJoined = activity.id in state.joinedActivityIds && activity.hostId != state.currentUser.id,
                        onCardClick = { onTryActivity(activity.id) }, onSaveClick = { onSaveActivity(activity.id) },
                        modifier = Modifier.testTag(if (index == 0) "im_free_result_card" else "planner_${activity.id}"))
                    androidx.compose.material3.TextButton(onClick = { onExploreSimilar(activity.category) }) { Text("Explore similar") }
                }
            }
        }

        if (otherEvents.isNotEmpty()) {
            item {
                Text("Other upcoming events", style = MaterialTheme.typography.titleLarge)
                Text("These listings do not fit all your selected filters or time. Check their schedule and availability.", style = MaterialTheme.typography.bodySmall)
            }
            items(otherEvents.size) { index ->
                val event = otherEvents[index]
                Card(onClick = { onTryActivity(event.id) }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        ActivityCoverImage(event.imageUrl, event.category, event.title, Modifier.size(76.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(FreeTimePlans.mismatch(event, query, clock), color = MaterialTheme.colorScheme.primary)
                            Text(event.title, style = MaterialTheme.typography.titleMedium)
                            Text("${event.date} · ${event.time} · ${event.durationLabel}", style = MaterialTheme.typography.bodySmall)
                            Text("${event.city} · ${event.costLabel} · ${if (event.spotsLeft == 0) "Full" else "${event.spotsLeft} spots"}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        item {
            Column(Modifier.fillMaxWidth().testTag("im_free_dayquest_card"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Try this now", style = MaterialTheme.typography.titleLarge)
                Text("Personal idea · Self-reported, once a day", style = MaterialTheme.typography.bodySmall)
                androidx.compose.runtime.key(state.session.currentUserId, state.session.isDemoSession) {
                    FreeTimeCoachContent(state, quick = true)
                }
                OutlinedButton(onClick = onOpenDayQuest, modifier = Modifier.fillMaxWidth().testTag("im_free_start_dayquest")) {
                    Text("My score & full plan")
                }
            }
        }
        item {
            val ideas = com.example.domain.recommendation.FreeTimePlans.ideas(query)
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Make your own plan", style = MaterialTheme.typography.titleLarge)
                    Text("Ideas only — not listed events, bookings, or confirmed venues. Use what you already have; check any local costs yourself.", style = MaterialTheme.typography.bodySmall)
                    if (ideas.isEmpty()) Text("Try a longer time window.")
                    ideas.forEach { idea ->
                        Text(idea.title, style = MaterialTheme.typography.titleMedium)
                        Text("${idea.minutes} min · ${idea.steps}", style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(onClick = { onFindPeople(idea.category) }) { Text("Find related activities") }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}
