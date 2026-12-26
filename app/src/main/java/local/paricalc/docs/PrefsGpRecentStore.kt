package local.paricalc.docs

import android.content.Context
import android.content.SharedPreferences

class PrefsGpRecentStore(context: Context) : GpRecentStore {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override fun list(): List<GpRecentFile> {
        val raw = prefs.getString(KEY, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split('\n').mapNotNull { line ->
            val split = line.split('\t', limit = 2)
            if (split.size != 2 || split[0].isBlank() || split[1].isBlank()) null
            else GpRecentFile(split[0], split[1])
        }
    }

    override fun remember(file: GpRecentFile) {
        val next = (listOf(file) + list().filter { it.uri != file.uri }).take(InMemoryGpRecentStore.MAX)
        prefs.edit().putString(KEY, next.joinToString("\n") { "${it.name}\t${it.uri}" }).apply()
    }

    companion object {
        private const val PREFS = "calculer_gp_recent"
        private const val KEY = "recent"
    }
}
