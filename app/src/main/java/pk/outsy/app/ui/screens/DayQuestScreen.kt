package pk.outsy.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.key
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pk.outsy.app.domain.quest.DayQuest
import pk.outsy.app.domain.quest.DayQuestCatalog
import pk.outsy.app.ui.viewmodel.OutsyUiState

@Composable
fun DayQuestScreen(
    state: OutsyUiState,
    onSubmitAssessment: (Map<String, Int>) -> Unit,
    onSubmitQuest: (String, Set<String>, String) -> Unit,
    onSubmitTeamMission: (String, String) -> Unit
) {
    var coachMode by rememberSaveable { mutableStateOf(true) }
    var answers by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var selectedTeamRole by remember { mutableStateOf(DayQuestCatalog.starterTeamMission.roles.first().id) }
    var teamContribution by remember { mutableStateOf("") }
    val completed = state.dayQuestState.completedQuestIds
    val total = DayQuestCatalog.starterQuests.size
    val progress = if (total == 0) 0f else completed.size.toFloat() / total

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("DayQuest", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Complete a quick task for points or practise a skill.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = coachMode, onClick = { coachMode = true }, label = { Text("Daily coach") })
            FilterChip(selected = !coachMode, onClick = { coachMode = false }, label = { Text("Skill challenges") })
        }
        if (coachMode) {
            key(state.session.currentUserId, state.session.isDemoSession) { FreeTimeCoachContent(state) }
        } else {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Skill progress", style = MaterialTheme.typography.titleLarge)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${state.dayQuestState.xp} XP", style = MaterialTheme.typography.headlineSmall)
                    Text("•")
                    Text("${completed.size} of ${total} quests completed", style = MaterialTheme.typography.bodyMedium)
                }
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                if (state.dayQuestState.skillLevels.isEmpty()) {
                    Text("Complete the quick assessment to estimate your starting skill levels.")
                } else {
                    state.dayQuestState.skillLevels.toList().sortedBy { it.first }.forEach { (skill, level) ->
                        Text("${skill.replace('_', ' ')}  •  Level ${level}", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Quick skill check", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Answer these short questions. Your results help choose a suitable starting difficulty.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DayQuestCatalog.assessmentQuestions.forEach { question ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(question.prompt, style = MaterialTheme.typography.titleSmall)
                        question.options.forEachIndexed { index, option ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(
                                    selected = answers[question.id] == index,
                                    onClick = { answers = answers + (question.id to index) }
                                )
                                Text(option, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                Button(
                    onClick = { onSubmitAssessment(answers) },
                    enabled = DayQuestCatalog.assessmentQuestions.all { it.id in answers },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (state.dayQuestState.assessmentCompleted) "Update assessment" else "Save my skill check")
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Recommended quests", style = MaterialTheme.typography.titleLarge)
            Text(
                "Check off the criteria you have completed, then submit your self-review. Skill XP requires verification.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val ordered = state.dayQuestRecommendations.map { it.quest } +
                DayQuestCatalog.starterQuests.filter { quest -> state.dayQuestRecommendations.none { it.quest.id == quest.id } }
            ordered.forEach { quest ->
                DayQuestCard(
                    quest = quest,
                    isCompleted = quest.id in completed,
                    score = state.dayQuestState.questScores[quest.id],
                    lastResponse = state.dayQuestState.questResponses[quest.id].orEmpty(),
                    isUnlocked = quest.prerequisiteQuestIds.all { it in completed },
                    onSubmit = { checked, response -> onSubmitQuest(quest.id, checked, response) }
                )
            }
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(DayQuestCatalog.starterTeamMission.title, style = MaterialTheme.typography.titleLarge)
                Text(DayQuestCatalog.starterTeamMission.brief, style = MaterialTheme.typography.bodyMedium)
                Text("Choose your team role", style = MaterialTheme.typography.titleSmall)
                DayQuestCatalog.starterTeamMission.roles.forEach { role ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = selectedTeamRole == role.id,
                            onClick = { selectedTeamRole = role.id }
                        )
                        Column(Modifier.weight(1f)) {
                            Text(role.title, style = MaterialTheme.typography.bodyMedium)
                            Text(role.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                OutlinedTextField(
                    value = teamContribution,
                    onValueChange = { teamContribution = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Describe your contribution") },
                    minLines = 3
                )
                Button(
                    onClick = { onSubmitTeamMission(selectedTeamRole, teamContribution) },
                    enabled = teamContribution.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Submit team contribution")
                }
            }
        }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun DayQuestCard(
    quest: DayQuest,
    isCompleted: Boolean,
    score: Int?,
    lastResponse: String,
    isUnlocked: Boolean,
    onSubmit: (Set<String>, String) -> Unit
) {
    var checked by remember(quest.id) { mutableStateOf(setOf<String>()) }
    var response by remember(quest.id, lastResponse) { mutableStateOf(lastResponse) }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(quest.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${quest.difficulty.label}  •  ${quest.estimatedMinutes} min  •  ${quest.xpReward} XP",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isCompleted) {
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small) {
                        Text("Completed", Modifier.padding(horizontal = 8.dp, vertical = 5.dp), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            Text(quest.description, style = MaterialTheme.typography.bodyMedium)
            if (!isUnlocked) {
                Text("Complete the prerequisite quest to unlock this challenge.", color = MaterialTheme.colorScheme.error)
            } else {
                Text("Self-review criteria", style = MaterialTheme.typography.titleSmall)
                quest.criteria.forEach { criterion ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = criterion.id in checked,
                            onCheckedChange = { selected ->
                                checked = if (selected) checked + criterion.id else checked - criterion.id
                            }
                        )
                        Column(Modifier.weight(1f)) {
                            Text(criterion.label, style = MaterialTheme.typography.bodyMedium)
                            Text(criterion.guidance, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                OutlinedTextField(
                    value = response,
                    onValueChange = { response = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Your response or evidence") },
                    minLines = 2
                )
                if (score != null) {
                    Text("Last self-review: ${score}%", style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = { onSubmit(checked, response) },
                    enabled = checked.isNotEmpty() && response.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isCompleted) "Review again" else "Submit self-review")
                }
            }
        }
    }
}
