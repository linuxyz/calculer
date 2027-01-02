package local.paricalc

import android.os.ParcelFileDescriptor
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlin.math.abs
import kotlin.math.roundToInt
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NarrowScreenUiTest {
    @get:Rule(order = 0)
    val clearHistory = ClearPersistedHistoryRule()

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun shell(command: String): String {
        val descriptor = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(descriptor).bufferedReader().use { it.readText() }
    }

    @Test
    fun topBarAndHelpRemainUsableAt360Dp() {
        composeRule.onNodeWithTag("top_bar").assertIsDisplayed()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val resources = instrumentation.targetContext.resources
        val originalDensity = resources.displayMetrics.density
        val original = shell("wm density")
        val override = Regex("Override density: (\\d+)").find(original)?.groupValues?.get(1)
        val widthPixels = composeRule.onNodeWithTag("top_bar").fetchSemanticsNode().size.width
        val targetDensity = (widthPixels * 160f / 360f).roundToInt()
        try {
            shell("wm density $targetDensity")
            composeRule.waitUntil(timeoutMillis = 15_000) {
                abs(instrumentation.targetContext.resources.displayMetrics.density - targetDensity / 160f) < 0.02f
            }
            composeRule.waitForIdle()
            val density = targetDensity / 160f
            composeRule.waitUntil(timeoutMillis = 15_000) {
                val nodes = composeRule.onAllNodes(hasTestTag("top_bar")).fetchSemanticsNodes()
                nodes.isNotEmpty() && abs(nodes.first().size.width / density - 360f) < 3f
            }

            assertMode("Exact · 38d", density)
            composeRule.onNodeWithTag("precision_indicator").assertDoesNotExist()
            captureEmulatorScreenshot(composeRule, "27_narrow_top_bar.png")

            chooseOutput("output_mode_decimal")
            assertMode("Dec · 38d", density)
            chooseOutput("output_precision_500")
            assertMode("Dec · 500d", density)
            chooseOutput("output_mode_exact")
            assertMode("Exact · 500d", density)
            captureEmulatorScreenshot(composeRule, "27b_narrow_top_bar_500.png")
            chooseOutput("output_precision_19")
            assertMode("Exact · 19d", density)
            chooseOutput("output_precision_38")
            assertMode("Exact · 38d", density)

            composeRule.onNodeWithTag("help_button").performClick()
            composeRule.onNodeWithTag("help_overlay").assertIsDisplayed()
            composeRule.onNodeWithTag("help_category_dropdown").performClick()
            composeRule.onNodeWithTag("help_cat_elliptic_lfunctions").performScrollTo().performClick()
            composeRule.onNodeWithTag("help_search").performTextReplacement("ellinit")
            val search = composeRule.onNodeWithTag("help_search").assertIsDisplayed().fetchSemanticsNode().boundsInWindow
            val dropdown = composeRule.onNodeWithTag("help_category_dropdown").assertIsDisplayed().fetchSemanticsNode().boundsInWindow
            assertTrue("Search and dropdown must align on narrow screens",
                abs(search.top - dropdown.top) <= 1f && abs(search.bottom - dropdown.bottom) <= 1f)
            assertTrue("Search must retain usable width", search.width > dropdown.width && search.right <= dropdown.left)
            composeRule.onNodeWithTag("help_search_clear", useUnmergedTree = true).assertIsDisplayed()
            captureEmulatorScreenshot(composeRule, "28_narrow_help.png")
            composeRule.onNodeWithTag("help_search_clear", useUnmergedTree = true).performClick()
            composeRule.onNodeWithTag("help_search_clear", useUnmergedTree = true).assertDoesNotExist()
            composeRule.onNodeWithTag("help_close").performClick()
        } finally {
            try {
                if (abs(instrumentation.targetContext.resources.displayMetrics.density - targetDensity / 160f) < 0.02f) {
                    closeOutputMenu()
                    chooseOutput("output_precision_38")
                    chooseOutput("output_mode_exact")
                }
            } finally {
                shell(if (override != null) "wm density $override" else "wm density reset")
                composeRule.waitUntil(timeoutMillis = 15_000) {
                    abs(instrumentation.targetContext.resources.displayMetrics.density - originalDensity) < 0.02f
                }
                composeRule.waitForIdle()
            }
        }
    }

    private fun closeOutputMenu() {
        if (composeRule.onAllNodes(hasTestTag("help_close")).fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("help_close").performClick()
        }
        if (composeRule.onAllNodes(hasTestTag("output_mode_menu")).fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("output_mode_exact").performScrollTo().performClick()
        }
    }

    private fun chooseOutput(tag: String) {
        composeRule.onNodeWithTag("exact_toggle").performClick()
        composeRule.onNodeWithTag("output_mode_menu").assertIsDisplayed()
        composeRule.onNodeWithTag(tag).performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("output_mode_menu").assertDoesNotExist()
        composeRule.waitForIdle()
    }

    private fun assertMode(label: String, density: Float) {
        composeRule.waitForIdle()
        val top = composeRule.onNodeWithTag("top_bar").fetchSemanticsNode().boundsInWindow
        val exact = composeRule.onNodeWithTag("exact_toggle").assertIsDisplayed()
        val exactBounds = exact.fetchSemanticsNode().boundsInWindow
        val docs = composeRule.onNodeWithTag("docs_button").fetchSemanticsNode().boundsInWindow
        val text = composeRule.onNode(
            hasText(label) and hasAnyAncestor(hasTestTag("exact_toggle")),
            useUnmergedTree = true,
        ).assertIsDisplayed()
        val layouts = mutableListOf<TextLayoutResult>()
        val layout = run {
            text.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            layouts.single()
        }
        assertTrue("$label should be a single line", layout.lineCount == 1)
        assertFalse("$label must not be ellipsized at 360 dp", layout.isLineEllipsized(0))
        assertTrue("$label must fit inside the mode toggle",
            layout.getBoundingBox(label.lastIndex).right <= layout.size.width + 1.5f &&
            text.fetchSemanticsNode().boundsInWindow.right <= exactBounds.right + 1f)
        assertTrue("$label mode toggle must fit before toolbar actions: exact=$exactBounds docs=$docs",
            exactBounds.left >= top.left && exactBounds.right <= docs.left + 1f &&
            abs(exactBounds.width - exact.fetchSemanticsNode().size.width) <= 1f)
        for (tag in listOf("docs_button", "help_button", "settings_button")) {
            val bounds = composeRule.onNodeWithTag(tag).assertIsDisplayed().fetchSemanticsNode().boundsInWindow
            assertTrue("$tag must keep a 48 dp touch target",
                bounds.width + 1f >= 48f * density && bounds.height + 1f >= 48f * density &&
                bounds.right <= top.right + 1f)
        }
    }
}
