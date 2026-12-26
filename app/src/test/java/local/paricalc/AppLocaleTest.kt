package local.paricalc

import local.paricalc.i18n.AppLocale
import local.paricalc.settings.AppLanguage
import local.paricalc.settings.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class AppLocaleTest {
    @Test
    fun systemPreferenceFollowsPrimaryLocale() {
        assertEquals("en", AppLocale.resolvePreference(AppLanguage.SYSTEM.storage, "en-US"))
        assertEquals("zh-CN", AppLocale.resolvePreference(AppLanguage.SYSTEM.storage, "zh-CN"))
        assertEquals("fr", AppLocale.resolvePreference(AppLanguage.SYSTEM.storage, "fr-FR"))
        assertEquals("en", AppLocale.resolvePreference(AppLanguage.SYSTEM.storage, "de-DE"))
    }

    @Test
    fun explicitOverrideIgnoresSystemLocale() {
        assertEquals("zh-CN", AppLocale.resolvePreference("zh-CN", "en-US"))
        assertEquals("en", AppLocale.resolvePreference("en", "zh-CN"))
        assertEquals("fr", AppLocale.resolvePreference("fr", "de-DE"))
    }

    @Test
    fun defaultSettingsFollowSystem() {
        assertEquals(AppLanguage.SYSTEM.storage, AppSettings().language)
    }
}
