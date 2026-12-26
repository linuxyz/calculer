package local.paricalc.theme

import android.content.Context
import android.content.SharedPreferences

interface ThemeStore {
    fun loadCustom(): List<UiTheme>
    fun saveCustom(themes: List<UiTheme>)
}

class InMemoryThemeStore(
    initial: List<UiTheme> = emptyList(),
) : ThemeStore {
    private var current = initial
    override fun loadCustom(): List<UiTheme> = current
    override fun saveCustom(themes: List<UiTheme>) {
        current = themes.filter { !it.builtIn }
    }
}

class PrefsThemeStore(context: Context) : ThemeStore {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override fun loadCustom(): List<UiTheme> {
        return ThemeJson.decodeCatalog(prefs.getString(KEY_CUSTOM, "[]") ?: "[]")
    }

    override fun saveCustom(themes: List<UiTheme>) {
        prefs.edit().putString(KEY_CUSTOM, ThemeJson.encodeCatalog(themes)).apply()
    }

    companion object {
        private const val PREFS = "calculer_themes"
        private const val KEY_CUSTOM = "custom_themes"
    }
}
