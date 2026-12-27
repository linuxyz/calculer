package local.paricalc.ui.theme

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import local.paricalc.SessionUiState
import local.paricalc.SessionViewModel
import local.paricalc.theme.ThemeCatalog
import local.paricalc.theme.ThemeColors
import local.paricalc.theme.ThemeFontFamily
import local.paricalc.theme.ThemePolarity
import local.paricalc.theme.ThemeShare
import local.paricalc.theme.UiTheme

@Composable
fun ThemeEditorPanel(state: SessionUiState, viewModel: SessionViewModel) {
    val palette = LocalCalculerPalette.current
    val strings = state.strings
    val context = LocalContext.current
    val preview = viewModel.currentPreviewTheme()
    val catalog = ThemeCatalog.themesFor(state.themeEditorTarget, state.customThemes)
    val selected = state.themeDraft ?: ThemeCatalog.find(state.themeSelectedId, state.customThemes) ?: preview
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { writer ->
                    writer.write(viewModel.exportThemeJson())
                }
            } catch (_: Exception) {
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull().orEmpty()
            viewModel.importThemeJson(text)
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bg)
                .testTag("theme_editor"),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(strings.themeEditorTitle, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                ThemeChip(strings.backBtn, true, "theme_editor_back", onClick = viewModel::closeThemeEditor)
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
            Text(strings.themeTargetMode, color = palette.textSecondary, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.testTag("theme_mode_selector")) {
                ThemeChip("Light", state.themeEditorTarget == ThemePolarity.LIGHT, "theme_target_light") {
                    viewModel.setThemeEditorTarget(ThemePolarity.LIGHT)
                }
                ThemeChip("Dark", state.themeEditorTarget == ThemePolarity.DARK, "theme_target_dark") {
                    viewModel.setThemeEditorTarget(ThemePolarity.DARK)
                }
            }

            if (state.themeNewPickMode) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(palette.surface, RoundedCornerShape(12.dp))
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
                        .padding(10.dp)
                        .testTag("theme_new_mode_picker"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(strings.themePickModeFirst, color = palette.textPrimary, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ThemeChip("Light", false, "theme_new_light") { viewModel.createTheme(ThemePolarity.LIGHT) }
                        ThemeChip("Dark", false, "theme_new_dark") { viewModel.createTheme(ThemePolarity.DARK) }
                    }
                }
            }

            ThemeLivePreview(preview)

            Text(strings.themePresets, color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            ChipFlow(Modifier.testTag("theme_preset_chips")) {
                catalog.filter { it.builtIn }.forEach { theme ->
                    ThemeChip(theme.name, state.themeSelectedId == theme.id && state.themeDraft == null, "theme_preset_${theme.id}") {
                        viewModel.selectTheme(theme.id)
                    }
                }
            }
            val custom = catalog.filter { !it.builtIn }
            if (custom.isNotEmpty()) {
                Text(strings.themeCustom, color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                ChipFlow(Modifier.testTag("theme_custom_chips")) {
                    custom.forEach { theme ->
                        ThemeChip(theme.name, state.themeSelectedId == theme.id, "theme_custom_${theme.id}") {
                            viewModel.selectTheme(theme.id)
                        }
                    }
                }
            }

            ChipFlow(Modifier.testTag("theme_action_chips")) {
                ThemeChip(strings.themeApply, true, "theme_apply") { viewModel.applyTheme() }
                ThemeChip(strings.themeNew, false, "theme_new") { viewModel.beginNewTheme() }
                ThemeChip(strings.themeDuplicate, false, "theme_duplicate") { viewModel.duplicateTheme() }
                ThemeChip(strings.themeEdit, false, "theme_edit") { viewModel.editTheme() }
                ThemeChip(strings.themeDelete, false, "theme_delete") { viewModel.deleteTheme() }
                ThemeChip(strings.themeReset, false, "theme_reset") { viewModel.resetThemesToDefault() }
            }
            ChipFlow(Modifier.testTag("theme_json_chips")) {
                ThemeChip(strings.themeShare, false, "theme_share") { ThemeShare.share(context, selected) }
                ThemeChip(strings.themeExport, false, "theme_export") { exportLauncher.launch(ThemeShare.fileName(selected)) }
                ThemeChip(strings.themeCopyJson, false, "theme_copy_json") { ThemeShare.copyToClipboard(context, selected) }
                ThemeChip(strings.themeImport, false, "theme_import") { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                ThemeChip(strings.themePasteJson, false, "theme_paste_json") { viewModel.openThemePaste() }
            }

            state.themeFeedback?.let { message ->
                Text(
                    message,
                    color = if (state.themeFeedbackOk) palette.accent else palette.danger,
                    fontSize = 12.sp,
                    modifier = Modifier.testTag("theme_feedback"),
                )
            }

            val draft = state.themeDraft
            if (draft != null) {
                ThemeNameField(draft, viewModel)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ThemeChip(strings.themeSave, true, "theme_save") { viewModel.saveThemeDraft() }
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()).testTag("theme_section_tabs"), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ThemeChip(strings.themeSectionGlobal, state.themeSection == "global", "theme_section_global") { viewModel.setThemeSection("global") }
                ThemeChip(strings.themeSectionDisplay, state.themeSection == "display", "theme_section_display") { viewModel.setThemeSection("display") }
                ThemeChip(strings.themeSectionKeyboard, state.themeSection == "keyboard", "theme_section_keyboard") { viewModel.setThemeSection("keyboard") }
                ThemeChip(strings.themeSectionCode, state.themeSection == "code", "theme_section_code") { viewModel.setThemeSection("code") }
            }
            val editable = draft ?: selected
            when (state.themeSection) {
                "display" -> DisplaySection(editable, viewModel, state)
                "keyboard" -> KeyboardSection(editable, viewModel, state)
                "code" -> CodeSection(editable, viewModel, state)
                else -> GlobalSection(editable, viewModel, state)
            }
            Spacer(Modifier.height(24.dp))
            }
        }

        if (state.themePasteOpen) {
            PasteJsonDialog(state, viewModel)
        }
    }
}

@Composable
private fun ThemeLivePreview(theme: UiTheme) {
    val tokens = remember(theme) { theme.toTokens() }
    val stringsTag = "theme_preview"
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(tokens.palette.bg, RoundedCornerShape(12.dp))
            .border(1.dp, tokens.palette.borderDefault, RoundedCornerShape(12.dp))
            .padding(8.dp)
            .testTag(stringsTag),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("Live preview", color = tokens.palette.textSecondary, fontSize = 11.sp)
        Column(
            Modifier
                .fillMaxWidth()
                .background(tokens.palette.elevated, RoundedCornerShape(10.dp))
                .border(1.dp, tokens.palette.accent, RoundedCornerShape(10.dp))
                .padding(8.dp),
        ) {
            Text("%1", color = tokens.palette.accent, fontFamily = tokens.resultFont, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text("factor(2^7-1)", color = tokens.palette.textSecondary, fontFamily = tokens.resultFont, fontSize = 11.sp)
            Text("[1, 2; 3, 4]", color = tokens.resultColor, fontFamily = tokens.resultFont, fontSize = tokens.resultSize, fontWeight = FontWeight.SemiBold)
        }
        Row(
            Modifier
                .fillMaxWidth()
                .background(tokens.palette.elevated, RoundedCornerShape(8.dp))
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("%2 =", color = tokens.palette.textTertiary, fontFamily = tokens.inputFont, fontSize = 11.sp)
            Spacer(Modifier.width(6.dp))
            Text("isprime(97)", color = tokens.inputColor, fontFamily = tokens.inputFont, fontSize = tokens.inputSize, fontWeight = FontWeight.SemiBold)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PreviewKey("7", tokens.digitBg, tokens.digitText, tokens, Modifier.weight(1f))
            PreviewKey("+", tokens.operatorBg, tokens.operatorText, tokens, Modifier.weight(1f))
            PreviewKey("isprime", tokens.functionBg, tokens.functionText, tokens, Modifier.weight(1f), hint = true)
            PreviewKey("=", tokens.actionBg, tokens.actionText, tokens, Modifier.weight(1f))
        }
        Text("syntax error", color = tokens.errorColor, fontFamily = tokens.resultFont, fontSize = 11.sp)
    }
}

@Composable
private fun PreviewKey(
    label: String,
    bg: Color,
    fg: Color,
    tokens: CalculerThemeTokens,
    modifier: Modifier = Modifier,
    hint: Boolean = false,
) {
    Box(
        modifier = modifier
            .height(32.dp)
            .background(bg, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (hint) {
            Text("·", color = tokens.palette.textTertiary, fontSize = 8.sp, modifier = Modifier.align(Alignment.TopEnd).padding(end = 3.dp, top = 1.dp))
        }
        Text(
            label,
            color = fg,
            fontFamily = tokens.keyboardFont,
            fontSize = if (label.length > 4) tokens.functionKeySize else tokens.keyboardSize,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun ThemeNameField(draft: UiTheme, viewModel: SessionViewModel) {
    val palette = LocalCalculerPalette.current
    BasicTextField(
        value = draft.name,
        onValueChange = { name -> viewModel.updateThemeDraft { it.copy(name = name) } },
        textStyle = TextStyle(color = palette.textPrimary, fontSize = 13.sp),
        cursorBrush = SolidColor(palette.accent),
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.elevated, RoundedCornerShape(8.dp))
            .padding(8.dp)
            .testTag("theme_name"),
    )
}

@Composable
private fun GlobalSection(draft: UiTheme, viewModel: SessionViewModel, state: SessionUiState) {
    val strings = state.strings
    ColorEditor(strings.themeColorBg, draft.global.background, "theme_color_bg") { hex ->
        mutateDraft(viewModel) { it.copy(global = it.global.copy(background = hex)) }
    }
    ColorEditor(strings.themeColorSurface, draft.global.surface, "theme_color_surface") { hex ->
        mutateDraft(viewModel) { it.copy(global = it.global.copy(surface = hex)) }
    }
    ColorEditor(strings.themeColorBorder, draft.global.border, "theme_color_border") { hex ->
        mutateDraft(viewModel) { it.copy(global = it.global.copy(border = hex)) }
    }
    ColorEditor(strings.themeColorAccent, draft.global.accent, "theme_color_accent") { hex ->
        mutateDraft(viewModel) { it.copy(global = it.global.copy(accent = hex)) }
    }
}

@Composable
private fun DisplaySection(draft: UiTheme, viewModel: SessionViewModel, state: SessionUiState) {
    val strings = state.strings
    FontEditor(strings, strings.themeInput, draft.display.inputFont, draft.display.inputSizeSp, UiTheme.INPUT_SIZE_MIN, UiTheme.INPUT_SIZE_MAX, "theme_input") { font, size ->
        mutateDraft(viewModel) { it.copy(display = it.display.copy(inputFont = font ?: it.display.inputFont, inputSizeSp = size ?: it.display.inputSizeSp)) }
    }
    ColorEditor(strings.themeInput, draft.display.inputColor, "theme_input_color") { hex ->
        mutateDraft(viewModel) { it.copy(display = it.display.copy(inputColor = hex)) }
    }
    FontEditor(strings, strings.themeResult, draft.display.resultFont, draft.display.resultSizeSp, UiTheme.RESULT_SIZE_MIN, UiTheme.RESULT_SIZE_MAX, "theme_result") { font, size ->
        mutateDraft(viewModel) { it.copy(display = it.display.copy(resultFont = font ?: it.display.resultFont, resultSizeSp = size ?: it.display.resultSizeSp)) }
    }
    ColorEditor(strings.themeResult, draft.display.resultColor, "theme_result_color") { hex ->
        mutateDraft(viewModel) { it.copy(display = it.display.copy(resultColor = hex)) }
    }
    ColorEditor(strings.themeErrorColor, draft.display.errorColor, "theme_error_color") { hex ->
        mutateDraft(viewModel) { it.copy(display = it.display.copy(errorColor = hex)) }
    }
}

@Composable
private fun KeyboardSection(draft: UiTheme, viewModel: SessionViewModel, state: SessionUiState) {
    val strings = state.strings
    FontEditor(strings, strings.themeSectionKeyboard, draft.keyboard.fontFamily, draft.keyboard.fontSizeSp, UiTheme.KEY_SIZE_MIN, UiTheme.KEY_SIZE_MAX, "theme_keyboard") { font, size ->
        mutateDraft(viewModel) { it.copy(keyboard = it.keyboard.copy(fontFamily = font ?: it.keyboard.fontFamily, fontSizeSp = size ?: it.keyboard.fontSizeSp)) }
    }
    ColorEditor("${strings.themeDigit} ${strings.themeKeyBg}", draft.keyboard.digitBg, "theme_digit_bg") { hex ->
        mutateDraft(viewModel) { it.copy(keyboard = it.keyboard.copy(digitBg = hex)) }
    }
    ColorEditor("${strings.themeDigit} ${strings.themeKeyText}", draft.keyboard.digitText, "theme_digit_text") { hex ->
        mutateDraft(viewModel) { it.copy(keyboard = it.keyboard.copy(digitText = hex)) }
    }
    ColorEditor("${strings.themeOperator} ${strings.themeKeyBg}", draft.keyboard.operatorBg, "theme_operator_bg") { hex ->
        mutateDraft(viewModel) { it.copy(keyboard = it.keyboard.copy(operatorBg = hex)) }
    }
    ColorEditor("${strings.themeOperator} ${strings.themeKeyText}", draft.keyboard.operatorText, "theme_operator_text") { hex ->
        mutateDraft(viewModel) { it.copy(keyboard = it.keyboard.copy(operatorText = hex)) }
    }
    ColorEditor("${strings.themeFunction} ${strings.themeKeyBg}", draft.keyboard.functionBg, "theme_function_bg") { hex ->
        mutateDraft(viewModel) { it.copy(keyboard = it.keyboard.copy(functionBg = hex)) }
    }
    ColorEditor("${strings.themeFunction} ${strings.themeKeyText}", draft.keyboard.functionText, "theme_function_text") { hex ->
        mutateDraft(viewModel) { it.copy(keyboard = it.keyboard.copy(functionText = hex)) }
    }
    ColorEditor("${strings.themeAction} ${strings.themeKeyBg}", draft.keyboard.actionBg, "theme_action_bg") { hex ->
        mutateDraft(viewModel) { it.copy(keyboard = it.keyboard.copy(actionBg = hex)) }
    }
    ColorEditor("${strings.themeAction} ${strings.themeKeyText}", draft.keyboard.actionText, "theme_action_text") { hex ->
        mutateDraft(viewModel) { it.copy(keyboard = it.keyboard.copy(actionText = hex)) }
    }
    SizeSlider(strings.themeLandscapeOpacity, draft.keyboard.landscapeOpacity, UiTheme.OPACITY_MIN, UiTheme.OPACITY_MAX, "theme_opacity", suffix = "") { value ->
        mutateDraft(viewModel) { it.copy(keyboard = it.keyboard.copy(landscapeOpacity = value)) }
    }
}

@Composable
private fun CodeSection(draft: UiTheme, viewModel: SessionViewModel, state: SessionUiState) {
    val strings = state.strings
    FontEditor(strings, strings.themeSectionCode, draft.code.fontFamily, draft.code.fontSizeSp, UiTheme.CODE_SIZE_MIN, UiTheme.CODE_SIZE_MAX, "theme_code") { font, size ->
        mutateDraft(viewModel) { it.copy(code = it.code.copy(fontFamily = font ?: it.code.fontFamily, fontSizeSp = size ?: it.code.fontSizeSp)) }
    }
    ColorEditor(strings.themeCodeBg, draft.code.background, "theme_code_bg") { hex ->
        mutateDraft(viewModel) { it.copy(code = it.code.copy(background = hex)) }
    }
    ColorEditor(strings.themeCodeText, draft.code.textColor, "theme_code_text") { hex ->
        mutateDraft(viewModel) { it.copy(code = it.code.copy(textColor = hex)) }
    }
}

private fun mutateDraft(viewModel: SessionViewModel, transform: (UiTheme) -> UiTheme) {
    if (viewModel.state.value.themeDraft == null) {
        viewModel.editTheme()
    }
    viewModel.updateThemeDraft(transform)
}

@Composable
private fun FontEditor(
    strings: local.paricalc.i18n.UiStrings,
    label: String,
    family: ThemeFontFamily,
    size: Float,
    min: Float,
    max: Float,
    tag: String,
    onChange: (ThemeFontFamily?, Float?) -> Unit,
) {
    val palette = LocalCalculerPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.testTag("${tag}_font")) {
        Text("$label · ${strings.themeFontFamily}", color = palette.textPrimary, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ThemeChip(strings.themeFontSans, family == ThemeFontFamily.SANS, "${tag}_sans") { onChange(ThemeFontFamily.SANS, null) }
            ThemeChip(strings.themeFontMono, family == ThemeFontFamily.MONO, "${tag}_mono") { onChange(ThemeFontFamily.MONO, null) }
            ThemeChip(strings.themeFontSerif, family == ThemeFontFamily.SERIF, "${tag}_serif") { onChange(ThemeFontFamily.SERIF, null) }
            ThemeChip(strings.themeFontMath, family == ThemeFontFamily.MATH, "${tag}_math") { onChange(ThemeFontFamily.MATH, null) }
        }
        SizeSlider(strings.themeFontSize, size, min, max, "${tag}_size", suffix = " sp") { onChange(null, it) }
    }
}

@Composable
private fun SizeSlider(
    label: String,
    value: Float,
    min: Float,
    max: Float,
    tag: String,
    suffix: String,
    onChange: (Float) -> Unit,
) {
    val palette = LocalCalculerPalette.current
    val shown = if (suffix.isBlank()) "%.2f".format(value) else "${value.toInt()}$suffix"
    Column(modifier = Modifier.testTag(tag)) {
        Text("$label: $shown", color = palette.textSecondary, fontSize = 12.sp, modifier = Modifier.testTag("${tag}_label"))
        Slider(value = value, onValueChange = onChange, valueRange = min..max, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun ColorEditor(label: String, value: String, tag: String, onChange: (String) -> Unit) {
    val palette = LocalCalculerPalette.current
    val tokens = LocalCalculerTheme.current
    val swatches = if (tokens.ui.mode == ThemePolarity.DARK) ThemeColors.darkSwatches else ThemeColors.lightSwatches
    var hex by remember(value) { mutableStateOf(value) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.testTag(tag)) {
        Text(label, color = palette.textPrimary, fontSize = 12.sp)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            swatches.forEach { swatch ->
                Box(
                    Modifier
                        .size(22.dp)
                        .background(themeColor(swatch), CircleShape)
                        .border(1.dp, if (swatch.equals(value, true)) palette.accent else palette.borderDefault, CircleShape)
                        .clickable {
                            hex = swatch
                            onChange(swatch)
                        }
                        .testTag("${tag}_swatch"),
                )
            }
        }
        BasicTextField(
            value = hex,
            onValueChange = { next ->
                hex = next
                if (ThemeColors.isValid(next)) onChange(ThemeColors.normalize(next, value))
            },
            textStyle = TextStyle(color = palette.textPrimary, fontSize = 12.sp),
            cursorBrush = SolidColor(palette.accent),
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.elevated, RoundedCornerShape(8.dp))
                .padding(8.dp)
                .testTag("${tag}_hex"),
        )
    }
}

@Composable
private fun PasteJsonDialog(state: SessionUiState, viewModel: SessionViewModel) {
    val palette = LocalCalculerPalette.current
    Box(
        Modifier
            .fillMaxSize()
            .background(palette.scrim)
            .clickable { viewModel.closeThemePaste() }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .testTag("theme_paste_dialog"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .fillMaxWidth(0.92f)
                .background(palette.elevated, RoundedCornerShape(16.dp))
                .border(1.dp, palette.borderStrong, RoundedCornerShape(16.dp))
                .clickable(enabled = false) {}
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(state.strings.themePasteJson, color = palette.textPrimary, fontWeight = FontWeight.Bold)
            BasicTextField(
                value = state.themePasteText,
                onValueChange = viewModel::setThemePasteText,
                textStyle = TextStyle(color = palette.textPrimary, fontSize = 12.sp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp)
                    .background(palette.surface, RoundedCornerShape(8.dp))
                    .padding(8.dp)
                    .testTag("theme_paste_input"),
                decorationBox = { inner ->
                    if (state.themePasteText.isEmpty()) {
                        Text(state.strings.themePasteHint, color = palette.textTertiary, fontSize = 12.sp)
                    }
                    inner()
                },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ThemeChip(state.strings.themePasteJson, true, "theme_paste_confirm") { viewModel.confirmThemePaste() }
                ThemeChip(state.strings.themeCancel, false, "theme_paste_cancel") { viewModel.closeThemePaste() }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipFlow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = { content() },
    )
}

@Composable
private fun ThemeChip(text: String, active: Boolean, tag: String, onClick: () -> Unit) {
    val palette = LocalCalculerPalette.current
    Text(
        text = text,
        color = if (active) palette.onAccent else palette.textSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .background(if (active) palette.accent else palette.surface, RoundedCornerShape(8.dp))
            .border(1.dp, if (active) palette.accent else palette.borderSubtle, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .semantics { selected = active }
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .heightIn(min = 40.dp)
            .testTag(tag),
    )
}

