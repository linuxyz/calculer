package local.paricalc.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.awaitCancellation

@Composable
fun CalculatorInputField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    textStyle: TextStyle,
    cursorBrush: SolidColor,
    allowSystemIme: Boolean,
    modifier: Modifier = Modifier,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val view = LocalView.current
    val focusRequester = remember { FocusRequester() }

    fun hideIme() {
        hideSystemIme(view, keyboard)
    }

    val field: @Composable () -> Unit = {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = textStyle,
            cursorBrush = cursorBrush,
            keyboardOptions = KeyboardOptions(showKeyboardOnFocus = allowSystemIme),
            modifier = modifier
                .heightIn(min = 28.dp, max = 88.dp)
                .focusRequester(focusRequester)
                .onFocusChanged { focus ->
                    if (focus.isFocused && !allowSystemIme) {
                        hideIme()
                    }
                }
                .testTag("gp_input"),
        )
    }

    if (allowSystemIme) {
        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
        field()
    } else {
        InterceptPlatformTextInput(
            interceptor = { _, _ ->
                awaitCancellation()
            },
        ) {
            field()
        }
        LaunchedEffect(value, allowSystemIme) {
            hideIme()
        }
    }
}

@Composable
fun SyncCalculatorIme(allowSystemIme: Boolean) {
    val keyboard = LocalSoftwareKeyboardController.current
    val view = LocalView.current
    LaunchedEffect(allowSystemIme) {
        if (allowSystemIme) {
            keyboard?.show()
        } else {
            hideSystemIme(view, keyboard)
        }
    }
}

fun hideSystemIme(view: View, keyboard: SoftwareKeyboardController?) {
    keyboard?.hide()
    val imm = view.context.getSystemService(InputMethodManager::class.java)
    imm?.hideSoftInputFromWindow(view.windowToken, 0)
    view.context.findActivity()?.window?.let { window ->
        WindowInsetsControllerCompat(window, view).hide(WindowInsetsCompat.Type.ime())
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
