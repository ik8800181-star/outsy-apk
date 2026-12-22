package pk.outsy.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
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
import pk.outsy.app.data.local.DemoSeedData
import pk.outsy.app.domain.model.EnergyLevel
import pk.outsy.app.domain.model.EnvironmentType
import pk.outsy.app.domain.model.ImFreeQuery
import pk.outsy.app.domain.model.SocialPreference
import pk.outsy.app.domain.recommendation.RuleBasedRecommendationEngine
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
        composeRule.waitUntil(timeoutMillis = 60_000) {
            composeRule.onAllNodesWithTag("tab_home").fetchSemanticsNodes().isNotEmpty()
        }

        // Step 2: Verify Home screen & open I'm Free tab
        composeRule.onNodeWithTag("tab_im_free").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("im_free_list").performScrollToNode(hasTestTag("im_free_generate_button"))
        composeRule.onNodeWithTag("im_free_generate_button").assertIsDisplayed().performSemanticsAction(SemanticsActions.OnClick)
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
        composeRule.onNodeWithTag("tab_play").performClick()
        composeRule.onNodeWithText("Host an activity").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("create_list").performScrollToNode(hasTestTag("create_title_input"))
        composeRule.onNodeWithTag("create_title_input").assertIsDisplayed()

        // Step 5: Navigate to Profile tab
        composeRule.onNodeWithTag("tab_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("profile_edit_button"))
        composeRule.onNodeWithTag("profile_edit_button").assertIsDisplayed()

        // Step 6: The daily coach opens through the planner.
        composeRule.onNodeWithTag("tab_im_free").performClick()
        composeRule.onNodeWithTag("im_free_list").performScrollToNode(hasTestTag("im_free_start_dayquest"))
        composeRule.onNodeWithTag("im_free_start_dayquest").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Daily coach").assertIsDisplayed()
        composeRule.waitUntil(15_000) { composeRule.onAllNodesWithText("0 points").fetchSemanticsNodes().isNotEmpty() }
        composeRule.onNodeWithTag("coach_generate").performScrollTo().assertIsDisplayed()

        // Continue the same demo session. DataStore survives Activity recreation.
        composeRule.onNodeWithTag("tab_im_free").performClick()
        composeRule.waitForIdle()
        val list = composeRule.onNodeWithTag("im_free_list")
        list.performScrollToNode(hasText("5 min"))
        composeRule.onNodeWithText("5 min").performScrollTo().performClick()
        fun tap(tag: String) {
            list.performScrollToNode(hasTestTag(tag))
            composeRule.onNodeWithTag(tag).performScrollTo().assertIsDisplayed()
                .performSemanticsAction(SemanticsActions.OnClick)
            composeRule.waitForIdle()
        }
        tap("focus_MOVE")
        tap("coach_start_pushups")
        composeRule.onNodeWithTag("coach_complete_pushups").assertIsNotEnabled()
        repeat(3) { tap("step_pushups_$it") }
        tap("coach_complete_pushups")
        composeRule.waitUntil(15_000) {
            composeRule.onAllNodesWithText("Completed today  ·  +10 points").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("tab_im_free").performClick()
        composeRule.onNodeWithTag("im_free_list").performScrollToNode(hasTestTag("im_free_start_dayquest"))
        composeRule.onNodeWithTag("im_free_start_dayquest").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithTag("coach_score").performScrollTo().assertIsDisplayed()
        composeRule.waitUntil(15_000) {
            composeRule.onAllNodesWithText("Push-up practice +10", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("coach_score").assertTextEquals("10 points")
        composeRule.onNodeWithTag("tab_home").performClick()
        composeRule.onNodeWithTag("home_list").performScrollToNode(hasTestTag("home_friends"))
        composeRule.onNodeWithTag("home_friends").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitUntil(15_000) { composeRule.onAllNodesWithTag("as_host_hamza").fetchSemanticsNodes().isNotEmpty() }
        composeRule.waitUntil(15_000) { composeRule.onAllNodesWithText("@ayaan_outsy").fetchSemanticsNodes().isNotEmpty() }
        composeRule.onNodeWithTag("as_host_hamza").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitUntil(15_000) { composeRule.onAllNodesWithText("@hamza_k").fetchSemanticsNodes().isNotEmpty() }
        composeRule.onNodeWithTag("friends_list").performScrollToNode(hasTestTag("score_demo_user_me"))
        composeRule.onNodeWithTag("score_demo_user_me").assertTextEquals("10 pts")
    }
}
