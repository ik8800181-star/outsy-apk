package pk.outsy.app.domain.quest

/**
 * DayQuest is an additive skill-development layer inside Outsy.
 * These models are deliberately independent of the existing OutsyActivity model.
 */

data class DayQuestUserState(
    val completedQuestIds: Set<String> = emptySet(),
    val skillLevels: Map<String, Int> = emptyMap(),
    val questScores: Map<String, Int> = emptyMap(),
    val questResponses: Map<String, String> = emptyMap(),
    val xp: Int = 0,
    val assessmentCompleted: Boolean = false
)

enum class SkillArea(val title: String) {
    COMMUNICATION("Communication"),
    PROBLEM_SOLVING("Problem-solving"),
    CREATIVITY("Creativity"),
    PROGRAMMING("Programming"),
    GENERAL_KNOWLEDGE("General knowledge"),
    FITNESS("Fitness"),
    WRITING("Writing"),
    PRESENTATION("Presentation"),
    DIGITAL_SAFETY("Digital safety"),
    PHOTOGRAPHY("Photography")
}

enum class QuestDifficulty(val label: String, val level: Int) {
    BEGINNER("Beginner", 1),
    EASY("Easy", 2),
    INTERMEDIATE("Intermediate", 3),
    ADVANCED("Advanced", 4),
    EXPERT("Expert", 5);

    companion object {
        fun fromLevel(level: Int): QuestDifficulty =
            entries.first { it.level == level.coerceIn(1, 5) }
    }
}

enum class QuestSubmissionType {
    QUIZ, CHECKLIST, TEXT, CODE, PHOTO, AUDIO, TEAM_DELIVERABLE
}

enum class QuestStatus {
    LOCKED, AVAILABLE, IN_PROGRESS, SUBMITTED, COMPLETED, NEEDS_PRACTICE
}

data class SkillDefinition(
    val id: String,
    val name: String,
    val area: SkillArea,
    val description: String,
    val prerequisiteSkillIds: List<String> = emptyList()
)

data class SkillAssessmentQuestion(
    val id: String,
    val skillId: String,
    val prompt: String,
    val options: List<String>,
    val correctOptionIndex: Int,
    val explanation: String,
    val difficulty: QuestDifficulty = QuestDifficulty.BEGINNER
)

data class SkillAssessmentResult(
    val skillId: String,
    val scorePercent: Int,
    val estimatedLevel: Int,
    val assessedAtEpochMs: Long = System.currentTimeMillis()
)

data class UserSkillProgress(
    val userId: String,
    val skillId: String,
    val level: Int = 1,
    val experiencePoints: Int = 0,
    val completedQuestCount: Int = 0,
    val averageEvaluationScore: Int = 0,
    val lastPracticedAtEpochMs: Long? = null
)

data class QuestEvaluationCriterion(
    val id: String,
    val label: String,
    val maxPoints: Int,
    val guidance: String
)

data class DayQuest(
    val id: String,
    val title: String,
    val description: String,
    val skillIds: List<String>,
    val difficulty: QuestDifficulty,
    val estimatedMinutes: Int,
    val submissionType: QuestSubmissionType,
    val criteria: List<QuestEvaluationCriterion>,
    val prerequisiteQuestIds: List<String> = emptyList(),
    val isRealWorldMission: Boolean = false,
    val isCollaborative: Boolean = false,
    val xpReward: Int = 20
)

data class QuestSubmission(
    val id: String,
    val questId: String,
    val userId: String,
    val textResponse: String = "",
    val evidenceUri: String? = null,
    val quizAnswers: Map<String, Int> = emptyMap(),
    val code: String? = null,
    val submittedAtEpochMs: Long = System.currentTimeMillis()
)

data class CriterionScore(
    val criterionId: String,
    val pointsAwarded: Int,
    val feedback: String
)

data class QuestEvaluation(
    val submissionId: String,
    val totalScore: Int,
    val maxScore: Int,
    val passed: Boolean,
    val criterionScores: List<CriterionScore>,
    val strengths: List<String>,
    val improvements: List<String>,
    val evaluatedAtEpochMs: Long = System.currentTimeMillis()
) {
    val scorePercent: Int
        get() = if (maxScore <= 0) 0 else (totalScore * 100 / maxScore).coerceIn(0, 100)
}

data class QuestRecommendation(
    val quest: DayQuest,
    val matchScore: Int,
    val explanation: String
)

data class TeamMissionRole(
    val id: String,
    val title: String,
    val description: String,
    val requiredSkillIds: List<String> = emptyList()
)

data class TeamMission(
    val id: String,
    val title: String,
    val brief: String,
    val roles: List<TeamMissionRole>,
    val sharedRubric: List<QuestEvaluationCriterion>,
    val xpReward: Int = 100
)

data class TeamMissionContribution(
    val missionId: String,
    val roleId: String,
    val userId: String,
    val submission: String,
    val evidenceUri: String? = null,
    val isApproved: Boolean = false
)
