package pk.outsy.app.domain.quest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DayQuestEngineTest {

    @Test
    fun assessmentCalculatesSkillScoreAndLevel() {
        val questions = DayQuestCatalog.assessmentQuestions.filter { it.skillId == "programming_basics" }
        val result = SkillAssessmentEngine().evaluate(questions, mapOf("programming_1" to 0)).single()

        assertEquals(100, result.scorePercent)
        assertEquals(4, result.estimatedLevel)
    }

    @Test
    fun repeatedLowScoresReduceQuestDifficultyByOneLevel() {
        val next = AdaptiveQuestEngine().nextDifficulty(
            QuestDifficulty.INTERMEDIATE,
            listOf(40, 45, 30)
        )

        assertEquals(QuestDifficulty.EASY, next)
    }

    @Test
    fun highScoresIncreaseDifficultyByOnlyOneLevel() {
        val next = AdaptiveQuestEngine().nextDifficulty(
            QuestDifficulty.BEGINNER,
            listOf(90, 95)
        )

        assertEquals(QuestDifficulty.EASY, next)
    }

    @Test
    fun questRecommendationRespectsTimeAndPrerequisites() {
        val recommendations = AdaptiveQuestEngine().recommendNext(
            quests = DayQuestCatalog.starterQuests,
            progress = emptyList(),
            completedQuestIds = emptySet(),
            availableMinutes = 20
        )

        assertTrue(recommendations.any { it.quest.id == "speech_intro_30" })
        assertFalse(recommendations.any { it.quest.id == "organise_one_minute" })
        assertFalse(recommendations.any { it.quest.id == "loop_practice" })
    }

    @Test
    fun evaluatorScoresCriteriaAndProducesActionableFeedback() {
        val quest = DayQuestCatalog.starterQuests.first()
        val submission = QuestSubmission("submission-1", quest.id, "user-1")
        val result = RuleBasedQuestEvaluator().evaluate(
            submission,
            quest,
            mapOf("clear" to 5, "complete" to 2)
        )

        assertEquals(7, result.totalScore)
        assertEquals(10, result.maxScore)
        assertTrue(result.passed)
        assertTrue(result.improvements.isNotEmpty())
    }
}
