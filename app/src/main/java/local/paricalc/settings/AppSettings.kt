package local.paricalc.settings

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class AngleUnit { RAD, DEG }

enum class KeypadLabelMode { SYMBOLS, FUNCTIONS }

enum class StoredUserMode { BASIC, PRO }

enum class AppLanguage(val storage: String) {
    SYSTEM("system"),
    ZH_CN("zh-CN"),
    EN("en"),
    FR("fr");

    companion object {
        fun fromStorage(value: String?): AppLanguage {
            val raw = value?.trim().orEmpty()
            return when {
                raw.isEmpty() || raw.equals(SYSTEM.storage, ignoreCase = true) -> SYSTEM
                raw.startsWith("zh", ignoreCase = true) -> ZH_CN
                raw.startsWith("fr", ignoreCase = true) -> FR
                raw.startsWith("en", ignoreCase = true) -> EN
                else -> SYSTEM
            }
        }
    }
}

data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val language: String = AppLanguage.SYSTEM.storage,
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
    val languagePreference: AppLanguage
        get() = AppLanguage.fromStorage(language)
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
