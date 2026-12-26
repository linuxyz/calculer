package local.paricalc.i18n

import local.paricalc.settings.AppLanguage

object AppLocale {
    const val ZH_CN = "zh-CN"
    const val EN = "en"
    const val FR = "fr"

    fun resolvePreference(preference: String, systemLocaleTag: String): String {
        return when (AppLanguage.fromStorage(preference)) {
            AppLanguage.SYSTEM -> fromSystemLocale(systemLocaleTag)
            AppLanguage.ZH_CN -> ZH_CN
            AppLanguage.EN -> EN
            AppLanguage.FR -> FR
        }
    }

    fun fromSystemLocale(tag: String): String {
        val lower = tag.trim().lowercase().replace('_', '-')
        return when {
            lower.startsWith("zh") -> ZH_CN
            lower.startsWith("fr") -> FR
            else -> EN
        }
    }

    fun languageCode(resolvedLanguage: String): String = when {
        resolvedLanguage.startsWith("zh") -> "zh"
        resolvedLanguage.startsWith("fr") -> "fr"
        else -> "en"
    }
}
