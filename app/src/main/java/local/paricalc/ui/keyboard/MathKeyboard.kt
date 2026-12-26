package local.paricalc.ui.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import local.paricalc.ui.HapticHelper
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.withTimeoutOrNull
import local.paricalc.examples.ExamplePack
import local.paricalc.i18n.UiStrings
import local.paricalc.settings.KeypadLabelMode
import local.paricalc.ui.theme.CalculerMathFontFamily
import local.paricalc.ui.theme.LocalCalculerPalette
import local.paricalc.ui.theme.LocalCalculerTheme
import kotlin.math.roundToInt

data class PopupHelp(
    val signature: String,
    val description: String,
    val functionName: String,
)

@Composable
fun MathKeyboard(
    tab: String,
    latestRef: String,
    strings: UiStrings,
    language: String,
    examples: ExamplePack?,
    alpha: Boolean,
    haptic: Boolean,
    onInsert: (String) -> Unit,
    onOpenHelp: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyHeight: androidx.compose.ui.unit.Dp = 42.dp,
    compact: Boolean = false,
    labelMode: KeypadLabelMode = KeypadLabelMode.SYMBOLS,
) {
    val palette = LocalCalculerPalette.current
    val view = LocalView.current
    var popupKey by remember { mutableStateOf<KeyDef?>(null) }
    var popupCol by remember { mutableIntStateOf(2) }
    var popupCols by remember { mutableIntStateOf(5) }
    var selectedAlt by remember { mutableIntStateOf(0) }
    var keyOrigin by remember { mutableStateOf(Offset.Zero) }

    Box(modifier = modifier.fillMaxWidth().fillMaxHeight()) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .background(palette.bg)
            .padding(if (compact) 6.dp else 10.dp)
            .testTag("math_keyboard"),
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
    ) {
        if (alpha) {
            AlphaPad(
                strings = strings,
                compact = compact,
                onInsert = { token ->
                    HapticHelper.tap(view, haptic)
                    onInsert(token)
                },
            )
        } else {
            val page = KeypadLayouts.functionPages[tab].orEmpty()
            KeyRow(
                keys = page,
                latestRef = latestRef,
                popupKey = popupKey,
                keyHeight = keyHeight,
                compact = compact,
                labelMode = labelMode,
                onKeyDown = { key, col, cols, origin ->
                    HapticHelper.longPress(view, haptic)
                    popupKey = key
                    popupCol = col
                    popupCols = cols
                    selectedAlt = 0
                    keyOrigin = origin
                },
                onKeyTap = { key ->
                    popupKey = null
                    HapticHelper.tap(view, haptic)
                    onInsert(key.insert)
                },
                onAltHover = { selectedAlt = it },
                onAltCommit = { key, index ->
                    val insert = key.alts.getOrNull(index)?.insert ?: key.insert
                    popupKey = null
                    HapticHelper.tap(view, haptic)
                    onInsert(insert)
                },
                onDismissPopup = { popupKey = null },
            )
            KeypadLayouts.mainGrid.forEach { row ->
                KeyRow(
                    keys = row,
                    latestRef = latestRef,
                    popupKey = popupKey,
                    keyHeight = keyHeight,
                    compact = compact,
                    labelMode = labelMode,
                    onKeyDown = { key, col, cols, origin ->
                        HapticHelper.longPress(view, haptic)
                        popupKey = key
                        popupCol = col
                        popupCols = cols
                        selectedAlt = 0
                        keyOrigin = origin
                    },
                    onKeyTap = { key ->
                        popupKey = null
                        HapticHelper.tap(view, haptic)
                        onInsert(key.insert)
                    },
                    onAltHover = { selectedAlt = it },
                    onAltCommit = { key, index ->
                        val insert = key.alts.getOrNull(index)?.insert ?: key.insert
                        popupKey = null
                        HapticHelper.tap(view, haptic)
                        onInsert(insert)
                    },
                    onDismissPopup = { popupKey = null },
                )
            }
        }
    }

    popupKey?.let { key ->
        LongPressBubble(
            key = key,
            col = popupCol,
            cols = popupCols,
            selectedAlt = selectedAlt,
            origin = keyOrigin,
            strings = strings,
            labelMode = labelMode,
            help = helpFor(key, examples, language),
            onPickAlt = { index ->
                val insert = key.alts.getOrNull(index)?.insert ?: key.insert
                popupKey = null
                HapticHelper.tap(view, haptic)
                onInsert(insert)
            },
            onOpenHelp = {
                popupKey = null
                onOpenHelp(helpFor(key, examples, language)?.functionName ?: key.helpFn ?: key.label)
            },
            onDismiss = { popupKey = null },
        )
    }
    }
}

@Composable
private fun KeyRow(
    keys: List<KeyDef>,
    latestRef: String,
    popupKey: KeyDef?,
    keyHeight: androidx.compose.ui.unit.Dp,
    compact: Boolean,
    labelMode: KeypadLabelMode,
    onKeyDown: (KeyDef, Int, Int, Offset) -> Unit,
    onKeyTap: (KeyDef) -> Unit,
    onAltHover: (Int) -> Unit,
    onAltCommit: (KeyDef, Int) -> Unit,
    onDismissPopup: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
    ) {
        keys.forEachIndexed { index, key ->
            KeyCap(
                key = key,
                latestRef = latestRef,
                active = popupKey?.id == key.id,
                modifier = Modifier.weight(1f),
                keyHeight = keyHeight,
                compact = compact,
                labelMode = labelMode,
                onTap = { onKeyTap(key) },
                onLongPress = { origin -> onKeyDown(key, index, keys.size, origin) },
                onSlide = { dx ->
                    if (key.alts.isNotEmpty()) {
                        val slot = ((dx / 56f).toInt()).coerceIn(0, key.alts.lastIndex)
                        onAltHover(slot)
                    }
                },
                onReleaseAfterLongPress = { selected ->
                    if (key.alts.isNotEmpty()) onAltCommit(key, selected) else onDismissPopup()
                },
            )
        }
    }
}

@Composable
private fun KeyCap(
    key: KeyDef,
    latestRef: String,
    active: Boolean,
    modifier: Modifier,
    keyHeight: androidx.compose.ui.unit.Dp,
    compact: Boolean,
    labelMode: KeypadLabelMode,
    onTap: () -> Unit,
    onLongPress: (Offset) -> Unit,
    onSlide: (Float) -> Unit,
    onReleaseAfterLongPress: (Int) -> Unit,
) {
    val palette = LocalCalculerPalette.current
    val tokens = LocalCalculerTheme.current
    val bg = when (key.kind) {
        KeyKind.EQ -> tokens.actionBg
        KeyKind.OP -> tokens.operatorBg
        KeyKind.NUM -> tokens.digitBg
        else -> tokens.functionBg
    }
    val fg = when (key.kind) {
        KeyKind.EQ -> tokens.actionText
        KeyKind.OP -> tokens.operatorText
        KeyKind.NUM -> tokens.digitText
        else -> tokens.functionText
    }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var hoverIndex by remember { mutableIntStateOf(0) }
    val label = KeypadLabels.keyLabel(key, labelMode, latestRef)
    val corner = KeypadLabels.cornerHint(key, labelMode)
    val keyFont = if (labelMode == KeypadLabelMode.SYMBOLS) CalculerMathFontFamily else tokens.keyboardFont

    Box(
        modifier = modifier
            .height(keyHeight)
            .background(bg, RoundedCornerShape(12.dp))
            .border(1.dp, if (active) palette.accent else palette.borderSubtle, RoundedCornerShape(12.dp))
            .onGloballyPositioned { origin = it.positionInRoot() }
            .pointerInput(key.id) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val upBeforeTimeout = withTimeoutOrNull(280) { waitForUpOrCancellation() }
                    if (upBeforeTimeout != null) {
                        onTap()
                    } else if (key.canLongPress) {
                        onLongPress(origin)
                        hoverIndex = 0
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            if (!change.pressed) {
                                onReleaseAfterLongPress(hoverIndex)
                                break
                            }
                            val dx = change.position.x - down.position.x
                            onSlide(dx)
                            hoverIndex = ((dx / 56f).toInt()).coerceAtLeast(0)
                            change.consume()
                        }
                    } else {
                        waitForUpOrCancellation()
                        onTap()
                    }
                }
            }
            .semantics {
                onClick {
                    onTap()
                    true
                }
            }
            .testTag("key_${key.id}"),
        contentAlignment = Alignment.Center,
    ) {
        if (corner != null) {
            Text(
                text = corner,
                color = if (key.kind == KeyKind.EQ) tokens.actionText else palette.textTertiary,
                fontSize = 10.sp,
                fontFamily = keyFont,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = if (compact) 3.dp else 4.dp),
            )
        }
        val baseSize = when (key.kind) {
            KeyKind.FN -> tokens.functionKeySize
            KeyKind.NUM, KeyKind.EQ -> (tokens.keyboardSize.value + 2f).sp
            else -> tokens.keyboardSize
        }
        val fitted = when {
            compact && label.length >= 8 -> (baseSize.value - 2f).coerceAtLeast(12f).sp
            label.length >= 9 -> (baseSize.value - 1.5f).coerceAtLeast(12f).sp
            else -> baseSize
        }
        Text(
            text = label,
            color = fg,
            fontSize = fitted,
            fontWeight = if (key.kind == KeyKind.NUM || key.kind == KeyKind.EQ) FontWeight.SemiBold else FontWeight.Medium,
            fontFamily = keyFont,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            modifier = Modifier.padding(
                start = if (compact) 2.dp else 4.dp,
                end = if (corner != null) 12.dp else if (compact) 2.dp else 4.dp,
            ),
        )
    }
}

@Composable
private fun LongPressBubble(
    key: KeyDef,
    col: Int,
    cols: Int,
    selectedAlt: Int,
    origin: Offset,
    strings: UiStrings,
    labelMode: KeypadLabelMode,
    help: PopupHelp?,
    onPickAlt: (Int) -> Unit,
    onOpenHelp: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalCalculerPalette.current
    val density = LocalDensity.current
    val x = with(density) {
        val raw = origin.x.roundToInt()
        when {
            col == 0 -> 8.dp.roundToPx()
            col >= cols - 1 -> (raw - 180).coerceAtLeast(8)
            else -> (raw - 24).coerceAtLeast(8)
        }
    }
    val y = (origin.y - with(density) { 92.dp.toPx() }).roundToInt().coerceAtLeast(8)
    Column(
        modifier = Modifier
            .zIndex(20f)
            .offset { IntOffset(x, y) }
            .widthIn(min = 160.dp, max = 292.dp)
            .background(palette.elevated, RoundedCornerShape(14.dp))
            .border(1.5.dp, palette.accent, RoundedCornerShape(14.dp))
            .padding(8.dp)
            .testTag("long_press_popup"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (key.alts.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.wrapContentWidth()) {
                key.alts.forEachIndexed { index, alt ->
                    val selected = index == selectedAlt.coerceIn(0, key.alts.lastIndex)
                    Text(
                        text = KeypadLabels.altLabel(alt, labelMode),
                        color = if (selected) palette.onAccent else palette.textPrimary,
                        fontFamily = if (labelMode == KeypadLabelMode.SYMBOLS) CalculerMathFontFamily else FontFamily.Monospace,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .background(if (selected) palette.accent else palette.surface, RoundedCornerShape(8.dp))
                            .border(1.dp, if (selected) palette.accent else palette.borderDefault, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .pointerInput(alt.insert) {
                                awaitEachGesture {
                                    awaitFirstDown()
                                    waitForUpOrCancellation()
                                    onPickAlt(index)
                                }
                            },
                    )
                }
                Text(
                    text = "✕",
                    color = palette.textTertiary,
                    modifier = Modifier
                        .padding(4.dp)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown()
                                waitForUpOrCancellation()
                                onDismiss()
                            }
                        },
                )
            }
        }
        if (help != null) {
            Text(help.signature, color = palette.accent, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            Text(help.description, color = palette.textSecondary, fontSize = 11.sp)
            Text(
                text = strings.exampleJump,
                color = palette.accent,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                modifier = Modifier
                    .background(palette.accentBg, RoundedCornerShape(6.dp))
                    .border(1.dp, palette.accent, RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .pointerInput(help.functionName) {
                        awaitEachGesture {
                            awaitFirstDown()
                            waitForUpOrCancellation()
                            onOpenHelp()
                        }
                    }
                    .testTag("popup_example_jump"),
            )
        }
    }
}

@Composable
private fun AlphaPad(strings: UiStrings, onInsert: (String) -> Unit, compact: Boolean) {
    val palette = LocalCalculerPalette.current
    KeypadLayouts.alphaRows.forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            row.forEach { label ->
                val insert = when (label) {
                    "123" -> "__ABC__"
                    "⌫" -> "__BACK__"
                    else -> label
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(if (compact) 40.dp else 44.dp)
                        .background(palette.surface, RoundedCornerShape(12.dp))
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
                        .pointerInput(label) {
                            awaitEachGesture {
                                awaitFirstDown()
                                waitForUpOrCancellation()
                                onInsert(insert)
                            }
                        }
                        .testTag("alpha_$label"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (label == "123") strings.numToggle else label,
                        color = palette.textPrimary,
                        fontFamily = FontFamily.SansSerif,
                        fontSize = if (compact) 18.sp else 20.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

private fun helpFor(key: KeyDef, examples: ExamplePack?, language: String): PopupHelp? {
    val name = key.helpFn ?: key.functionLabel.takeIf { label -> label.all { ch -> ch.isLetter() } }
    if (name.isNullOrBlank() || examples == null) {
        return key.helpFn?.let { PopupHelp(it, key.label, it) }
    }
    val match = examples.findByFunction(name).firstOrNull() ?: return PopupHelp("$name()", key.label, name)
    return PopupHelp(match.signature, match.description.forLanguage(language), match.function)
}
