package pk.outsy.app.domain.quest

/**
 * Deterministic first-version engines. They work offline and make their decisions
 * explainable. AI analysis can later be added as an optional evaluator, not a
 * dependency for core quest progression.
 */
class SkillAssessmentEngine {

    fun evaluate(
        questions: List<SkillAssessmentQuestion>,
        answers: Map<String, Int>
    ): List<SkillAssessmentResult> {
        return questions.groupBy { it.skillId }.map { (skillId, skillQuestions) ->
            val correct = skillQuestions.count { question ->
                answers[question.id] == question.correctOptionIndex
            }
            val percent = if (skillQuestions.isEmpty()) 0 else correct * 100 / skillQuestions.size
            SkillAssessmentResult(
                skillId = skillId,
                scorePercent = percent,
                estimatedLevel = when {
                    percent >= 90 -> 4
                    percent >= 70 -> 3
                    percent >= 45 -> 2
                    else -> 1
                }
            )
        }
    }
}

class AdaptiveQuestEngine {

    fun recommendNext(
        quests: List<DayQuest>,
        progress: List<UserSkillProgress>,
        completedQuestIds: Set<String>,
        availableMinutes: Int
    ): List<QuestRecommendation> {
        val progressBySkill = progress.associateBy { it.skillId }
        val candidates = quests.filter { quest ->
            quest.id !in completedQuestIds &&
                quest.estimatedMinutes <= availableMinutes &&
                quest.prerequisiteQuestIds.all { it in completedQuestIds } &&
                quest.skillIds.all { skillId ->
                    val skill = progressBySkill[skillId]
                    skill == null || skill.level >= (quest.difficulty.level - 1).coerceAtLeast(1)
                }
        }

        return candidates.map { quest ->
            val relevant = quest.skillIds.mapNotNull(progressBySkill::get)
            val averageLevel = relevant.map { it.level }.average().takeIf { !it.isNaN() } ?: 1.0
            val averageScore = relevant.map { it.averageEvaluationScore }.average().takeIf { !it.isNaN() } ?: 0.0
            val levelFit = (100 - kotlin.math.abs(averageLevel - quest.difficulty.level) * 22).toInt()
            val skillGapBonus = if (relevant.any { it.averageEvaluationScore in 1..69 }) 15 else 0
            // Prefer a challenge that makes useful use of this free-time window without exceeding it.
            val timeFit = (100 - ((availableMinutes - quest.estimatedMinutes).toFloat() /
                availableMinutes.coerceAtLeast(1) * 65f)).toInt().coerceIn(35, 100)
            val score = (levelFit * 0.55f + timeFit * 0.30f +
                skillGapBonus + (averageScore / 10).toInt()).toInt().coerceIn(0, 100)
            val reason = when {
                skillGapBonus > 0 -> "Chosen to strengthen a skill where your recent results show room to improve."
                timeFit >= 85 -> "A strong fit for your available time and current skill level."
                quest.difficulty.level > averageLevel -> "A manageable next step to build on your current level."
                else -> "A useful practice challenge that fits the time you have."
            }
            QuestRecommendation(quest, score, reason)
        }.sortedWith(compareByDescending<QuestRecommendation> { it.matchScore }
            .thenBy { it.quest.estimatedMinutes })
    }

    /**
     * Repeated low scores lower difficulty; consistent high scores raise it.
     * A single result never causes a large difficulty jump.
     */
    fun nextDifficulty(current: QuestDifficulty, recentScoresPercent: List<Int>): QuestDifficulty {
        if (recentScoresPercent.isEmpty()) return current
        val recent = recentScoresPercent.takeLast(3)
        val nextLevel = when {
            recent.size >= 2 && recent.all { it < 50 } -> current.level - 1
            recent.size >= 2 && recent.all { it >= 85 } -> current.level + 1
            else -> current.level
        }
        return QuestDifficulty.fromLevel(nextLevel)
    }
}

class RuleBasedQuestEvaluator {

    /**
     * Objective checklist scoring. The caller supplies points for each criterion
     * after validating the submitted work (e.g. quiz key, code tests or human review).
     * This avoids pretending that an unverified photo/text was assessed by AI.
     */
    fun evaluate(
        submission: QuestSubmission,
        quest: DayQuest,
        awardedPoints: Map<String, Int>
    ): QuestEvaluation {
        val scores = quest.criteria.map { criterion ->
            val points = (awardedPoints[criterion.id] ?: 0).coerceIn(0, criterion.maxPoints)
            CriterionScore(
                criterionId = criterion.id,
                pointsAwarded = points,
                feedback = if (points == criterion.maxPoints) {
                    "Criterion met."
                } else {
                    criterion.guidance
                }
            )
        }
        val maximum = quest.criteria.sumOf { it.maxPoints }
        val total = scores.sumOf { it.pointsAwarded }
        val passed = maximum > 0 && total * 100 / maximum >= 70
        val maximumById = quest.criteria.associate { it.id to it.maxPoints }
        return QuestEvaluation(
            submissionId = submission.id,
            totalScore = total,
            maxScore = maximum,
            passed = passed,
            criterionScores = scores,
            strengths = scores.filter { it.pointsAwarded == maximumById[it.criterionId] }
                .map { it.feedback },
            improvements = scores.filter { it.pointsAwarded < (maximumById[it.criterionId] ?: 0) }
                .map { it.feedback }
        )
    }
}
