package local.paricalc.ui.docs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import local.paricalc.SessionUiState
import local.paricalc.SessionViewModel
import local.paricalc.ui.theme.LocalCalculerPalette
import local.paricalc.ui.theme.LocalCalculerTheme

@Composable
fun DocumentOverlay(state: SessionUiState, viewModel: SessionViewModel) {
    val palette = LocalCalculerPalette.current
    val tokens = LocalCalculerTheme.current
    val strings = state.strings
    val language = state.settings.languageCode
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.scrim)
            .clickable { viewModel.closeDocs() }
            .testTag("docs_scrim"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f)
                .background(palette.elevated, RoundedCornerShape(18.dp))
                .border(1.5.dp, palette.borderStrong, RoundedCornerShape(18.dp))
                .clickable(enabled = false) {}
                .testTag("docs_overlay"),
        ) {
            Row(
                Modifier.fillMaxWidth().background(palette.surface).padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(strings.docsTitle, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                Text(
                    strings.closeBtn,
                    color = palette.textSecondary,
                    modifier = Modifier.clickable { viewModel.closeDocs() }.testTag("docs_close"),
                )
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DocPill(strings.docsNew, "docs_new") { viewModel.newDocument() }
                    DocPill(strings.docsSave, "docs_save") { viewModel.saveDocument() }
                    DocPill(strings.docsSaveAs, "docs_save_as") { viewModel.saveDocument(state.currentDocName) }
                    DocPill(strings.docsDelete, "docs_delete") { viewModel.deleteDocument() }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DocPill(strings.docsRun, "docs_run", active = true) { viewModel.runDocumentInSession() }
                    DocPill(strings.docsInsert, "docs_insert") { viewModel.insertDocumentIntoInput() }
                }
            }
            Row(Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .width(148.dp)
                        .fillMaxHeight()
                        .background(palette.bg)
                        .verticalScroll(rememberScrollState())
                        .padding(8.dp)
                        .testTag("docs_browser"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(strings.docsBundled, color = palette.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    state.examples?.scripts?.forEach { script ->
                        val name = script.file.substringAfterLast('/')
                        Text(
                            text = script.title.forLanguage(language),
                            color = palette.textPrimary,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.surface, RoundedCornerShape(8.dp))
                                .clickable { viewModel.openBundledScript(script) }
                                .padding(8.dp)
                                .testTag("docs_bundled_$name"),
                        )
                    }
                    Text(strings.docsUser, color = palette.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                    if (state.userDocuments.isEmpty()) {
                        Text("—", color = palette.textTertiary, fontSize = 12.sp)
                    }
                    state.userDocuments.forEach { doc ->
                        Text(
                            text = doc.name,
                            color = tokens.codeText,
                            fontFamily = tokens.codeFont,
                            fontSize = tokens.codeSize,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.surface, RoundedCornerShape(8.dp))
                                .clickable { viewModel.openUserDocument(doc.name) }
                                .padding(8.dp)
                                .testTag("docs_user_${doc.name}"),
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(8.dp),
                ) {
                    BasicTextField(
                        value = state.currentDocName,
                        onValueChange = viewModel::updateDocumentName,
                        textStyle = TextStyle(color = tokens.codeText, fontFamily = tokens.codeFont, fontSize = tokens.codeSize),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.surface, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                            .testTag("docs_name"),
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .background(tokens.codeBg, RoundedCornerShape(8.dp))
                            .border(1.dp, palette.borderSubtle, RoundedCornerShape(8.dp)),
                    ) {
                        val lines = state.currentDocContent.split('\n')
                        Column(
                            modifier = Modifier
                                .width(36.dp)
                                .fillMaxHeight()
                                .background(palette.surface)
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.End,
                        ) {
                            lines.indices.forEach { index ->
                                Text(
                                    "${index + 1}",
                                    color = palette.textTertiary,
                                    fontFamily = tokens.codeFont,
                                    fontSize = tokens.codeSize,
                                    modifier = Modifier.padding(end = 6.dp),
                                )
                            }
                        }
                        BasicTextField(
                            value = state.currentDocContent,
                            onValueChange = viewModel::updateDocumentContent,
                            textStyle = TextStyle(
                                color = tokens.codeText,
                                fontFamily = tokens.codeFont,
                                fontSize = tokens.codeSize,
                                lineHeight = (tokens.codeSize.value + 5f).sp,
                            ),
                            cursorBrush = SolidColor(palette.accent),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .heightIn(min = 160.dp)
                                .padding(8.dp)
                                .testTag("docs_editor"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DocPill(text: String, tag: String, active: Boolean = false, onClick: () -> Unit) {
    val palette = LocalCalculerPalette.current
    Text(
        text = text,
        color = if (active) palette.onAccent else palette.textSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .background(if (active) palette.accent else palette.surface, RoundedCornerShape(999.dp))
            .border(1.dp, if (active) palette.accent else palette.borderSubtle, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp)
            .testTag(tag),
    )
}
