package local.paricalc.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.AnnotatedString
import local.paricalc.PariHelpEntry
import local.paricalc.ui.theme.withMinimumContrast
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.Configuration
import android.view.InputDevice
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onSizeChanged
import local.paricalc.plot.PlotTransform
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.BackHandler
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import local.paricalc.R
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
import local.paricalc.help.ParameterHint
import local.paricalc.i18n.DeviceLocale
import local.paricalc.pari.MathOutput
import local.paricalc.ui.math.FormulaResult
import local.paricalc.settings.AppLanguage
import local.paricalc.plot.PlotExport
import local.paricalc.plot.PlotSelection
import local.paricalc.settings.KeypadLabelMode
import local.paricalc.ui.docs.DocumentOverlay
import local.paricalc.ui.keyboard.MathKeyboard
import local.paricalc.ui.landscape.FloatingKeyboardPanel
import local.paricalc.ui.landscape.KeyboardTogglePill
import local.paricalc.ui.plot.InteractivePlotCanvas
import local.paricalc.ui.plot.PlotThumbnail
import local.paricalc.ui.theme.CalculerMathFontFamily
import local.paricalc.ui.theme.LocalCalculerPalette
import local.paricalc.ui.theme.LocalCalculerTheme
import local.paricalc.ui.theme.ThemeEditorPanel

@Composable
fun CalculerScreen(viewModel: SessionViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalCalculerPalette.current
    val tabs = KeypadTab.entries
    val pagerState = rememberPagerState(initialPage = tabs.indexOf(state.keypadTab).coerceAtLeast(0), pageCount = { tabs.size })
    val configuration = LocalConfiguration.current
    val context = LocalContext.current
    val view = LocalView.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val landscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    LaunchedEffect(configuration) {
        viewModel.setSystemLocale(DeviceLocale.primaryTag(context))
    }
    val hardwareKeyboard = remember(configuration.keyboard, configuration.hardKeyboardHidden) {
        hasPhysicalAlphabeticKeyboard()
    }
    var kbOffsetX by remember { mutableFloatStateOf(0f) }
    var kbOffsetY by remember { mutableFloatStateOf(0f) }
    val pagerScope = rememberCoroutineScope()
    val keypadPageHeight = 256.dp

    SnapPagerToSettledPage(pagerState)
    LaunchedEffect(pagerState.settledPage) {
        viewModel.setKeypadTab(tabs[pagerState.settledPage])
    }
    LaunchedEffect(state.keypadTab) {
        val index = tabs.indexOf(state.keypadTab)
        if (index >= 0 && pagerState.settledPage != index) {
            pagerState.scrollToPage(index)
        }
    }
    SyncCalculatorIme(allowSystemIme = state.alphaKeyboard && !state.settingsOpen && !state.themeEditorOpen && !state.docsOpen && !state.helpOpen)
    CalculatorBackHandler(state, viewModel)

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
                val hidePad = state.keyboardCollapsed ||
                    (hardwareKeyboard && state.settings.bluetoothAutoHide && !state.keyboardForcedVisible)
                Box(Modifier.weight(1f).fillMaxWidth().testTag("landscape_display")) {
                    Column(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f).fillMaxWidth().heightIn(min = 72.dp)) {
                            HistoryTape(state, viewModel, Modifier.fillMaxSize())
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
                                var containerSize by remember { mutableStateOf(IntSize.Zero) }
                                var panelSize by remember { mutableStateOf(IntSize.Zero) }
                                val roomX = (containerSize.width - panelSize.width).coerceAtLeast(0).toFloat()
                                val roomY = (containerSize.height - panelSize.height).coerceAtLeast(0).toFloat()
                                val anchorX = if (state.keyboardDockRight) roomX else 0f
                                val anchorY = roomY / 2f
                                val minX = -anchorX
                                val maxX = roomX - anchorX
                                val minY = -anchorY
                                val maxY = roomY - anchorY
                                LaunchedEffect(minX, maxX, minY, maxY) {
                                    kbOffsetX = kbOffsetX.coerceIn(minX, maxX)
                                    kbOffsetY = kbOffsetY.coerceIn(minY, maxY)
                                }
                                Box(
                                    modifier = Modifier.fillMaxSize().padding(8.dp)
                                        .onSizeChanged { containerSize = it },
                                    contentAlignment = AbsoluteAlignment.TopLeft,
                                ) {
                                    FloatingKeyboardPanel(
                                        state = state,
                                        viewModel = viewModel,
                                        tabs = tabs,
                                        pagerState = pagerState,
                                        offsetX = anchorX + kbOffsetX.coerceIn(minX, maxX),
                                        offsetY = anchorY + kbOffsetY.coerceIn(minY, maxY),
                                        onSizeChanged = { panelSize = it },
                                        onDrag = { dx, dy ->
                                            kbOffsetX = (kbOffsetX.coerceIn(minX, maxX) + dx).coerceIn(minX, maxX)
                                            kbOffsetY = (kbOffsetY.coerceIn(minY, maxY) + dy).coerceIn(minY, maxY)
                                        },
                                        tabId = ::tabId,
                                    )
                                }
                            }
                        }
                        InputBar(
                            state = state,
                            viewModel = viewModel,
                            keyboardExpanded = !hidePad,
                            onToggleKeyboard = {
                                if (hidePad) {
                                    viewModel.setKeyboardCollapsed(false)
                                    viewModel.setKeyboardForcedVisible(true)
                                } else {
                                    collapseKeyboard(state, viewModel, view, keyboardController)
                                }
                            },
                            onInputFocused = {
                                if (hidePad) {
                                    viewModel.setKeyboardCollapsed(false)
                                    viewModel.setKeyboardForcedVisible(true)
                                }
                            },
                        )
                    }
                }
            } else {
                HistoryTape(state, viewModel, Modifier.weight(1f).heightIn(min = 96.dp))
                InputBar(
                    state = state,
                    viewModel = viewModel,
                    keyboardExpanded = !state.keyboardCollapsed,
                    onToggleKeyboard = {
                        if (state.keyboardCollapsed) {
                            viewModel.setKeyboardCollapsed(false)
                        } else {
                            collapseKeyboard(state, viewModel, view, keyboardController)
                        }
                    },
                    onInputFocused = {
                        if (state.keyboardCollapsed) {
                            viewModel.setKeyboardCollapsed(false)
                        }
                    },
                )
                if (!state.keyboardCollapsed) {
                    FunctionTabs(state, tabs) { tab ->
                        if (state.alphaKeyboard) {
                            viewModel.exitAlphaKeyboard()
                            hideSystemIme(view, keyboardController)
                        }
                        viewModel.setKeypadTab(tab)
                        val index = tabs.indexOf(tab)
                        if (index >= 0) {
                            pagerScope.launch { pagerState.scrollToPage(index) }
                        }
                    }
                    if (!state.alphaKeyboard) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(keypadPageHeight)
                                .testTag("keypad_pager"),
                            verticalAlignment = Alignment.Top,
                        ) { page ->
                            MathKeyboard(
                                tab = tabId(tabs[page]),
                                latestRef = state.latestRef,
                                strings = state.strings,
                                language = state.languageCode,
                                examples = state.examples,
                                alpha = false,
                                haptic = state.settings.haptic,
                                onInsert = viewModel::insertToken,
                                onOpenHelp = viewModel::openHelp,
                                keyHeight = 42.dp,
                                labelMode = state.settings.keypadLabels,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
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
        if (state.licensesOpen) {
            LicensesOverlay(state, viewModel)
        }
    }
}

@Composable
private fun CalculatorBackHandler(state: SessionUiState, viewModel: SessionViewModel) {
    val overlayOpen = state.licensesOpen ||
        state.themePasteOpen ||
        state.themeEditorOpen ||
        state.settingsOpen ||
        state.docsExamplesOpen ||
        state.docsOpen ||
        state.helpOpen ||
        state.expandedId != null
    BackHandler(enabled = overlayOpen) {
        when {
            state.licensesOpen -> viewModel.closeLicenses()
            state.themePasteOpen -> viewModel.closeThemePaste()
            state.themeEditorOpen -> viewModel.closeThemeEditor()
            state.settingsOpen -> viewModel.closeSettings()
            state.docsExamplesOpen -> viewModel.closeDocsExamples()
            state.docsOpen -> viewModel.closeDocs()
            state.helpOpen -> viewModel.closeHelp()
            state.expandedId != null -> viewModel.closeExpand()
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
                    pagerState.scrollToPage(pagerState.currentPage)
                }
            }
    }
}

private enum class ToolbarPart { BRAND, EXACT, RUNNING, STOP }

private val PrecisionPresets = listOf(19, 38, 100, 500)

@Composable
private fun OutputModePrecisionDropdown(
    state: SessionUiState,
    viewModel: SessionViewModel,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCalculerPalette.current
    val strings = state.strings
    var expanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(8.dp)
    val foreground = if (state.exactMode) MaterialTheme.colorScheme.onPrimary else palette.textPrimary
    val label = strings.outputModePrecision(state.exactMode, state.precision)

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("exact_toggle")
                .clickable(role = Role.DropdownList) { expanded = true },
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .heightIn(min = 32.dp)
                    .clip(shape)
                    .background(if (state.exactMode) MaterialTheme.colorScheme.primary else palette.surface, shape)
                    .border(1.dp, if (state.exactMode) MaterialTheme.colorScheme.primary else palette.borderDefault, shape)
                    .padding(start = 8.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = label,
                    color = foreground,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                )
                Canvas(Modifier.size(14.dp)) {
                    val arrow = Path().apply {
                        moveTo(size.width * 0.2f, size.height * 0.35f)
                        lineTo(size.width * 0.5f, size.height * 0.65f)
                        lineTo(size.width * 0.8f, size.height * 0.35f)
                    }
                    drawPath(arrow, foreground, style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round))
                }
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.testTag("output_mode_menu"),
        ) {
            OutputMenuHeader(strings.outputModeTitle)
            listOf(
                Triple("output_mode_exact", strings.outputExact, true),
                Triple("output_mode_decimal", strings.outputDecimal, false),
            ).forEach { (tag, text, exact) ->
                OutputMenuItem(text, tag, state.exactMode == exact) {
                    viewModel.setExactMode(exact)
                    expanded = false
                }
            }
            HorizontalDivider(color = palette.borderSubtle)
            OutputMenuHeader(strings.outputPrecisionTitle)
            PrecisionPresets.forEach { digits ->
                OutputMenuItem(strings.outputPrecisionDigits(digits), "output_precision_" + digits, state.precision == digits) {
                    viewModel.updateSettings { it.copy(precision = digits) }
                    expanded = false
                }
            }
        }
    }
}

@Composable
private fun OutputMenuHeader(text: String) {
    Text(
        text = text,
        color = LocalCalculerPalette.current.textSecondary,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 4.dp)
            .semantics { heading() },
    )
}

@Composable
private fun OutputMenuItem(text: String, tag: String, isSelected: Boolean, onClick: () -> Unit) {
    val palette = LocalCalculerPalette.current
    DropdownMenuItem(
        text = {
            Text(
                text,
                color = if (isSelected) palette.accent else palette.textPrimary,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            )
        },
        trailingIcon = {
            Box(Modifier.size(18.dp)) {
                if (isSelected) {
                    Canvas(Modifier.fillMaxSize()) {
                        val check = Path().apply {
                            moveTo(size.width * 0.15f, size.height * 0.52f)
                            lineTo(size.width * 0.40f, size.height * 0.76f)
                            lineTo(size.width * 0.86f, size.height * 0.25f)
                        }
                        drawPath(check, palette.accent, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
            }
        },
        modifier = Modifier
            .testTag(tag)
            .background(if (isSelected) palette.accentBg else androidx.compose.ui.graphics.Color.Transparent)
            .semantics { selected = isSelected },
        onClick = onClick,
    )
}

@Composable
private fun TopBar(state: SessionUiState, viewModel: SessionViewModel) {
    val palette = LocalCalculerPalette.current
    val strings = state.strings
    val narrow = LocalConfiguration.current.screenWidthDp < 400
    val gap = if (narrow) 4.dp else 6.dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface)
            .testTag("top_bar")
            .padding(start = if (narrow) 6.dp else 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (narrow) 2.dp else 6.dp),
    ) {
        Layout(
            modifier = Modifier.weight(1f).clipToBounds(),
            content = {
                Text(
                    text = strings.appBrand,
                    color = palette.textPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (narrow) 18.sp else MaterialTheme.typography.titleLarge.fontSize,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .layoutId(ToolbarPart.BRAND)
                        .padding(start = 4.dp, end = 4.dp)
                        .testTag("app_brand"),
                )
                OutputModePrecisionDropdown(
                    state = state,
                    viewModel = viewModel,
                    modifier = Modifier.layoutId(ToolbarPart.EXACT),
                )
                if (state.running) {
                    Text(
                        text = strings.evaluating,
                        color = palette.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.layoutId(ToolbarPart.RUNNING).testTag("running_indicator"),
                    )
                    Box(Modifier.layoutId(ToolbarPart.STOP)) {
                        CalculerTextButton(strings.stopBtn, "stop_button", danger = true, onClick = viewModel::stop)
                    }
                }
            },
        ) { measurables, constraints ->
            val byPart = measurables.associateBy { it.layoutId as ToolbarPart }
            val spacing = gap.roundToPx()
            val available = constraints.maxWidth
            val desired = byPart.mapValues { (_, measurable) -> measurable.maxIntrinsicWidth(Constraints.Infinity) }
            val visible = byPart.keys.toMutableSet()

            fun fixedWidth(): Int =
                (visible - ToolbarPart.BRAND).sumOf { desired.getValue(it) } +
                    spacing * (visible.size - 1).coerceAtLeast(0)

            // Keep the mode toggle and stop action intact. Progress is also shown above the input.
            if (ToolbarPart.RUNNING in visible &&
                fixedWidth() + desired.getValue(ToolbarPart.BRAND) > available
            ) {
                visible.remove(ToolbarPart.RUNNING)
            }
            val brandWidth = (available - fixedWidth()).coerceAtLeast(0)
            val placeables = mutableMapOf<ToolbarPart, Placeable>()
            for (part in ToolbarPart.entries) {
                if (part !in visible) continue
                val width = if (part == ToolbarPart.BRAND) brandWidth else desired.getValue(part).coerceAtMost(available)
                placeables[part] = byPart.getValue(part).measure(
                    Constraints(maxWidth = width, maxHeight = constraints.maxHeight),
                )
            }
            val height = maxOf(constraints.minHeight, placeables.values.maxOfOrNull { it.height } ?: 0)
            layout(available, height) {
                var x = 0
                for (part in ToolbarPart.entries) {
                    val placeable = placeables[part] ?: continue
                    placeable.placeRelative(x, (height - placeable.height) / 2)
                    x += placeable.width + spacing
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            CalculerIconButton(
                painter = painterResource(R.drawable.ic_description),
                contentDescription = strings.docsCd,
                tag = "docs_button",
                selected = state.docsOpen,
                onClick = viewModel::toggleDocs,
            )
            CalculerIconButton(
                painter = painterResource(R.drawable.ic_help_outline),
                contentDescription = strings.helpCd,
                tag = "help_button",
                selected = state.helpOpen,
                onClick = { viewModel.openHelp() },
            )
            CalculerIconButton(
                painter = painterResource(R.drawable.ic_settings),
                contentDescription = strings.settingsCd,
                tag = "settings_button",
                selected = state.settingsOpen,
                onClick = viewModel::openSettings,
            )
        }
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
        items(state.history, key = { it.id }) { card ->
            ResultCard(card, state, viewModel)
        }
    }
}

@Composable
private fun ResultCard(card: HistoryCard, state: SessionUiState, viewModel: SessionViewModel) {
    val palette = LocalCalculerPalette.current
    val tokens = LocalCalculerTheme.current
    val context = LocalContext.current
    val view = LocalView.current
    val latest = state.latest?.id == card.id
    val grid = card.result.matrixGrid()
    var menuOpen by remember(card.id) { mutableStateOf(false) }
    val plots = card.result.plotSvgs
    var plotIndex by remember(card.id, plots.size) { mutableStateOf(0) }
    val selectedPlotIndex = PlotSelection.clamp(plotIndex, plots.size)
    Box(Modifier.fillMaxWidth()) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (latest) palette.elevated else palette.surface, RoundedCornerShape(16.dp))
            .border(1.dp, if (latest) palette.accent else palette.borderSubtle, RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = {
                    if (card.ref != null || (card.fromRestoredSession && card.result.ok)) {
                        viewModel.insertHistoryRef(card)
                    }
                },
                onLongClick = {
                    HapticHelper.longPress(view, state.settings.haptic)
                    menuOpen = true
                },
                onLongClickLabel = state.strings.cardActionsCd,
            )
            .padding(10.dp)
            .testTag("history_card"),
    ) {
        val stackedInput = card.prefersStackedInputHeader()
        if (stackedInput) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 32.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                card.ref?.let {
                    ResultBadge(it, latest) { viewModel.insertHistoryRef(card) }
                } ?: Spacer(Modifier.weight(1f))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (state.userMode == UserMode.PRO) {
                        ProMeta(card)
                    }
                    ExpandCardButton(card, state, viewModel, plotIndex = selectedPlotIndex)
                }
            }
            Spacer(Modifier.height(6.dp))
            HistoryInputCode(
                input = card.input,
                strings = state.strings,
                previewLines = HistoryCard.CARD_INPUT_PREVIEW_LINES,
                onOpen = { viewModel.expand(card, selectedPlotIndex) },
                modifier = Modifier.fillMaxWidth().testTag("card_input_code"),
            )
        } else {
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                card.ref?.let {
                    ResultBadge(it, latest) { viewModel.insertHistoryRef(card) }
                }
                Text(card.input, color = palette.textSecondary, fontFamily = tokens.resultFont, fontSize = 12.sp, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                if (state.userMode == UserMode.PRO) {
                    ProMeta(card)
                }
                ExpandCardButton(card, state, viewModel, plotIndex = selectedPlotIndex, fillHeight = true)
            }
        }
        Spacer(Modifier.height(6.dp))
        val hidePlotBounds = card.result.ok && card.result.hasPlot() && state.userMode != UserMode.PRO
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val formulaTex = card.result.formulaTex()
            val showLatex = state.exactMode && card.result.ok && !formulaTex.isNullOrBlank() && !card.result.hasPlot()
            if (grid != null && state.exactMode && !showLatex) {
                MatrixView(grid, large = false)
            } else if (!hidePlotBounds) {
                val text = when {
                    !card.result.ok -> card.result.displayText()
                    !state.exactMode -> card.result.approx.ifBlank { card.result.displayText() }
                    state.userMode == UserMode.PRO -> card.result.raw.ifBlank { card.result.displayText() }
                    else -> card.result.pretty.ifBlank { card.result.displayText() }
                }
                FormulaResult(
                    tex = if (showLatex) formulaTex else null,
                    fallbackText = text,
                    color = if (card.result.ok) tokens.resultColor else tokens.errorColor,
                    fontSize = tokens.resultSize,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (plots.isNotEmpty()) {
            val selectedPlot = plots[selectedPlotIndex]
            PlotThumbnail(
                svg = selectedPlot,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .padding(top = 8.dp)
                    .clickable { viewModel.expand(card, selectedPlotIndex) },
            )
            if (plots.size > 1) {
                PlotSwitcher(
                    index = plotIndex,
                    count = plots.size,
                    strings = state.strings,
                    onPrevious = { plotIndex = PlotSelection.previous(plotIndex, plots.size) },
                    onNext = { plotIndex = PlotSelection.next(plotIndex, plots.size) },
                    prevTag = "plot_prev",
                    nextTag = "plot_next",
                    indexTag = "plot_index",
                    modifier = Modifier.padding(top = 6.dp).testTag("card_plot_switcher"),
                )
            }
        }
    }
        HistoryCardMenu(
            expanded = menuOpen,
            onDismiss = { menuOpen = false },
            card = card,
            state = state,
            viewModel = viewModel,
            onCopyResult = { copyPlainText(context, card.ref ?: "result", card.result.displayText()) },
            onCopyInput = { copyPlainText(context, "input", card.input) },
        )
    }
}

@Composable
private fun HistoryCardMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    card: HistoryCard,
    state: SessionUiState,
    viewModel: SessionViewModel,
    onCopyResult: () -> Unit,
    onCopyInput: () -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("card_menu"),
    ) {
        DropdownMenuItem(
            text = { Text(state.strings.editInputBtn) },
            onClick = {
                onDismiss()
                viewModel.loadHistoryInput(card)
            },
            modifier = Modifier.testTag("card_menu_edit"),
        )
        DropdownMenuItem(
            text = { Text(state.strings.copyResultBtn) },
            onClick = {
                onDismiss()
                onCopyResult()
            },
            modifier = Modifier.testTag("card_menu_copy_result"),
        )
        DropdownMenuItem(
            text = { Text(state.strings.copyInputBtn) },
            onClick = {
                onDismiss()
                onCopyInput()
            },
            modifier = Modifier.testTag("card_menu_copy_input"),
        )
        DropdownMenuItem(
            text = { Text(state.strings.deleteCardBtn) },
            onClick = {
                onDismiss()
                viewModel.deleteHistoryCard(card)
            },
            modifier = Modifier.testTag("card_menu_delete"),
        )
        DropdownMenuItem(
            text = { Text(state.strings.clearHistoryBtn) },
            onClick = {
                onDismiss()
                viewModel.clearHistory()
            },
            modifier = Modifier.testTag("card_menu_clear"),
        )
    }
}

private fun copyPlainText(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

@Composable
private fun ProMeta(card: HistoryCard) {
    val palette = LocalCalculerPalette.current
    Text(
        "${card.result.typeTag()} · ${"%.1f".format(card.result.elapsedMs)} ms",
        color = palette.textTertiary,
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        modifier = Modifier.testTag("pro_meta"),
    )
}

@Composable
private fun ExpandCardButton(
    card: HistoryCard,
    state: SessionUiState,
    viewModel: SessionViewModel,
    plotIndex: Int = 0,
    fillHeight: Boolean = false,
) {
    val palette = LocalCalculerPalette.current
    Box(
        modifier = Modifier
            .padding(start = 8.dp)
            .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier.heightIn(min = 32.dp))
            .widthIn(min = 32.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable { viewModel.expand(card, plotIndex) }
            .testTag("expand_card"),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_expand),
            contentDescription = state.strings.expandBtn,
            tint = palette.accent,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun HistoryInputCode(
    input: String,
    strings: local.paricalc.i18n.UiStrings,
    previewLines: Int?,
    onOpen: (() -> Unit)?,
    modifier: Modifier = Modifier,
    showActions: Boolean = false,
    onCopy: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
) {
    val palette = LocalCalculerPalette.current
    val tokens = LocalCalculerTheme.current
    val lines = input.lines()
    val truncated = previewLines != null && lines.size > previewLines
    val visible = if (truncated) lines.take(previewLines!!).joinToString("\n") else input
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.bg, RoundedCornerShape(10.dp))
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            visible,
            color = tokens.codeText,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            softWrap = false,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .then(if (onOpen != null) Modifier.clickable(onClick = onOpen) else Modifier),
        )
        if (truncated) {
            Text(
                strings.moreLinesHint.format(lines.size),
                color = palette.accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clickable { onOpen?.invoke() }
                    .testTag("card_input_more"),
            )
        }
        if (showActions) {
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (onCopy != null) {
                    CalculerOutlinedButton(strings.copyInputBtn, "zoom_copy_input", compact = true, onClick = onCopy)
                }
                if (onEdit != null) {
                    CalculerTonalButton(strings.editInputBtn, "zoom_edit_input", compact = true, onClick = onEdit)
                }
            }
        }
    }
}

@Composable
private fun ResultBadge(ref: String, latest: Boolean, onClick: (() -> Unit)? = null) {
    val palette = LocalCalculerPalette.current
    val shape = RoundedCornerShape(6.dp)
    Text(
        text = ref,
        color = if (latest) palette.accent else palette.textSecondary,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        modifier = Modifier
            .clip(shape)
            .background(if (latest) palette.accentBg else palette.elevated, shape)
            .border(1.dp, if (latest) palette.accent else palette.borderDefault, shape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .heightIn(min = 28.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag(if (latest) "latest_ref" else "history_ref"),
    )
}

@Composable
fun MatrixView(grid: List<List<String>>, large: Boolean) {
    val palette = LocalCalculerPalette.current
    val tokens = LocalCalculerTheme.current
    val matrixSize = if (large) (tokens.resultSize.value + 4f).sp else tokens.resultSize
    val columnGap = if (large) 16.dp else 10.dp
    val minCell = if (large) 56.dp else 32.dp
    val bracketWidth = if (large) 14.dp else 10.dp
    val density = LocalDensity.current
    val rows = grid.size
    val cols = grid.maxOfOrNull { it.size } ?: 0
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("matrix_view"),
    ) {
        SubcomposeLayout { constraints ->
            val gapPx = columnGap.roundToPx()
            val minPx = minCell.roundToPx()
            val bracketPx = with(density) { bracketWidth.roundToPx() }
            val placeables = Array(rows) { row ->
                Array(cols) { col ->
                    val cell = grid[row].getOrNull(col).orEmpty()
                    subcompose("cell-$row-$col") {
                        Text(
                            MathOutput.forDisplay(cell),
                            color = tokens.resultColor,
                            fontFamily = CalculerMathFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = matrixSize,
                            modifier = Modifier.widthIn(min = minCell).testTag("matrix_cell_${row}_$col"),
                        )
                    }.first().measure(Constraints())
                }
            }
            val colWidths = IntArray(cols) { col ->
                maxOf(minPx, (0 until rows).maxOf { row -> placeables[row][col].width })
            }
            val rowHeights = IntArray(rows) { row ->
                (0 until cols).maxOf { col -> placeables[row][col].height }
            }
            val gridWidth = colWidths.sum() + gapPx * (cols - 1).coerceAtLeast(0)
            val gridHeight = rowHeights.sum().coerceAtLeast(1)
            val bracketHeight = with(density) { gridHeight.toDp() }
            val left = subcompose("bracket-left") {
                MatrixBracket(
                    left = true,
                    color = palette.textSecondary,
                    modifier = Modifier.width(bracketWidth).height(bracketHeight),
                )
            }.first().measure(Constraints.fixed(bracketPx, gridHeight))
            val right = subcompose("bracket-right") {
                MatrixBracket(
                    left = false,
                    color = palette.textSecondary,
                    modifier = Modifier.width(bracketWidth).height(bracketHeight),
                )
            }.first().measure(Constraints.fixed(bracketPx, gridHeight))
            val width = left.width + gridWidth + right.width
            layout(width.coerceAtLeast(constraints.minWidth), gridHeight.coerceAtLeast(constraints.minHeight)) {
                left.placeRelative(0, 0)
                var y = 0
                for (row in 0 until rows) {
                    var x = left.width
                    for (col in 0 until cols) {
                        val placeable = placeables[row][col]
                        val dx = x + (colWidths[col] - placeable.width) / 2
                        val dy = y + (rowHeights[row] - placeable.height) / 2
                        placeable.placeRelative(dx, dy)
                        x += colWidths[col] + gapPx
                    }
                    y += rowHeights[row]
                }
                right.placeRelative(left.width + gridWidth, 0)
            }
        }
    }
}

@Composable
private fun MatrixBracket(left: Boolean, color: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Canvas(modifier) {
        val stroke = 2.2.dp.toPx()
        val inset = 1.5.dp.toPx()
        val path = Path()
        if (left) {
            path.moveTo(size.width - inset, inset)
            path.lineTo(inset, inset)
            path.lineTo(inset, size.height - inset)
            path.lineTo(size.width - inset, size.height - inset)
        } else {
            path.moveTo(inset, inset)
            path.lineTo(size.width - inset, inset)
            path.lineTo(size.width - inset, size.height - inset)
            path.lineTo(inset, size.height - inset)
        }
        drawPath(path, color, style = Stroke(width = stroke, cap = StrokeCap.Square))
    }
}

@Composable
private fun InputBar(
    state: SessionUiState,
    viewModel: SessionViewModel,
    keyboardExpanded: Boolean,
    onToggleKeyboard: () -> Unit,
    onInputFocused: () -> Unit,
) {
    val palette = LocalCalculerPalette.current
    val tokens = LocalCalculerTheme.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.elevated)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("input_bar"),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Text(
                "${state.nextRef} =",
                color = palette.textTertiary,
                fontFamily = tokens.inputFont,
                fontSize = 12.sp,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .testTag("next_ref"),
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (!keyboardExpanded) {
                            Modifier.clickable(onClick = onInputFocused)
                        } else {
                            Modifier
                        },
                    ),
            ) {
                CalculatorInputField(
                    value = state.input,
                    onValueChange = viewModel::onInputValueChange,
                    textStyle = TextStyle(color = tokens.inputColor, fontFamily = tokens.inputFont, fontSize = tokens.inputSize, fontWeight = FontWeight.SemiBold),
                    cursorBrush = SolidColor(if (state.helpOpen) androidx.compose.ui.graphics.Color.Transparent else palette.accent),
                    allowSystemIme = state.alphaKeyboard && !state.helpOpen && keyboardExpanded,
                    modifier = Modifier.fillMaxWidth(),
                    onEvaluate = { if (!state.running) viewModel.evaluate() },
                    onFocused = onInputFocused,
                )
            }
            Box(
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button, onClick = onToggleKeyboard)
                    .testTag("keyboard_toggle"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(if (keyboardExpanded) R.drawable.ic_keyboard_hide else R.drawable.ic_keyboard),
                    contentDescription = if (keyboardExpanded) state.strings.keyboardMinimizeCd else state.strings.keyboardRestoreCd,
                    tint = palette.accent,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        state.parameterHint?.takeUnless { state.helpOpen }?.let { hint ->
            ParameterHintBar(hint)
        }
        state.contextFunction?.takeUnless { state.helpOpen }?.let { fn ->
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CalculerTonalButton("? $fn", "context_help_pill", onClick = { viewModel.openHelp(fn) })
            }
        }
        if (state.running) {
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(state.strings.evaluating, color = palette.accent, modifier = Modifier.testTag("status_text"))
                CalculerTextButton(state.strings.stopBtn, "stop_button_inline", danger = true, onClick = viewModel::stop)
            }
        } else if (state.status.isNotBlank()) {
            Text(state.status, color = tokens.errorColor, modifier = Modifier.testTag("status_text"))
        }
    }
}

@Composable
private fun ParameterHintBar(hint: ParameterHint) {
    val palette = LocalCalculerPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .horizontalScroll(rememberScrollState())
            .testTag("param_hint"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("${hint.functionName}(", color = palette.textSecondary, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        hint.params.forEachIndexed { index, param ->
            val active = index == hint.activeIndex
            Text(
                text = param,
                color = if (active) palette.accent else palette.textTertiary,
                fontFamily = FontFamily.Monospace,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                fontSize = 12.sp,
                modifier = Modifier.testTag(if (active) "param_hint_active" else "param_hint_part"),
            )
            if (index != hint.params.lastIndex) {
                Text(", ", color = palette.textTertiary, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            }
        }
        Text(")", color = palette.textSecondary, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
    }
}

@Composable
private fun FunctionTabs(state: SessionUiState, tabs: List<KeypadTab>, onTab: (KeypadTab) -> Unit) {
    val palette = LocalCalculerPalette.current
    KeypadCategoryBar(tabs, state.strings, state.keypadTab, Modifier.background(palette.surface), onTab = onTab)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ZoomOverlay(card: HistoryCard, state: SessionUiState, viewModel: SessionViewModel) {
    val palette = LocalCalculerPalette.current
    val tokens = LocalCalculerTheme.current
    val context = LocalContext.current
    val plots = card.result.plotSvgs
    val plotIndex = PlotSelection.clamp(state.expandedPlotIndex, plots.size)
    val plotSvg = plots.getOrNull(plotIndex)
    val headerTitle = remember(card.input) {
        card.input.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
    }
    var plotScale by remember(card.id, plotIndex) { mutableFloatStateOf(1f) }
    var plotOffset by remember(card.id, plotIndex) { mutableStateOf(Offset.Zero) }
    var viewport by remember(card.id) { mutableStateOf(Size.Zero) }
    var plotCodeOpen by remember(card.id) { mutableStateOf(false) }
    val showPlotCodeBar = plotSvg != null
    fun applyPlotTransform(scale: Float, offset: Offset) {
        plotScale = scale.coerceIn(0.5f, 8f)
        val (x, y) = PlotTransform.clampOffset(offset.x, offset.y, plotScale, viewport.width, viewport.height)
        plotOffset = Offset(x, y)
    }
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .testTag("zoom_scrim"),
        containerColor = palette.bg,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        card.ref?.let { ResultBadge(it, state.latest?.id == card.id) }
                        Text(
                            headerTitle,
                            color = palette.textSecondary,
                            fontFamily = tokens.resultFont,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .weight(1f, fill = false)
                                .testTag("zoom_title"),
                        )
                    }
                },
                actions = {
                    CalculerTextButton(state.strings.closeBtn, "zoom_close", onClick = viewModel::closeExpand)
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.surface,
                    titleContentColor = palette.textPrimary,
                ),
            )
        },
        bottomBar = {
            Column(Modifier.fillMaxWidth().background(palette.surface)) {
                if (plotSvg != null) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("plot_footer"),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        CalculerTonalButton(state.strings.zoomIn, "zoom_in", Modifier.weight(1f), compact = true) {
                            applyPlotTransform(plotScale * 1.25f, plotOffset)
                        }
                        CalculerTonalButton(state.strings.zoomOut, "zoom_out", Modifier.weight(1f), compact = true) {
                            applyPlotTransform(plotScale / 1.25f, plotOffset)
                        }
                        CalculerTonalButton(state.strings.zoomFit, "zoom_fit", Modifier.weight(1f), compact = true) {
                            applyPlotTransform(1f, Offset.Zero)
                        }
                        CalculerOutlinedButton(state.strings.exportPng, "export_png", Modifier.weight(1f), compact = true) {
                            plotSvg?.let { PlotExport.share(context, it, "calculer-${card.ref ?: card.id}", asPng = true) }
                        }
                        CalculerFilledButton(state.strings.exportSvg, "export_svg", Modifier.weight(1f), compact = true) {
                            plotSvg?.let { PlotExport.share(context, it, "calculer-${card.ref ?: card.id}", asPng = false) }
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    CalculerOutlinedButton(state.strings.deleteCardBtn, "zoom_delete", compact = true, onClick = {
                        viewModel.deleteHistoryCard(card)
                    })
                    Spacer(Modifier.width(8.dp))
                    CalculerOutlinedButton(state.strings.copyBtn, "zoom_copy", compact = true, onClick = {
                        copyPlainText(context, card.ref ?: "result", card.result.displayText())
                    })
                    card.ref?.takeUnless { card.fromRestoredSession }?.let { ref ->
                        Spacer(Modifier.width(8.dp))
                        CalculerFilledButton("${state.strings.insertRef} $ref", "zoom_insert", compact = true, onClick = {
                            viewModel.insertHistoryRef(card)
                            viewModel.closeExpand()
                        })
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .clipToBounds()
                .background(palette.bg)
                .testTag("zoom_overlay"),
        ) {
            if (plotSvg != null) {
                Column(Modifier.fillMaxSize()) {
                    if (showPlotCodeBar) {
                        PlotCodeBar(
                            card = card,
                            state = state,
                            expanded = plotCodeOpen,
                            onToggle = { plotCodeOpen = !plotCodeOpen },
                            onCopy = { copyPlainText(context, "input", card.input) },
                            onEdit = { viewModel.loadHistoryInput(card) },
                        )
                    }
                    if (plots.size > 1) {
                        PlotSwitcher(
                            index = plotIndex,
                            count = plots.size,
                            strings = state.strings,
                            onPrevious = { viewModel.setExpandedPlotIndex(PlotSelection.previous(plotIndex, plots.size)) },
                            onNext = { viewModel.setExpandedPlotIndex(PlotSelection.next(plotIndex, plots.size)) },
                            prevTag = "zoom_plot_prev",
                            nextTag = "zoom_plot_next",
                            indexTag = "zoom_plot_index",
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.surface)
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .testTag("zoom_plot_switcher"),
                        )
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clipToBounds()
                            .onSizeChanged { size ->
                                viewport = Size(size.width.toFloat(), size.height.toFloat())
                                applyPlotTransform(plotScale, plotOffset)
                            }
                            .testTag("plot_zoom_area"),
                    ) {
                        plotSvg?.let { svg ->
                            InteractivePlotCanvas(
                                svg = svg,
                                scale = plotScale,
                                offset = plotOffset,
                                onTransform = { zoom, pan ->
                                    applyPlotTransform(plotScale * zoom, plotOffset + pan)
                                },
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                ) {
                    Text(
                        state.strings.zoomInputLabel,
                        color = palette.textTertiary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    HistoryInputCode(
                        input = card.input,
                        strings = state.strings,
                        previewLines = null,
                        onOpen = null,
                        modifier = Modifier.fillMaxWidth().testTag("zoom_input"),
                        showActions = true,
                        onCopy = { copyPlainText(context, "input", card.input) },
                        onEdit = { viewModel.loadHistoryInput(card) },
                    )
                    Spacer(Modifier.height(14.dp))
                    val grid = card.result.matrixGrid()
                    val formulaTex = card.result.formulaTex()
                    val showLatex = card.result.ok && !formulaTex.isNullOrBlank() && !card.result.hasPlot()
                    if (grid != null && !showLatex) {
                        MatrixView(grid, large = true)
                    } else {
                        FormulaResult(
                            tex = if (showLatex) formulaTex else null,
                            fallbackText = card.result.pretty.ifBlank { card.result.displayText() },
                            color = if (card.result.ok) tokens.resultColor else tokens.errorColor,
                            fontSize = (tokens.resultSize.value + 4f).sp,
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
        }
    }
}

@Composable
private fun PlotSwitcher(
    index: Int,
    count: Int,
    strings: local.paricalc.i18n.UiStrings,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    prevTag: String,
    nextTag: String,
    indexTag: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCalculerPalette.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onPrevious)
                .semantics { contentDescription = strings.plotPrevCd }
                .testTag(prevTag),
            contentAlignment = Alignment.Center,
        ) {
            Text("<", color = palette.accent, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }
        Text(
            PlotSelection.label(index, count),
            color = palette.textSecondary,
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 12.dp).testTag(indexTag),
        )
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onNext)
                .semantics { contentDescription = strings.plotNextCd }
                .testTag(nextTag),
            contentAlignment = Alignment.Center,
        ) {
            Text(">", color = palette.accent, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }
    }
}

@Composable
private fun PlotCodeBar(
    card: HistoryCard,
    state: SessionUiState,
    expanded: Boolean,
    onToggle: () -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
) {
    val palette = LocalCalculerPalette.current
    val lineCount = card.inputLineCount()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 32.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onToggle)
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .testTag("plot_code_toggle"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                state.strings.plotCodeLines.format(lineCount) + if (expanded) " ▴" else " ▾",
                color = palette.accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (expanded) {
            HistoryInputCode(
                input = card.input,
                strings = state.strings,
                previewLines = null,
                onOpen = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 160.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("plot_code_block"),
                showActions = true,
                onCopy = onCopy,
                onEdit = onEdit,
            )
        }
    }
}

@Composable
private fun HelpOverlay(state: SessionUiState, viewModel: SessionViewModel) {
    val palette = LocalCalculerPalette.current
    val focusManager = LocalFocusManager.current
    LaunchedEffect(Unit) { focusManager.clearFocus(force = true) }
    val shape = RoundedCornerShape(28.dp)
    val tokens = LocalCalculerTheme.current
    val pack = state.examples
    val language = state.languageCode
    val referenceOnly = state.helpCategory == "reference"
    val query = state.helpQuery.trim().removePrefix("?").trim()
    val results = if (referenceOnly) emptyList() else pack?.search(query, state.helpCategory, language).orEmpty()
    val references = remember(viewModel, query, state.helpCategory) {
        if (referenceOnly || state.helpCategory == "all" && query.isNotEmpty()) {
            viewModel.pariHelp.filter { it.name.contains(query, ignoreCase = true) }
                .sortedBy { !it.name.equals(query, ignoreCase = true) }
        } else emptyList()
    }
    val helpColors = rememberHelpCardColors()
    val listState = rememberLazyListState()
    LaunchedEffect(query, state.helpCategory, references.size, results.size) {
        if (references.isNotEmpty() || results.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }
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
                .clip(shape)
                .background(palette.elevated)
                .border(1.5.dp, palette.borderStrong, shape)
                .clickable(enabled = false) {}
                .testTag("help_overlay"),
        ) {
            Row(
                Modifier.fillMaxWidth().background(palette.surface)
                    .padding(start = 12.dp, end = 6.dp)
                    .testTag("help_header"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = state.strings.helpTitle,
                    color = palette.textPrimary,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).testTag("help_title"),
                )
                Box(
                    modifier = Modifier.width(48.dp).height(36.dp)
                        .testTag("help_close")
                        .clickable(role = Role.Button, onClick = viewModel::closeHelp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.ic_close), state.strings.closeBtn, tint = palette.textPrimary)
                }
            }
            val searchShape = RoundedCornerShape(8.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.codeBg)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BasicTextField(
                    value = state.helpQuery,
                    onValueChange = viewModel::setHelpQuery,
                    singleLine = true,
                    textStyle = TextStyle(color = tokens.codeText, fontFamily = tokens.codeFont, fontSize = tokens.codeSize),
                    cursorBrush = SolidColor(palette.accent),
                    modifier = Modifier.weight(1f).fillMaxHeight().testTag("help_search"),
                    decorationBox = { inner ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).fillMaxHeight()
                                .clip(searchShape)
                                .background(palette.surface, searchShape)
                                .border(1.dp, palette.borderDefault, searchShape)
                                .padding(start = 10.dp, end = if (state.helpQuery.isEmpty()) 10.dp else 0.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.weight(1f).padding(vertical = 4.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (state.helpQuery.isEmpty()) {
                                    Text(
                                        state.strings.helpSearchPh,
                                        color = palette.textTertiary,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                inner()
                            }
                            if (state.helpQuery.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .width(48.dp)
                                        .heightIn(min = 48.dp)
                                        .fillMaxHeight()
                                        .testTag("help_search_clear")
                                        .clickable(role = Role.Button) { viewModel.setHelpQuery("") },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_close),
                                        contentDescription = state.strings.helpClearSearchCd,
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    },
                )
                HelpCategoryDropdown(
                    state = state,
                    viewModel = viewModel,
                    pack = pack,
                    language = language,
                    modifier = Modifier.fillMaxHeight(),
                )
            }
            LazyColumn(
                modifier = Modifier.weight(1f).background(tokens.codeBg).padding(10.dp),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(references, key = { "pari:${it.name}" }) { entry ->
                    HelpReferenceCard(entry, helpColors, viewModel)
                }
                items(results, key = { it.id }) { example ->
                    HelpExampleCard(example, language, state.strings.tryBtn, state.strings.insertAndRun, helpColors) {
                        viewModel.insertAndRun(example)
                    }
                }
            }
        }
    }
}

@Composable
private fun HelpCategoryDropdown(
    state: SessionUiState,
    viewModel: SessionViewModel,
    pack: local.paricalc.examples.ExamplePack?,
    language: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCalculerPalette.current
    var expanded by remember { mutableStateOf(false) }
    val categories = listOf(
        "all" to state.strings.helpAll,
        "reference" to "PARI/GP",
    ) + pack?.categories.orEmpty().map { it.id to it.label.forLanguage(language) }
    val selectedLabel = categories.firstOrNull { it.first == state.helpCategory }?.second ?: state.strings.helpAll
    val shape = RoundedCornerShape(8.dp)

    Box(modifier = modifier.widthIn(max = 128.dp), propagateMinConstraints = true) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .fillMaxHeight()
                .clip(shape)
                .background(palette.surface, shape)
                .border(1.dp, palette.borderDefault, shape)
                .testTag("help_category_dropdown")
                .clickable(role = Role.DropdownList) { expanded = true }
                .padding(start = 10.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = selectedLabel,
                color = palette.textPrimary,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).testTag("help_category_selected"),
            )
            Canvas(Modifier.size(16.dp)) {
                val arrow = Path().apply {
                    moveTo(size.width * 0.2f, size.height * 0.35f)
                    lineTo(size.width * 0.5f, size.height * 0.65f)
                    lineTo(size.width * 0.8f, size.height * 0.35f)
                }
                drawPath(arrow, palette.textSecondary, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.testTag("help_categories"),
        ) {
            categories.forEach { (id, label) ->
                val isSelected = state.helpCategory == id
                DropdownMenuItem(
                    text = {
                        Text(
                            label,
                            color = if (isSelected) palette.accent else palette.textPrimary,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Canvas(Modifier.size(18.dp)) {
                                val check = Path().apply {
                                    moveTo(size.width * 0.15f, size.height * 0.52f)
                                    lineTo(size.width * 0.40f, size.height * 0.76f)
                                    lineTo(size.width * 0.86f, size.height * 0.25f)
                                }
                                drawPath(check, palette.accent, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                            }
                        }
                    } else null,
                    modifier = Modifier
                        .testTag("help_cat_" + id)
                        .background(if (isSelected) palette.accentBg else androidx.compose.ui.graphics.Color.Transparent)
                        .semantics { selected = isSelected },
                    onClick = {
                        viewModel.setHelpCategory(id)
                        expanded = false
                    },
                )
            }
        }
    }
}

private data class HelpCardColors(
    val header: HelpFormatColors,
    val body: HelpFormatColors,
)

@Composable
private fun rememberHelpCardColors(): HelpCardColors {
    val palette = LocalCalculerPalette.current
    val scheme = MaterialTheme.colorScheme
    val headerBg = scheme.primaryContainer.compositeOver(palette.surface)
    return remember(palette, headerBg, scheme.onSurface, scheme.onPrimaryContainer) {
        HelpCardColors(
            header = HelpFormatColors(
                primary = scheme.onSurface.withMinimumContrast(headerBg),
                secondary = palette.textSecondary.withMinimumContrast(headerBg),
                accent = scheme.onPrimaryContainer.withMinimumContrast(headerBg),
            ),
            body = HelpFormatColors(
                primary = palette.textPrimary,
                secondary = palette.textSecondary,
                accent = scheme.primary.withMinimumContrast(palette.surface),
            ),
        )
    }
}

private val HelpCardShape = RoundedCornerShape(12.dp)

@Composable
private fun HelpPrototypeStrip(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val tokens = LocalCalculerTheme.current
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurface,
        fontFamily = tokens.codeFont,
        fontSize = tokens.codeSize,
        lineHeight = (tokens.codeSize.value + 5f).sp,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .then(modifier)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    )
}

@Composable
private fun HelpReferenceCard(entry: PariHelpEntry, colors: HelpCardColors, viewModel: SessionViewModel) {
    val palette = LocalCalculerPalette.current
    val tokens = LocalCalculerTheme.current
    val parsed = remember(entry.name, entry.text) { parseHelpEntry(entry.text) }
    val prototype = remember(parsed, colors, tokens.codeFont) {
        formatHelpPrototype(parsed.prototype.ifEmpty { entry.name }, colors.header, tokens.codeFont)
    }
    val description = remember(parsed, colors, tokens.codeFont) {
        formatHelpDescription(parsed, colors.body, tokens.codeFont)
    }
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("help_reference_${entry.name}"),
        shape = HelpCardShape,
        color = palette.surface,
        border = BorderStroke(1.dp, palette.borderSubtle),
    ) {
        Column {
            HelpPrototypeStrip(
                text = prototype,
                modifier = Modifier.testTag("help_prototype_${entry.name}"),
                onClick = {
                    viewModel.insertHelpReference(helpReferenceInsertion(entry.name, parsed.prototype))
                },
            )
            if (description.text.isNotEmpty()) {
                Text(
                    text = description,
                    color = colors.body.primary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                )
            }
        }
    }
}

@Composable
private fun HelpExampleCard(
    example: GpExample,
    language: String,
    tryBtn: String,
    runBtn: String,
    colors: HelpCardColors,
    onRun: () -> Unit,
) {
    val palette = LocalCalculerPalette.current
    val tokens = LocalCalculerTheme.current
    val split = remember(example.signature) { splitHelpEntry(example.signature) }
    val prototype = remember(split, example.signature, colors, tokens.codeFont) {
        formatHelpPrototype(split.prototype.ifEmpty { example.signature }, colors.header, tokens.codeFont)
    }
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("help_example_${example.id}"),
        shape = HelpCardShape,
        color = palette.surface,
        border = BorderStroke(1.dp, palette.borderSubtle),
    ) {
        Column {
            HelpPrototypeStrip(text = prototype)
            Column(Modifier.fillMaxWidth().padding(10.dp)) {
                if (split.prototype.isNotEmpty() && split.body.isNotEmpty()) {
                    Text(
                        text = split.body,
                        color = palette.textPrimary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                }
                Text(example.title.forLanguage(language), color = tokens.codeText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(example.description.forLanguage(language), color = palette.textSecondary, fontSize = 12.sp)
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(example.code.replace('\n', ' '), color = tokens.codeText, fontFamily = tokens.codeFont, fontSize = tokens.codeSize, modifier = Modifier.weight(1f))
                    CalculerFilledButton(runBtn.ifBlank { tryBtn }, "help_run_${example.id}", onClick = onRun)
                }
            }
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
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(strings.settingsTitle, color = palette.textPrimary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(end = 8.dp))
            CalculerTonalButton(strings.backBtn, "settings_back", onClick = viewModel::closeSettings)
        }
        SettingsGroup(strings.secUiTheme) {
            SettingsOptionRow(strings.lblAppearanceMode, stacked = true) {
                CalculerSegmentedControl(
                    options = listOf(
                        "theme_system" to strings.themeSystem,
                        "theme_light" to strings.themeLight,
                        "theme_dark" to strings.themeDark,
                    ),
                    selectedTag = when (s.theme) {
                        ThemeMode.SYSTEM -> "theme_system"
                        ThemeMode.LIGHT -> "theme_light"
                        ThemeMode.DARK -> "theme_dark"
                    },
                    onSelect = { tag ->
                        viewModel.setTheme(
                            when (tag) {
                                "theme_light" -> ThemeMode.LIGHT
                                "theme_dark" -> ThemeMode.DARK
                                else -> ThemeMode.SYSTEM
                            },
                        )
                    },
                )
            }
            Text("${strings.themeActiveLight}: ${themeName(state, s.lightThemeId)}", color = palette.textSecondary, style = MaterialTheme.typography.bodyLarge)
            Text("${strings.themeActiveDark}: ${themeName(state, s.darkThemeId)}", color = palette.textSecondary, style = MaterialTheme.typography.bodyLarge)
            CalculerFilledButton(strings.themeEditorOpen, "theme_editor_open", onClick = viewModel::openThemeEditor)
        }
        SettingsGroup(strings.secAppearance) {
            val languages = listOf(
                Triple("lang_system", AppLanguage.SYSTEM, strings.themeFollowSystem),
                Triple("lang_zh", AppLanguage.ZH_CN, "简体中文"),
                Triple("lang_en", AppLanguage.EN, "English"),
                Triple("lang_fr", AppLanguage.FR, "Français"),
            )
            var languageMenuOpen by remember { mutableStateOf(false) }
            SettingsOptionRow(strings.lblLang) {
                Box {
                    val currentLabel = languages.first { it.second == s.languagePreference }.third
                    CalculerOutlinedButton("$currentLabel  \u25be", "language_picker", onClick = { languageMenuOpen = true })
                    DropdownMenu(expanded = languageMenuOpen, onDismissRequest = { languageMenuOpen = false }) {
                        languages.forEach { (tag, language, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                modifier = Modifier.testTag(tag),
                                onClick = {
                                    languageMenuOpen = false
                                    viewModel.updateSettings { it.copy(language = language.storage) }
                                },
                            )
                        }
                    }
                }
            }
        }
        SettingsGroup(strings.secEngine) {
            SettingsOptionRow(strings.lblMode) {
                CalculerSegmentedControl(
                    options = listOf("mode_calc" to strings.modeCalc, "mode_pro" to strings.modePro),
                    selectedTag = if (state.userMode == UserMode.BASIC) "mode_calc" else "mode_pro",
                    fillMaxWidth = false,
                    onSelect = { tag -> viewModel.setUserMode(if (tag == "mode_pro") UserMode.PRO else UserMode.BASIC) },
                )
            }
            SettingsOptionRow(strings.lblPrecision, stacked = true) {
                CalculerSegmentedControl(
                    options = PrecisionPresets.map { "precision_$it" to "$it" },
                    selectedTag = "precision_${s.precision}",
                    onSelect = { tag ->
                        val digits = tag.removePrefix("precision_").toIntOrNull() ?: return@CalculerSegmentedControl
                        viewModel.updateSettings { it.copy(precision = digits) }
                    },
                )
            }
            SettingsOptionRow(strings.lblStack, stacked = true) {
                CalculerSegmentedControl(
                    options = listOf(64, 256, 512).map { "stack_$it" to "${it}M" },
                    selectedTag = "stack_${s.parisizeMaxMb}",
                    onSelect = { tag ->
                        val mb = tag.removePrefix("stack_").toIntOrNull() ?: return@CalculerSegmentedControl
                        viewModel.updateSettings { it.copy(parisizeMaxMb = mb) }
                    },
                )
            }
            SettingsOptionRow(strings.lblAngle) {
                CalculerSegmentedControl(
                    options = listOf("angle_rad" to "RAD", "angle_deg" to "DEG"),
                    selectedTag = if (s.angleUnit == AngleUnit.RAD) "angle_rad" else "angle_deg",
                    fillMaxWidth = false,
                    onSelect = { tag ->
                        viewModel.updateSettings { it.copy(angleUnit = if (tag == "angle_deg") AngleUnit.DEG else AngleUnit.RAD) }
                    },
                )
            }
        }
        SettingsGroup(strings.secKeyboard) {
            SettingsOptionRow(strings.lblKeypadLabels) {
                CalculerSegmentedControl(
                    options = listOf("keypad_symbols" to strings.keypadSymbols, "keypad_functions" to strings.keypadFunctions),
                    selectedTag = if (s.keypadLabels == KeypadLabelMode.FUNCTIONS) "keypad_functions" else "keypad_symbols",
                    fillMaxWidth = false,
                    onSelect = { tag ->
                        viewModel.updateSettings {
                            it.copy(keypadLabels = if (tag == "keypad_functions") KeypadLabelMode.FUNCTIONS else KeypadLabelMode.SYMBOLS)
                        }
                    },
                )
            }
            val hapticView = LocalView.current
            CalculerSwitchRow(strings.lblHaptic, s.haptic, "toggle_haptic") { on ->
                viewModel.updateSettings { it.copy(haptic = on) }
                if (on) HapticHelper.confirm(hapticView)
            }
            CalculerSwitchRow(strings.lblAutoPair, s.autoPair, "toggle_autopair") { on -> viewModel.updateSettings { it.copy(autoPair = on) } }
            CalculerSwitchRow(strings.lblBtHide, s.bluetoothAutoHide, "toggle_bt") { on -> viewModel.updateSettings { it.copy(bluetoothAutoHide = on) } }
        }
        SettingsGroup(strings.secSession) {
            CalculerSwitchRow(strings.lblInitGp, s.loadInitGp, "toggle_initgp") { on -> viewModel.updateSettings { it.copy(loadInitGp = on) } }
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
            CalculerSwitchRow(strings.lblPersist, s.persistSession, "toggle_persist") { on -> viewModel.updateSettings { it.copy(persistSession = on) } }
            SettingsOptionRow(strings.lblStartupDoc, scrollControls = true) {
                CalculerFilterChip(strings.startupBlank, s.startupFile.isBlank(), "startup_blank") { viewModel.updateSettings { it.copy(startupFile = "") } }
                state.examples?.scripts?.forEach { script ->
                    CalculerFilterChip(script.file.substringAfterLast('/'), s.startupFile == script.file, "startup_${script.file}") {
                        viewModel.updateSettings { it.copy(startupFile = script.file) }
                    }
                }
                state.recentDocuments.forEach { recent ->
                    CalculerFilterChip(recent.name, s.startupFile == recent.uri, "startup_recent_${recent.name}") {
                        viewModel.updateSettings { it.copy(startupFile = recent.uri) }
                    }
                }
                if (!state.currentDocUri.isNullOrBlank() || state.currentDocContent.isNotBlank()) {
                    CalculerFilterChip(strings.docsUseAsStartup, s.startupFile == (state.currentDocUri ?: state.currentDocName), "startup_current_doc") {
                        viewModel.useCurrentDocumentAsStartup()
                    }
                }
            }
            CalculerOutlinedButton(strings.resetSession, "reset_button", onClick = viewModel::reset)
            Text(
                "${strings.appBrand} · ${strings.pariAttribution} · \\p=${s.precision} · stack=${s.parisizeMaxMb}MB",
                color = palette.textTertiary,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                modifier = Modifier.testTag("settings_about"),
            )
        }
        SettingsGroup(strings.secLicenses) {
            CalculerFilledButton(strings.licensesOpen, "licenses_open", onClick = viewModel::openLicenses)
        }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    val palette = LocalCalculerPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface, RoundedCornerShape(16.dp))
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, color = palette.accent, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        content()
    }
}

private fun collapseKeyboard(
    state: SessionUiState,
    viewModel: SessionViewModel,
    view: android.view.View,
    keyboardController: androidx.compose.ui.platform.SoftwareKeyboardController?,
) {
    if (state.alphaKeyboard) {
        viewModel.exitAlphaKeyboard()
    }
    hideSystemIme(view, keyboardController)
    viewModel.setKeyboardCollapsed(true)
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
    KeypadTab.FX -> "fx"
    KeypadTab.NT -> "nt"
    KeypadTab.ALGEBRA -> "algebra"
    KeypadTab.MATRIX -> "matrix"
    KeypadTab.PLOT -> "plot"
}
