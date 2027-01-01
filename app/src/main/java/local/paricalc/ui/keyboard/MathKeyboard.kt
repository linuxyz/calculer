package local.paricalc.ui.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import local.paricalc.ui.HapticHelper
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.contentDescription
import java.io.IOException
import kotlinx.coroutines.withTimeoutOrNull
import local.paricalc.examples.ExamplePack
import local.paricalc.i18n.UiStrings
import local.paricalc.settings.KeypadLabelMode
import local.paricalc.ui.theme.LocalCalculerPalette
import local.paricalc.ui.theme.LocalCalculerTheme
import local.paricalc.ui.theme.withMinimumContrast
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
    var catalogOpen by remember(tab) { mutableStateOf(false) }
    var catalogQuery by remember(tab) { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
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
            .padding(if (compact) 4.dp else 10.dp)
            .testTag("math_keyboard"),
        verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 6.dp),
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
            val rows = KeypadLayouts.rows(tab)
            val renderRow: @Composable (List<KeyDef>) -> Unit = { row ->
                KeyRow(
                    keys = row,
                    latestRef = latestRef,
                    strings = strings,
                    popupKey = popupKey,
                    catalogOpen = catalogOpen,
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
                        if (key.insert == KeypadLayouts.catalogToken) {
                            if (catalogOpen) {
                                focusManager.clearFocus()
                                catalogQuery = ""
                            }
                            catalogOpen = !catalogOpen
                        } else {
                            onInsert(key.insert)
                        }
                    },
                    onAltHover = { selectedAlt = it },
                    onAltCommit = { key, index ->
                        val insert = key.alts.getOrNull(index)?.insert ?: key.insert
                        popupKey = null
                        HapticHelper.tap(view, haptic)
                        onInsert(insert)
                    },
                    onDismissPopup = { popupKey = null },
                    catalogSearch = if (catalogOpen) {
                        { searchModifier ->
                            BasicTextField(
                                value = catalogQuery,
                                onValueChange = { catalogQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(color = palette.textPrimary, fontSize = 13.sp),
                                cursorBrush = SolidColor(palette.accent),
                                modifier = searchModifier.testTag("catalog_search"),
                                decorationBox = { input ->
                                    Box(
                                        Modifier.fillMaxWidth().height(keyHeight)
                                            .background(palette.surface, RoundedCornerShape(12.dp))
                                            .border(1.dp, palette.borderStrong, RoundedCornerShape(12.dp))
                                            .padding(horizontal = 8.dp),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        if (catalogQuery.isEmpty()) {
                                            Text(strings.helpSearchPh, color = palette.textTertiary, fontSize = 12.sp,
                                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        input()
                                    }
                                },
                            )
                        }
                    } else null,
                )
            }
            if (catalogOpen) {
                KeypadCatalog(tab, catalogQuery, Modifier.weight(1f)) { token ->
                    HapticHelper.tap(view, haptic)
                    onInsert(token)
                }
            } else {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 6.dp),
                ) {
                    rows.dropLast(1).forEach { row -> renderRow(row) }
                }
            }
            renderRow(rows.last())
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

private data class CatalogFunction(val name: String, val token: String, val description: String)

@Composable
private fun KeypadCatalog(
    tab: String,
    query: String,
    modifier: Modifier,
    onInsert: (String) -> Unit,
) {
    val assets = LocalContext.current.assets
    val entries = remember(assets, tab) {
        try {
            assets.open("pari/keypad-catalog.tsv").bufferedReader().useLines { lines ->
                lines.filter { it.startsWith("$tab\t") }.mapNotNull { line ->
                    val fields = line.split('\t', limit = 4)
                    if (fields.size == 4) CatalogFunction(fields[1], fields[2], fields[3]) else null
                }.toList()
            }
        } catch (_: IOException) {
            emptyList()
        }
    }
    val term = query.trim()
    val matches = remember(entries, term) {
        if (term.isEmpty()) entries else entries.filter {
            it.name.contains(term, ignoreCase = true) || it.description.contains(term, ignoreCase = true)
        }
    }
    val listState = rememberLazyListState()
    LaunchedEffect(term) {
        if (matches.isNotEmpty()) listState.scrollToItem(0)
    }
    val palette = LocalCalculerPalette.current
    LazyColumn(modifier.fillMaxWidth().testTag("keypad_catalog"), state = listState) {
        items(matches, key = { it.name }) { entry ->
            val label = buildAnnotatedString {
                withStyle(SpanStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = palette.textPrimary)) {
                    append(entry.name)
                }
                append("  ")
                append(entry.description)
            }
            Text(
                label,
                color = palette.textSecondary,
                fontSize = 12.sp,
                lineHeight = 19.sp,
                modifier = Modifier.fillMaxWidth().testTag("catalog_${entry.name}")
                    .clickable { onInsert(entry.token) }.padding(horizontal = 8.dp, vertical = 7.dp),
            )
            HorizontalDivider(color = palette.borderSubtle)
        }
    }
}

@Composable
private fun KeyRow(
    keys: List<KeyDef>,
    latestRef: String,
    strings: UiStrings,
    popupKey: KeyDef?,
    catalogOpen: Boolean,
    keyHeight: androidx.compose.ui.unit.Dp,
    compact: Boolean,
    labelMode: KeypadLabelMode,
    onKeyDown: (KeyDef, Int, Int, Offset) -> Unit,
    onKeyTap: (KeyDef) -> Unit,
    onAltHover: (Int) -> Unit,
    onAltCommit: (KeyDef, Int) -> Unit,
    onDismissPopup: () -> Unit,
    catalogSearch: (@Composable (Modifier) -> Unit)? = null,
) {
    val spacing = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
    val catalogIndex = keys.indexOfFirst { it.insert == KeypadLayouts.catalogToken }
    val keyCap: @Composable (Int, Modifier) -> Unit = { index, modifier ->
        val key = keys[index]
        KeyCap(
            key = key,
            latestRef = latestRef,
            strings = strings,
            active = popupKey?.id == key.id,
            catalogSelected = catalogOpen && key.insert == KeypadLayouts.catalogToken,
            modifier = modifier,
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
            onCancelLongPress = onDismissPopup,
        )
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = spacing) {
        keys.indices.forEach { index ->
            when {
                catalogIndex >= 2 && index == catalogIndex - 2 -> {
                    if (catalogSearch != null) {
                        catalogSearch(Modifier.weight(2f))
                    } else {
                        Row(Modifier.weight(2f), horizontalArrangement = spacing) {
                            keyCap(index, Modifier.weight(1f))
                            keyCap(index + 1, Modifier.weight(1f))
                        }
                    }
                }
                catalogIndex >= 2 && index == catalogIndex - 1 -> Unit
                else -> keyCap(index, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun KeyCap(
    key: KeyDef,
    latestRef: String,
    strings: UiStrings,
    active: Boolean,
    catalogSelected: Boolean,
    modifier: Modifier,
    keyHeight: androidx.compose.ui.unit.Dp,
    compact: Boolean,
    labelMode: KeypadLabelMode,
    onTap: () -> Unit,
    onLongPress: (Offset) -> Unit,
    onSlide: (Float) -> Unit,
    onReleaseAfterLongPress: (Int) -> Unit,
    onCancelLongPress: () -> Unit,
) {
    val palette = LocalCalculerPalette.current
    val tokens = LocalCalculerTheme.current
    val bg = if (catalogSelected) palette.accentBg else when (key.kind) {
        KeyKind.DELETE -> palette.dangerBg
        KeyKind.EQ -> tokens.actionBg
        KeyKind.OP -> tokens.operatorBg
        KeyKind.NUM -> tokens.digitBg
        else -> tokens.functionBg
    }
    val fg = if (catalogSelected) palette.accent else when (key.kind) {
        KeyKind.DELETE -> palette.danger
        KeyKind.EQ -> tokens.actionText
        KeyKind.OP -> tokens.operatorText
        KeyKind.NUM -> tokens.digitText
        else -> tokens.functionText
    }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val tap by rememberUpdatedState(onTap)
    val longPress by rememberUpdatedState(onLongPress)
    val slide by rememberUpdatedState(onSlide)
    val release by rememberUpdatedState(onReleaseAfterLongPress)
    val cancelLongPress by rememberUpdatedState(onCancelLongPress)
    val label = KeypadLabels.keyLabel(key, labelMode, latestRef)
    val corner = KeypadLabels.cornerHint(key, labelMode)
    val keyFont = tokens.keyboardFont
    val tight = compact && keyHeight < 36.dp

    Box(
        modifier = modifier
            .height(keyHeight)
            .background(bg, RoundedCornerShape(12.dp))
            .border(1.dp, if (active || catalogSelected) palette.accent else palette.borderSubtle, RoundedCornerShape(12.dp))
            .onGloballyPositioned { origin = it.positionInRoot() }
            .pointerInput(key.id, key.canLongPress) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    if (!key.canLongPress) {
                        waitForUpOrCancellation()?.let { up ->
                            up.consume()
                            tap()
                        }
                        return@awaitEachGesture
                    }
                    val tapped = withTimeoutOrNull(280) {
                        val up = waitForUpOrCancellation() ?: return@withTimeoutOrNull false
                        up.consume()
                        true
                    }
                    if (tapped == true) tap()
                    if (tapped != null) return@awaitEachGesture

                    longPress(origin)
                    var hoverIndex = 0
                    var committed = false
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.isConsumed || event.changes.any { it.id != down.id && it.pressed }) break
                            if (!change.pressed) {
                                change.consume()
                                release(hoverIndex)
                                committed = true
                                break
                            }
                            val dx = change.position.x - down.position.x
                            slide(dx)
                            hoverIndex = ((dx / 56f).toInt()).coerceAtLeast(0)
                            change.consume()
                        }
                    } finally {
                        if (!committed) cancelLongPress()
                    }
                }
            }
            .semantics {
                contentDescription = KeypadLabels.contentDescription(key, strings, latestRef, labelMode)
                if (key.insert == KeypadLayouts.catalogToken) {
                    selected = catalogSelected
                }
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
                color = if (key.kind == KeyKind.EQ) {
                    tokens.actionText.withMinimumContrast(bg, 4.5f)
                } else {
                    tokens.cornerHint.withMinimumContrast(bg, 4.5f)
                },
                fontSize = if (tight) 10.sp else 14.sp,
                fontFamily = keyFont,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = if (tight) 0.dp else 1.dp, end = if (compact) 3.dp else 4.dp),
            )
        }
        val baseSize = when (key.kind) {
            KeyKind.FN -> tokens.functionKeySize
            KeyKind.NUM, KeyKind.EQ -> (tokens.keyboardSize.value + 2f).sp
            else -> tokens.keyboardSize
        }
        BasicText(
            text = label,
            style = TextStyle(
                color = fg,
                fontWeight = if (key.kind == KeyKind.NUM || key.kind == KeyKind.EQ) FontWeight.SemiBold else FontWeight.Medium,
                fontFamily = keyFont,
            ),
            autoSize = TextAutoSize.StepBased(minFontSize = minOf(8f, baseSize.value).sp, maxFontSize = baseSize),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(
                start = if (compact) 2.dp else 4.dp,
                end = if (compact) 2.dp else 4.dp,
                top = when {
                    corner == null -> 0.dp
                    tight -> 8.dp
                    compact -> 13.dp
                    else -> 15.dp
                },
                bottom = if (tight) 1.dp else 0.dp,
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
    val tokens = LocalCalculerTheme.current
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
            .clip(RoundedCornerShape(14.dp))
            .background(palette.elevated)
            .border(1.5.dp, palette.accent, RoundedCornerShape(14.dp))
            .padding(8.dp)
            .testTag("long_press_popup"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (key.alts.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                key.alts.forEachIndexed { index, alt ->
                    val selected = index == selectedAlt.coerceIn(0, key.alts.lastIndex)
                    BasicText(
                        text = KeypadLabels.altLabel(alt, labelMode),
                        style = TextStyle(
                            color = if (selected) palette.onAccent else palette.textPrimary,
                            fontFamily = tokens.keyboardFont,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        ),
                        autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 18.sp),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .weight(1f)
                            .background(if (selected) palette.accent else palette.surface, RoundedCornerShape(8.dp))
                            .border(1.dp, if (selected) palette.accent else palette.borderDefault, RoundedCornerShape(8.dp))
                            .padding(horizontal = 3.dp, vertical = 5.dp)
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
    val tokens = LocalCalculerTheme.current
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
                        .semantics {
                            contentDescription = KeypadLabels.alphaContentDescription(label, strings)
                        }
                        .testTag("alpha_$label"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (label == "123") strings.numToggle else label,
                        color = palette.textPrimary,
                        fontFamily = tokens.keyboardFont,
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
