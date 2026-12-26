package local.paricalc.i18n

import android.content.Context
import android.os.LocaleList
import androidx.core.os.ConfigurationCompat

object DeviceLocale {
    fun primaryTag(context: Context): String {
        val configured = ConfigurationCompat.getLocales(context.resources.configuration)
        val locale = configured[0] ?: LocaleList.getDefault()[0]
        return locale?.toLanguageTag()?.ifBlank { null } ?: AppLocale.EN
    }
}
