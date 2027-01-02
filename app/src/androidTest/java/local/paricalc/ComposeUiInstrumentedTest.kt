package local.paricalc

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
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
    @get:Rule(order = 0)
    val clearHistory = ClearPersistedHistoryRule()

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun launcherIconsRenderWithCalculatorDetails() {
        val activity = composeRule.activity
        for (resource in listOf(R.mipmap.ic_launcher, R.mipmap.ic_launcher_round)) {
            val icon = requireNotNull(activity.getDrawable(resource))
            if (Build.VERSION.SDK_INT >= 26) {
                assertTrue("Launcher icon should be adaptive", icon is AdaptiveIconDrawable)
                if (Build.VERSION.SDK_INT >= 33 && icon is AdaptiveIconDrawable) {
                    assertTrue("Themed launchers need a monochrome layer", icon.monochrome != null)
                }
            }
            val bitmap = Bitmap.createBitmap(72, 72, Bitmap.Config.ARGB_8888)
            icon.setBounds(0, 0, bitmap.width, bitmap.height)
            icon.draw(Canvas(bitmap))
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            assertTrue("Launcher icon should render its light calculator body", 0xFFF2FFF6.toInt() in pixels)
            assertTrue("Launcher icon should render its dark display and keys", 0xFF173E36.toInt() in pixels)
        }
    }

    @Test
    fun portraitUiEvaluatesHighlightsZoomHelpAndSettings() {
        resetSessionHistory()
        composeRule.onNodeWithTag("calculer_root").assertIsDisplayed()
        composeRule.onNodeWithTag("app_brand").assertIsDisplayed()
        composeRule.onNodeWithTag("gp_input").assertIsDisplayed()
        composeRule.onNodeWithTag("math_keyboard").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_basic").assertIsDisplayed().assertIsSelected()
        composeRule.onNodeWithTag("key_k32").assertIsDisplayed()
        composeRule.onNodeWithTag("precision_indicator").assertDoesNotExist()
        val outputPill = composeRule.onNodeWithTag("exact_toggle").assertIsDisplayed()
        outputPill.assertTextEquals("Exact · 38d")
        composeRule.onNodeWithTag("output_mode_menu").assertDoesNotExist()
        try {
            outputPill.performClick()
            composeRule.onNodeWithTag("output_mode_menu").assertIsDisplayed()
            composeRule.onNodeWithTag("output_mode_exact").assertIsSelected()
            composeRule.onNodeWithTag("output_mode_decimal").assertIsNotSelected().performClick()
            composeRule.onNodeWithTag("output_mode_menu").assertDoesNotExist()
            outputPill.assertTextEquals("Dec · 38d")

            outputPill.performClick()
            composeRule.onNodeWithTag("output_mode_decimal").assertIsSelected()
            composeRule.onNodeWithTag("output_precision_38").performScrollTo().assertIsSelected()
            composeRule.onNodeWithTag("output_precision_100").performScrollTo().performClick()
            outputPill.assertTextEquals("Dec · 100d")

            composeRule.onNodeWithTag("settings_button").performClick()
            composeRule.onNodeWithTag("precision_100").performScrollTo().assertIsSelected()
            composeRule.onNodeWithTag("settings_back").performScrollTo().performClick()

            outputPill.performClick()
            composeRule.onNodeWithTag("output_precision_38").performScrollTo().performClick()
            outputPill.performClick()
            composeRule.onNodeWithTag("output_mode_exact").performScrollTo().performClick()
            outputPill.assertTextEquals("Exact · 38d")
        } finally {
            if (composeRule.onAllNodesWithTag("settings_back").fetchSemanticsNodes().isNotEmpty()) {
                composeRule.onNodeWithTag("settings_back").performScrollTo().performClick()
            }
            if (composeRule.onAllNodesWithTag("output_mode_menu").fetchSemanticsNodes().isEmpty()) {
                outputPill.performClick()
            }
            composeRule.onNodeWithTag("output_precision_38").performScrollTo().performClick()
            outputPill.performClick()
            composeRule.onNodeWithTag("output_mode_exact").performScrollTo().performClick()
        }
        composeRule.onNodeWithTag("gp_input").performClick()
        composeRule.onNodeWithTag("math_keyboard").assertIsDisplayed()
        composeRule.waitForIdle()
        val imeVisible = ViewCompat.getRootWindowInsets(composeRule.activity.window.decorView)
            ?.isVisible(WindowInsetsCompat.Type.ime()) == true
        assertFalse("System IME must stay hidden in math keypad mode", imeVisible)

        composeRule.onNodeWithTag("tab_basic").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("key_k40").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("key_k40").performClick()
        composeRule.onNodeWithTag("keypad_tabs").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("math_keyboard").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("tab_plot").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("math_keyboard").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("math_keyboard").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_nt").assertIsDisplayed().performClick()

        composeRule.onNodeWithTag("gp_input").performClick()
        composeRule.onNodeWithTag("gp_input").performTextReplacement("2 + 2")
        composeRule.onNodeWithTag("key_k44").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("history_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("history_card").assertIsDisplayed()
        composeRule.onNodeWithTag("evaluate_button").assertDoesNotExist()
        composeRule.onNodeWithTag("latest_ref", useUnmergedTree = true).performScrollTo()
        composeRule.onNodeWithTag("latest_ref", useUnmergedTree = true).assertIsDisplayed().assertTextEquals("%1")
        composeRule.onNodeWithText("Current", substring = true).assertDoesNotExist()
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
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("result_latex", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithTag("result_latex", useUnmergedTree = true)[0].assertIsDisplayed()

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
        composeRule.onNodeWithTag("key_k44").performClick()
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
    fun failedEvaluationKeepsInputAndNextHistoryPrompt() {
        resetSessionHistory()
        selectBasicKeypad()
        composeRule.onNodeWithTag("next_ref").assertIsDisplayed().assertTextEquals("%1 =")
        composeRule.onNodeWithTag("gp_input").performTextReplacement("1/0")
        composeRule.onNodeWithTag("key_k44").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("history_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("gp_input").assertTextEquals("1/0")
        composeRule.onNodeWithTag("next_ref").assertTextEquals("%1 =")
        composeRule.onNodeWithTag("history_card").assertIsDisplayed()

        composeRule.onNodeWithTag("gp_input").performTextReplacement("2 + 2")
        composeRule.onNodeWithTag("key_k44").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("latest_ref").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("gp_input").assertTextEquals("")
        composeRule.onNodeWithTag("latest_ref", useUnmergedTree = true).assertTextEquals("%1")
        composeRule.onNodeWithTag("next_ref").assertTextEquals("%2 =")
    }

    @Test
    fun historyCardMenuDeletesCardAndKeepsPariIndex() {
        resetSessionHistory()
        selectBasicKeypad()
        composeRule.onNodeWithTag("gp_input").performTextReplacement("2 + 2")
        composeRule.onNodeWithTag("key_k44").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("latest_ref").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("history_card").performTouchInput { longClick() }
        composeRule.onNodeWithTag("card_menu").assertIsDisplayed()
        composeRule.onNodeWithTag("card_menu_edit").assertIsDisplayed()
        composeRule.onNodeWithTag("card_menu_copy_result").assertIsDisplayed()
        composeRule.onNodeWithTag("card_menu_copy_input").assertIsDisplayed()
        composeRule.onNodeWithTag("card_menu_delete").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("history_card").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("empty_tape").assertIsDisplayed()
        composeRule.onNodeWithTag("next_ref").assertTextEquals("%2 =")

        composeRule.onNodeWithTag("gp_input").performTextReplacement("3 * 7")
        composeRule.onNodeWithTag("key_k44").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("latest_ref").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("latest_ref", useUnmergedTree = true).assertTextEquals("%2")
        composeRule.onNodeWithTag("next_ref").assertTextEquals("%3 =")

        composeRule.onNodeWithTag("expand_card", useUnmergedTree = true).performClick()
        composeRule.onNodeWithTag("zoom_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("zoom_delete").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("zoom_overlay").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("empty_tape").assertIsDisplayed()
        composeRule.onNodeWithTag("next_ref").assertTextEquals("%3 =")
    }

    @Test
    fun historyCardMenuCanEditAndClearHistory() {
        resetSessionHistory()
        selectBasicKeypad()
        composeRule.onNodeWithTag("gp_input").performTextReplacement("2 + 2")
        composeRule.onNodeWithTag("key_k44").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("history_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("history_card").performTouchInput { longClick() }
        composeRule.onNodeWithTag("card_menu_edit").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("gp_input").assertTextEquals("2 + 2")

        composeRule.onNodeWithTag("history_card").performTouchInput { longClick() }
        composeRule.onNodeWithTag("card_menu_clear").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("empty_tape").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("next_ref").assertTextEquals("%2 =")
        composeRule.onNodeWithTag("gp_input").assertTextEquals("2 + 2")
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

    @Test
    fun multilinePlotScriptFullscreenShowsCompactHeaderAndVisiblePlot() {
        composeRule.onNodeWithTag("docs_button").performClick()
        composeRule.onNodeWithTag("docs_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("docs_examples").performClick()
        composeRule.onNodeWithTag("docs_examples_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("docs_bundled_09_weierstrass_fractal.gp").performScrollTo().performClick()
        composeRule.onNodeWithTag("docs_run").performClick()
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithTag("plot_inline", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("card_input_code", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("expand_card", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.onNodeWithTag("zoom_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("plot_code_toggle").assertIsDisplayed()
        val density = composeRule.activity.resources.displayMetrics.density
        val scrimBounds = composeRule.onNodeWithTag("zoom_scrim").fetchSemanticsNode().boundsInWindow
        val titleBounds = composeRule.onNodeWithTag("zoom_title", useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInWindow
        val plotBounds = composeRule.onNodeWithTag("plot_zoom_area").assertIsDisplayed().fetchSemanticsNode().boundsInWindow
        assertTrue("Fullscreen title must stay single-line: ${titleBounds.height} px", titleBounds.height <= 32f * density + 1f)
        assertTrue("Fullscreen plot must occupy the main viewport: plot=${plotBounds.height} scrim=${scrimBounds.height}", plotBounds.height >= scrimBounds.height * 0.4f)
        composeRule.onNodeWithTag("plot_code_toggle").performClick()
        composeRule.onNodeWithTag("plot_code_block", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("zoom_in").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("zoom_close").performClick()
    }

    @Test
    fun multilineCardShowsFullWidthCodeAndWholeCardViewer() {
        val script = listOf(
            "\\\\ multiline demo",
            "a = 2;",
            "b = 3;",
            "c = a + b;",
            "d = c * 2;",
            "e = d + 1;",
            "e",
        ).joinToString("\n")
        composeRule.onNodeWithTag("tab_basic").assertIsSelected()
        composeRule.onNodeWithTag("gp_input").performTextReplacement(script)
        composeRule.onNodeWithTag("key_k44").performClick()
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithTag("history_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("card_input_code", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        val cardBounds = composeRule.onNodeWithTag("history_card").fetchSemanticsNode().boundsInWindow
        val codeBounds = composeRule.onNodeWithTag("card_input_code", useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
        val density = composeRule.activity.resources.displayMetrics.density
        assertTrue(
            "Multi-line code must span the card instead of sitting between %n and expand: code=${codeBounds.width} card=${cardBounds.width}",
            codeBounds.width >= cardBounds.width - 28f * density,
        )
        composeRule.onNodeWithTag("card_input_more", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("expand_card", useUnmergedTree = true).performClick()
        composeRule.onNodeWithTag("zoom_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("zoom_input", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("zoom_copy_input").assertIsDisplayed()
        composeRule.onNodeWithTag("zoom_edit_input").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("result_text", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        composeRule.onNodeWithTag("zoom_copy").assertIsDisplayed()
        composeRule.onNodeWithTag("zoom_close").performClick()
    }

    @Test
    fun portraitKeyboardToggleCollapsesAndRestoresPad() {
        composeRule.onNodeWithTag("math_keyboard").assertIsDisplayed()
        composeRule.onNodeWithTag("keypad_tabs").assertIsDisplayed()
        composeRule.onNodeWithTag("keyboard_toggle").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("math_keyboard").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("math_keyboard").assertDoesNotExist()
        composeRule.onNodeWithTag("keypad_tabs").assertDoesNotExist()
        composeRule.onNodeWithTag("history_list").assertIsDisplayed()
        composeRule.onNodeWithTag("gp_input").assertIsDisplayed()
        composeRule.onNodeWithTag("keyboard_toggle").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("math_keyboard").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("math_keyboard").assertIsDisplayed()
        composeRule.onNodeWithTag("keypad_tabs").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_basic").assertIsSelected()
    }

    @Test
    fun singleLinePlotFullscreenShowsCollapsibleInputBar() {
        resetSessionHistory()
        composeRule.onNodeWithTag("gp_input").performTextReplacement("ploth(x=-3,3,sin(x)/x)")
        composeRule.onNodeWithTag("key_k44").performClick()
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithTag("plot_inline", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("expand_card", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.onNodeWithTag("zoom_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("plot_code_toggle").assertIsDisplayed()
        composeRule.onNodeWithTag("plot_code_toggle").performClick()
        composeRule.onNodeWithTag("plot_code_block", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("zoom_copy_input").assertIsDisplayed()
        composeRule.onNodeWithTag("zoom_edit_input").assertIsDisplayed()
        composeRule.onNodeWithTag("zoom_close").performClick()
    }

    @Test
    fun multiPlotCardAndViewerCanSwitchPlots() {
        resetSessionHistory()
        composeRule.onNodeWithTag("gp_input").performTextReplacement("ploth(x=-3,3,sin(x)); ploth(x=-3,3,cos(x))")
        composeRule.onNodeWithTag("key_k44").performClick()
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithTag("plot_inline", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("card_plot_switcher", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("plot_index", useUnmergedTree = true).assertTextEquals("1 / 2")
        composeRule.onNodeWithTag("plot_next", useUnmergedTree = true).performClick()
        composeRule.onNodeWithTag("plot_index", useUnmergedTree = true).assertTextEquals("2 / 2")
        composeRule.onNodeWithTag("expand_card", useUnmergedTree = true).performClick()
        composeRule.onNodeWithTag("zoom_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("zoom_plot_switcher").assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("zoom_plot_index", useUnmergedTree = true)
                .fetchSemanticsNodes()
                .any { node ->
                    node.config.getOrNull(SemanticsProperties.Text)
                        ?.joinToString("") { it.text } == "2 / 2"
                }
        }
        composeRule.onNodeWithTag("zoom_plot_index", useUnmergedTree = true).assertTextEquals("2 / 2")
        composeRule.onNodeWithTag("zoom_plot_prev").performClick()
        composeRule.onNodeWithTag("zoom_plot_index", useUnmergedTree = true).assertTextEquals("1 / 2")
        composeRule.onNodeWithTag("zoom_close").performClick()
    }

    @Test
    fun documentNewGuardsUnsavedEdits() {
        composeRule.onNodeWithTag("docs_button").performClick()
        composeRule.onNodeWithTag("docs_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("docs_editor").performTextReplacement("draft script")
        composeRule.onNodeWithTag("docs_new").performClick()
        composeRule.onNodeWithTag("docs_unsaved_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("docs_discard_cancel").performClick()
        composeRule.onNodeWithTag("docs_editor").assertTextEquals("draft script")
        composeRule.onNodeWithTag("docs_new").performClick()
        composeRule.onNodeWithTag("docs_discard_confirm").performClick()
        composeRule.onNodeWithTag("docs_editor").assertTextEquals("")
        composeRule.onNodeWithTag("docs_close").performClick()
    }

    @Test
    fun keypadKeysExposeSpokenContentDescriptions() {
        composeRule.onNodeWithTag("tab_fx").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("key_b1").fetchSemanticsNodes().isNotEmpty()
        }
        val sqrt = composeRule.onNodeWithTag("key_b1").fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.ContentDescription)
            ?.joinToString("")
            .orEmpty()
        assertTrue("Square-root key needs a spoken label, got '$sqrt'", sqrt.isNotBlank() && sqrt != "√x")
        composeRule.onNodeWithTag("tab_basic").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("key_k24").fetchSemanticsNodes().isNotEmpty()
        }
        val multiply = composeRule.onNodeWithTag("key_k24").fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.ContentDescription)
            ?.joinToString("")
            .orEmpty()
        assertTrue("Multiply key needs a spoken label, got '$multiply'", multiply.isNotBlank() && multiply != "×")
        val backspace = composeRule.onNodeWithTag("key_k04").fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.ContentDescription)
            ?.joinToString("")
            .orEmpty()
        assertTrue("Backspace key needs a spoken label, got '$backspace'", backspace.isNotBlank() && backspace != "⌫")
    }

    private fun selectBasicKeypad() {
        composeRule.onNodeWithTag("tab_basic").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("key_k32").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("key_k32").assertIsDisplayed()
    }

    private fun resetSessionHistory() {
        composeRule.onNodeWithTag("next_ref").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.onNodeWithTag("settings_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("reset_button").performScrollTo().performClick()
        Espresso.pressBack()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeRule.onNodeWithTag("next_ref").assertTextEquals("%1 =")
                composeRule.onAllNodesWithTag("history_card").fetchSemanticsNodes().isEmpty()
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("next_ref").assertTextEquals("%1 =")
    }
}
