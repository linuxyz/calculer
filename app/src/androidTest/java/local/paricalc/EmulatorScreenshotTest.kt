package local.paricalc

import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class EmulatorScreenshotTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun capturePhase2PhoneScreenshots() {
        composeRule.onNodeWithTag("calculer_root").assertIsDisplayed()
        composeRule.onNodeWithTag("math_keyboard").assertIsDisplayed()
        composeRule.onNodeWithTag("gp_input").performClick()
        composeRule.waitForIdle()
        val imeVisible = ViewCompat.getRootWindowInsets(composeRule.activity.window.decorView)
            ?.isVisible(WindowInsetsCompat.Type.ime()) == true
        org.junit.Assert.assertFalse("System IME must stay hidden in math keypad mode", imeVisible)
        composeRule.onNodeWithTag("app_brand").assertIsDisplayed()
        composeRule.onNodeWithText("Calculer").assertIsDisplayed()
        assertTopBarClearsStatusBar()
        assertKeypadSitsAboveNavBar()

        val initialTabs = assertFixedCategoryTabs("tab_")
        composeRule.onNodeWithTag("tab_matrix").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("key_m1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("key_m1").assertIsDisplayed()
        composeRule.onNodeWithTag("key_m23").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_fx").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("key_b1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("key_b1").assertIsDisplayed()
        composeRule.onNodeWithTag("key_f10").assertIsDisplayed()
        composeRule.onNodeWithTag("key_f11").assertIsDisplayed()
        composeRule.onNodeWithText("|x|").assertIsDisplayed()
        composeRule.onNodeWithText("floor").assertIsDisplayed()
        composeRule.onNodeWithText("ceil").assertIsDisplayed()
        assertTrue("Changing categories must not move the tabs", initialTabs == assertFixedCategoryTabs("tab_"))
        capture("11_fx_keypad.png")
        composeRule.onNodeWithTag("tab_nt").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("key_n1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("key_n1").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_plot").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("key_p1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("key_p1").assertIsDisplayed()
        composeRule.onNodeWithText("curve").assertIsDisplayed()
        composeRule.onNodeWithText("XY data").assertIsDisplayed()
        composeRule.onNodeWithText("window").assertIsDisplayed()
        composeRule.onNodeWithText("new window").assertIsDisplayed()
        composeRule.onNodeWithText("pen move").assertIsDisplayed()
        composeRule.onNodeWithTag("key_p23").assertIsDisplayed()
        composeRule.onNodeWithTag("key_k44").assertIsDisplayed()
        capture("10_plot_keypad.png")
        val beforeCatalog = catalogFooterBounds()
        composeRule.onNodeWithTag("key_catalog").performClick()
        composeRule.onNodeWithTag("keypad_catalog").assertIsDisplayed()
        composeRule.onNodeWithTag("key_catalog").assertIsSelected()
        composeRule.onNodeWithTag("key_k44").assertIsDisplayed()
        composeRule.onNodeWithTag("key_p1").assertDoesNotExist()
        val catalogSearch = composeRule.onNodeWithTag("catalog_search").assertIsDisplayed()
        val searchBounds = catalogSearch.fetchSemanticsNode().boundsInWindow
        val catalogBounds = composeRule.onNodeWithTag("key_catalog").fetchSemanticsNode().boundsInWindow
        assertTrue(searchBounds.right <= catalogBounds.left && searchBounds.center.y in catalogBounds.top..catalogBounds.bottom)
        assertTrue("Opening the catalog must not resize or move footer keys", beforeCatalog == catalogFooterBounds())
        catalogSearch.performTextReplacement("no_such_pari_function")
        composeRule.onNodeWithTag("catalog_ploth").assertDoesNotExist()
        catalogSearch.performTextReplacement("ploth")
        capture("12_plot_catalog.png")
        composeRule.onNodeWithTag("catalog_ploth").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("param_hint").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("param_hint").assertIsDisplayed()
        composeRule.onNodeWithTag("help_button").performClick()
        composeRule.onNodeWithTag("help_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("param_hint").assertDoesNotExist()
        composeRule.onNodeWithTag("help_close").performClick()
        composeRule.onNodeWithTag("param_hint").assertIsDisplayed()
        composeRule.onNodeWithTag("key_catalog").assertIsSelected().performClick()
        composeRule.onNodeWithTag("key_catalog").assertIsNotSelected()
        composeRule.onNodeWithTag("keypad_catalog").assertDoesNotExist()
        catalogSearch.assertDoesNotExist()
        assertTrue("Closing the catalog must not resize or move footer keys", beforeCatalog == catalogFooterBounds())
        composeRule.onNodeWithTag("key_p1").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_basic").assertIsDisplayed().performClick()

        evaluate("factor(2^64 + 1)", expectedCards = 1)
        evaluate("[1, 2; 3, 4]^2", expectedCards = 2)
        composeRule.onAllNodesWithTag("history_card")[0].assertIsDisplayed()
        composeRule.onNodeWithTag("evaluate_button").assertDoesNotExist()
        composeRule.onNodeWithTag("latest_ref", useUnmergedTree = true).performScrollTo()
        val latestRefNode = composeRule.onNodeWithTag("latest_ref", useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode()
        val latestRefText = latestRefNode.config.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text }.orEmpty()
        assertTrue("Latest badge should show only %n, got '$latestRefText'", latestRefText.matches(Regex("%\\d+")))
        composeRule.onNodeWithText("Current", substring = true).assertDoesNotExist()
        assertTrue(
            "Matrix cards should render the aligned matrix view",
            composeRule.onAllNodesWithTag("matrix_view", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty(),
        )
        val latestBadge = latestRefNode.boundsInWindow
        val expandersAfterEval = composeRule.onAllNodesWithTag("expand_card", useUnmergedTree = true)
        val latestExpand = expandersAfterEval[expandersAfterEval.fetchSemanticsNodes().lastIndex].fetchSemanticsNode().boundsInWindow
        val heightSlack = 8f * composeRule.activity.resources.displayMetrics.density
        assertTrue(
            "Expand control must share the %n badge row and height",
            kotlin.math.abs(latestExpand.center.y - latestBadge.center.y) <= 2f &&
                kotlin.math.abs(latestExpand.height - latestBadge.height) <= heightSlack,
        )
        composeRule.onNodeWithTag("math_keyboard").assertIsDisplayed()
        composeRule.waitForIdle()
        capture("01_portrait_calculator.png")

        val resultTextsBeforePlot = composeRule.onAllNodesWithTag("result_text", useUnmergedTree = true).fetchSemanticsNodes().size
        evaluate("ploth(x=-3,3,sin(x)/x)", expectedCards = 3)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("plot_inline", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        val plotCards = composeRule.onAllNodesWithTag("plot_inline", useUnmergedTree = true)
        plotCards[plotCards.fetchSemanticsNodes().lastIndex].performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("[-3.000000000000000000", substring = true).assertDoesNotExist()
        assertTrue(
            "Inline plot cards should hide the PARI bounding-box vector in Calculator mode",
            composeRule.onAllNodesWithTag("result_text", useUnmergedTree = true).fetchSemanticsNodes().size == resultTextsBeforePlot,
        )
        composeRule.waitForIdle()
        capture("02_plot_inline.png")

        val expanders = composeRule.onAllNodesWithTag("expand_card", useUnmergedTree = true)
        expanders[expanders.fetchSemanticsNodes().lastIndex].performClick()
        composeRule.onNodeWithTag("zoom_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("zoom_scrim").assertIsDisplayed()
        composeRule.onNodeWithTag("zoom_in").assertIsDisplayed()
        composeRule.onNodeWithTag("zoom_out").assertIsDisplayed()
        composeRule.onNodeWithTag("zoom_fit").assertIsDisplayed()
        composeRule.onNodeWithTag("export_svg").assertIsDisplayed()
        composeRule.onNodeWithTag("export_png").assertIsDisplayed()
        val screenWidth = composeRule.activity.window.decorView.width.toFloat()
        val svgBounds = composeRule.onNodeWithTag("export_svg").fetchSemanticsNode().boundsInWindow
        val pngBounds = composeRule.onNodeWithTag("export_png").fetchSemanticsNode().boundsInWindow
        assertTrue("SVG export must stay fully inside the screen: right=${svgBounds.right} screen=$screenWidth", svgBounds.right <= screenWidth + 0.5f && svgBounds.left >= 0f)
        assertTrue("PNG export must stay fully inside the screen: right=${pngBounds.right} screen=$screenWidth", pngBounds.right <= screenWidth + 0.5f && pngBounds.left >= 0f)
        composeRule.waitForIdle()
        capture("03_plot_zoom_overlay.png")
        composeRule.onNodeWithTag("zoom_close").performClick()

        composeRule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("landscape_display").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithTag("floating_keyboard").fetchSemanticsNodes().isEmpty()) {
            composeRule.onNodeWithTag("keyboard_toggle_pill").performClick()
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("floating_keyboard").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("floating_keyboard").assertIsDisplayed()
        composeRule.onNodeWithTag("land_tab_basic").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("key_k41").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("key_k41").assertIsDisplayed()
        composeRule.onNodeWithTag("key_k44").assertIsDisplayed()
        composeRule.onNodeWithTag("keyboard_drag_handle").assertIsDisplayed()
        assertFixedCategoryTabs("land_tab_")
        composeRule.onNodeWithTag("dock_toggle").assertIsDisplayed()
        composeRule.onNodeWithTag("keyboard_collapse").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("dock_left").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("dock_right").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("════").fetchSemanticsNodes().isEmpty())
        composeRule.waitForIdle()
        capture("04_landscape_floating_keyboard.png")
        composeRule.onNodeWithTag("land_tab_plot").assertIsDisplayed().performClick()
        val landscapeFooter = catalogFooterBounds()
        composeRule.onNodeWithTag("key_catalog").performClick()
        composeRule.onNodeWithTag("catalog_search").assertIsDisplayed()
        assertTrue("Landscape footer must keep its size with the catalog open", landscapeFooter == catalogFooterBounds())
        capture("04c_landscape_catalog.png")
        composeRule.onNodeWithTag("key_catalog").performClick()
        composeRule.onNodeWithTag("catalog_search").assertDoesNotExist()
        assertTrue("Landscape footer must keep its size after closing the catalog", landscapeFooter == catalogFooterBounds())
        composeRule.onNodeWithTag("land_tab_basic").performClick()
        val dragHandle = composeRule.onNodeWithTag("keyboard_drag_handle")
        val initialHandle = dragHandle.fetchSemanticsNode().boundsInRoot
        val root = composeRule.onNodeWithTag("calculer_root")
        val dragStart = initialHandle.center - root.fetchSemanticsNode().boundsInRoot.topLeft
        root.performTouchInput {
            val targetX = if (dragStart.x > width / 2f) 1f else width - 2f
            swipe(dragStart, Offset(targetX, 1f))
        }
        dragHandle.assertIsDisplayed()
        val movedHandle = dragHandle.fetchSemanticsNode().boundsInRoot
        assertTrue("Dragging keeps the entire handle visible", movedHandle.width >= initialHandle.width - 1f)
        assertTrue("Dragging keeps the entire handle visible", movedHandle.height >= initialHandle.height - 1f)
        assertTrue("The handle moved", movedHandle.center != initialHandle.center)
        capture("04b_landscape_keyboard_at_edge.png")

        composeRule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("math_keyboard").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("docs_button").performClick()
        composeRule.onNodeWithTag("docs_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("docs_open").assertIsDisplayed()
        composeRule.onNodeWithTag("docs_editor").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("docs_browser").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("docs_examples").performClick()
        composeRule.onNodeWithTag("docs_examples_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("docs_bundled_01_fermat_and_mersenne.gp").performClick()
        composeRule.onNodeWithTag("docs_insert").assertIsDisplayed()
        composeRule.onNodeWithTag("docs_editor").assertIsDisplayed()
        composeRule.waitForIdle()
        capture("05_document_manager.png")
        composeRule.onNodeWithTag("docs_close").performClick()

        composeRule.onNodeWithTag("help_button").performClick()
        composeRule.onNodeWithTag("help_overlay").assertIsDisplayed()
        val headerBounds = composeRule.onNodeWithTag("help_header", useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
        val titleBounds = composeRule.onNodeWithTag("help_title", useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
        val closeBounds = composeRule.onNodeWithTag("help_close").assertIsDisplayed().fetchSemanticsNode().boundsInWindow
        val helpSearchBounds = composeRule.onNodeWithTag("help_search").assertIsDisplayed().fetchSemanticsNode().boundsInWindow
        val density = composeRule.activity.resources.displayMetrics.density
        assertTrue("Help header must be 36 dp tall", kotlin.math.abs(headerBounds.height - 36f * density) <= 1f)
        assertTrue("Help search should be no more than 32 dp tall", helpSearchBounds.height <= 32f * density + 1f)
        assertTrue("Close should be on the title row", titleBounds.right <= closeBounds.left && titleBounds.center.y in closeBounds.top..closeBounds.bottom)
        composeRule.onNodeWithTag("help_cat_all").assertIsDisplayed()
        val numberTheory = composeRule.onNodeWithTag("help_cat_number_theory").performScrollTo().assertIsDisplayed().fetchSemanticsNode().boundsInWindow
        val helpOverlay = composeRule.onNodeWithTag("help_overlay").fetchSemanticsNode().boundsInWindow
        assertTrue("Number theory chip must stay fully visible", numberTheory.right <= helpOverlay.right + 1f && numberTheory.left >= helpOverlay.left - 1f)
        composeRule.onNodeWithTag("help_cat_number_theory").assertIsDisplayed()
        composeRule.waitForIdle()
        capture("06_help_examples.png")
        composeRule.onNodeWithTag("help_close").performClick()
        composeRule.onNodeWithTag("help_overlay").assertDoesNotExist()

        composeRule.onNodeWithTag("gp_input").performTextReplacement("?ploth")
        composeRule.onNodeWithTag("key_k44").performClick()
        composeRule.onNodeWithTag("help_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("help_search").assertTextEquals("ploth")
        val plothReference = composeRule.onNodeWithTag("help_reference_ploth", useUnmergedTree = true)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("help_reference_ploth", useUnmergedTree = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        plothReference.performScrollTo()
        composeRule.waitForIdle()
        capture("13_pari_reference.png")
        plothReference.assertIsDisplayed()
        composeRule.onNodeWithTag("help_close").performClick()
        composeRule.onNodeWithTag("gp_input").performTextReplacement("")

        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.onNodeWithTag("settings_panel").assertIsDisplayed()
        for ((tag, title, filename) in listOf(
            Triple("lang_zh", "设置", "14_settings_zh.png"),
            Triple("lang_en", "Settings", "15_settings_en.png"),
            Triple("lang_fr", "Réglages", "16_settings_fr.png"),
        )) {
            composeRule.onNodeWithTag("language_picker").performScrollTo().performClick()
            composeRule.onNodeWithTag(tag).performClick()
            val (languageLabel, precisionLabel) = when (tag) {
                "lang_zh" -> "界面语言" to "精度 \\p"
                "lang_fr" -> "Langue" to "Précision \\p"
                else -> "Language" to "Precision \\p"
            }
            assertInlineSetting(languageLabel, "language_picker")
            assertInlineSetting(precisionLabel, "precision_19")
            composeRule.onNodeWithTag("settings_back").performScrollTo()
            composeRule.onNodeWithText(title).assertIsDisplayed()
            capture(filename)
            composeRule.onNodeWithTag("settings_back").performClick()
            assertFixedCategoryTabs("tab_")
            composeRule.onNodeWithTag("settings_button").performClick()
        }
        composeRule.onNodeWithTag("language_picker").performScrollTo().performClick()
        composeRule.onNodeWithTag("lang_system").performClick()
        composeRule.onNodeWithTag("settings_about").performScrollTo()
        composeRule.onNodeWithTag("settings_about").assertIsDisplayed()
        composeRule.onNodeWithTag("licenses_open").performScrollTo()
        composeRule.onNodeWithTag("licenses_open").assertIsDisplayed()
        composeRule.waitForIdle()
        capture("07_settings.png")
        composeRule.onNodeWithTag("licenses_open").performClick()
        composeRule.onNodeWithTag("licenses_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("license_pari").assertIsDisplayed()
        composeRule.onNodeWithTag("license_stix").performScrollTo()
        composeRule.onNodeWithTag("license_stix").assertIsDisplayed()
        composeRule.onNodeWithTag("licenses_close").performClick()

        composeRule.onNodeWithTag("theme_editor_open").performScrollTo()
        composeRule.onNodeWithTag("theme_editor_open").performClick()
        composeRule.onNodeWithTag("theme_editor").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_mode_selector").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_preset_classic-light").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_preset_solarized-light").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_preset_github-light").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_preset_catppuccin-latte").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_preset_gruvbox-light").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_share").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_export").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_copy_json").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_import").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_paste_json").assertIsDisplayed()
        composeRule.waitForIdle()
        capture("08_theme_editor.png")
        composeRule.onNodeWithTag("theme_section_display").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_input_font").performScrollTo()
        composeRule.onNodeWithTag("theme_input_font").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_input_size").performScrollTo()
        composeRule.onNodeWithTag("theme_input_size").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_input_color").performScrollTo()
        composeRule.onNodeWithTag("theme_input_color").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_section_keyboard").performScrollTo().performClick()
        composeRule.onNodeWithTag("theme_keyboard_math").performScrollTo().assertIsSelected()
        composeRule.onNodeWithTag("theme_section_display").performScrollTo().performClick()

        composeRule.onNodeWithTag("theme_target_dark").performScrollTo()
        composeRule.onNodeWithTag("theme_target_dark").performClick()
        composeRule.onNodeWithTag("theme_preset_midnight-dark").performScrollTo()
        composeRule.onNodeWithTag("theme_preset_midnight-dark").performClick()
        composeRule.onNodeWithTag("theme_apply").performScrollTo()
        composeRule.onNodeWithTag("theme_apply").performClick()
        composeRule.onNodeWithTag("theme_editor_back").performClick()
        composeRule.onNodeWithTag("settings_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_dark").performScrollTo()
        composeRule.onNodeWithTag("theme_dark").performClick()
        composeRule.onNodeWithTag("settings_back").performClick()
        composeRule.onNodeWithTag("calculer_root").assertIsDisplayed()
        composeRule.onNodeWithTag("math_keyboard").assertIsDisplayed()
        composeRule.waitForIdle()
        capture("09_dark_theme_applied.png")
    }

    @Test
    fun captureLatexFormulaCardsBesidePlainNumberAndMatrix() {
        composeRule.onNodeWithTag("calculer_root").assertIsDisplayed()
        evaluate("2 + 2", expectedCards = 1)
        composeRule.onNodeWithTag("result_text", useUnmergedTree = true).assertIsDisplayed()
        org.junit.Assert.assertTrue(
            "Plain integers must stay selectable text",
            composeRule.onAllNodesWithTag("result_latex", useUnmergedTree = true).fetchSemanticsNodes().isEmpty(),
        )

        evaluate("[1, 2; 3, 4]", expectedCards = 2)
        composeRule.onNodeWithTag("matrix_view", useUnmergedTree = true).assertIsDisplayed()

        evaluate("bernfrac(10)", expectedCards = 3)
        evaluate("sin(x) + O(x^7)", expectedCards = 4)
        evaluate("(x+1)^4/(x^2-1)", expectedCards = 5)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("result_latex", useUnmergedTree = true).fetchSemanticsNodes().size >= 3
        }
        val cards = composeRule.onAllNodesWithTag("history_card")
        cards[cards.fetchSemanticsNodes().lastIndex].performScrollTo()
        composeRule.waitForIdle()
        capture("17_latex_formulas.png")

        val expanders = composeRule.onAllNodesWithTag("expand_card", useUnmergedTree = true)
        expanders[expanders.fetchSemanticsNodes().lastIndex].performClick()
        composeRule.onNodeWithTag("zoom_overlay").assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("result_latex", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithTag("result_latex", useUnmergedTree = true)[0].assertIsDisplayed()
        composeRule.waitForIdle()
        capture("18_latex_fullscreen.png")
        composeRule.onNodeWithTag("zoom_close").performClick()
    }

    private fun catalogFooterBounds(): List<Rect> = listOf("key_k40", "key_catalog", "key_k44").map { tag ->
        composeRule.onNodeWithTag(tag).assertIsDisplayed().fetchSemanticsNode().boundsInWindow
    }

    private fun assertFixedCategoryTabs(tagPrefix: String): List<Rect> {
        val stripTag = "${tagPrefix.removeSuffix("tab_")}keypad_tabs"
        val strip = composeRule.onNodeWithTag(stripTag).assertIsDisplayed().fetchSemanticsNode()
        assertTrue("$stripTag should not scroll", SemanticsActions.ScrollBy !in strip.config)
        val tabs = listOf("basic", "fx", "nt", "algebra", "matrix", "plot").map { category ->
            composeRule.onNodeWithTag("$tagPrefix$category").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        }
        assertTrue("All category tabs must fit in order", tabs.zipWithNext().all { (first, second) -> first.right <= second.left })
        assertTrue("Algebra should be wider than the short function label", tabs[3].width > tabs[1].width)
        return tabs
    }

    private fun assertTopBarClearsStatusBar() {
        composeRule.waitForIdle()
        val activity = composeRule.activity
        val decor = activity.window.decorView
        val insets = ViewCompat.getRootWindowInsets(decor)
        val statusTop = insets?.getInsets(
            WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout(),
        )?.top ?: 0
        val topBarBounds = composeRule.onNodeWithTag("top_bar").fetchSemanticsNode().boundsInWindow
        val topBarTop = topBarBounds.top
        assertTrue(
            "Top bar should sit below the status bar/cutout: topBarTop=$topBarTop statusTop=$statusTop",
            topBarTop + 1f >= statusTop,
        )
        val density = activity.resources.displayMetrics.density
        val docsBounds = composeRule.onNodeWithTag("docs_button").assertIsDisplayed().fetchSemanticsNode().boundsInWindow
        val helpBounds = composeRule.onNodeWithTag("help_button").assertIsDisplayed().fetchSemanticsNode().boundsInWindow
        val settingsBounds = composeRule.onNodeWithTag("settings_button").assertIsDisplayed().fetchSemanticsNode().boundsInWindow
        val brandBounds = composeRule.onNodeWithTag("app_brand").assertIsDisplayed().fetchSemanticsNode().boundsInWindow
        val settingsInset = topBarBounds.right - settingsBounds.right
        val expectedInset = 6f * density
        assertTrue("Settings must keep a 48 dp touch target", settingsBounds.width + 1f >= 48f * density && settingsBounds.height + 1f >= 48f * density)
        assertTrue("Docs must keep a 48 dp touch target", docsBounds.width + 1f >= 48f * density && docsBounds.height + 1f >= 48f * density)
        assertTrue("Help must keep a 48 dp touch target", helpBounds.width + 1f >= 48f * density && helpBounds.height + 1f >= 48f * density)
        assertTrue("Toolbar actions should be grouped tightly", kotlin.math.abs(helpBounds.left - docsBounds.right) <= 1f)
        assertTrue("Toolbar actions should be grouped tightly", kotlin.math.abs(settingsBounds.left - helpBounds.right) <= 1f)
        assertTrue(
            "Top bar actions should align tightly to the right with a 6 dp trailing inset: $settingsInset px",
            settingsInset in (expectedInset - 1f)..(expectedInset + 1f),
        )
        assertTrue("Brand should stay aligned to the left", brandBounds.left - topBarBounds.left <= 16f * density)
    }

    private fun assertInlineSetting(label: String, controlTag: String) {
        val control = composeRule.onNodeWithTag(controlTag).performScrollTo().assertIsDisplayed()
        val controlBounds = control.fetchSemanticsNode().boundsInWindow
        val labelBounds = composeRule.onNodeWithText(label).assertIsDisplayed().fetchSemanticsNode().boundsInWindow
        assertTrue("$controlTag should be to the right of its label", labelBounds.right <= controlBounds.left)
        assertTrue("$controlTag should be centered on the label row", labelBounds.center.y in controlBounds.top..controlBounds.bottom)
    }

    private fun assertKeypadSitsAboveNavBar() {
        composeRule.waitForIdle()
        val activity = composeRule.activity
        val decor = activity.window.decorView
        val insets = ViewCompat.getRootWindowInsets(decor)
        val navBottom = insets?.getInsets(WindowInsetsCompat.Type.navigationBars())?.bottom ?: 0
        val keyboardBottom = composeRule.onNodeWithTag("math_keyboard").fetchSemanticsNode().boundsInWindow.bottom
        val windowBottom = decor.height.toFloat()
        val contentBottom = (windowBottom - navBottom).coerceAtLeast(0f)
        assertTrue(
            "Keypad should remain above the navigation bar: keyboardBottom=$keyboardBottom contentBottom=$contentBottom navBottom=$navBottom",
            keyboardBottom <= contentBottom + 2f,
        )
        val extra = contentBottom - keyboardBottom
        val maxExtra = 72f * activity.resources.displayMetrics.density
        assertTrue(
            "Keypad should sit flush above the nav inset without an extra blank row: extra=$extra maxExtra=$maxExtra",
            extra <= maxExtra,
        )
    }

    private fun evaluate(expression: String, expectedCards: Int) {
        val before = composeRule.onAllNodesWithTag("history_card").fetchSemanticsNodes().size
        composeRule.onNodeWithTag("gp_input").performTextReplacement(expression)
        composeRule.onNodeWithTag("key_k44").performClick()
        composeRule.waitUntil(timeoutMillis = 20_000) {
            val count = composeRule.onAllNodesWithTag("history_card").fetchSemanticsNodes().size
            count >= expectedCards && count > before
        }
        composeRule.waitForIdle()
    }

    private fun capture(filename: String) {
        composeRule.waitForIdle()
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        Thread.sleep(300)
        val bitmap = captureActivityBitmap()
        assertTrue("Screenshot $filename was blank", hasVisiblePixels(bitmap))
        val activity = composeRule.activity
        val dirs = listOfNotNull(
            File("/sdcard/Download/calculer-screenshots"),
            activity.getExternalFilesDir("screenshots"),
            File(activity.filesDir, "screenshots"),
        )
        dirs.forEach { dir ->
            dir.mkdirs()
            FileOutputStream(File(dir, filename)).use { output ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            }
        }
        bitmap.recycle()
    }

    private fun captureActivityBitmap(): Bitmap {
        val activity = composeRule.activity
        lateinit var bitmap: Bitmap
        composeRule.runOnUiThread {
            val view = activity.window.decorView
            bitmap = Bitmap.createBitmap(
                view.width.coerceAtLeast(1),
                view.height.coerceAtLeast(1),
                Bitmap.Config.ARGB_8888,
            )
            view.draw(Canvas(bitmap))
        }
        return bitmap
    }

    private fun hasVisiblePixels(bitmap: Bitmap): Boolean {
        val stepX = (bitmap.width / 24).coerceAtLeast(1)
        val stepY = (bitmap.height / 24).coerceAtLeast(1)
        var visible = 0
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                if (bitmap.getPixel(x, y) and 0x00FFFFFF != 0) {
                    visible += 1
                    if (visible >= 8) return true
                }
                x += stepX
            }
            y += stepY
        }
        return false
    }
}
