package local.paricalc.docs

import java.io.File

data class GpDocument(
    val name: String,
    val content: String,
    val bundled: Boolean = false,
    val assetPath: String? = null,
)

interface GpDocumentStore {
    fun listUserDocuments(): List<GpDocument>
    fun read(name: String): GpDocument?
    fun save(name: String, content: String): GpDocument
    fun delete(name: String): Boolean
}

class FileGpDocumentStore(
    private val directory: File,
) : GpDocumentStore {
    init {
        directory.mkdirs()
    }

    override fun listUserDocuments(): List<GpDocument> {
        return directory.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".gp") }
            ?.sortedBy { it.name.lowercase() }
            ?.map { GpDocument(it.name, it.readText(), bundled = false) }
            .orEmpty()
    }

    override fun read(name: String): GpDocument? {
        val file = fileFor(name) ?: return null
        if (!file.isFile) return null
        return GpDocument(file.name, file.readText())
    }

    override fun save(name: String, content: String): GpDocument {
        val safe = sanitize(name)
        val file = File(directory, safe)
        file.writeText(content)
        return GpDocument(safe, content)
    }

    override fun delete(name: String): Boolean {
        val file = fileFor(name) ?: return false
        return file.isFile && file.delete()
    }

    private fun fileFor(name: String): File? {
        val safe = sanitize(name)
        return File(directory, safe)
    }

    companion object {
        fun sanitize(name: String): String {
            val trimmed = name.trim().ifBlank { "untitled.gp" }
            val base = trimmed.substringAfterLast('/').substringAfterLast('\\')
            val withExt = if (base.endsWith(".gp")) base else "$base.gp"
            return withExt.replace(Regex("[^A-Za-z0-9._-]"), "_")
        }
    }
}

class InMemoryGpDocumentStore : GpDocumentStore {
    private val docs = linkedMapOf<String, GpDocument>()

    override fun listUserDocuments(): List<GpDocument> = docs.values.sortedBy { it.name.lowercase() }

    override fun read(name: String): GpDocument? = docs[FileGpDocumentStore.sanitize(name)]

    override fun save(name: String, content: String): GpDocument {
        val doc = GpDocument(FileGpDocumentStore.sanitize(name), content)
        docs[doc.name] = doc
        return doc
    }

    override fun delete(name: String): Boolean = docs.remove(FileGpDocumentStore.sanitize(name)) != null
}
