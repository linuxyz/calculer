package local.paricalc.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF1B4F72),
    onPrimary = Color.White,
    secondary = Color(0xFF117A65),
    background = Color(0xFFF7F4EF),
    surface = Color(0xFFFFFBFE),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF85C1E9),
    onPrimary = Color(0xFF0B1F2A),
    secondary = Color(0xFF76D7C4),
    background = Color(0xFF121212),
    surface = Color(0xFF1C1C1C),
)

@Composable
fun PariCalcTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
