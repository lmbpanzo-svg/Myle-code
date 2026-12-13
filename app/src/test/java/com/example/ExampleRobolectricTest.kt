package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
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
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app name matches Particle Life and controls open all rule panels`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Particle Life", context.getString(R.string.app_name))

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("particle_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("telemetry_pill").assertIsDisplayed()

        // Open Matrix Editor
        composeRule.onNodeWithTag("open_matrix_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Interaction Matrix").assertIsDisplayed()
        composeRule.onNodeWithTag("matrix_cell_0_1").assertIsDisplayed().performClick()

        // Open Physics Controls
        composeRule.onNodeWithTag("open_physics_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Physics & Space").assertIsDisplayed()

        // Open Presets
        composeRule.onNodeWithTag("open_presets_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Emergent Presets").assertIsDisplayed()
        composeRule.onNodeWithTag("preset_snakes").performClick()
        composeRule.onNodeWithTag("close_presets_sheet").performClick()
        composeRule.waitForIdle()

        // Toggle Play / Pause
        composeRule.onNodeWithTag("play_pause_button").performClick()
        composeRule.waitForIdle()
    }
}
