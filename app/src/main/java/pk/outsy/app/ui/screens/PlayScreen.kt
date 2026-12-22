package pk.outsy.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pk.outsy.app.domain.model.*
import pk.outsy.app.domain.recommendation.FreeTimePlans
import pk.outsy.app.domain.recommendation.GroupBreak
import pk.outsy.app.domain.search.PlaceSearch
import pk.outsy.app.ui.viewmodel.OutsyUiState
import java.util.Locale

@Composable
fun PlayScreen(state: OutsyUiState, open: (String) -> Unit, host: () -> Unit, plan: (ImFreeQuery) -> Unit) {
    var place by rememberSaveable { mutableStateOf(state.currentUser.city) }
    var sport by rememberSaveable { mutableStateOf("") }
    var windows by rememberSaveable { mutableStateOf("") }
    var nextDay by rememberSaveable { mutableStateOf(false) }
    var total by rememberSaveable { mutableStateOf("") }
    var people by rememberSaveable { mutableStateOf("") }
    val games = state.visibleActivities.filter {
        it.category.group == ActivityGroup.SPORTS_FITNESS && !it.isCancelled &&
            it.spotsLeft > 0 && !FreeTimePlans.past(it) &&
            PlaceSearch.matches(it.city, it.venue, place) &&
            listOf(it.title, it.category.displayName, it.description).any { field -> field.contains(sport.trim(), true) }
    }.sortedBy { FreeTimePlans.start(FreeTimePlans.eventDay(it), it.time) ?: Long.MAX_VALUE }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Play", style = MaterialTheme.typography.headlineLarge)
            Text("Find players, share kit or host a game.")
            Button(onClick = host, modifier = Modifier.fillMaxWidth()) { Text("Host an activity") }
            if (state.session.isDemoSession) Text("Demo games · sample schedules")
        }
        item {
            OutlinedTextField(place, { place = it }, label = { Text("City or venue") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(sport, { sport = it }, label = { Text("Sport or equipment") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        item {
            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Free Together", style = MaterialTheme.typography.titleLarge)
                    Text("Enter one time range per person in Pakistan time. These times stay on this device.")
                    OutlinedTextField(windows, { windows = it.take(500) }, minLines = 2,
                        label = { Text("Availability · 24-hour clock") }, placeholder = { Text("16:00-20:00\n17:00-19:00\n15:00-18:00") })
                    Row {
                        FilterChip(!nextDay, { nextDay = false }, { Text("Today") })
                        Spacer(Modifier.width(8.dp))
                        FilterChip(nextDay, { nextDay = true }, { Text("Tomorrow") })
                    }
                    val slot = GroupBreak.common(windows)
                    if (slot != null) {
                        val time = String.format(Locale.US, "%02d:%02d", slot.start / 60, slot.start % 60)
                        val start = FreeTimePlans.start(FreeTimePlans.day(if (nextDay) 1 else 0), time)
                        if (start != null) {
                            val end = start + slot.minutes * 60000L
                            Text("$time · ${slot.minutes} min together")
                            if (end <= System.currentTimeMillis()) Text("This break has ended. Try tomorrow.")
                            else Button(onClick = { plan(ImFreeQuery.eventSearchDefaults().copy(
                                city = place, availableMinutes = slot.minutes, startAtEpochMs = start,
                                socialPreference = SocialPreference.SOCIAL)) }) { Text("Find activities for this break") }
                        }
                    } else if (windows.isNotBlank()) Text("Enter at least two overlapping ranges, e.g. 16:00-18:00.")
                }
            }
        }
        item {
            Text("Split a venue cost", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(total, { total = it.filter(Char::isDigit).take(7) }, label = { Text("Total PKR") }, modifier = Modifier.weight(1f))
                OutlinedTextField(people, { people = it.filter(Char::isDigit).take(3) }, label = { Text("Players") }, modifier = Modifier.weight(1f))
            }
            val n = people.toIntOrNull() ?: 0
            val cost = total.toIntOrNull()
            if (n > 0 && cost != null) Text(String.format(Locale.US, "PKR %.2f per player", cost.toDouble() / n))
        }
        item { Text(if (games.isEmpty()) "No open games here. Try another city or host one." else "Open games · ${games.size}") }
        items(games, key = { it.id }) { game ->
            Card(onClick = { open(game.id) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(game.title, style = MaterialTheme.typography.titleMedium)
                    Text("${game.date} · ${game.time} · ${game.city}")
                    Text("${game.spotsLeft} open · ${game.costLabel}")
                    game.description.lines().filter { it.startsWith("Kit ") }.forEach { Text(it) }
                }
            }
        }
    }
}
