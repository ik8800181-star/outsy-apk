package pk.outsy.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import pk.outsy.app.R
import pk.outsy.app.domain.model.SocialPreference
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextButton
import pk.outsy.app.ui.theme.OutsyNavy
import pk.outsy.app.ui.theme.OutsyLime
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import pk.outsy.app.data.local.CoachHistory
import pk.outsy.app.domain.quest.*
import pk.outsy.app.ui.viewmodel.OutsyUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FreeTimeCoachContent(state: OutsyUiState, quick: Boolean = false) {
    val context = LocalContext.current
    val history = remember(context, state.session.currentUserId, state.session.isDemoSession) {
        CoachHistory(context, state.session.currentUserId, state.session.isDemoSession)
    }
    val resultFlow = remember(history) {
        history.progress.map { Result.success(it) }.catch { emit(Result.failure(it)) }
    }
    val result by resultFlow.collectAsState(initial = null)
    val progress = result?.getOrNull()
    val records = progress?.records.orEmpty()
    var day by remember { mutableStateOf(CoachHistory.today()) }
    LaunchedEffect(history) {
        while (true) {
            kotlinx.coroutines.delay(30_000)
            day = CoachHistory.today()
        }
    }
    val completed = CoachHistory.completedOn(records, day)
    val scope = rememberCoroutineScope()
    val initialMinutes = state.imFreeQuery.availableMinutes
    val query = state.imFreeQuery
    val solo = query.socialPreference == SocialPreference.SOLO
    var minutes by rememberSaveable(initialMinutes) { mutableStateOf(listOf(5, 10, 15, 30, 60, 120, 180, 240, 480).minBy { kotlin.math.abs(it - initialMinutes) }) }
    var focus by rememberSaveable(solo) { mutableStateOf(CoachFocus.ANY.name) }
    var energy by rememberSaveable(query.energyLevel) { mutableStateOf(
        CoachEnergy.entries.firstOrNull { it.name == state.imFreeQuery.energyLevel.name }?.name ?: CoachEnergy.MEDIUM.name
    ) }
    var place by rememberSaveable(query.environmentType) { mutableStateOf(
        CoachPlace.entries.firstOrNull { it.name == state.imFreeQuery.environmentType.name }?.name ?: CoachPlace.ANY.name
    ) }
    val request = CoachRequest(if (quick) initialMinutes else minutes, CoachFocus.valueOf(focus), CoachEnergy.valueOf(energy), CoachPlace.valueOf(place),
        query.selectedInterests.ifEmpty { state.currentUser.interests.toSet() }, solo)
    var busy by remember(history) { mutableStateOf(false) }
    var error by remember(history) { mutableStateOf<String?>(null) }
    var filters by rememberSaveable { mutableStateOf(false) }
    if (!quick) {
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = OutsyNavy)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Outsy score", color = OutsyLime, style = MaterialTheme.typography.labelLarge)
                Text(progress?.let { "${it.total} points" } ?: "—", color = Color.White,
                    style = MaterialTheme.typography.headlineMedium, modifier = Modifier.testTag("coach_score"))
                if (progress != null) {
                    val badge = when {
                        progress.total >= 500 -> "Trailblazer"
                        progress.total >= 100 -> "Explorer"
                        progress.total > 0 -> "First steps"
                        else -> null
                    }
                    if (badge != null) Text("Badge · $badge", color = OutsyLime)
                    val week = remember(day) { CoachHistory.recentDays() }
                    Text("${CoachHistory.points(records, listOf(day))} today   •   " +
                        "${CoachHistory.points(records, week)} in 7 days", color = Color.White)
                    if (completed.isNotEmpty()) {
                        Text(FreeTimeCoach.tasks.filter { it.id in completed }
                            .joinToString("  ·  ") { it.title + " +" + it.points }, color = OutsyLime,
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text("Self-reported on this device. Earn points once per idea each day. Skill XP is separate.",
                    color = Color.White, style = MaterialTheme.typography.bodySmall)
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(5, 10, 15, 30, 60, 120, 180, 240, 480).forEach { n ->
                FilterChip(selected = minutes == n, onClick = { minutes = n },
                    label = { Text(if (n < 60) "$n min" else "${n / 60} hr") })
            }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CoachFocus.entries.filterNot { solo && it == CoachFocus.CONNECT }.forEach { option ->
            FilterChip(selected = focus == option.name, onClick = { focus = option.name },
                label = { Text(option.label) }, modifier = Modifier.testTag("focus_" + option.name))
        }
    }
    if (!quick) {
        TextButton(onClick = { filters = !filters }) {
            Text(CoachEnergy.valueOf(energy).label + " energy · " + CoachPlace.valueOf(place).label +
                if (filters) "  −" else "  Change")
        }
        if (filters) {
            Text("Your energy", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CoachEnergy.entries.forEach { option ->
                    FilterChip(selected = energy == option.name, onClick = { energy = option.name }, label = { Text(option.label) })
                }
            }
            Text("Where?", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CoachPlace.entries.forEach { option ->
                    FilterChip(selected = place == option.name, onClick = { place = option.name }, label = { Text(option.label) })
                }
            }
        }
    }
    if (result == null) {
        LinearProgressIndicator(Modifier.fillMaxWidth())
        return
    }
    if (progress == null) Text("Progress unavailable. You can still explore ideas.", color = MaterialTheme.colorScheme.error)
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    key(day, request, state.session.currentUserId, state.session.isDemoSession) {
        fun pick(offset: Int): String = FreeTimeCoach.recommend(request, completed, offset)
            .take(if (quick) 1 else 3).joinToString(",") { it.id }
        var variation by rememberSaveable { mutableIntStateOf(0) }
        var selection by rememberSaveable { mutableStateOf(pick(0)) }
        val plan = selection.split(",").mapNotNull { id -> FreeTimeCoach.tasks.find { it.id == id } }
        val next = if (plan.any { it.id in completed }) 0 else variation + 1
        val another = pick(next)
        val first = plan.firstOrNull()
        if (first == null) {
            Text("No new ideas fit. Choose more time or change your focus.")
        } else {
            val match = FreeTimeCoach.interestFor(first, request)
            val reason = if (match != null) "${first.focus.label} interest" else "${request.energy.label} energy"
            Text("$reason · ${plan.sumOf { it.minutes }} of ${request.minutes} min · Free",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            plan.forEach { task ->
                key(task.id) {
                    CoachTaskCard(task, task.id in completed, busy || progress == null) { steps ->
                        if (!busy) {
                            busy = true
                            error = null
                            scope.launch {
                                try {
                                    history.complete(task.id, steps, day)
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    day = CoachHistory.today()
                                    error = "Could not save progress. Try again."
                                } finally { busy = false }
                            }
                        }
                    }
                }
            }
        }
        OutlinedButton(
            onClick = { variation = next; selection = another },
            enabled = !busy && another.isNotEmpty() && another != selection,
            modifier = Modifier.fillMaxWidth().testTag("coach_generate")
        ) { Text(if (another.isEmpty() || another == selection) "No more matches" else "Surprise me") }
    }
}

@Composable
private fun CoachTaskCard(task: CoachTask, completed: Boolean, busy: Boolean, onComplete: (Set<Int>) -> Unit) {
    var checked by rememberSaveable(task.id) { mutableStateOf("") }
    val checkedIndices = checked.split(",").mapNotNull { it.toIntOrNull() }.toSet()
    var open by rememberSaveable(task.id) { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val picture = when (task.focus) {
                    CoachFocus.MOVE -> when (task.id) {
                        "pushups" -> R.drawable.activity_gym
                        "mobility" -> R.drawable.activity_yoga
                        "sports" -> R.drawable.activity_cricket
                        "walk-long" -> R.drawable.activity_city_exploration
                        else -> R.drawable.activity_running
                    }
                    CoachFocus.LEARN -> if (task.id == "code") R.drawable.activity_coding_meetups else R.drawable.activity_book_clubs
                    CoachFocus.CONNECT -> if (task.id == "plan-match") R.drawable.activity_badminton else R.drawable.activity_group_hangouts
                    CoachFocus.RESET -> if (task.id == "music") R.drawable.activity_music else R.drawable.activity_yoga
                    CoachFocus.CREATE -> if (task.id == "photo") R.drawable.activity_photography else R.drawable.activity_sketching
                    else -> R.drawable.activity_workshops
                }
                Image(painterResource(picture), null, Modifier.size(46.dp))
                Column(Modifier.weight(1f)) {
                    Text("${task.minutes} min  ·  +${task.points} points", style = MaterialTheme.typography.labelLarge)
                    Text(task.title, style = MaterialTheme.typography.titleMedium)
                }
            }
            if (completed) {
                Text("Completed today  ·  +${task.points} points", Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                return@Column
            }
            Text(task.benefit, style = MaterialTheme.typography.bodyMedium)
            if (!open) {
                Button(onClick = { open = true }, modifier = Modifier.fillMaxWidth().testTag("coach_start_" + task.id)) {
                    Text("Start activity")
                }
                return@Column
            }
            Text("${checkedIndices.size} of ${task.steps.size} steps")
            LinearProgressIndicator(progress = { checkedIndices.size.toFloat() / task.steps.size }, modifier = Modifier.fillMaxWidth())
            if (task.focus == CoachFocus.MOVE) {
                Text("Optional movement: choose a comfortable version, skip anything unsuitable, and stop if you feel pain or dizziness.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            task.steps.forEachIndexed { index, step ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("step_${task.id}_$index").toggleable(
                        value = completed || index in checkedIndices,
                        enabled = !completed && !busy,
                        role = Role.Checkbox,
                        onValueChange = { value ->
                            val updated = if (value) checkedIndices + index else checkedIndices - index
                            checked = updated.sorted().joinToString(",")
                        }
                    ).padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = completed || index in checkedIndices, onCheckedChange = null)
                    Text(step, Modifier.padding(start = 12.dp))
                }
            }
            Button(
                onClick = { onComplete(checkedIndices) }, enabled = !completed && !busy && checkedIndices.size == task.steps.size,
                modifier = Modifier.fillMaxWidth().testTag("coach_complete_" + task.id)
            ) { Text("Finish and earn ${task.points} points") }
        }
    }
}
