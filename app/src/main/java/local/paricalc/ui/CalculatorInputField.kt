package local.paricalc.ui

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import android.view.inputmethod.InputMethodManager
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
    val field: @Composable () -> Unit = {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = textStyle,
            cursorBrush = cursorBrush,
            modifier = modifier
                .heightIn(min = 28.dp, max = 88.dp)
                .testTag("gp_input"),
        )
    }
    if (allowSystemIme) {
        field()
    } else {
        InterceptPlatformTextInput(
            interceptor = { _, _ ->
                awaitCancellation()
            },
        ) {
            field()
        }
    }
}

@Composable
fun SyncCalculatorIme(allowSystemIme: Boolean) {
    val keyboard = LocalSoftwareKeyboardController.current
    val view = LocalView.current
    LaunchedEffect(allowSystemIme) {
        val imm = view.context.getSystemService(InputMethodManager::class.java)
        if (allowSystemIme) {
            keyboard?.show()
        } else {
            keyboard?.hide()
            imm?.hideSoftInputFromWindow(view.windowToken, 0)
        }
    }
}
