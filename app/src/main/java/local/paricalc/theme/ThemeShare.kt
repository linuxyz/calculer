package local.paricalc.theme

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

object ThemeShare {
    fun fileName(theme: UiTheme): String {
        val slug = theme.name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "theme" }
        return "$slug.calculer-theme.json"
    }

    fun copyToClipboard(context: Context, theme: UiTheme) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(theme.name, ThemeJson.encode(theme)))
    }

    fun clipboardText(context: Context): String {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        return clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
    }

    fun share(context: Context, theme: UiTheme) {
        val dir = File(context.cacheDir, "themes").apply { mkdirs() }
        val file = File(dir, fileName(theme)).also { it.writeText(ThemeJson.encode(theme)) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, ThemeJson.encode(theme))
            putExtra(Intent.EXTRA_SUBJECT, theme.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, theme.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
