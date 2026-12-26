package local.paricalc.settings

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class AngleUnit { RAD, DEG }

enum class KeypadLabelMode { SYMBOLS, FUNCTIONS }

enum class StoredUserMode { BASIC, PRO }

data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val language: String = "zh-CN",
    val precision: Int = 38,
    val parisizeMaxMb: Int = 256,
    val angleUnit: AngleUnit = AngleUnit.RAD,
    val haptic: Boolean = true,
    val autoPair: Boolean = true,
    val bluetoothAutoHide: Boolean = true,
    val loadInitGp: Boolean = false,
    val initGp: String = "",
    val persistSession: Boolean = true,
    val startupFile: String = "",
    val lightThemeId: String = "classic-light",
    val darkThemeId: String = "midnight-dark",
    val keypadLabels: KeypadLabelMode = KeypadLabelMode.SYMBOLS,
    val userMode: StoredUserMode = StoredUserMode.BASIC,
) {
    val languageCode: String
        get() = when {
            language.startsWith("zh") -> "zh"
            language.startsWith("fr") -> "fr"
            else -> "en"
        }
}

interface SettingsStore {
    fun load(): AppSettings
    fun save(settings: AppSettings)
}

class InMemorySettingsStore(
    initial: AppSettings = AppSettings(),
) : SettingsStore {
    private var current = initial
    override fun load(): AppSettings = current
    override fun save(settings: AppSettings) {
        current = settings
    }
}
