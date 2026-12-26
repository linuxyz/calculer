package local.paricalc.docs

data class GpRecentFile(
    val name: String,
    val uri: String,
)

interface GpRecentStore {
    fun list(): List<GpRecentFile>
    fun remember(file: GpRecentFile)
}

class InMemoryGpRecentStore : GpRecentStore {
    private val items = mutableListOf<GpRecentFile>()

    override fun list(): List<GpRecentFile> = items.toList()

    override fun remember(file: GpRecentFile) {
        items.removeAll { it.uri == file.uri }
        items.add(0, file)
        while (items.size > MAX) {
            items.removeAt(items.lastIndex)
        }
    }

    companion object {
        const val MAX = 12
    }
}
