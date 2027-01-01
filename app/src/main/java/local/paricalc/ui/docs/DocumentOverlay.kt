package local.paricalc.ui.docs

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import local.paricalc.SessionUiState
import local.paricalc.SessionViewModel
import local.paricalc.DocumentError
import local.paricalc.docs.CreateGpDocument
import local.paricalc.docs.GpDocuments
import local.paricalc.docs.OpenGpDocument
import local.paricalc.ui.theme.LocalCalculerPalette
import local.paricalc.ui.theme.LocalCalculerTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DocumentOverlay(state: SessionUiState, viewModel: SessionViewModel) {
    val palette = LocalCalculerPalette.current
    val tokens = LocalCalculerTheme.current
    val strings = state.strings
    val language = state.languageCode
    val resolver = LocalContext.current.applicationContext.contentResolver
    val enabled = !state.documentBusy
    var pendingDiscard by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingDelete by remember { mutableStateOf<String?>(null) }

    fun requestDiscard(action: () -> Unit) {
        if (state.documentDirty) pendingDiscard = action else action()
    }

    val openLauncher = rememberLauncherForActivityResult(OpenGpDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        viewModel.openExternalDocument(uri.toString()) {
            GpDocuments.takePersistablePermission(resolver, uri, write = true)
            GpDocuments.displayName(resolver, uri) to GpDocuments.readText(resolver, uri)
        }
    }
    val saveAsLauncher = rememberLauncherForActivityResult(CreateGpDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        viewModel.saveExternalDocument(uri.toString()) { name, content ->
            GpDocuments.takePersistablePermission(resolver, uri, write = true)
            GpDocuments.writeText(resolver, uri, content)
            GpDocuments.displayName(resolver, uri, name)
        }
    }

    fun saveCurrent() {
        val uri = state.currentDocUri
        if (!uri.isNullOrBlank() && !state.currentDocBundled) {
            viewModel.saveExternalDocument(uri) { name, content ->
                GpDocuments.writeText(resolver, Uri.parse(uri), content)
                name
            }
        } else {
            saveAsLauncher.launch(suggestedName(state.currentDocName))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.scrim)
            .clickable { viewModel.closeDocs() }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .testTag("docs_scrim"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.94f)
                .background(palette.elevated, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                .border(1.5.dp, palette.borderStrong, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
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
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("docs_toolbar"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DocPill(strings.docsNew, "docs_new", enabled = enabled) {
                    requestDiscard { viewModel.newDocument() }
                }
                DocPill(strings.docsOpen, "docs_open", enabled = enabled) {
                    requestDiscard { openLauncher.launch(arrayOf("text/plain", "text/*", "*/*")) }
                }
                DocPill(strings.docsSave, "docs_save", enabled = enabled) { saveCurrent() }
                DocPill(strings.docsSaveAs, "docs_save_as", enabled = enabled) {
                    saveAsLauncher.launch(suggestedName(state.currentDocName))
                }
                val canDelete = !state.currentDocBundled &&
                    state.currentDocUri == null &&
                    state.userDocuments.any { it.name == state.currentDocName }
                if (canDelete) {
                    DocPill(strings.docsDelete, "docs_delete", enabled = enabled) {
                        pendingDelete = state.currentDocName
                    }
                }
                DocPill(strings.docsExamples, "docs_examples", enabled = enabled) { viewModel.openDocsExamples() }
                DocPill(strings.docsRun, "docs_run", active = true, enabled = enabled) { viewModel.runDocumentInSession() }
                DocPill(strings.docsInsert, "docs_insert", enabled = enabled) { viewModel.insertDocumentIntoInput() }
            }
            state.documentError?.let { error ->
                Text(
                    if (error == DocumentError.OPEN) strings.docsOpenError else strings.docsSaveError,
                    color = palette.danger,
                    modifier = Modifier.padding(horizontal = 10.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .testTag("docs_error"),
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .testTag("docs_editor_pane"),
            ) {
                BasicTextField(
                    value = state.currentDocName,
                    readOnly = !enabled,
                    onValueChange = viewModel::updateDocumentName,
                    textStyle = TextStyle(color = tokens.codeText, fontFamily = tokens.codeFont, fontSize = tokens.codeSize),
                    cursorBrush = SolidColor(palette.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surface, RoundedCornerShape(8.dp))
                        .padding(8.dp)
                        .testTag("docs_name"),
                )
                val editorScroll = rememberScrollState()
                val editorLineHeight = (tokens.codeSize.value + 5f).sp
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 8.dp)
                        .background(tokens.codeBg, RoundedCornerShape(8.dp))
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(8.dp))
                        .verticalScroll(editorScroll)
                        .testTag("docs_editor_scroll"),
                ) {
                    val lines = state.currentDocContent.split('\n')
                    Column(
                        modifier = Modifier
                            .width(36.dp)
                            .background(palette.surface)
                            .padding(vertical = 8.dp)
                            .testTag("docs_line_numbers"),
                        horizontalAlignment = Alignment.End,
                    ) {
                        lines.indices.forEach { index ->
                            Text(
                                "${index + 1}",
                                color = palette.textTertiary,
                                fontFamily = tokens.codeFont,
                                fontSize = tokens.codeSize,
                                lineHeight = editorLineHeight,
                                modifier = Modifier.padding(end = 6.dp),
                            )
                        }
                    }
                    BasicTextField(
                        value = state.currentDocContent,
                        readOnly = !enabled,
                        onValueChange = viewModel::updateDocumentContent,
                        textStyle = TextStyle(
                            color = tokens.codeText,
                            fontFamily = tokens.codeFont,
                            fontSize = tokens.codeSize,
                            lineHeight = editorLineHeight,
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 160.dp)
                            .padding(8.dp)
                            .testTag("docs_editor"),
                    )
                }
            }
        }

        if (state.docsExamplesOpen) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(palette.scrim)
                    .clickable { viewModel.closeDocsExamples() }
                    .testTag("docs_examples_scrim"),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.62f)
                        .background(palette.elevated, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                        .border(1.dp, palette.borderStrong, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                        .clickable(enabled = false) {}
                        .padding(12.dp)
                        .testTag("docs_examples_sheet"),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(strings.docsExamples, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                        Text(
                            strings.closeBtn,
                            color = palette.textSecondary,
                            modifier = Modifier.clickable { viewModel.closeDocsExamples() }.testTag("docs_examples_close"),
                        )
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(strings.docsBundled, color = palette.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        state.examples?.scripts?.forEach { script ->
                            val name = script.file.substringAfterLast('/')
                            Text(
                                text = script.title.forLanguage(language),
                                color = palette.textPrimary,
                                fontSize = 13.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(palette.surface, RoundedCornerShape(8.dp))
                                    .clickable { requestDiscard { viewModel.openBundledScript(script) } }
                                    .padding(10.dp)
                                    .testTag("docs_bundled_$name"),
                            )
                        }
                        Text(strings.docsRecent, color = palette.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                        if (state.recentDocuments.isEmpty() && state.userDocuments.isEmpty()) {
                            Text("—", color = palette.textTertiary, fontSize = 12.sp)
                        }
                        state.recentDocuments.forEach { recent ->
                            Text(
                                text = recent.name,
                                color = tokens.codeText,
                                fontFamily = tokens.codeFont,
                                fontSize = tokens.codeSize,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(palette.surface, RoundedCornerShape(8.dp))
                                    .clickable { viewModel.openRecentDocument(recent) }
                                    .padding(10.dp)
                                    .testTag("docs_recent_${recent.name}"),
                            )
                        }
                        state.userDocuments.forEach { doc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(palette.surface, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = doc.name,
                                    color = tokens.codeText,
                                    fontFamily = tokens.codeFont,
                                    fontSize = tokens.codeSize,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { requestDiscard { viewModel.openUserDocument(doc.name) } }
                                        .padding(vertical = 4.dp)
                                        .testTag("docs_user_${doc.name}"),
                                )
                                Text(
                                    text = strings.docsDelete,
                                    color = palette.danger,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clickable { pendingDelete = doc.name }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .testTag("docs_delete_${doc.name}"),
                                )
                            }
                        }
                    }
                }
            }
        }

        pendingDiscard?.let { action ->
            AlertDialog(
                onDismissRequest = { pendingDiscard = null },
                title = { Text(strings.docsUnsavedTitle) },
                text = { Text(strings.docsUnsavedMessage) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pendingDiscard = null
                            action()
                        },
                        modifier = Modifier.testTag("docs_discard_confirm"),
                    ) { Text(strings.docsDiscard) }
                },
                dismissButton = {
                    TextButton(
                        onClick = { pendingDiscard = null },
                        modifier = Modifier.testTag("docs_discard_cancel"),
                    ) { Text(strings.docsCancel) }
                },
                modifier = Modifier.testTag("docs_unsaved_dialog"),
            )
        }
        pendingDelete?.let { name ->
            AlertDialog(
                onDismissRequest = { pendingDelete = null },
                title = { Text(strings.docsDeleteConfirmTitle) },
                text = { Text(strings.docsDeleteConfirm) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pendingDelete = null
                            viewModel.deleteDocument(name)
                        },
                        modifier = Modifier.testTag("docs_delete_confirm"),
                    ) { Text(strings.docsDelete) }
                },
                dismissButton = {
                    TextButton(
                        onClick = { pendingDelete = null },
                        modifier = Modifier.testTag("docs_delete_cancel"),
                    ) { Text(strings.docsCancel) }
                },
                modifier = Modifier.testTag("docs_delete_dialog"),
            )
        }
    }
}

@Composable
private fun DocPill(text: String, tag: String, active: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    val palette = LocalCalculerPalette.current
    Text(
        text = text,
        color = if (active) palette.onAccent else palette.textSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .background(if (active) palette.accent else palette.surface, RoundedCornerShape(8.dp))
            .border(1.dp, if (active) palette.accent else palette.borderSubtle, RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(tag),
    )
}

private fun suggestedName(name: String): String {
    val trimmed = name.trim().ifBlank { "untitled.gp" }
    return if (trimmed.endsWith(".gp")) trimmed else "$trimmed.gp"
}
