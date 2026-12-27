package local.paricalc.docs

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns

object GpDocuments {
    private const val MAX_SCRIPT_CHARS = 256 * 1024

    fun displayName(resolver: ContentResolver, uri: Uri, fallback: String = "untitled.gp"): String {
        val queried = runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
        val name = queried?.ifBlank { null } ?: uri.lastPathSegment?.substringAfterLast('/') ?: fallback
        return if (name.endsWith(".gp")) name else "$name.gp"
    }

    fun readText(resolver: ContentResolver, uri: Uri): String {
        val input = resolver.openInputStream(uri) ?: error("Unable to read $uri")
        return input.bufferedReader().use { reader ->
            val buffer = CharArray(8192)
            val text = StringBuilder()
            while (true) {
                val count = reader.read(buffer)
                if (count == -1) break
                check(text.length + count <= MAX_SCRIPT_CHARS) { "Script is too large" }
                text.append(buffer, 0, count)
            }
            text.toString()
        }
    }

    fun writeText(resolver: ContentResolver, uri: Uri, content: String) {
        resolver.openOutputStream(uri, "wt")?.bufferedWriter()?.use { writer ->
            writer.write(content)
        } ?: error("Unable to write $uri")
    }

    fun takePersistablePermission(resolver: ContentResolver, uri: Uri, write: Boolean) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
            if (write) Intent.FLAG_GRANT_WRITE_URI_PERMISSION else 0
        try {
            resolver.takePersistableUriPermission(uri, flags)
        } catch (_: SecurityException) {
        }
    }
}
