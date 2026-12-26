package local.paricalc.ui

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

object HapticHelper {
    fun tap(view: View, enabled: Boolean) {
        if (!enabled) return
        perform(view, HapticFeedbackConstants.KEYBOARD_TAP)
    }

    fun longPress(view: View, enabled: Boolean) {
        if (!enabled) return
        perform(view, HapticFeedbackConstants.LONG_PRESS)
    }

    fun confirm(view: View) {
        perform(view, HapticFeedbackConstants.KEYBOARD_TAP)
    }

    private fun perform(view: View, feedback: Int) {
        val handled = runCatching {
            view.performHapticFeedback(
                feedback,
                HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING,
            )
        }.getOrDefault(false)
        if (!handled) {
            vibrateFallback(view.context.applicationContext)
        }
    }

    private fun vibrateFallback(context: Context) {
        runCatching {
            val vibrator = vibrator(context) ?: return@runCatching
            if (!vibrator.hasVibrator()) return@runCatching
            when {
                Build.VERSION.SDK_INT >= 33 -> {
                    val effect = if (Build.VERSION.SDK_INT >= 29) {
                        VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                    } else {
                        VibrationEffect.createOneShot(12L, VibrationEffect.DEFAULT_AMPLITUDE)
                    }
                    vibrator.vibrate(
                        effect,
                        VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH),
                    )
                }
                Build.VERSION.SDK_INT >= 29 -> {
                    vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
                }
                Build.VERSION.SDK_INT >= 26 -> {
                    vibrator.vibrate(VibrationEffect.createOneShot(12L, VibrationEffect.DEFAULT_AMPLITUDE))
                }
                else -> {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(12L)
                }
            }
        }.getOrDefault(Unit)
    }

    private fun vibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
