package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.game.GameUiState
import com.example.ui.screens.MainMenuScreen
import com.example.ui.theme.NexoraTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app name matches NEXORA`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("NEXORA", appName)
    }

    @Test
    fun `main menu renders brand title and explore CTA`() {
        composeTestRule.setContent {
            NexoraTheme {
                MainMenuScreen(
                    state = GameUiState(isLoaded = true, hasExistingSave = false),
                    onContinueAdventure = {},
                    onStartNewAdventure = {},
                    onOpenAtlas = {},
                    onOpenCreatures = {},
                    onOpenSettings = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("NEXORA").assertIsDisplayed()
        composeTestRule.onNodeWithText("BEYOND THE UNKNOWN").assertIsDisplayed()
        composeTestRule.onNodeWithTag("new_adventure_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("menu_atlas_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("menu_creatures_button").assertIsDisplayed()
    }
}
