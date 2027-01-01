package local.paricalc.ui.landscape

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import local.paricalc.ui.CompactKeypadCategoryBarHeight
import local.paricalc.ui.hideSystemIme
import local.paricalc.ui.KeypadCategoryBar
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import local.paricalc.KeypadTab
import local.paricalc.SessionUiState
import local.paricalc.SessionViewModel
import local.paricalc.ui.keyboard.MathKeyboard
import local.paricalc.ui.theme.LocalCalculerPalette
import local.paricalc.ui.theme.LocalCalculerTheme
import kotlin.math.roundToInt

internal val LandscapeDragHandleHeight = 14.dp
internal val LandscapeKeyboardChromeHeight = LandscapeDragHandleHeight + CompactKeypadCategoryBarHeight
internal val LandscapeKeyboardVerticalGaps = 20.dp
internal val LandscapeMinKeyHeight = 28.dp
internal val LandscapeMaxKeyHeight = 44.dp

internal data class LandscapeKeyboardMetrics(
    val keyHeight: Dp,
    val pagerHeight: Dp,
)

internal fun landscapeKeyboardMetrics(maxHeight: Dp): LandscapeKeyboardMetrics {
    val budget = (maxHeight - LandscapeKeyboardChromeHeight).coerceAtLeast(0.dp)
    val rawKeyHeight = ((budget - LandscapeKeyboardVerticalGaps) / 5f)
        .coerceIn(LandscapeMinKeyHeight, LandscapeMaxKeyHeight)
    val desiredPagerHeight = rawKeyHeight * 5 + LandscapeKeyboardVerticalGaps
    val pagerHeight = desiredPagerHeight.coerceAtMost(budget)
    val keyHeight = if (pagerHeight + 0.01.dp < desiredPagerHeight) {
        ((pagerHeight - LandscapeKeyboardVerticalGaps) / 5f).coerceAtLeast(0.dp)
    } else {
        rawKeyHeight
    }
    return LandscapeKeyboardMetrics(keyHeight = keyHeight, pagerHeight = pagerHeight)
}

@Composable
fun FloatingKeyboardPanel(
    state: SessionUiState,
    viewModel: SessionViewModel,
    tabs: List<KeypadTab>,
    pagerState: PagerState,
    offsetX: Float,
    offsetY: Float,
    onSizeChanged: (IntSize) -> Unit,
    onDrag: (Float, Float) -> Unit,
    tabId: (KeypadTab) -> String,
) {
    val palette = LocalCalculerPalette.current
    val tokens = LocalCalculerTheme.current
    val strings = state.strings
    val opacity = tokens.landscapeOpacity
    val view = LocalView.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val dragBy by rememberUpdatedState(onDrag)
    val dragModifier = Modifier.pointerInput(Unit) {
        detectDragGestures { change, drag ->
            change.consume()
            dragBy(drag.x, drag.y)
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val metrics = landscapeKeyboardMetrics(maxHeight)
        Column(
        modifier = Modifier
            .absoluteOffset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .onSizeChanged(onSizeChanged)
            .width(332.dp)
            .shadow(12.dp, RoundedCornerShape(16.dp))
            .background(palette.surface.copy(alpha = opacity), RoundedCornerShape(16.dp))
            .border(1.dp, palette.borderStrong, RoundedCornerShape(16.dp))
            .testTag("floating_keyboard"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(LandscapeDragHandleHeight)
                .background(
                    palette.elevated.copy(alpha = (opacity + 0.04f).coerceAtMost(1f)),
                    RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                )
                .then(dragModifier)
                .testTag("keyboard_drag_handle"),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(32.dp)
                    .height(4.dp)
                    .background(palette.borderStrong.copy(alpha = 0.72f), RoundedCornerShape(2.dp)),
            )
        }
        Box(Modifier.fillMaxWidth().then(dragModifier)) {
            KeypadCategoryBar(tabs, strings, state.keypadTab, compact = true) { tab ->
                if (state.alphaKeyboard) {
                    viewModel.exitAlphaKeyboard()
                    hideSystemIme(view, keyboardController)
                }
                viewModel.setKeypadTab(tab)
            }
        }
        if (!state.alphaKeyboard) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(metrics.pagerHeight),
                verticalAlignment = Alignment.Top,
            ) {
                MathKeyboard(
                    tab = tabId(tabs[it]),
                    latestRef = state.latestRef,
                    strings = state.strings,
                    language = state.languageCode,
                    examples = state.examples,
                    alpha = false,
                    haptic = state.settings.haptic,
                    onInsert = viewModel::insertToken,
                    onOpenHelp = viewModel::openHelp,
                    keyHeight = metrics.keyHeight,
                    compact = true,
                    labelMode = state.settings.keypadLabels,
                )
            }
        }
        }
    }
}

@Composable
fun KeyboardTogglePill(label: String, onClick: () -> Unit, alignEnd: Boolean) {
    val palette = LocalCalculerPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        contentAlignment = if (alignEnd) Alignment.BottomEnd else Alignment.BottomStart,
    ) {
        Text(
            text = label,
            color = palette.onAccent,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            modifier = Modifier
                .background(palette.accent, RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("keyboard_toggle_pill"),
        )
    }
}
