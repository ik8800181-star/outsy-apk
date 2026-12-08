package com.example.ui.screens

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    modifier: Modifier = Modifier
) {
    val query = state.imFreeQuery
    val activeRec = state.recommendations.getOrNull(state.activeRecommendationIndex)

    val timeOptions = listOf(30 to "30 min", 60 to "1 hr", 120 to "2 hrs", 180 to "3+ hrs")
    val budgetOptions = listOf(0 to "Free", 300 to "300 PKR", 500 to "500 PKR", 1500 to "1500+ PKR")
    val interestChoices = DemoSeedData.availableInterests.take(10)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(listOf(OutsyNavyDeep, OutsyNavy, OutsyNavyLight)),
                        RoundedCornerShape(24.dp)
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = OutsyLime,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "I'M FREE PLANNER",
                            style = MaterialTheme.typography.labelLarge,
                            color = OutsyLime,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Turn spare hours into real plans",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Rule-based smart matcher tailored to your time, budget, energy, and mood.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
            }
        }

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
                    Text("1. How much free time do you have?", style = MaterialTheme.typography.titleSmall)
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

                    Text("2. Available budget?", style = MaterialTheme.typography.titleSmall)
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

                    Text("3. Current energy level?", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EnergyLevel.entries.forEach { energy ->
                            FilterChip(
                                selected = query.energyLevel == energy,
                                onClick = {
                                    onUpdateQuery { it.copy(energyLevel = energy) }
                                    onGenerateRecommendations()
                                },
                                label = { Text(energy.label) }
                            )
                        }
                    }

                    Text("4. Go solo or with others?", style = MaterialTheme.typography.titleSmall)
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

                    Text("5. Indoor or outdoor?", style = MaterialTheme.typography.titleSmall)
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

                    Text("6. Pick interests (optional)", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        interestChoices.forEach { interest ->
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
                                label = { Text(interest) }
                            )
                        }
                    }

                    Text("7. City or location", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DemoSeedData.supportedCities.filter { it != "All Cities" }.forEach { city ->
                            FilterChip(
                                selected = query.city.equals(city, true),
                                onClick = {
                                    onUpdateQuery { it.copy(city = city) }
                                    onGenerateRecommendations()
                                },
                                label = { Text(city) }
                            )
                        }
                    }

                    Button(
                        onClick = onGenerateRecommendations,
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
                        Text("Find My Best Match", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Personal fallback: turn a free-text mood into a practical, low-friction idea.
        item {
            var feeling by remember { mutableStateOf("") }
            var fallbackTitle by remember { mutableStateOf<String?>(null) }
            var fallbackDescription by remember { mutableStateOf<String?>(null) }

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Nothing nearby catching your eye?", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Tell Outsy how you feel. It can suggest a simple plan even when there are no meetups to join.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = feeling,
                        onValueChange = { feeling = it },
                        modifier = Modifier.fillMaxWidth().testTag("im_free_feeling_input"),
                        label = { Text("I'm bored, tired, want to move...") },
                        placeholder = { Text("Tell us what you're in the mood for") },
                        minLines = 2,
                        maxLines = 3
                    )
                    Button(
                        onClick = {
                            val text = feeling.lowercase()
                            val suggestion = when {
                                listOf("tired", "low energy", "relax", "calm", "stress").any { it in text } ->
                                    "Take a 10-minute reset"
                                listOf("run", "exercise", "fitness", "energy", "active").any { it in text } ->
                                    "Try a gentle 15-minute walk or jog"
                                listOf("movie", "film", "watch").any { it in text } ->
                                    "Have a movie night"
                                listOf("friend", "people", "social", "lonely").any { it in text } ->
                                    "Invite a friend for a short catch-up"
                                listOf("learn", "creative", "make", "build").any { it in text } ->
                                    "Try a 20-minute creative challenge"
                                else -> "Try the 20-minute neighbourhood explorer"
                            }
                            val detail = when (suggestion) {
                                "Take a 10-minute reset" -> "Put your phone aside, drink some water, stretch gently, and take a few slow breaths."
                                "Try a gentle 15-minute walk or jog" -> "Choose a familiar, well-lit route, go at a comfortable pace, and turn back whenever you want."
                                "Have a movie night" -> "Pick a film you have been meaning to watch, make a snack, and enjoy a proper break."
                                "Invite a friend for a short catch-up" -> "Send one friend a message and suggest a call, tea, or a relaxed walk somewhere public."
                                "Try a 20-minute creative challenge" -> "Draw, write, cook, photograph, or build something small. The goal is to start, not make it perfect."
                                else -> "Walk a familiar route, notice five things you have never paid attention to, and return in 20 minutes."
                            }
                            fallbackTitle = suggestion
                            fallbackDescription = detail
                        },
                        enabled = feeling.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Suggest something for me")
                    }
                    if (fallbackTitle != null && fallbackDescription != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Your next small plan", style = MaterialTheme.typography.labelLarge)
                                Text(fallbackTitle!!, style = MaterialTheme.typography.titleMedium)
                                Text(fallbackDescription!!, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "A flexible idea from Outsy — adapt it to your comfort, time, and surroundings.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recommendation Result Card
        if (activeRec != null) {
            val activity = activeRec.activity
            val isSaved = activity.id in state.savedActivityIds

            item {
                Text(
                    text = "Top Suggestion (${state.activeRecommendationIndex + 1} of ${state.recommendations.size})",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("im_free_result_card"),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, OutsyLime),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                        ) {
                            ActivityCoverImage(
                                imageUrl = activity.imageUrl,
                                category = activity.category,
                                contentDescription = activity.title,
                                modifier = Modifier.fillMaxSize()
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(shape = RoundedCornerShape(10.dp), color = OutsyLime) {
                                    Text(
                                        text = "${activeRec.matchScore}% Match",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = OutsyNavyDeep,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                if (activity.isDemo || activeRec.isIdeaFallback) {
                                    DemoBadge()
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = activity.title,
                                style = MaterialTheme.typography.headlineSmall
                            )

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "Why this fits: ${activeRec.reason}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }

                            Text(
                                text = activity.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                InfoPill(text = activity.durationLabel, icon = Icons.Filled.Schedule)
                                InfoPill(
                                    text = activity.costLabel,
                                    icon = Icons.Filled.Payments,
                                    containerColor = OutsyEmerald.copy(alpha = 0.14f),
                                    contentColor = OutsyEmerald
                                )
                                InfoPill(
                                    text = "${activity.energyLevel.label} Energy",
                                    icon = Icons.Filled.BatteryChargingFull
                                )
                                InfoPill(
                                    text = if (activity.isOutdoor) "Outdoor" else "Indoor",
                                    icon = if (activity.isOutdoor) Icons.Rounded.Park else Icons.Rounded.Roofing
                                )
                                InfoPill(
                                    text = if (activity.isSoloFriendly) "Solo Friendly" else "Social Meetup",
                                    icon = Icons.Filled.Groups
                                )
                            }

                            // 5 Required Actions
                            Button(
                                onClick = { onTryActivity(activity.id) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OutsyLime,
                                    contentColor = OutsyNavyDeep
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("im_free_try_button")
                            ) {
                                Text("Try This Activity", fontWeight = FontWeight.Bold)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onSaveActivity(activity.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.size(4.dp))
                                    Text(if (isSaved) "Saved" else "Save")
                                }
                                OutlinedButton(
                                    onClick = { onFindPeople(activity.category) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Groups,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.size(4.dp))
                                    Text("Find People")
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onNextRecommendation,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("im_free_another_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.size(4.dp))
                                    Text("Show Another")
                                }
                                OutlinedButton(
                                    onClick = { onExploreSimilar(activity.category) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Explore,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.size(4.dp))
                                    Text("Similar")
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
