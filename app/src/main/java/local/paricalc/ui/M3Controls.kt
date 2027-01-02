package local.paricalc.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.ceil
import local.paricalc.KeypadTab
import local.paricalc.i18n.UiStrings
import local.paricalc.ui.theme.LocalCalculerPalette

internal fun KeypadTab.label(strings: UiStrings): String = when (this) {
    KeypadTab.BASIC -> strings.tabBasic
    KeypadTab.FX -> "\u0192x"
    KeypadTab.NT -> strings.tabNt
    KeypadTab.ALGEBRA -> strings.tabAlgebra
    KeypadTab.MATRIX -> strings.tabMatrix
    KeypadTab.PLOT -> strings.tabPlot
}

internal val CompactKeypadCategoryBarHeight = 30.dp

@Composable
internal fun KeypadCategoryBar(
    tabs: List<KeypadTab>,
    strings: UiStrings,
    selectedTab: KeypadTab,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onTab: (KeypadTab) -> Unit,
) {
    val palette = LocalCalculerPalette.current
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.labelLarge
    val measurer = rememberTextMeasurer()
    val paddingWeight = with(LocalDensity.current) { 20.dp.toPx() }
    val shape = RoundedCornerShape(8.dp)
    val tagPrefix = if (compact) "land_" else ""
    Row(
        modifier = modifier.fillMaxWidth().testTag("${tagPrefix}keypad_tabs")
            .padding(horizontal = 8.dp, vertical = if (compact) 1.dp else 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (tab in tabs) {
            val label = tab.label(strings)
            val labelWidth = measurer.measure(label, style, maxLines = 1).size.width
            val selected = tab == selectedTab
            Box(
                modifier = Modifier.weight(labelWidth + paddingWeight)
                    .then(if (compact) Modifier.height(28.dp) else Modifier.heightIn(min = 40.dp))
                    .clip(shape)
                    .background(if (selected) colors.primary else palette.surface)
                    .border(1.dp, if (selected) colors.primary else palette.borderSubtle, shape)
                    .testTag("${tagPrefix}tab_${tab.name.lowercase()}")
                    .selectable(selected = selected, role = Role.Tab, onClick = { onTab(tab) })
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    color = if (selected) colors.onPrimary else palette.textPrimary,
                    style = style,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun CalculerIconButton(
    painter: Painter,
    contentDescription: String,
    tag: String,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = LocalCalculerPalette.current
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(tag)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painter,
            contentDescription = null,
            tint = if (selected) palette.accent else palette.textPrimary,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculerSegmentedControl(
    options: List<Pair<String, String>>,
    selectedTag: String,
    modifier: Modifier = Modifier,
    fillMaxWidth: Boolean = true,
    onSelect: (String) -> Unit,
) {
    val style = MaterialTheme.typography.labelLarge
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val segmentPadding = PaddingValues(horizontal = 8.dp)
    val iconReservePx = with(density) { 26.dp.toPx() }
    val horizontalPaddingPx = with(density) { 16.dp.toPx() }
    val measuredWidth = options.maxOf { (_, label) ->
        measurer.measure(label, style, maxLines = 1).size.width +
            iconReservePx + horizontalPaddingPx
    } * options.size
    val wrapWidth = with(density) { ceil(measuredWidth.toDouble()).toFloat().toDp() }
    val rowModifier = if (fillMaxWidth) {
        modifier.fillMaxWidth()
    } else {
        modifier.widthIn(min = wrapWidth).width(wrapWidth)
    }
    SingleChoiceSegmentedButtonRow(modifier = rowModifier) {
        options.forEachIndexed { index, (tag, label) ->
            SegmentedButton(
                selected = selectedTag == tag,
                onClick = { onSelect(tag) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                modifier = Modifier.testTag(tag),
                contentPadding = segmentPadding,
            ) {
                Text(
                    label,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    style = style,
                )
            }
        }
    }
}

@Composable
fun CalculerFilterChip(
    text: String,
    selected: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(text, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
        },
        modifier = modifier.testTag(tag),
        shape = RoundedCornerShape(8.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        ),
    )
}

@Composable
fun CalculerSwitchRow(
    label: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = LocalCalculerPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = palette.textPrimary,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
        )
    }
}

@Composable
fun CalculerFilledButton(
    text: String,
    tag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 40.dp).testTag(tag),
        shape = RoundedCornerShape(12.dp),
        contentPadding = if (compact) PaddingValues(horizontal = 6.dp, vertical = 8.dp) else ButtonDefaults.ContentPadding,
    ) {
        Text(text, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun CalculerTonalButton(
    text: String,
    tag: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 40.dp).testTag(tag),
        shape = RoundedCornerShape(12.dp),
        contentPadding = if (compact) PaddingValues(horizontal = 6.dp, vertical = 8.dp) else ButtonDefaults.ContentPadding,
    ) {
        Text(text, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun CalculerOutlinedButton(
    text: String,
    tag: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 40.dp).testTag(tag),
        shape = RoundedCornerShape(12.dp),
        contentPadding = if (compact) PaddingValues(horizontal = 6.dp, vertical = 8.dp) else ButtonDefaults.ContentPadding,
    ) {
        Text(text, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun CalculerTextButton(
    text: String,
    tag: String,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = LocalCalculerPalette.current
    TextButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 40.dp).testTag(tag),
        colors = ButtonDefaults.textButtonColors(
            contentColor = if (danger) palette.danger else palette.accent,
        ),
    ) {
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SettingsOptionRow(
    label: String,
    stacked: Boolean = false,
    scrollControls: Boolean = false,
    control: @Composable () -> Unit,
) {
    val palette = LocalCalculerPalette.current
    if (stacked) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                label,
                color = palette.textPrimary,
                style = MaterialTheme.typography.bodyLarge,
            )
            control()
        }
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = palette.textPrimary,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        if (scrollControls) {
            Row(
                modifier = Modifier.weight(1.2f, fill = false).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                control()
            }
        } else {
            control()
        }
    }
}

@Composable
fun CalculerChipRow(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = { content() },
    )
}
