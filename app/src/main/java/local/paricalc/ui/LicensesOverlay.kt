package local.paricalc.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import local.paricalc.SessionUiState
import local.paricalc.SessionViewModel
import local.paricalc.licenses.LicenseNotices
import local.paricalc.ui.theme.LocalCalculerPalette

@Composable
fun LicensesOverlay(state: SessionUiState, viewModel: SessionViewModel) {
    val palette = LocalCalculerPalette.current
    val context = LocalContext.current
    val ofl = remember {
        runCatching {
            context.assets.open("licenses/OFL.txt").bufferedReader().use { it.readText() }
        }.getOrDefault("")
    }
    val entries = remember(state.settings.language, ofl) {
        LicenseNotices.entries(state.settings.language, ofl)
    }
    AlertDialog(
        onDismissRequest = viewModel::closeLicenses,
        modifier = Modifier.testTag("licenses_overlay"),
        title = {
            Text(
                state.strings.licensesTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("licenses_scroll"),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                entries.forEach { entry ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("license_${entry.id}"),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(entry.title, color = palette.accent, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text(entry.license, color = palette.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Text(
                            entry.body,
                            color = palette.textPrimary,
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = viewModel::closeLicenses,
                modifier = Modifier.testTag("licenses_close"),
            ) {
                Text(state.strings.closeBtn)
            }
        },
    )
}
