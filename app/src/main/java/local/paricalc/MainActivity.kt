package local.paricalc

import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import local.paricalc.docs.FileGpDocumentStore
import local.paricalc.docs.GpDocuments
import local.paricalc.docs.PrefsGpRecentStore
import local.paricalc.examples.AssetReader
import local.paricalc.examples.ExampleRepository
import local.paricalc.i18n.DeviceLocale
import local.paricalc.pari.PariDispatchers
import local.paricalc.pari.PariEngine
import local.paricalc.settings.DataStoreSettingsStore
import local.paricalc.theme.PrefsThemeStore
import local.paricalc.theme.ThemeCatalog
import local.paricalc.theme.ThemePolarity
import local.paricalc.ui.CalculerScreen
import local.paricalc.ui.theme.PariCalcTheme
import java.io.File

class MainActivity : ComponentActivity() {
    private val engine = PariEngine()
    private val settingsStore by lazy { DataStoreSettingsStore(this) }
    private val themeStore by lazy { PrefsThemeStore(this) }
    private val recentStore by lazy { PrefsGpRecentStore(this) }

    private val viewModel: SessionViewModel by viewModels {
        val examples = runCatching {
            ExampleRepository(AssetReader { path -> assets.open(path).bufferedReader().use { it.readText() } }).load()
        }.getOrNull()
        SessionViewModel.factory(
            session = engine,
            settingsStore = settingsStore,
            examples = examples,
            documentStore = FileGpDocumentStore(java.io.File(filesDir, "gpdocs")),
            readAsset = { path -> assets.open(path).bufferedReader().use { it.readText() } },
            themeStore = themeStore,
            recentStore = recentStore,
            readUri = { raw ->
                runCatching { GpDocuments.readText(contentResolver, Uri.parse(raw)) }.getOrDefault("")
            },
            systemLocaleTag = DeviceLocale.primaryTag(this),
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.setSystemLocale(DeviceLocale.primaryTag(this))
        applySystemBarStyle(darkIcons = false)
        CoroutineScope(PariDispatchers.engine).launch {
            installPariData()
        }
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val resolved = ThemeCatalog.resolve(
                appearance = state.settings.theme,
                systemDark = systemDark,
                lightThemeId = state.settings.lightThemeId,
                darkThemeId = state.settings.darkThemeId,
                custom = state.customThemes,
            )
            val darkTheme = resolved.mode == ThemePolarity.DARK
            SideEffect {
                applySystemBarStyle(darkIcons = !darkTheme)
            }
            PariCalcTheme(themeMode = state.settings.theme, uiTheme = resolved) {
                CalculerScreen(viewModel)
            }
        }
    }

    private fun applySystemBarStyle(darkIcons: Boolean) {
        val status = if (darkIcons) {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        } else {
            SystemBarStyle.dark(Color.TRANSPARENT)
        }
        val navigation = if (darkIcons) {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        } else {
            SystemBarStyle.dark(Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = status, navigationBarStyle = navigation)
    }

    private fun installPariData() {
        val dest = File(filesDir, "pari")
        dest.mkdirs()
        copyAssetDir("pari", dest)
        engine.setDataDir(dest.absolutePath)
    }

    private fun copyAssetDir(assetPath: String, dest: File) {
        val children = assets.list(assetPath) ?: return
        if (children.isEmpty()) {
            dest.parentFile?.mkdirs()
            assets.open(assetPath).use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
            return
        }
        dest.mkdirs()
        children.forEach { child ->
            copyAssetDir("$assetPath/$child", File(dest, child))
        }
    }
}
