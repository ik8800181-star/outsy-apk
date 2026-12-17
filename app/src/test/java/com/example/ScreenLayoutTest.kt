package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.data.local.DemoSeedData
import com.example.data.local.UserSessionPrefs
import com.example.domain.model.DiscoverFilter
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.theme.OutsyTheme
import com.example.ui.viewmodel.OutsyUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenLayoutTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()

    // This isolated test activity never loads an account or accesses live records.
    private fun capture(name: String) {
        ui.waitForIdle()
        ui.runOnIdle {
            val view = ui.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            val folder = File("build/reports/outsy-layouts").apply { mkdirs() }
            File(folder, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }
    }

    @Test @Config(sdk = [35], qualifiers = "w320dp-h640dp-mdpi")
    fun compactPhoneCanRegisterWithACustomCity() {
        var supplied = ""
        ui.setContent {
            OutsyTheme(darkTheme = false) {
                AuthScreen(false, true, null, { _, _ -> }, { _, _, city, _, _ -> supplied = city }, {}, {})
            }
        }
        capture("login-320")
        ui.onNodeWithTag("auth_tab_register").performScrollTo().performClick()
        ui.onNodeWithTag("register_city_input").performScrollTo().assertIsDisplayed().performTextInput("Nowshera")
        ui.onNodeWithTag("auth_submit_button").performScrollTo().assertIsDisplayed().performSemanticsAction(
            androidx.compose.ui.semantics.SemanticsActions.OnClick)
        ui.runOnIdle { assertEquals("Nowshera", supplied) }
    }

    @Test @Config(sdk = [35], qualifiers = "w600dp-h900dp-mdpi")
    fun largeScreenCanSearchAndResetWithoutLocationAccess() {
        val sample = DemoSeedData.demoActivities.first().copy(city = "Peshawar", venue = "University Town")
        ui.setContent {
            var filter by remember { mutableStateOf(DiscoverFilter()) }
            OutsyTheme(darkTheme = true) {
                DiscoverScreen(
                    state = OutsyUiState(activities = listOf(sample), discoverFilter = filter,
                        session = UserSessionPrefs(isDemoSession = true)),
                    onUpdateFilter = { filter = it(filter) }, onSelectCategory = {}, onSelectGroup = {},
                    onResetFilter = { filter = DiscoverFilter() }, onRefresh = {}, onDetectLocation = { error("No GPS needed") },
                    onOpenActivity = {}, onToggleSave = {}, onOpenCreate = {}
                )
            }
        }
        ui.onNodeWithText(sample.title).assertIsDisplayed()
        capture("discover-600")
        ui.onNodeWithTag("discover_city_selector").performClick()
        ui.onNodeWithTag("discover_city_input").performTextInput("Mardan")
        ui.onNodeWithText("Apply location").performScrollTo().performClick()
        ui.onNodeWithText("No matching activities yet").assertIsDisplayed()
        ui.onNodeWithText("Reset").performClick()
        ui.onNodeWithText(sample.title).assertIsDisplayed()
    }
}
