package local.paricalc

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import java.io.File
import java.io.FileOutputStream

internal fun captureEmulatorScreenshot(
    composeRule: AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>,
    filename: String,
) {
    composeRule.waitForIdle()
    InstrumentationRegistry.getInstrumentation().waitForIdleSync()
    composeRule.waitUntil(timeoutMillis = 5_000) {
        val view = composeRule.activity.window.decorView
        view.width > 0 && view.height > 0 && view.isShown
    }
    val bitmap = captureActivityBitmap(composeRule)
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

private fun captureActivityBitmap(
    composeRule: AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>,
): Bitmap {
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
