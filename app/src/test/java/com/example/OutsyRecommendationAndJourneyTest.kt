package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.data.local.DemoSeedData
import com.example.domain.model.EnergyLevel
import com.example.domain.model.EnvironmentType
import com.example.domain.model.ImFreeQuery
import com.example.domain.model.SocialPreference
import com.example.domain.recommendation.RuleBasedRecommendationEngine
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OutsyRecommendationAndJourneyTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `recommendation engine matches 2h 500 PKR outdoor social query`() = runTest {
        val engine = RuleBasedRecommendationEngine()
        val query = ImFreeQuery(
            availableMinutes = 120,
            maxBudgetPkr = 500,
            energyLevel = EnergyLevel.MEDIUM,
            socialPreference = SocialPreference.SOCIAL,
            environmentType = EnvironmentType.OUTDOOR,
            selectedInterests = setOf("Cricket", "Badminton", "Photography"),
            city = "Lahore"
        )

        val recommendations = engine.recommend(query, DemoSeedData.demoActivities)
        assertTrue(recommendations.isNotEmpty())
        val top = recommendations.first()
        assertTrue(top.activity.city == "Lahore")
        assertTrue(top.activity.isOutdoor)
        assertTrue(top.activity.estimatedCostPkr <= 500)
        assertTrue(top.reason.isNotBlank())
    }

    @Test
    fun `demo mode onboarding navigates through core Outsy tabs`() {
        composeRule.waitForIdle()

        // Step 1: Enter Demo Mode from Auth screen
        composeRule.onNodeWithTag("auth_demo_button").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 30_000) {
            composeRule.onAllNodesWithTag("tab_home").fetchSemanticsNodes().isNotEmpty()
        }

        // Step 2: Verify Home screen & open I'm Free tab
        composeRule.onNodeWithTag("tab_im_free").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("im_free_list").performScrollToNode(hasTestTag("im_free_generate_button"))
        composeRule.onNodeWithTag("im_free_generate_button").assertIsDisplayed()
        composeRule.onNodeWithTag("im_free_list").performScrollToNode(hasTestTag("im_free_result_card"))
        composeRule.onNodeWithTag("im_free_result_card").assertIsDisplayed()

        // Step 3: Navigate to Discover tab and search
        composeRule.onNodeWithTag("tab_discover").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("discover_search_input").performTextInput("Cricket")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("discover_list").performScrollToNode(hasText("Evening Tape-Ball Cricket at Model Town Park"))
        composeRule.onNodeWithText("Evening Tape-Ball Cricket at Model Town Park").assertIsDisplayed()

        // Step 4: Navigate to Create tab and verify form renders
        composeRule.onNodeWithTag("tab_create").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("create_list").performScrollToNode(hasTestTag("create_title_input"))
        composeRule.onNodeWithTag("create_title_input").assertIsDisplayed()

        // Step 5: Navigate to Profile tab
        composeRule.onNodeWithTag("tab_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("profile_edit_button"))
        composeRule.onNodeWithTag("profile_edit_button").assertIsDisplayed()

        // Step 6: The daily coach is reachable from the DayQuest tab.
        composeRule.onNodeWithTag("tab_day_quest").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Daily coach").assertIsDisplayed()
        composeRule.onNodeWithTag("coach_generate").performScrollTo().assertIsDisplayed()
    }
    @Test
    fun fiveMinuteFitnessChecklistUpdatesScore() {
        composeRule.onNodeWithTag("auth_demo_button").performScrollTo().performClick()
        composeRule.waitUntil(30_000) { composeRule.onAllNodesWithTag("tab_im_free").fetchSemanticsNodes().isNotEmpty() }
        composeRule.onNodeWithTag("tab_im_free").performClick()
        composeRule.onNodeWithText("5 min").performScrollTo().performClick()
        composeRule.onNodeWithTag("focus_MOVE").performScrollTo().performClick()
        composeRule.waitUntil(15_000) { composeRule.onAllNodesWithTag("coach_start_pushups").fetchSemanticsNodes().isNotEmpty() }
        composeRule.onNodeWithTag("coach_start_pushups").performScrollTo().performClick()
        val finish = composeRule.onNodeWithTag("coach_complete_pushups")
        finish.assertIsNotEnabled()
        repeat(3) { composeRule.onNodeWithTag("step_pushups_$it").performScrollTo().performClick() }
        finish.performScrollTo().performClick()
        composeRule.waitUntil(15_000) { composeRule.onAllNodesWithTag("coach_complete_pushups").fetchSemanticsNodes().isEmpty() }
        composeRule.onNodeWithTag("tab_day_quest").performClick()
        composeRule.waitUntil(15_000) { composeRule.onAllNodesWithText("10 points").fetchSemanticsNodes().isNotEmpty() }
        composeRule.onNodeWithText("10 points").assertIsDisplayed()
    }
}
