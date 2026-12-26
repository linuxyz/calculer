package local.paricalc.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.Configuration
import android.view.InputDevice
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import local.paricalc.HistoryCard
import local.paricalc.KeypadTab
import local.paricalc.SessionUiState
import local.paricalc.SessionViewModel
import local.paricalc.UserMode
import local.paricalc.examples.GpExample
import local.paricalc.settings.AngleUnit
import local.paricalc.settings.ThemeMode
import local.paricalc.plot.PlotExport
import local.paricalc.ui.docs.DocumentOverlay
import local.paricalc.ui.keyboard.MathKeyboard
import local.paricalc.ui.landscape.FloatingKeyboardPanel
import local.paricalc.ui.landscape.KeyboardTogglePill
import local.paricalc.ui.plot.InteractivePlotCanvas
import local.paricalc.ui.plot.PlotThumbnail
import local.paricalc.ui.theme.LocalCalculerPalette
import local.paricalc.ui.theme.LocalCalculerTheme
import local.paricalc.ui.theme.ThemeEditorPanel

@Composable
fun CalculerScreen(viewModel: SessionViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalCalculerPalette.current
    val tabs = listOf(KeypadTab.BASIC, KeypadTab.NT, KeypadTab.ALGEBRA, KeypadTab.MATRIX)
    val pagerState = rememberPagerState(initialPage = tabs.indexOf(state.keypadTab).coerceAtLeast(0), pageCount = { tabs.size })
    val configuration = LocalConfiguration.current
    val landscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val hardwareKeyboard = remember(configuration.keyboard, configuration.hardKeyboardHidden) {
        hasPhysicalAlphabeticKeyboard()
    }
    var kbOffsetX by remember { mutableFloatStateOf(0f) }
    var kbOffsetY by remember { mutableFloatStateOf(0f) }
    val pagerScope = rememberCoroutineScope()
    val keypadPageHeight = 290.dp

    SnapPagerToSettledPage(pagerState)
    LaunchedEffect(pagerState.currentPage) {
        viewModel.setKeypadTab(tabs[pagerState.currentPage])
    }
    LaunchedEffect(state.keypadTab) {
        val index = tabs.indexOf(state.keypadTab)
        if (index >= 0 && pagerState.settledPage != index) {
            pagerState.animateScrollToPage(index)
        }
    }
    SyncCalculatorIme(allowSystemIme = state.alphaKeyboard && !state.settingsOpen && !state.themeEditorOpen && !state.docsOpen && !state.helpOpen)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .testTag("calculer_root"),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            TopBar(state, viewModel)
            if (state.themeEditorOpen) {
                ThemeEditorPanel(state, viewModel)
            } else if (state.settingsOpen) {
                SettingsPanel(state, viewModel)
            } else if (landscape) {
                Box(Modifier.weight(1f).fillMaxWidth().testTag("landscape_display")) {
                    Column(Modifier.fillMaxSize()) {
                        HistoryTape(state, viewModel, Modifier.weight(1f).heightIn(min = 72.dp))
                        InputBar(state, viewModel)
                    }
                    val hidePad = state.keyboardCollapsed ||
                        (hardwareKeyboard && state.settings.bluetoothAutoHide && !state.keyboardForcedVisible)
                    if (hidePad) {
                        KeyboardTogglePill(
                            label = state.strings.keyboardShow,
                            alignEnd = state.keyboardDockRight,
                            onClick = {
                                viewModel.setKeyboardCollapsed(false)
                                viewModel.setKeyboardForcedVisible(true)
                            },
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(8.dp),
                            contentAlignment = if (state.keyboardDockRight) Alignment.CenterEnd else Alignment.CenterStart,
                        ) {
                            FloatingKeyboardPanel(
                                state = state,
                                viewModel = viewModel,
                                tabs = tabs,
                                pagerState = pagerState,
                                offsetX = kbOffsetX,
                                offsetY = kbOffsetY,
                                onDrag = { dx, dy ->
                                    kbOffsetX += dx
                                    kbOffsetY += dy
                                },
                                tabId = ::tabId,
                            )
                        }
                    }
                }
            } else {
                HistoryTape(state, viewModel, Modifier.weight(1f).heightIn(min = 96.dp))
                InputBar(state, viewModel)
                FunctionTabs(state, tabs) { tab ->
                    viewModel.setKeypadTab(tab)
                    val index = tabs.indexOf(tab)
                    if (index >= 0) {
                        pagerScope.launch { pagerState.animateScrollToPage(index) }
                    }
                }
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(keypadPageHeight)
                        .testTag("keypad_pager"),
                    verticalAlignment = Alignment.Top,
                    beyondViewportPageCount = 1,
                ) { page ->
                    MathKeyboard(
                        tab = tabId(tabs[page]),
                        latestRef = state.latest?.ref ?: "%",
                        strings = state.strings,
                        language = state.settings.languageCode,
                        examples = state.examples,
                        alpha = state.alphaKeyboard,
                        haptic = state.settings.haptic,
                        onInsert = viewModel::insertToken,
                        onOpenHelp = viewModel::openHelp,
                        keyHeight = 40.dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        state.expandedId?.let { id ->
            state.history.find { it.id == id }?.let { card ->
                ZoomOverlay(card, state, viewModel)
            }
        }
        if (state.helpOpen) {
            HelpOverlay(state, viewModel)
        }
        if (state.docsOpen) {
            DocumentOverlay(state, viewModel)
        }
    }
}

@Composable
private fun SnapPagerToSettledPage(pagerState: PagerState) {
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.isScrollInProgress to pagerState.currentPageOffsetFraction }
            .distinctUntilChanged()
            .collect { (scrolling, offset) ->
                if (!scrolling && abs(offset) > 0.001f) {
                    pagerState.animateScrollToPage(pagerState.currentPage)
                }
            }
    }
}

@Composable
private fun TopBar(state: SessionUiState, viewModel: SessionViewModel) {
    val palette = LocalCalculerPalette.current
    val strings = state.strings
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("top_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Pill(
            text = strings.appBrand,
            active = true,
            tag = "app_brand",
            onClick = {},
        )
        Pill(
            text = if (state.userMode == UserMode.BASIC) strings.modeCalc else strings.modePro,
            active = true,
            tag = "mode_toggle",
            onClick = viewModel::toggleMode,
        )
        Text(
            text = "\\p ${state.precision}",
            color = palette.accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            modifier = Modifier.testTag("precision_indicator"),
        )
        Spacer(Modifier.weight(1f))
        Pill(
            text = if (state.exactMode) strings.exactLabel else strings.approxLabel,
            active = state.exactMode,
            tag = "exact_toggle",
            onClick = viewModel::toggleExact,
        )
        if (state.running) {
            Text(
                text = strings.evaluating,
                color = palette.accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.testTag("running_indicator"),
            )
            Pill(text = strings.stopBtn, active = true, tag = "stop_button", danger = true, onClick = viewModel::stop)
        }
        Pill(text = state.strings.docsBtn, active = state.docsOpen, tag = "docs_button", onClick = viewModel::toggleDocs)
        Pill(text = "?", active = state.helpOpen, tag = "help_button", onClick = { viewModel.openHelp() })
        Pill(text = "⚙", active = state.settingsOpen, tag = "settings_button", onClick = viewModel::openSettings)
    }
}

@Composable
private fun HistoryTape(state: SessionUiState, viewModel: SessionViewModel, modifier: Modifier) {
    val palette = LocalCalculerPalette.current
    val listState = rememberLazyListState()
    LaunchedEffect(state.history.size) {
        if (state.history.isNotEmpty()) listState.scrollToItem(state.history.lastIndex)
    }
    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("history_list"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (state.history.isEmpty()) {
            item {
                Text(state.strings.emptyTape, color = palette.textSecondary, modifier = Modifier.testTag("empty_tape"))
            }
        }
        items(state.history, key = { "${it.id}-${it.input}" }) { card ->
            ResultCard(card, state, viewModel)
        }
    }
}

@Composable
private fun ResultCard(card: HistoryCard, state: SessionUiState, viewModel: SessionViewModel) {
    val palette = LocalCalculerPalette.current
    val tokens = LocalCalculerTheme.current
    val latest = state.latest?.id == card.id
    val grid = card.result.matrixGrid()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (latest) palette.elevated else palette.surface, RoundedCornerShape(12.dp))
            .border(1.dp, if (latest) palette.accent else palette.borderSubtle, RoundedCornerShape(12.dp))
            .clickable { viewModel.insertHistoryRef(card) }
            .padding(10.dp)
            .testTag("history_card"),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            ResultBadge(card.ref, latest, state.strings.currentPrefix)
            Text(card.input, color = palette.textSecondary, fontFamily = tokens.resultFont, fontSize = 12.sp, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
            if (state.userMode == UserMode.PRO) {
                Text(
                    "${card.result.typeTag()} · ${"%.1f".format(card.result.elapsedMs)} ms",
                    color = palette.textTertiary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.testTag("pro_meta"),
                )
            }
            Text(
                text = state.strings.expandBtn,
                color = palette.accent,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .clickable { viewModel.expand(card) }
                    .testTag("expand_card"),
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (grid != null && state.exactMode) {
                MatrixView(grid, large = false)
            } else {
                val text = when {
                    !card.result.ok -> card.result.displayText()
                    !state.exactMode -> card.result.approx.ifBlank { card.result.displayText() }
                    state.userMode == UserMode.PRO -> card.result.raw.ifBlank { card.result.displayText() }
                    else -> card.result.pretty.ifBlank { card.result.displayText() }
                }
                Text(
                    text = text,
                    color = if (card.result.ok) tokens.resultColor else tokens.errorColor,
                    fontFamily = tokens.resultFont,
                    fontSize = tokens.resultSize,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                        .testTag("result_text"),
                )
            }
        }
        card.result.plotSvgs.firstOrNull()?.let { svg ->
            PlotThumbnail(
                svg = svg,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .padding(top = 8.dp)
                    .clickable { viewModel.expand(card) },
            )
        }
    }
}

@Composable
private fun ResultBadge(ref: String, latest: Boolean, currentPrefix: String) {
    val palette = LocalCalculerPalette.current
    Text(
        text = if (latest) "$currentPrefix $ref" else ref,
        color = if (latest) palette.accent else palette.textSecondary,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        modifier = Modifier
            .background(if (latest) palette.accentBg else palette.elevated, RoundedCornerShape(6.dp))
            .border(1.dp, if (latest) palette.accent else palette.borderDefault, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .testTag(if (latest) "latest_ref" else "history_ref"),
    )
}

@Composable
fun MatrixView(grid: List<List<String>>, large: Boolean) {
    val palette = LocalCalculerPalette.current
    val tokens = LocalCalculerTheme.current
    val matrixSize = if (large) (tokens.resultSize.value + 4f).sp else tokens.resultSize
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag("matrix_view"),
    ) {
        Text("[", color = palette.textSecondary, fontFamily = tokens.resultFont, fontSize = matrixSize)
        Column {
            grid.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(if (large) 16.dp else 10.dp)) {
                    row.forEach { cell ->
                        Text(
                            cell,
                            color = tokens.resultColor,
                            fontFamily = tokens.resultFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = matrixSize,
                            modifier = Modifier.widthIn(min = if (large) 56.dp else 32.dp),
                        )
                    }
                }
            }
        }
        Text("]", color = palette.textSecondary, fontFamily = tokens.resultFont, fontSize = matrixSize)
    }
}

@Composable
private fun InputBar(state: SessionUiState, viewModel: SessionViewModel) {
    val palette = LocalCalculerPalette.current
    val tokens = LocalCalculerTheme.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.elevated)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${state.nextRef} =", color = palette.textTertiary, fontFamily = tokens.inputFont, fontSize = 12.sp)
            Spacer(Modifier.width(8.dp))
            CalculatorInputField(
                value = state.input,
                onValueChange = viewModel::onInputValueChange,
                textStyle = TextStyle(color = tokens.inputColor, fontFamily = tokens.inputFont, fontSize = tokens.inputSize, fontWeight = FontWeight.SemiBold),
                cursorBrush = SolidColor(palette.accent),
                allowSystemIme = state.alphaKeyboard,
                modifier = Modifier.weight(1f),
            )
            Pill(text = "=", active = !state.running, tag = "evaluate_button", onClick = { if (!state.running) viewModel.evaluate() })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(state.strings.tapCardHint, color = palette.textTertiary, fontSize = 11.sp, fontFamily = tokens.inputFont)
            state.contextFunction?.let { fn ->
                Pill(text = "? $fn", active = true, tag = "context_help_pill", onClick = { viewModel.openHelp(fn) })
            }
        }
        if (state.running) {
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(state.strings.evaluating, color = palette.accent, modifier = Modifier.testTag("status_text"))
                Pill(text = state.strings.stopBtn, active = true, tag = "stop_button_inline", danger = true, onClick = viewModel::stop)
            }
        } else if (state.status.isNotBlank()) {
            Text(state.status, color = tokens.errorColor, modifier = Modifier.testTag("status_text"))
        }
    }
}

@Composable
private fun FunctionTabs(state: SessionUiState, tabs: List<KeypadTab>, onTab: (KeypadTab) -> Unit) {
    val palette = LocalCalculerPalette.current
    val labels = mapOf(
        KeypadTab.BASIC to state.strings.tabBasic,
        KeypadTab.NT to state.strings.tabNt,
        KeypadTab.ALGEBRA to state.strings.tabAlgebra,
        KeypadTab.MATRIX to state.strings.tabMatrix,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("keypad_tabs"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (tab in tabs) {
            val active = state.keypadTab == tab
            Text(
                text = labels.getValue(tab),
                color = if (active) palette.onAccent else palette.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .weight(1f)
                    .background(if (active) palette.accent else palette.surface, RoundedCornerShape(999.dp))
                    .border(1.dp, if (active) palette.accent else palette.borderSubtle, RoundedCornerShape(999.dp))
                    .clickable { onTab(tab) }
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .testTag("tab_${tab.name.lowercase()}"),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ZoomOverlay(card: HistoryCard, state: SessionUiState, viewModel: SessionViewModel) {
    val palette = LocalCalculerPalette.current
    val tokens = LocalCalculerTheme.current
    val context = LocalContext.current
    val zoomScrim = if (palette.bg.luminance() < 0.5f) Color(0xF205080E) else Color(0xF20F172A)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(zoomScrim)
            .clickable { viewModel.closeExpand() }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("zoom_scrim"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .fillMaxHeight(0.80f)
                .clip(RoundedCornerShape(18.dp))
                .background(palette.surface.copy(alpha = 1f), RoundedCornerShape(18.dp))
                .border(1.5.dp, palette.borderStrong, RoundedCornerShape(18.dp))
                .clickable(enabled = false) {}
                .testTag("zoom_overlay"),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(palette.surface)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ResultBadge(card.ref, state.latest?.id == card.id, state.strings.currentPrefix)
                Text(card.input, color = palette.textSecondary, fontFamily = tokens.resultFont, fontSize = 12.sp, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                Pill(text = state.strings.closeBtn, active = false, tag = "zoom_close", onClick = viewModel::closeExpand)
            }
            val plotSvg = card.result.plotSvgs.firstOrNull()
            var plotScale by remember(card.id) { mutableFloatStateOf(1f) }
            var plotOffset by remember(card.id) { mutableStateOf(Offset.Zero) }
            if (plotSvg != null) {
                Row(
                    Modifier.fillMaxWidth().background(palette.surface).padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Pill(state.strings.zoomIn, false, "zoom_in") { plotScale = (plotScale * 1.25f).coerceAtMost(8f) }
                    Pill(state.strings.zoomOut, false, "zoom_out") { plotScale = (plotScale / 1.25f).coerceAtLeast(0.5f) }
                    Pill(state.strings.zoomFit, false, "zoom_fit") {
                        plotScale = 1f
                        plotOffset = Offset.Zero
                    }
                    Pill(state.strings.exportPng, false, "export_png") {
                        PlotExport.share(context, plotSvg, "calculer-${card.ref}", asPng = true)
                    }
                    Pill(state.strings.exportSvg, true, "export_svg") {
                        PlotExport.share(context, plotSvg, "calculer-${card.ref}", asPng = false)
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth().background(palette.bg).testTag("plot_zoom_area")) {
                    InteractivePlotCanvas(
                        svg = plotSvg,
                        scale = plotScale,
                        offset = plotOffset,
                        onTransform = { zoom, pan ->
                            plotScale = (plotScale * zoom).coerceIn(0.5f, 8f)
                            plotOffset += pan
                        },
                    )
                    Column(
                        Modifier.align(Alignment.CenterEnd).padding(6.dp).testTag("plot_vscroll"),
                    ) {
                        Box(Modifier.width(4.dp).height(72.dp).background(palette.borderDefault, RoundedCornerShape(4.dp)))
                    }
                    Box(
                        Modifier.align(Alignment.BottomCenter).padding(6.dp).testTag("plot_hscroll"),
                    ) {
                        Box(Modifier.width(72.dp).height(4.dp).background(palette.borderDefault, RoundedCornerShape(4.dp)))
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(palette.bg)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                ) {
                    val grid = card.result.matrixGrid()
                    if (grid != null) {
                        MatrixView(grid, large = true)
                    } else {
                        Text(
                            text = card.result.pretty.ifBlank { card.result.displayText() },
                            color = if (card.result.ok) tokens.resultColor else tokens.errorColor,
                            fontFamily = tokens.resultFont,
                            fontSize = (tokens.resultSize.value + 4f).sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "GP: ${card.result.raw} · ${card.result.typeTag()} · ${"%.1f".format(card.result.elapsedMs)} ms",
                        color = palette.textTertiary,
                        fontFamily = tokens.codeFont,
                        fontSize = tokens.codeSize,
                    )
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(palette.surface)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                Pill(text = state.strings.copyBtn, active = false, tag = "zoom_copy", onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText(card.ref, card.result.displayText()))
                })
                Spacer(Modifier.width(8.dp))
                Pill(text = "${state.strings.insertRef} ${card.ref}", active = true, tag = "zoom_insert", onClick = {
                    viewModel.insertHistoryRef(card)
                    viewModel.closeExpand()
                })
            }
        }
    }
}

@Composable
private fun HelpOverlay(state: SessionUiState, viewModel: SessionViewModel) {
    val palette = LocalCalculerPalette.current
    val tokens = LocalCalculerTheme.current
    val pack = state.examples
    val language = state.settings.languageCode
    val results = pack?.search(state.helpQuery, state.helpCategory, language).orEmpty()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.scrim)
            .clickable { viewModel.closeHelp() }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("help_scrim"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .fillMaxHeight(0.80f)
                .background(palette.elevated, RoundedCornerShape(18.dp))
                .border(1.5.dp, palette.borderStrong, RoundedCornerShape(18.dp))
                .clickable(enabled = false) {}
                .testTag("help_overlay"),
        ) {
            Row(
                Modifier.fillMaxWidth().background(palette.surface).padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(state.strings.helpTitle, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                Pill(state.strings.closeBtn, false, "help_close", onClick = viewModel::closeHelp)
            }
            Column(Modifier.background(tokens.codeBg).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BasicTextField(
                    value = state.helpQuery,
                    onValueChange = viewModel::setHelpQuery,
                    textStyle = TextStyle(color = tokens.codeText, fontFamily = tokens.codeFont, fontSize = tokens.codeSize),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surface, RoundedCornerShape(8.dp))
                        .padding(8.dp)
                        .testTag("help_search"),
                    decorationBox = { inner ->
                        if (state.helpQuery.isEmpty()) {
                            Text(state.strings.helpSearchPh, color = palette.textTertiary, fontSize = 12.sp)
                        }
                        inner()
                    },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    Pill(state.strings.helpAll, state.helpCategory == "all", "help_cat_all") { viewModel.setHelpCategory("all") }
                    pack?.categories?.forEach { category ->
                        Pill(
                            category.label.forLanguage(language),
                            state.helpCategory == category.id,
                            "help_cat_${category.id}",
                        ) { viewModel.setHelpCategory(category.id) }
                    }
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f).background(tokens.codeBg).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(results, key = { it.id }) { example ->
                    HelpExampleCard(example, language, state.strings.tryBtn, state.strings.insertAndRun) {
                        viewModel.insertAndRun(example)
                    }
                }
            }
        }
    }
}

@Composable
private fun HelpExampleCard(example: GpExample, language: String, tryBtn: String, runBtn: String, onRun: () -> Unit) {
    val palette = LocalCalculerPalette.current
    val tokens = LocalCalculerTheme.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface, RoundedCornerShape(10.dp))
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(10.dp))
            .padding(10.dp)
            .testTag("help_example_${example.id}"),
    ) {
        Text(example.signature, color = palette.accent, fontFamily = tokens.codeFont, fontWeight = FontWeight.Bold, fontSize = tokens.codeSize)
        Text(example.title.forLanguage(language), color = tokens.codeText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Text(example.description.forLanguage(language), color = palette.textSecondary, fontSize = 12.sp)
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(example.code.replace('\n', ' '), color = tokens.codeText, fontFamily = tokens.codeFont, fontSize = tokens.codeSize, modifier = Modifier.weight(1f))
            Pill(runBtn.ifBlank { tryBtn }, true, "help_run_${example.id}", onClick = onRun)
        }
    }
}

@Composable
private fun SettingsPanel(state: SessionUiState, viewModel: SessionViewModel) {
    val palette = LocalCalculerPalette.current
    val s = state.settings
    val strings = state.strings
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("settings_panel"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(strings.settingsTitle, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Pill(strings.backBtn, true, "settings_back", onClick = viewModel::closeSettings)
        }
        SettingsGroup(strings.secUiTheme) {
            SettingRow(strings.lblAppearanceMode) {
                Pill(strings.themeFollowSystem, s.theme == ThemeMode.SYSTEM, "theme_system") { viewModel.setTheme(ThemeMode.SYSTEM) }
                Pill(strings.themeLight, s.theme == ThemeMode.LIGHT, "theme_light") { viewModel.setTheme(ThemeMode.LIGHT) }
                Pill(strings.themeDark, s.theme == ThemeMode.DARK, "theme_dark") { viewModel.setTheme(ThemeMode.DARK) }
            }
            Text("${strings.themeActiveLight}: ${themeName(state, s.lightThemeId)}", color = palette.textSecondary, fontSize = 12.sp)
            Text("${strings.themeActiveDark}: ${themeName(state, s.darkThemeId)}", color = palette.textSecondary, fontSize = 12.sp)
            Pill(strings.themeEditorOpen, true, "theme_editor_open", onClick = viewModel::openThemeEditor)
        }
        SettingsGroup(strings.secAppearance) {
            SettingRow(strings.lblLang) {
                Pill("简中", s.language.startsWith("zh"), "lang_zh") { viewModel.updateSettings { it.copy(language = "zh-CN") } }
                Pill("EN", s.language == "en", "lang_en") { viewModel.updateSettings { it.copy(language = "en") } }
                Pill("FR", s.language == "fr", "lang_fr") { viewModel.updateSettings { it.copy(language = "fr") } }
            }
        }
        SettingsGroup(strings.secEngine) {
            SettingRow(strings.lblPrecision) {
                listOf(19, 38, 100, 500).forEach { digits ->
                    Pill("$digits", s.precision == digits, "precision_$digits") { viewModel.updateSettings { it.copy(precision = digits) } }
                }
            }
            SettingRow(strings.lblStack) {
                listOf(64, 256, 512).forEach { mb ->
                    Pill("${mb}M", s.parisizeMaxMb == mb, "stack_$mb") { viewModel.updateSettings { it.copy(parisizeMaxMb = mb) } }
                }
            }
            SettingRow(strings.lblAngle) {
                Pill("RAD", s.angleUnit == AngleUnit.RAD, "angle_rad") { viewModel.updateSettings { it.copy(angleUnit = AngleUnit.RAD) } }
                Pill("DEG", s.angleUnit == AngleUnit.DEG, "angle_deg") { viewModel.updateSettings { it.copy(angleUnit = AngleUnit.DEG) } }
            }
        }
        SettingsGroup(strings.secKeyboard) {
            ToggleRow(strings.lblHaptic, s.haptic, "toggle_haptic") { viewModel.updateSettings { it.copy(haptic = !it.haptic) } }
            ToggleRow(strings.lblAutoPair, s.autoPair, "toggle_autopair") { viewModel.updateSettings { it.copy(autoPair = !it.autoPair) } }
            ToggleRow(strings.lblBtHide, s.bluetoothAutoHide, "toggle_bt") { viewModel.updateSettings { it.copy(bluetoothAutoHide = !it.bluetoothAutoHide) } }
        }
        SettingsGroup(strings.secSession) {
            ToggleRow(strings.lblInitGp, s.loadInitGp, "toggle_initgp") { viewModel.updateSettings { it.copy(loadInitGp = !it.loadInitGp) } }
            BasicTextField(
                value = s.initGp,
                onValueChange = { text -> viewModel.updateSettings { it.copy(initGp = text) } },
                textStyle = TextStyle(color = palette.textPrimary, fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .background(palette.elevated, RoundedCornerShape(8.dp))
                    .padding(8.dp)
                    .testTag("init_gp_editor"),
            )
            ToggleRow(strings.lblPersist, s.persistSession, "toggle_persist") { viewModel.updateSettings { it.copy(persistSession = !it.persistSession) } }
            SettingRow(strings.lblStartupDoc) {
                Pill(strings.startupBlank, s.startupFile.isBlank(), "startup_blank") { viewModel.updateSettings { it.copy(startupFile = "") } }
                state.examples?.scripts?.forEach { script ->
                    Pill(script.file.substringAfterLast('/'), s.startupFile == script.file, "startup_${script.file}") {
                        viewModel.updateSettings { it.copy(startupFile = script.file) }
                    }
                }
                state.recentDocuments.forEach { recent ->
                    Pill(recent.name, s.startupFile == recent.uri, "startup_recent_${recent.name}") {
                        viewModel.updateSettings { it.copy(startupFile = recent.uri) }
                    }
                }
                if (!state.currentDocUri.isNullOrBlank() || state.currentDocContent.isNotBlank()) {
                    Pill(strings.docsUseAsStartup, s.startupFile == (state.currentDocUri ?: state.currentDocName), "startup_current_doc") {
                        viewModel.useCurrentDocumentAsStartup()
                    }
                }
            }
            Pill(strings.resetSession, false, "reset_button", onClick = viewModel::reset)
            Text(
                "${strings.appBrand} · ${strings.pariAttribution} · \\p=${s.precision} · stack=${s.parisizeMaxMb}MB",
                color = palette.textTertiary,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                modifier = Modifier.testTag("settings_about"),
            )
        }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    val palette = LocalCalculerPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface, RoundedCornerShape(12.dp))
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        content()
    }
}

@Composable
private fun SettingRow(label: String, content: @Composable () -> Unit) {
    val palette = LocalCalculerPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = palette.textPrimary, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) { content() }
    }
}

@Composable
private fun ToggleRow(label: String, on: Boolean, tag: String, onClick: () -> Unit) {
    val palette = LocalCalculerPalette.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = palette.textPrimary, fontSize = 12.sp)
        Pill(if (on) "On" else "Off", on, tag, onClick = onClick)
    }
}

@Composable
private fun Pill(text: String, active: Boolean, tag: String, danger: Boolean = false, onClick: () -> Unit) {
    val palette = LocalCalculerPalette.current
    val bg = when {
        danger -> palette.danger
        active -> palette.accent
        else -> palette.surface
    }
    val fg = when {
        danger -> palette.onAccent
        active -> palette.onAccent
        else -> palette.textSecondary
    }
    Text(
        text = text,
        color = fg,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .background(bg, RoundedCornerShape(999.dp))
            .border(1.dp, if (active || danger) bg else palette.borderSubtle, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 4.dp)
            .testTag(tag),
    )
}

private fun hasPhysicalAlphabeticKeyboard(): Boolean {
    return InputDevice.getDeviceIds().any { id ->
        val device = InputDevice.getDevice(id) ?: return@any false
        !device.isVirtual &&
            device.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC &&
            device.supportsSource(InputDevice.SOURCE_KEYBOARD)
    }
}

private fun themeName(state: SessionUiState, id: String): String {
    return state.themeCatalog.firstOrNull { it.id == id }?.name ?: id
}

private fun tabId(tab: KeypadTab): String = when (tab) {
    KeypadTab.BASIC -> "basic"
    KeypadTab.NT -> "nt"
    KeypadTab.ALGEBRA -> "algebra"
    KeypadTab.MATRIX -> "matrix"
}
