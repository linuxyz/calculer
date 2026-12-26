package local.paricalc

import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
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
    fun capturePhase1PortraitScreenshots() {
        composeRule.onNodeWithTag("calculer_root").assertIsDisplayed()
        composeRule.onNodeWithTag("math_keyboard").assertIsDisplayed()

        evaluate("factor(2^64 + 1)", expectedCards = 1)
        evaluate("[1, 2; 3, 4]^2", expectedCards = 2)
        composeRule.onAllNodesWithTag("history_card")[0].assertIsDisplayed()
        composeRule.onNodeWithTag("latest_ref", useUnmergedTree = true).performScrollTo()
        composeRule.onNodeWithTag("latest_ref", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("math_keyboard").assertIsDisplayed()
        composeRule.waitForIdle()
        capture("01_portrait_calculator.png")

        composeRule.onNodeWithTag("mode_toggle").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("pro_meta", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithTag("pro_meta", useUnmergedTree = true)[0].assertIsDisplayed()
        composeRule.waitForIdle()
        capture("02_pro_mode.png")

        val expanders = composeRule.onAllNodesWithTag("expand_card", useUnmergedTree = true)
        val last = expanders.fetchSemanticsNodes().lastIndex
        expanders[last].performClick()
        composeRule.onNodeWithTag("zoom_overlay").assertIsDisplayed()
        composeRule.waitForIdle()
        capture("03_zoom_overlay.png")
        composeRule.onNodeWithTag("zoom_close").performClick()

        composeRule.onNodeWithTag("help_button").performClick()
        composeRule.onNodeWithTag("help_overlay").assertIsDisplayed()
        composeRule.waitForIdle()
        capture("04_help_examples.png")
        composeRule.onNodeWithTag("help_close").performClick()

        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.onNodeWithTag("settings_panel").assertIsDisplayed()
        composeRule.waitForIdle()
        capture("05_settings.png")
    }

    private fun evaluate(expression: String, expectedCards: Int) {
        composeRule.onNodeWithTag("gp_input").performTextReplacement(expression)
        composeRule.onNodeWithTag("evaluate_button").performClick()
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithTag("history_card").fetchSemanticsNodes().size >= expectedCards
        }
        composeRule.waitForIdle()
    }

    private fun capture(filename: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        Thread.sleep(400)
        // takeScreenshot() is black on the ATD/swiftshader emulator, so capture via screencap.
        val pfd = instrumentation.uiAutomation.executeShellCommand("screencap -p")
        val png = pfd.use { fd ->
            java.io.FileInputStream(fd.fileDescriptor).use { input -> input.readBytes() }
        }
        val payload = if (png.size > 20_000) {
            png
        } else {
            val bitmap = instrumentation.uiAutomation.takeScreenshot()
            assertTrue("Unable to capture $filename", bitmap != null)
            java.io.ByteArrayOutputStream().use { output ->
                bitmap!!.compress(Bitmap.CompressFormat.PNG, 100, output)
                bitmap.recycle()
                output.toByteArray()
            }
        }
        assertTrue("Screenshot $filename was missing or too small (likely a black frame)", payload.size > 20_000)
        screenshotDirs().forEach { dir ->
            dir.mkdirs()
            File(dir, filename).writeBytes(payload)
        }
    }

    private fun screenshotDirs(): List<File> {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dirs = mutableListOf<File>()
        context.getExternalFilesDir("screenshots")?.let { dirs += it }
        dirs += File(context.filesDir, "screenshots")
        val download = File("/sdcard/Download/calculer-screenshots")
        if (download.mkdirs() || download.isDirectory) {
            dirs += download
        }
        return dirs.distinctBy { it.absolutePath }
    }
}
