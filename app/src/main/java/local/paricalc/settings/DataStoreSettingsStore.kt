package local.paricalc.settings

import android.content.Context
import android.content.SharedPreferences

class DataStoreSettingsStore(context: Context) : SettingsStore {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override fun load(): AppSettings {
        return AppSettings(
            theme = runCatching { ThemeMode.valueOf(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)!!) }
                .getOrDefault(ThemeMode.SYSTEM),
            language = AppLanguage.fromStorage(prefs.getString(KEY_LANG, AppLanguage.SYSTEM.storage)).storage,
            precision = prefs.getInt(KEY_PRECISION, 38),
            parisizeMaxMb = prefs.getInt(KEY_STACK, 256),
            angleUnit = runCatching { AngleUnit.valueOf(prefs.getString(KEY_ANGLE, AngleUnit.RAD.name)!!) }
                .getOrDefault(AngleUnit.RAD),
            haptic = prefs.getBoolean(KEY_HAPTIC, true),
            autoPair = prefs.getBoolean(KEY_AUTOPAIR, true),
            bluetoothAutoHide = prefs.getBoolean(KEY_BT, true),
            loadInitGp = prefs.getBoolean(KEY_LOAD_INIT, false),
            initGp = prefs.getString(KEY_INIT_GP, "") ?: "",
            persistSession = prefs.getBoolean(KEY_PERSIST, true),
            startupFile = prefs.getString(KEY_STARTUP, "") ?: "",
            lightThemeId = prefs.getString(KEY_LIGHT_THEME, "classic-light") ?: "classic-light",
            darkThemeId = prefs.getString(KEY_DARK_THEME, "midnight-dark") ?: "midnight-dark",
            keypadLabels = runCatching {
                KeypadLabelMode.valueOf(prefs.getString(KEY_KEYPAD_LABELS, KeypadLabelMode.SYMBOLS.name)!!)
            }.getOrDefault(KeypadLabelMode.SYMBOLS),
            userMode = runCatching {
                StoredUserMode.valueOf(prefs.getString(KEY_USER_MODE, StoredUserMode.BASIC.name)!!)
            }.getOrDefault(StoredUserMode.BASIC),
        )
    }

    override fun save(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_THEME, settings.theme.name)
            .putString(KEY_LANG, settings.language)
            .putInt(KEY_PRECISION, settings.precision)
            .putInt(KEY_STACK, settings.parisizeMaxMb)
            .putString(KEY_ANGLE, settings.angleUnit.name)
            .putBoolean(KEY_HAPTIC, settings.haptic)
            .putBoolean(KEY_AUTOPAIR, settings.autoPair)
            .putBoolean(KEY_BT, settings.bluetoothAutoHide)
            .putBoolean(KEY_LOAD_INIT, settings.loadInitGp)
            .putString(KEY_INIT_GP, settings.initGp)
            .putBoolean(KEY_PERSIST, settings.persistSession)
            .putString(KEY_STARTUP, settings.startupFile)
            .putString(KEY_LIGHT_THEME, settings.lightThemeId)
            .putString(KEY_DARK_THEME, settings.darkThemeId)
            .putString(KEY_KEYPAD_LABELS, settings.keypadLabels.name)
            .putString(KEY_USER_MODE, settings.userMode.name)
            .apply()
    }

    companion object {
        private const val PREFS = "calculer_settings"
        private const val KEY_THEME = "theme"
        private const val KEY_LANG = "language"
        private const val KEY_PRECISION = "precision"
        private const val KEY_STACK = "parisize_max_mb"
        private const val KEY_ANGLE = "angle"
        private const val KEY_HAPTIC = "haptic"
        private const val KEY_AUTOPAIR = "auto_pair"
        private const val KEY_BT = "bt_auto_hide"
        private const val KEY_LOAD_INIT = "load_init_gp"
        private const val KEY_INIT_GP = "init_gp"
        private const val KEY_PERSIST = "persist_session"
        private const val KEY_STARTUP = "startup_file"
        private const val KEY_LIGHT_THEME = "light_theme_id"
        private const val KEY_DARK_THEME = "dark_theme_id"
        private const val KEY_KEYPAD_LABELS = "keypad_labels"
        private const val KEY_USER_MODE = "user_mode"
    }
}
