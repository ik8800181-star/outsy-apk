package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import com.example.data.local.CoachHistory
import com.example.domain.quest.*
import com.example.ui.viewmodel.OutsyUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FreeTimeCoachContent(state: OutsyUiState) {
    val context = LocalContext.current
    val history = remember(context, state.session.currentUserId, state.session.isDemoSession) {
        CoachHistory(context, state.session.currentUserId, state.session.isDemoSession)
    }
    val resultFlow = remember(history) {
        history.records.map { Result.success(it) }.catch { emit(Result.failure(it)) }
    }
    val result by resultFlow.collectAsState(initial = null)
    val records = result?.getOrNull().orEmpty()
    val day = CoachHistory.today()
    val completed = CoachHistory.completedOn(records, day)
    val scope = rememberCoroutineScope()
    val initialMinutes = state.imFreeQuery.availableMinutes
    var minutes by rememberSaveable { mutableStateOf(listOf(5, 10, 15, 30, 60, 120, 240, 480).minBy { kotlin.math.abs(it - initialMinutes) }) }
    var focus by rememberSaveable { mutableStateOf(CoachFocus.ANY.name) }
    var energy by rememberSaveable { mutableStateOf(
        CoachEnergy.entries.firstOrNull { it.name == state.imFreeQuery.energyLevel.name }?.name ?: CoachEnergy.MEDIUM.name
    ) }
    var place by rememberSaveable { mutableStateOf(
        CoachPlace.entries.firstOrNull { it.name == state.imFreeQuery.environmentType.name }?.name ?: CoachPlace.ANY.name
    ) }
    val request = CoachRequest(minutes, CoachFocus.valueOf(focus), CoachEnergy.valueOf(energy), CoachPlace.valueOf(place))
    var variation by remember(request, history) { mutableIntStateOf(0) }
    var plan by remember(request, history) { mutableStateOf<List<CoachTask>?>(null) }
    var pending by remember(history) { mutableStateOf<String?>(null) }
    var error by remember(history) { mutableStateOf<String?>(null) }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Make your next free moment count", style = MaterialTheme.typography.titleLarge)
            Text("Choose a little time and how you feel. Get practical things you can do right now, even without an event nearby.")
            Text(completed.size.toString() + " tasks completed today", style = MaterialTheme.typography.titleMedium)
            Text("Progress is self-reported and saved on this device.", style = MaterialTheme.typography.bodySmall)
        }
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("How much time do you have?", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 15, 30, 60, 120, 240, 480).forEach { option ->
                    FilterChip(selected = minutes == option, onClick = { minutes = option },
                        label = { Text(if (option < 60) option.toString() + " min" else (option / 60).toString() + " hr") })
                }
            }
            Text("What feels right?", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CoachFocus.entries.forEach { option ->
                    FilterChip(selected = focus == option.name, onClick = { focus = option.name }, label = { Text(option.label) })
                }
            }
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
            Button(
                onClick = {
                    variation = 0
                    plan = FreeTimeCoach.recommend(request, completed)
                },
                enabled = result != null,
                modifier = Modifier.fillMaxWidth().testTag("coach_generate")
            ) { Text("Make my plan") }
            OutlinedButton(
                onClick = {
                    variation++
                    plan = FreeTimeCoach.recommend(request, completed, variation)
                },
                enabled = result != null,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Surprise me") }
        }
    }
    if (result?.isFailure == true) {
        Text("Could not read your saved progress. You can still explore ideas, but completion is unavailable.", color = MaterialTheme.colorScheme.error)
    }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    val proposed = plan
    if (proposed != null) {
        if (proposed.isEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("No new tasks fit these choices", style = MaterialTheme.typography.titleMedium)
                    Text("Try another focus, a little more time, or a different place. Tasks you completed today are excluded.")
                }
            }
        } else {
            Text("Your suggested plan", style = MaterialTheme.typography.titleLarge)
            Text(proposed.sumOf { it.minutes }.toString() + " min total · free personal ideas, not scheduled events",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            proposed.forEach { task ->
                key(task.id) {
                    CoachTaskCard(task, task.id in completed, pending != null || result?.isSuccess != true) {
                        pending = task.id
                        error = null
                        scope.launch {
                            try {
                                history.complete(task.id)
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                error = "Could not save completion. Please try again."
                            } finally {
                                pending = null
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoachTaskCard(task: CoachTask, completed: Boolean, busy: Boolean, onComplete: () -> Unit) {
    var checked by rememberSaveable(task.id) { mutableStateOf("") }
    val checkedIndices = checked.split(",").mapNotNull { it.toIntOrNull() }.toSet()
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(task.focus.label + " · " + task.minutes + " min", style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary)
            Text(task.title, style = MaterialTheme.typography.titleLarge)
            Text(task.benefit, style = MaterialTheme.typography.bodyMedium)
            if (task.focus == CoachFocus.MOVE) {
                Text("Optional movement: choose a comfortable version, skip anything unsuitable, and stop if you feel pain or dizziness.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            task.steps.forEachIndexed { index, step ->
                Row(
                    Modifier.fillMaxWidth().toggleable(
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
                onClick = onComplete, enabled = !completed && !busy && checkedIndices.size == task.steps.size,
                modifier = Modifier.fillMaxWidth().testTag("coach_complete_" + task.id)
            ) { Text(if (completed) "Completed today" else "Mark complete") }
        }
    }
}
