package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
    fun `app name matches GlyphCode`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("GlyphCode", context.getString(R.string.app_name))
    }

    @Test
    fun `preset translation and round trip swap works`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("preset_chip_0").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("translator_output_text")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextEquals("••-••+•---•+•-•+•-•+---/•-•-•-•-•+---+-••-•-+•-•+••--")

        composeRule.onNodeWithTag("swap_direction_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("translator_output_text")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextEquals("HELLO WORLD")
    }

    @Test
    fun `cipher keypad appends dots dashes and delimiters to decode`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("direction_cipher_pill").performClick()
        composeRule.waitForIdle()

        // Tap A = •••-
        composeRule.onNodeWithTag("keypad_dot").performClick()
        composeRule.onNodeWithTag("keypad_dot").performClick()
        composeRule.onNodeWithTag("keypad_dot").performClick()
        composeRule.onNodeWithTag("keypad_dash").performClick()
        composeRule.onNodeWithTag("keypad_letter_sep").performClick()
        // Tap C = ••
        composeRule.onNodeWithTag("keypad_dot").performClick()
        composeRule.onNodeWithTag("keypad_dot").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("translator_output_text")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextEquals("AC")
    }

    @Test
    fun `navigate across codex and practice tabs`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_codex").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("codex_search_field").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_practice").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("practice_prompt_code").assertIsDisplayed()
    }
}
