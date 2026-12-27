package local.paricalc

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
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
class ComposeUiInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun portraitUiEvaluatesHighlightsZoomHelpAndSettings() {
        composeRule.onNodeWithTag("calculer_root").assertIsDisplayed()
        composeRule.onNodeWithTag("app_brand").assertIsDisplayed()
        composeRule.onNodeWithTag("gp_input").assertIsDisplayed()
        composeRule.onNodeWithTag("math_keyboard").assertIsDisplayed()
        composeRule.onNodeWithTag("precision_indicator").assertIsDisplayed()
        composeRule.onNodeWithTag("gp_input").performClick()
        composeRule.onNodeWithTag("math_keyboard").assertIsDisplayed()
        composeRule.waitForIdle()
        val imeVisible = ViewCompat.getRootWindowInsets(composeRule.activity.window.decorView)
            ?.isVisible(WindowInsetsCompat.Type.ime()) == true
        assertFalse("System IME must stay hidden in math keypad mode", imeVisible)

        composeRule.onNodeWithTag("tab_basic").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("key_k40").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("key_k40").performClick()
        composeRule.onNodeWithTag("keypad_tabs").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("math_keyboard").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("tab_plot").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("math_keyboard").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("math_keyboard").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_nt").performScrollTo().performClick()

        composeRule.onNodeWithTag("gp_input").performClick()
        composeRule.onNodeWithTag("gp_input").performTextReplacement("2 + 2")
        composeRule.onNodeWithTag("evaluate_button").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("history_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("history_card").assertIsDisplayed()
        composeRule.onNodeWithTag("latest_ref", useUnmergedTree = true).performScrollTo()
        composeRule.onNodeWithTag("latest_ref", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("result_text", useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithTag("expand_card", useUnmergedTree = true).performClick()
        composeRule.onNodeWithTag("zoom_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("zoom_close").performClick()

        composeRule.onNodeWithTag("help_button").performClick()
        composeRule.onNodeWithTag("help_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("help_search").performTextReplacement("1/3")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("help_run_basic-fraction").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("help_run_basic-fraction").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("1/2", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.onNodeWithTag("settings_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_light").performClick()
        composeRule.onNodeWithTag("language_picker").performScrollTo().performClick()
        composeRule.onNodeWithTag("lang_en").performClick()
        composeRule.onNodeWithTag("licenses_open").performScrollTo()
        composeRule.onNodeWithTag("licenses_open").performClick()
        composeRule.onNodeWithTag("licenses_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("license_pari").assertIsDisplayed()
        composeRule.onNodeWithTag("license_stix").performScrollTo()
        composeRule.onNodeWithTag("license_stix").assertIsDisplayed()
        composeRule.onNodeWithTag("licenses_close").performClick()
        Espresso.pressBack()
        composeRule.onNodeWithTag("math_keyboard").assertIsDisplayed()
        composeRule.onNodeWithTag("top_bar").assertIsDisplayed()

        composeRule.onNodeWithTag("gp_input").performTextReplacement("ploth(x=-3,3,sin(x)/x)")
        composeRule.onNodeWithTag("evaluate_button").performClick()
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithTag("plot_inline", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("plot_inline", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("docs_button").performClick()
        composeRule.onNodeWithTag("docs_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("docs_close").performClick()
    }

    @Test
    fun swipeStartingOnKeyChangesPageWithoutEnteringText() {
        selectBasicKeypad()
        composeRule.onNodeWithTag("gp_input").performTextReplacement("2+2")
        composeRule.onNodeWithTag("key_k04").performTouchInput {
            swipe(center, Offset(center.x - width * 3.5f, center.y))
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("key_f6").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("key_f6").assertIsDisplayed()
        composeRule.onNodeWithTag("gp_input").assertTextEquals("2+2")
    }

    @Test
    fun keypadDigitsEvaluate() {
        selectBasicKeypad()
        composeRule.onNodeWithTag("key_k32").performClick() // 2
        composeRule.onNodeWithTag("key_k43").performClick() // +
        composeRule.onNodeWithTag("key_k32").performClick() // 2
        composeRule.onNodeWithTag("key_k44").performClick() // =
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("history_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("history_card").assertIsDisplayed()
        composeRule.onNodeWithTag("latest_ref", useUnmergedTree = true).performScrollTo()
        composeRule.onNodeWithTag("latest_ref", useUnmergedTree = true).assertIsDisplayed()
    }

    private fun selectBasicKeypad() {
        composeRule.onNodeWithTag("tab_basic").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("key_k32").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("key_k32").assertIsDisplayed()
    }
}
