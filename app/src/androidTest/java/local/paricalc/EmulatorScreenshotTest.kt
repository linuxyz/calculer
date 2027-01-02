package local.paricalc

import android.content.pm.ActivityInfo
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EmulatorScreenshotTest {
    @get:Rule(order = 0)
    val clearHistory = ClearPersistedHistoryRule()

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun capturePhase2PhoneScreenshots() {
        composeRule.onNodeWithTag("calculer_root").assertIsDisplayed()
        composeRule.onNodeWithTag("math_keyboard").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_basic").assertIsDisplayed().assertIsSelected()
        composeRule.onNodeWithTag("key_k32").assertIsDisplayed()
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
        captureEmulatorScreenshot(composeRule, "11_fx_keypad.png")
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
        captureEmulatorScreenshot(composeRule, "10_plot_keypad.png")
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
        captureEmulatorScreenshot(composeRule, "12_plot_catalog.png")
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

        evaluate("factor(2^64 + 1)")
        evaluate("[1, 2; 3, 4]^2")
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
        captureEmulatorScreenshot(composeRule, "01_portrait_calculator.png")

        val resultTextsBeforePlot = composeRule.onAllNodesWithTag("result_text", useUnmergedTree = true).fetchSemanticsNodes().size
        evaluate("ploth(x=-3,3,sin(x)/x)")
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
        captureEmulatorScreenshot(composeRule, "02_plot_inline.png")

        val expanders = composeRule.onAllNodesWithTag("expand_card", useUnmergedTree = true)
        expanders[expanders.fetchSemanticsNodes().lastIndex].performClick()
        composeRule.onNodeWithTag("zoom_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("zoom_scrim").assertIsDisplayed()
        composeRule.onNodeWithTag("zoom_in").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("zoom_out").assertIsDisplayed()
        composeRule.onNodeWithTag("zoom_fit").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("export_svg").assertIsDisplayed()
        composeRule.onNodeWithTag("export_png").assertIsDisplayed()
        val screenWidth = composeRule.activity.window.decorView.width.toFloat()
        val svgBounds = composeRule.onNodeWithTag("export_svg").fetchSemanticsNode().boundsInWindow
        val pngBounds = composeRule.onNodeWithTag("export_png").fetchSemanticsNode().boundsInWindow
        assertTrue("SVG export must stay fully inside the screen: right=${svgBounds.right} screen=$screenWidth", svgBounds.right <= screenWidth + 0.5f && svgBounds.left >= 0f)
        assertTrue("PNG export must stay fully inside the screen: right=${pngBounds.right} screen=$screenWidth", pngBounds.right <= screenWidth + 0.5f && pngBounds.left >= 0f)
        composeRule.waitForIdle()
        captureEmulatorScreenshot(composeRule, "03_plot_zoom_overlay.png")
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
        composeRule.onNodeWithTag("keyboard_toggle").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("dock_toggle").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("keyboard_collapse").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("dock_left").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("dock_right").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("════").fetchSemanticsNodes().isEmpty())
        assertLandscapeKeysUncrushed()
        composeRule.waitForIdle()
        captureEmulatorScreenshot(composeRule, "04_landscape_floating_keyboard.png")
        composeRule.onNodeWithTag("land_tab_plot").assertIsDisplayed().performClick()
        val landscapeFooter = catalogFooterBounds()
        composeRule.onNodeWithTag("key_catalog").performClick()
        composeRule.onNodeWithTag("catalog_search").assertIsDisplayed()
        assertTrue("Landscape footer must keep its size with the catalog open", landscapeFooter == catalogFooterBounds())
        captureEmulatorScreenshot(composeRule, "04c_landscape_catalog.png")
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
        captureEmulatorScreenshot(composeRule, "04b_landscape_keyboard_at_edge.png")
        composeRule.onNodeWithTag("keyboard_toggle").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("floating_keyboard").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("floating_keyboard").assertDoesNotExist()
        composeRule.onNodeWithTag("keyboard_toggle").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("floating_keyboard").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("floating_keyboard").assertIsDisplayed()
        composeRule.onNodeWithTag("keyboard_drag_handle").assertIsDisplayed()
        assertLandscapeKeysUncrushed()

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
        captureEmulatorScreenshot(composeRule, "05_document_manager.png")
        composeRule.onNodeWithTag("docs_close").performClick()

        composeRule.onNodeWithTag("help_button").performClick()
        composeRule.onNodeWithTag("help_overlay").assertIsDisplayed()
        val headerBounds = composeRule.onNodeWithTag("help_header", useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
        val titleBounds = composeRule.onNodeWithTag("help_title", useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
        val closeBounds = composeRule.onNodeWithTag("help_close").assertIsDisplayed().fetchSemanticsNode().boundsInWindow
        val helpSearchBounds = composeRule.onNodeWithTag("help_search").assertIsDisplayed().fetchSemanticsNode().boundsInWindow
        val density = composeRule.activity.resources.displayMetrics.density
        assertTrue("Help header must be 36 dp tall", kotlin.math.abs(headerBounds.height - 36f * density) <= 1f)
        val categoryDropdown = composeRule.onNodeWithTag("help_category_dropdown").assertIsDisplayed()
        val categoryBounds = categoryDropdown.fetchSemanticsNode().boundsInWindow
        val helpOverlay = composeRule.onNodeWithTag("help_overlay").fetchSemanticsNode().boundsInWindow
        assertTrue("Help search and category dropdown must have identical heights and edges",
            kotlin.math.abs(helpSearchBounds.top - categoryBounds.top) <= 1f &&
            kotlin.math.abs(helpSearchBounds.bottom - categoryBounds.bottom) <= 1f)
        assertTrue("Help search and dropdown must be on the same row",
            helpSearchBounds.left >= helpOverlay.left && helpSearchBounds.right <= categoryBounds.left &&
            categoryBounds.right <= helpOverlay.right)
        assertTrue("Help category dropdown must remain compact", categoryBounds.width <= 128f * density + 1f)
        assertTrue("Close should be on the title row", titleBounds.right <= closeBounds.left && titleBounds.center.y in closeBounds.top..closeBounds.bottom)
        composeRule.onNodeWithTag("help_cat_all").assertDoesNotExist()
        val clearSearch = composeRule.onNodeWithTag("help_search_clear", useUnmergedTree = true)
        clearSearch.assertDoesNotExist()
        composeRule.onNode(
            hasText("x + y") and hasAnyAncestor(hasTestTag("help_example_basic-fraction")),
            useUnmergedTree = true,
        ).assertIsDisplayed()
        composeRule.onNode(
            hasText("sum of x and y.") and hasAnyAncestor(hasTestTag("help_example_basic-fraction")),
            useUnmergedTree = true,
        ).assertIsDisplayed()
        composeRule.waitForIdle()
        captureEmulatorScreenshot(composeRule, "06_help_examples.png")

        categoryDropdown.performClick()
        composeRule.onNodeWithTag("help_cat_all").assertIsDisplayed().assertIsSelected()
        for (category in listOf(
            "reference", "basic_calculator", "number_theory", "polynomials_algebra",
            "linear_algebra", "calculus_special", "plotting", "elliptic_lfunctions", "cool_showcases",
        )) {
            composeRule.onNodeWithTag("help_cat_" + category).assertExists().assertIsNotSelected()
        }
        composeRule.onNodeWithTag("help_cat_number_theory").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("help_categories").assertDoesNotExist()
        composeRule.onNodeWithTag("help_category_selected", useUnmergedTree = true).assertTextEquals("Number theory")
        composeRule.onNodeWithTag("help_example_nt-factor", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("help_example_basic-fraction", useUnmergedTree = true).assertDoesNotExist()

        composeRule.onNodeWithTag("help_search").performTextReplacement("isprime")
        clearSearch.assertIsDisplayed()
        val clearBounds = clearSearch.fetchSemanticsNode().boundsInWindow
        assertTrue("Clear search button must be inside the search field",
            clearBounds.left >= helpSearchBounds.left - 1f && clearBounds.right <= helpSearchBounds.right + 1f &&
            clearBounds.top >= helpSearchBounds.top - 1f && clearBounds.bottom <= helpSearchBounds.bottom + 1f)
        clearSearch.performClick()
        assertTrue(
            "Clear search must remove the entire query",
            composeRule.onNodeWithTag("help_search").fetchSemanticsNode()
                .config[SemanticsProperties.EditableText].text.isEmpty(),
        )
        clearSearch.assertDoesNotExist()
        composeRule.onNodeWithTag("help_example_nt-factor", useUnmergedTree = true).assertIsDisplayed()

        categoryDropdown.performClick()
        composeRule.onNodeWithTag("help_cat_number_theory").performScrollTo().assertIsSelected()
        composeRule.onNodeWithTag("help_cat_elliptic_lfunctions").performScrollTo().assertIsDisplayed().performClick()
        val longCategoryBounds = categoryDropdown.fetchSemanticsNode().boundsInWindow
        assertTrue("Long category names must not expand the dropdown", longCategoryBounds.width <= 128f * density + 1f)
        assertTrue("Long category names must not change the dropdown height",
            kotlin.math.abs(longCategoryBounds.height - helpSearchBounds.height) <= 1f)

        categoryDropdown.performClick()
        composeRule.onNodeWithTag("help_cat_reference").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("help_category_selected", useUnmergedTree = true).assertTextEquals("PARI/GP")
        composeRule.onNodeWithTag("help_example_ell-init", useUnmergedTree = true).assertDoesNotExist()

        categoryDropdown.performClick()
        composeRule.onNodeWithTag("help_cat_all").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("help_category_selected", useUnmergedTree = true).assertTextEquals("All")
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
        captureEmulatorScreenshot(composeRule, "13_pari_reference.png")
        plothReference.assertIsDisplayed()
        composeRule.onNodeWithTag("help_prototype_ploth", useUnmergedTree = true)
            .assertIsDisplayed()
            .assertTextEquals("ploth(X=a,b,expr,{flag=0},{n=0})")
        composeRule.onNodeWithTag("help_search_clear", useUnmergedTree = true).assertIsDisplayed().performClick()
        assertTrue(
            composeRule.onNodeWithTag("help_search").fetchSemanticsNode()
                .config[SemanticsProperties.EditableText].text.isEmpty(),
        )
        composeRule.onNodeWithTag("help_search_clear", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithTag("help_search").performTextReplacement("ploth")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("help_prototype_ploth", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("help_prototype_ploth", useUnmergedTree = true).performClick()
        composeRule.onNodeWithTag("help_overlay").assertDoesNotExist()
        val afterLookup = composeRule.onNodeWithTag("gp_input").fetchSemanticsNode()
            .config[SemanticsProperties.EditableText].text
        assertTrue(afterLookup == "ploth(" || afterLookup == "ploth()")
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
            assertStackedSetting(precisionLabel, "precision_19")
            assertSettingsControlsUnclipped(tag)
            composeRule.onNodeWithTag("settings_back").performScrollTo()
            composeRule.onNodeWithText(title).assertIsDisplayed()
            captureEmulatorScreenshot(composeRule, filename)
            composeRule.onNodeWithTag("settings_back").performClick()
            assertFixedCategoryTabs("tab_")
            composeRule.onNodeWithTag("settings_button").performClick()
        }
        composeRule.onNodeWithTag("language_picker").performScrollTo().performClick()
        composeRule.onNodeWithTag("lang_system").performClick()
        composeRule.onNodeWithTag("settings_back").performScrollTo()
        assertSettingsControlsUnclipped(currentSettingsLanguageTag())
        composeRule.onNodeWithTag("settings_about").performScrollTo()
        composeRule.onNodeWithTag("settings_about").assertIsDisplayed()
        composeRule.onNodeWithTag("licenses_open").performScrollTo()
        composeRule.onNodeWithTag("licenses_open").assertIsDisplayed()
        composeRule.waitForIdle()
        captureEmulatorScreenshot(composeRule, "07_settings.png")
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
        captureEmulatorScreenshot(composeRule, "08_theme_editor.png")
        revealTag("theme_section_display")
        revealTag("theme_input_font")
        revealTag("theme_input_size")
        revealTag("theme_input_color")
        revealTag("theme_section_keyboard")
        composeRule.onNodeWithTag("theme_section_keyboard").performClick()
        revealTag("theme_keyboard_math")
        composeRule.onNodeWithTag("theme_keyboard_math").assertIsSelected()
        revealTag("theme_section_display")
        composeRule.onNodeWithTag("theme_section_display").performClick()

        revealTag("theme_target_dark")
        composeRule.onNodeWithTag("theme_target_dark").performClick()
        revealTag("theme_preset_midnight-dark")
        composeRule.onNodeWithTag("theme_preset_midnight-dark").performClick()
        revealTag("theme_apply")
        composeRule.onNodeWithTag("theme_apply").performClick()
        composeRule.onNodeWithTag("theme_editor_back").performClick()
        composeRule.onNodeWithTag("settings_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_dark").performScrollTo()
        composeRule.onNodeWithTag("theme_dark").performClick()
        composeRule.onNodeWithTag("settings_back").performClick()
        composeRule.onNodeWithTag("calculer_root").assertIsDisplayed()
        composeRule.onNodeWithTag("math_keyboard").assertIsDisplayed()
        composeRule.waitForIdle()
        captureEmulatorScreenshot(composeRule, "09_dark_theme_applied.png")

        composeRule.onNodeWithTag("help_button").performClick()
        composeRule.onNodeWithTag("help_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("help_search").performTextReplacement("ploth")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("help_reference_ploth", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        val darkReference = composeRule.onNodeWithTag("help_reference_ploth", useUnmergedTree = true)
        darkReference.performScrollTo()
        composeRule.waitForIdle()
        darkReference.assertIsDisplayed()
        val darkHeader = composeRule.onNode(
            hasText("ploth(X=a,b,expr,{flag=0},{n=0})") and hasAnyAncestor(hasTestTag("help_reference_ploth")),
            useUnmergedTree = true,
        )
        darkHeader.assertIsDisplayed()
        captureEmulatorScreenshot(composeRule, "29_dark_help_reference.png")

        darkHeader.performClick()
        composeRule.onNodeWithTag("help_overlay").assertDoesNotExist()
        val inserted = composeRule.onNodeWithTag("gp_input").fetchSemanticsNode()
            .config[SemanticsProperties.EditableText].text
        assertTrue("Tapping a function prototype inserts that function", inserted == "ploth(" || inserted == "ploth()")

        composeRule.onNodeWithTag("help_button").performClick()
        composeRule.onNodeWithTag("help_search").performTextReplacement("Pi")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("help_prototype_Pi", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("help_prototype_Pi", useUnmergedTree = true).performScrollTo().performClick()
        composeRule.onNodeWithTag("help_overlay").assertDoesNotExist()
        val constantInput = composeRule.onNodeWithTag("gp_input").fetchSemanticsNode()
            .config[SemanticsProperties.EditableText].text
        assertTrue("Tapping a constant inserts the constant", constantInput.contains("Pi"))
        composeRule.onNodeWithTag("gp_input").performTextReplacement("")
    }

    @Test
    fun captureLatexFormulaCardsBesidePlainNumberAndMatrix() {
        composeRule.onNodeWithTag("calculer_root").assertIsDisplayed()
        evaluate("2 + 2")
        composeRule.onNodeWithTag("result_text", useUnmergedTree = true).assertIsDisplayed()
        org.junit.Assert.assertTrue(
            "Plain integers must stay selectable text",
            composeRule.onAllNodesWithTag("result_latex", useUnmergedTree = true).fetchSemanticsNodes().isEmpty(),
        )

        evaluate("[1, 2; 3, 4]")
        composeRule.onNodeWithTag("matrix_view", useUnmergedTree = true).assertIsDisplayed()

        evaluate("bernfrac(10)")
        evaluate("sin(x) + O(x^7)")
        evaluate("(x+1)^4/(x^2-1)")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("result_latex", useUnmergedTree = true).fetchSemanticsNodes().size >= 3
        }
        val cards = composeRule.onAllNodesWithTag("history_card")
        cards[cards.fetchSemanticsNodes().lastIndex].performScrollTo()
        composeRule.waitForIdle()
        captureEmulatorScreenshot(composeRule, "17_latex_formulas.png")

        val expanders = composeRule.onAllNodesWithTag("expand_card", useUnmergedTree = true)
        expanders[expanders.fetchSemanticsNodes().lastIndex].performClick()
        composeRule.onNodeWithTag("zoom_overlay").assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("result_latex", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithTag("result_latex", useUnmergedTree = true)[0].assertIsDisplayed()
        composeRule.waitForIdle()
        captureEmulatorScreenshot(composeRule, "18_latex_fullscreen.png")
        composeRule.onNodeWithTag("zoom_close").performClick()
    }

    private fun catalogFooterBounds(): List<Rect> = listOf("key_k40", "key_catalog", "key_k44").map { tag ->
        composeRule.onNodeWithTag(tag).assertIsDisplayed().fetchSemanticsNode().boundsInWindow
    }

    private fun assertLandscapeKeysUncrushed() {
        val density = composeRule.activity.resources.displayMetrics.density
        val keyboardBounds = composeRule.onNodeWithTag("floating_keyboard").assertIsDisplayed()
            .fetchSemanticsNode().boundsInWindow
        val minKeyHeight = 24f * density
        listOf("key_k00", "key_k11", "key_k21", "key_k31", "key_k41").forEach { tag ->
            val bounds = composeRule.onNodeWithTag(tag).assertIsDisplayed().fetchSemanticsNode().boundsInWindow
            assertTrue(
                "$tag must keep a tappable height: ${bounds.height} px < $minKeyHeight px",
                bounds.height + 0.5f >= minKeyHeight,
            )
            assertTrue(
                "$tag must stay fully inside the floating keyboard: $bounds vs $keyboardBounds",
                bounds.top + 0.5f >= keyboardBounds.top &&
                    bounds.bottom <= keyboardBounds.bottom + 0.5f &&
                    bounds.left + 0.5f >= keyboardBounds.left &&
                    bounds.right <= keyboardBounds.right + 0.5f,
            )
        }
        val rowHeights = listOf("key_k00", "key_k11", "key_k21", "key_k31", "key_k41").map { tag ->
            composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInWindow.height
        }
        val shortest = rowHeights.minOrNull() ?: 0f
        val tallest = rowHeights.maxOrNull() ?: 0f
        assertTrue("Landscape key rows must stay evenly sized: $rowHeights", tallest - shortest <= 2f * density)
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
        val exactBounds = composeRule.onNodeWithTag("exact_toggle").assertIsDisplayed().fetchSemanticsNode().boundsInWindow
        assertTrue("Mode and precision pill must be fully visible before toolbar actions",
            exactBounds.left >= brandBounds.right - 1f && exactBounds.right <= docsBounds.left + 1f)
        composeRule.onNodeWithTag("precision_indicator").assertDoesNotExist()
        val exactNode = composeRule.onNodeWithTag("exact_toggle").fetchSemanticsNode()
        assertTrue("Mode toggle must not be clipped", kotlin.math.abs(exactBounds.width - exactNode.size.width) <= 1f)
        val modeLabels = composeRule.onAllNodes(
            (hasText(" · ", substring = true)) and hasAnyAncestor(hasTestTag("exact_toggle")),
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
        assertTrue("Mode toggle label must exist", modeLabels.size == 1)
        val modeLabel = modeLabels.single()
        val layouts = mutableListOf<TextLayoutResult>()
        modeLabel.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        assertTrue("Mode toggle label must not overflow", layouts.isNotEmpty() &&
            !layouts.single().isLineEllipsized(0) &&
            layouts.single().getBoundingBox(layouts.single().layoutInput.text.length - 1).right <= layouts.single().size.width + 1.5f)
        assertTrue("Mode toggle label must fit inside its control",
            modeLabel.boundsInWindow.left >= exactBounds.left - 1f &&
            modeLabel.boundsInWindow.right <= exactBounds.right + 1f)
    }

    private fun assertInlineSetting(label: String, controlTag: String) {
        val control = composeRule.onNodeWithTag(controlTag).performScrollTo().assertIsDisplayed()
        val controlBounds = control.fetchSemanticsNode().boundsInWindow
        val labelBounds = composeRule.onNodeWithText(label).assertIsDisplayed().fetchSemanticsNode().boundsInWindow
        assertTrue("$controlTag should be to the right of its label", labelBounds.right <= controlBounds.left)
        assertTrue("$controlTag should be centered on the label row", labelBounds.center.y in controlBounds.top..controlBounds.bottom)
    }

    private fun assertStackedSetting(label: String, controlTag: String) {
        val control = composeRule.onNodeWithTag(controlTag).performScrollTo().assertIsDisplayed()
        val controlBounds = control.fetchSemanticsNode().boundsInWindow
        val labelBounds = composeRule.onNodeWithText(label).performScrollTo().assertIsDisplayed().fetchSemanticsNode().boundsInWindow
        assertTrue("$controlTag should sit below $label", labelBounds.bottom <= controlBounds.top + 2f)
    }

    private fun assertSettingsControlsUnclipped(languageTag: String) {
        val labels = when (languageTag) {
            "lang_zh" -> SettingsAuditLabels(
                appearance = "外观模式",
                appearanceOptions = listOf("theme_system" to "系统", "theme_light" to "浅色", "theme_dark" to "深色"),
                language = "界面语言",
                mode = "模式",
                modeOptions = listOf("mode_calc" to "计算器", "mode_pro" to "GP 专业"),
                precision = "精度 \\p",
                stack = "栈上限",
                angle = "普通模式角度制",
                keypad = "键盘标签",
                keypadOptions = listOf("keypad_symbols" to "符号", "keypad_functions" to "函数名"),
            )
            "lang_fr" -> SettingsAuditLabels(
                appearance = "Apparence",
                appearanceOptions = listOf("theme_system" to "Système", "theme_light" to "Clair", "theme_dark" to "Sombre"),
                language = "Langue",
                mode = "Mode",
                modeOptions = listOf("mode_calc" to "Calculatrice", "mode_pro" to "GP Pro"),
                precision = "Précision \\p",
                stack = "Pile max",
                angle = "Unité d'angle (Base)",
                keypad = "Libellés du clavier",
                keypadOptions = listOf("keypad_symbols" to "Symboles", "keypad_functions" to "Fonctions"),
            )
            else -> SettingsAuditLabels(
                appearance = "Appearance",
                appearanceOptions = listOf("theme_system" to "System", "theme_light" to "Light", "theme_dark" to "Dark"),
                language = "Language",
                mode = "Mode",
                modeOptions = listOf("mode_calc" to "Calculator", "mode_pro" to "GP Pro"),
                precision = "Precision \\p",
                stack = "Max stack",
                angle = "Basic-mode angle unit",
                keypad = "Keypad labels",
                keypadOptions = listOf("keypad_symbols" to "Symbols", "keypad_functions" to "Functions"),
            )
        }
        assertStackedSetting(labels.appearance, "theme_system")
        labels.appearanceOptions.forEach { (tag, text) -> assertUnclippedSegment(tag, text) }
        assertInlineSetting(labels.language, "language_picker")
        assertInlineSetting(labels.mode, "mode_calc")
        labels.modeOptions.forEach { (tag, text) -> assertUnclippedSegment(tag, text) }
        assertStackedSetting(labels.precision, "precision_19")
        listOf("19", "38", "100", "500").forEach { digits ->
            assertUnclippedSegment("precision_$digits", digits)
        }
        assertStackedSetting(labels.stack, "stack_64")
        listOf("64M", "256M", "512M").forEach { label ->
            assertUnclippedSegment("stack_${label.removeSuffix("M")}", label)
        }
        assertInlineSetting(labels.angle, "angle_rad")
        assertUnclippedSegment("angle_rad", "RAD")
        assertUnclippedSegment("angle_deg", "DEG")
        assertInlineSetting(labels.keypad, "keypad_symbols")
        labels.keypadOptions.forEach { (tag, text) -> assertUnclippedSegment(tag, text) }
        composeRule.onNodeWithTag("toggle_haptic").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("toggle_autopair").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("toggle_bt").performScrollTo().assertIsDisplayed()
    }

    private fun assertUnclippedSegment(tag: String, expected: String) {
        val control = composeRule.onNodeWithTag(tag).performScrollTo().assertIsDisplayed()
        control.assertTextEquals(expected)
        val panelBounds = composeRule.onNodeWithTag("settings_panel").fetchSemanticsNode().boundsInWindow
        val controlBounds = control.fetchSemanticsNode().boundsInWindow
        assertTrue(
            "$tag must stay inside Settings without horizontal clipping: $controlBounds vs $panelBounds",
            controlBounds.left + 0.5f >= panelBounds.left && controlBounds.right <= panelBounds.right + 0.5f,
        )
        val textNode = composeRule.onNode(
            hasText(expected) and hasAnyAncestor(hasTestTag(tag)),
            useUnmergedTree = true,
        ).assertIsDisplayed()
        val layouts = mutableListOf<TextLayoutResult>()
        textNode.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action -> action(layouts) }
        assertTrue("$tag should expose a text layout for '$expected'", layouts.isNotEmpty())
        val textBounds = textNode.fetchSemanticsNode().boundsInWindow
        val layout = layouts.minBy { kotlin.math.abs(it.size.width - textBounds.width) }
        val firstGlyph = layout.getBoundingBox(0)
        val lastGlyph = layout.getBoundingBox(expected.lastIndex)
        assertFalse("'$expected' must not ellipsize in $tag", layout.isLineEllipsized(0))
        assertTrue(
            "'$expected' glyphs must stay inside the $tag text layout: first=$firstGlyph last=$lastGlyph size=${layout.size}",
            firstGlyph.left >= -1.5f && lastGlyph.right <= layout.size.width + 1.5f,
        )
        assertTrue(
            "'$expected' glyphs must stay inside $tag: $textBounds vs $controlBounds",
            textBounds.left + 0.5f >= controlBounds.left && textBounds.right <= controlBounds.right + 0.5f,
        )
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

    private fun revealTag(tag: String) {
        val node = composeRule.onNodeWithTag(tag)
        runCatching { node.performScrollTo() }
        composeRule.waitForIdle()
        if (isTagDisplayed(tag)) {
            node.assertIsDisplayed()
            return
        }
        val editor = composeRule.onNodeWithTag("theme_editor")
        repeat(8) {
            if (isTagDisplayed(tag)) {
                node.assertIsDisplayed()
                return
            }
            editor.performTouchInput {
                swipe(
                    start = Offset(center.x, height * 0.78f),
                    end = Offset(center.x, height * 0.28f),
                )
            }
            composeRule.waitForIdle()
            runCatching { node.performScrollTo() }
            composeRule.waitForIdle()
        }
        node.assertIsDisplayed()
    }

    private fun isTagDisplayed(tag: String): Boolean =
        runCatching {
            composeRule.onNodeWithTag(tag).assertIsDisplayed()
            true
        }.getOrDefault(false)

    private fun latestRefLabel(): String =
        composeRule.onAllNodesWithTag("latest_ref", useUnmergedTree = true)
            .fetchSemanticsNodes()
            .firstOrNull()
            ?.config
            ?.getOrNull(SemanticsProperties.Text)
            ?.joinToString("") { it.text }
            .orEmpty()

    private fun currentSettingsLanguageTag(): String = when {
        composeRule.onAllNodesWithText("设置").fetchSemanticsNodes().isNotEmpty() -> "lang_zh"
        composeRule.onAllNodesWithText("Réglages").fetchSemanticsNodes().isNotEmpty() -> "lang_fr"
        else -> "lang_en"
    }

    private fun evaluate(expression: String) {
        val beforeRef = latestRefLabel()
        composeRule.onNodeWithTag("gp_input").performTextReplacement(expression)
        composeRule.onNodeWithTag("key_k44").performClick()
        composeRule.waitUntil(timeoutMillis = 20_000) {
            val afterRef = latestRefLabel()
            afterRef.matches(Regex("%\\d+")) && afterRef != beforeRef
        }
        composeRule.waitForIdle()
    }
}

private data class SettingsAuditLabels(
    val appearance: String,
    val appearanceOptions: List<Pair<String, String>>,
    val language: String,
    val mode: String,
    val modeOptions: List<Pair<String, String>>,
    val precision: String,
    val stack: String,
    val angle: String,
    val keypad: String,
    val keypadOptions: List<Pair<String, String>>,
)
