package local.paricalc

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UiInteractionScreenshotTest {
    @get:Rule(order = 0)
    val clearHistory = ClearPersistedHistoryRule()

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun keypadTabsPlotZoomSettingsHelpAndDocs() {
        composeRule.onNodeWithTag("calculer_root").assertIsDisplayed()
        composeRule.onNodeWithTag("math_keyboard").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_basic").assertIsDisplayed().assertIsSelected()
        composeRule.onNodeWithTag("gp_input").performClick()
        assertImeHidden()

        selectTab("tab_basic", "key_k32")
        composeRule.onNodeWithTag("key_k32").performClick()
        composeRule.onNodeWithTag("key_k43").performClick()
        composeRule.onNodeWithTag("key_k32").performClick()
        composeRule.onNodeWithTag("key_k44").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("history_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("history_card").assertIsDisplayed()
        composeRule.onNodeWithTag("latest_ref", useUnmergedTree = true).performScrollTo()
        val latestRefText = composeRule.onNodeWithTag("latest_ref", useUnmergedTree = true)
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .config
            .getOrNull(SemanticsProperties.Text)
            ?.joinToString("") { it.text }
            .orEmpty()
        assertTrue("Latest badge should show %n, got '$latestRefText'", latestRefText.matches(Regex("%\\d+")))
        composeRule.onNodeWithTag("result_text", useUnmergedTree = true).assertIsDisplayed()
        assertImeHidden()
        captureEmulatorScreenshot(composeRule, "20_keypad_evaluate.png")

        selectTab("tab_fx", "key_b1")
        composeRule.onNodeWithTag("key_b1").assertIsDisplayed()
        captureEmulatorScreenshot(composeRule, "21_fx_keypad.png")

        selectTab("tab_plot", "key_p1")
        composeRule.onNodeWithTag("key_p1").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("param_hint").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("param_hint").assertIsDisplayed()
        captureEmulatorScreenshot(composeRule, "22_plot_param_hint.png")

        composeRule.onNodeWithTag("gp_input").performTextReplacement("ploth(x=-3,3,sin(x)/x)")
        composeRule.onNodeWithTag("key_k44").performClick()
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithTag("plot_inline", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("plot_inline", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        val expanders = composeRule.onAllNodesWithTag("expand_card", useUnmergedTree = true)
        expanders[expanders.fetchSemanticsNodes().lastIndex].performClick()
        composeRule.onNodeWithTag("zoom_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("zoom_in").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("zoom_fit").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        captureEmulatorScreenshot(composeRule, "23_plot_zoom_fit.png")
        composeRule.onNodeWithTag("zoom_close").performClick()
        composeRule.onNodeWithTag("zoom_overlay").assertDoesNotExist()

        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.onNodeWithTag("settings_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_light").performScrollTo().performClick()
        composeRule.onNodeWithTag("theme_dark").performScrollTo().performClick()
        composeRule.onNodeWithTag("theme_system").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("theme_light").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_dark").assertIsDisplayed()
        composeRule.onNodeWithTag("precision_500").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("stack_512").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_back").performScrollTo()
        composeRule.waitForIdle()
        captureEmulatorScreenshot(composeRule, "24_settings_dark.png")
        Espresso.pressBack()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("settings_panel").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("calculer_root").assertIsDisplayed()
        composeRule.onNodeWithTag("math_keyboard").assertIsDisplayed()
        composeRule.onNodeWithTag("top_bar").assertIsDisplayed()
        assertFalse("System Back from Settings must stay in the app", composeRule.activity.isFinishing)

        composeRule.onNodeWithTag("help_button").performClick()
        composeRule.onNodeWithTag("help_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("help_search").assertIsDisplayed()
        captureEmulatorScreenshot(composeRule, "25_help_examples.png")
        composeRule.onNodeWithTag("help_close").performClick()
        composeRule.onNodeWithTag("help_overlay").assertDoesNotExist()

        composeRule.onNodeWithTag("docs_button").performClick()
        composeRule.onNodeWithTag("docs_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("docs_editor").assertIsDisplayed()
        captureEmulatorScreenshot(composeRule, "26_document_manager.png")
        composeRule.onNodeWithTag("docs_close").performClick()
        composeRule.onNodeWithTag("docs_overlay").assertDoesNotExist()
        composeRule.onNodeWithTag("math_keyboard").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("history_card").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun multilineCardsAndPortraitKeyboardCollapse() {
        composeRule.onNodeWithTag("tab_basic").assertIsSelected()
        val script = listOf(
            "\\\\ multiline demo",
            "a = 2;",
            "b = 3;",
            "c = a + b;",
            "d = c * 2;",
            "e = d + 1;",
            "e",
        ).joinToString("\n")
        composeRule.onNodeWithTag("gp_input").performTextReplacement(script)
        composeRule.onNodeWithTag("key_k44").performClick()
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithTag("card_input_code", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("card_input_code", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("card_input_more", useUnmergedTree = true).assertIsDisplayed()
        captureEmulatorScreenshot(composeRule, "27_multiline_card.png")

        composeRule.onNodeWithTag("expand_card", useUnmergedTree = true).performClick()
        composeRule.onNodeWithTag("zoom_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("zoom_input", useUnmergedTree = true).assertIsDisplayed()
        composeRule.waitForIdle()
        captureEmulatorScreenshot(composeRule, "28_multiline_zoom.png")
        composeRule.onNodeWithTag("zoom_close").performClick()
        composeRule.onNodeWithTag("zoom_overlay").assertDoesNotExist()

        composeRule.onNodeWithTag("keyboard_toggle").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("math_keyboard").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("math_keyboard").assertDoesNotExist()
        composeRule.onNodeWithTag("keypad_tabs").assertDoesNotExist()
        composeRule.onNodeWithTag("history_list").assertIsDisplayed()
        composeRule.waitForIdle()
        captureEmulatorScreenshot(composeRule, "29_portrait_keyboard_collapsed.png")
        composeRule.onNodeWithTag("keyboard_toggle").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("math_keyboard").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("math_keyboard").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_basic").assertIsSelected()
    }

    private fun selectTab(tabTag: String, readyKey: String) {
        composeRule.onNodeWithTag(tabTag).assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag(readyKey).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(readyKey).assertIsDisplayed()
    }

    private fun assertImeHidden() {
        composeRule.waitForIdle()
        val imeVisible = ViewCompat.getRootWindowInsets(composeRule.activity.window.decorView)
            ?.isVisible(WindowInsetsCompat.Type.ime()) == true
        assertFalse("System IME must stay hidden in math keypad mode", imeVisible)
    }
}
