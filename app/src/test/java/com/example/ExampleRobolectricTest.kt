package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
    fun `app name matches Cool Calculator and Firebase initializes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Cool Calculator", context.getString(R.string.app_name))
        assertTrue(
            "Expected FirebaseApp to be initialized from google-services.json",
            FirebaseApp.getApps(context).isNotEmpty()
        )
    }

    @Test
    fun `basic calculation page switching and navigation work`() {
        composeRule.waitForIdle()

        // 7 * 8 = 56
        composeRule.onNodeWithTag("key_7").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("key_mul").performClick()
        composeRule.onNodeWithTag("key_8").performClick()
        composeRule.onNodeWithTag("key_equals").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("= 56").assertIsDisplayed()

        // Switch page button cycles from 1/5 -> 2/5 (Scientific) -> 3/5 (Calc) -> 4/5 (Logic)
        composeRule.onNodeWithTag("switch_page_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("key_sin").assertIsDisplayed()

        composeRule.onNodeWithTag("switch_page_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("key_integral").assertIsDisplayed()

        composeRule.onNodeWithTag("switch_page_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("key_theta").assertIsDisplayed()

        // Navigate to Photo Scan screen via top scan button
        composeRule.onNodeWithTag("scan_math_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Photo Math Solver").assertIsDisplayed()

        // Navigate to Graph and Tools tabs
        composeRule.onNodeWithTag("nav_graph").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("graph_canvas_card").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tools").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Calculator Utilities").assertIsDisplayed()
    }
}
