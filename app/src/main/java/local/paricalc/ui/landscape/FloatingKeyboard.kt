package local.paricalc.ui.landscape

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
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
import local.paricalc.ui.hideSystemIme
import local.paricalc.ui.KeypadTabMinWidth
import local.paricalc.ui.label
import androidx.compose.ui.text.font.FontWeight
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.elevated.copy(alpha = (opacity + 0.04f).coerceAtMost(1f)), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        dragBy(drag.x, drag.y)
                    }
                }
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .testTag("keyboard_drag_handle"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.weight(1f))
            MiniChip(
                text = if (state.keyboardDockRight) strings.dockLeft else strings.dockRight,
                tag = "dock_toggle",
            ) {
                viewModel.setKeyboardDockRight(!state.keyboardDockRight)
            }
            MiniChip(strings.collapseKeyboard, "keyboard_collapse") { viewModel.setKeyboardCollapsed(true) }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (tab in tabs) {
                MiniChip(
                    text = tab.label(strings),
                    tag = "land_tab_${tab.name.lowercase()}",
                    modifier = Modifier.widthIn(min = KeypadTabMinWidth),
                    compactLabel = true,
                ) {
                    if (state.alphaKeyboard) {
                        viewModel.exitAlphaKeyboard()
                        hideSystemIme(view, keyboardController)
                    }
                    viewModel.setKeypadTab(tab)
                }
            }
        }
        if (!state.alphaKeyboard) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(208.dp),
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
                    keyHeight = 36.dp,
                    compact = true,
                    labelMode = state.settings.keypadLabels,
                )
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

@Composable
private fun MiniChip(text: String, tag: String, modifier: Modifier = Modifier, compactLabel: Boolean = false, onClick: () -> Unit) {
    val palette = LocalCalculerPalette.current
    Text(
        text = text,
        color = palette.textSecondary,
        style = if (compactLabel) MaterialTheme.typography.labelLarge else LocalTextStyle.current.copy(fontSize = 10.sp),
        maxLines = 1,
        modifier = modifier
            .background(palette.surface, RoundedCornerShape(8.dp))
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = if (compactLabel) 4.dp else 8.dp, vertical = 6.dp)
            .testTag(tag),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}
