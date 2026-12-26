package local.paricalc.theme

import local.paricalc.settings.ThemeMode

data class ThemeSelection(
    val appearance: ThemeMode = ThemeMode.SYSTEM,
    val lightThemeId: String = ThemePresets.CLASSIC_LIGHT_ID,
    val darkThemeId: String = ThemePresets.MIDNIGHT_DARK_ID,
)

object ThemeCatalog {
    fun allThemes(custom: List<UiTheme>): List<UiTheme> {
        val extras = custom.filter { !it.builtIn && !ThemePresets.isBuiltIn(it.id) }.map { it.sanitized().copy(builtIn = false) }
        return ThemePresets.all + extras
    }

    fun find(id: String, custom: List<UiTheme>): UiTheme? = allThemes(custom).firstOrNull { it.id == id }

    fun resolve(
        appearance: ThemeMode,
        systemDark: Boolean,
        lightThemeId: String,
        darkThemeId: String,
        custom: List<UiTheme>,
    ): UiTheme {
        val dark = when (appearance) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> systemDark
        }
        val polarity = if (dark) ThemePolarity.DARK else ThemePolarity.LIGHT
        val requestedId = if (dark) darkThemeId else lightThemeId
        val match = find(requestedId, custom)?.takeIf { it.mode == polarity }
        return match ?: ThemePresets.defaultFor(polarity)
    }

    fun themesFor(mode: ThemePolarity, custom: List<UiTheme>): List<UiTheme> =
        allThemes(custom).filter { it.mode == mode }

    fun uniqueCustomId(name: String, custom: List<UiTheme>): String {
        val slug = name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "theme" }
        var candidate = "custom-$slug"
        var n = 2
        val taken = (ThemePresets.all.map { it.id } + custom.map { it.id }).toSet()
        while (candidate in taken) {
            candidate = "custom-$slug-$n"
            n += 1
        }
        return candidate
    }

    fun duplicateOf(source: UiTheme, custom: List<UiTheme>): UiTheme {
        val name = "${source.name} Copy"
        return source.sanitized().copy(
            id = uniqueCustomId(name, custom),
            name = name,
            builtIn = false,
        )
    }

    fun newFromBase(mode: ThemePolarity, custom: List<UiTheme>): UiTheme {
        val base = ThemePresets.defaultFor(mode)
        val name = if (mode == ThemePolarity.LIGHT) "Custom Light" else "Custom Dark"
        return base.copy(
            id = uniqueCustomId(name, custom),
            name = name,
            builtIn = false,
        )
    }
}
