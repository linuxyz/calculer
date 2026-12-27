package local.paricalc.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

internal val KeypadTabMinWidth = 48.dp

@Composable
fun CalculerIconButton(
    painter: Painter,
    contentDescription: String,
    tag: String,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = LocalCalculerPalette.current
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag(tag)
            .semantics { this.contentDescription = contentDescription },
    ) {
        Icon(
            painter = painter,
            contentDescription = contentDescription,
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
    SingleChoiceSegmentedButtonRow(modifier = if (fillMaxWidth) modifier.fillMaxWidth() else modifier) {
        options.forEachIndexed { index, (tag, label) ->
            SegmentedButton(
                selected = selectedTag == tag,
                onClick = { onSelect(tag) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                modifier = Modifier.testTag(tag),
            ) {
                Text(
                    label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelLarge,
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
            Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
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
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 40.dp).testTag(tag),
        shape = RoundedCornerShape(12.dp),
    ) {
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun CalculerTonalButton(
    text: String,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 40.dp).testTag(tag),
        shape = RoundedCornerShape(12.dp),
    ) {
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun CalculerOutlinedButton(
    text: String,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 40.dp).testTag(tag),
        shape = RoundedCornerShape(12.dp),
    ) {
        Text(text, fontWeight = FontWeight.SemiBold)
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
    control: @Composable () -> Unit,
) {
    val palette = LocalCalculerPalette.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val labelStyle = MaterialTheme.typography.bodyLarge
        if (maxWidth < 420.dp || LocalDensity.current.fontScale > 1.1f) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(label, color = palette.textPrimary, style = labelStyle)
                control()
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(label, color = palette.textPrimary, style = labelStyle, modifier = Modifier.weight(1f).padding(end = 12.dp))
                control()
            }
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
