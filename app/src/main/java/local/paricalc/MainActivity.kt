package local.paricalc

import android.content.Context
import android.content.res.AssetManager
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
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import local.paricalc.docs.FileGpDocumentStore
import local.paricalc.docs.GpDocuments
import local.paricalc.docs.PrefsGpRecentStore
import local.paricalc.session.FileHistoryStore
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
        val appContext = applicationContext
        val examples = runCatching {
            ExampleRepository(AssetReader { path -> appContext.assets.open(path).bufferedReader().use { it.readText() } }).load()
        }.getOrNull()
        val historyStore = FileHistoryStore(File(filesDir, "session-history.json"))
        val persistSession = settingsStore.load().persistSession
        if (!persistSession) {
            historyStore.save(emptyList())
        }
        SessionViewModel.factory(
            session = engine,
            settingsStore = settingsStore,
            examples = examples,
            persistHistory = { cards -> historyStore.save(cards) },
            restoredHistory = if (persistSession) historyStore.load() else emptyList(),
            documentStore = FileGpDocumentStore(java.io.File(filesDir, "gpdocs")),
            readAsset = { path -> appContext.assets.open(path).bufferedReader().use { it.readText() } },
            themeStore = themeStore,
            recentStore = recentStore,
            readUri = { raw ->
                GpDocuments.readText(appContext.contentResolver, Uri.parse(raw))
            },
            systemLocaleTag = DeviceLocale.primaryTag(this),
            deferEngineStart = true,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.setSystemLocale(DeviceLocale.primaryTag(this))
        applySystemBarStyle(darkIcons = false)
        val appContext = applicationContext
        val pariEngine = engine
        lifecycleScope.launch(PariDispatchers.engine) {
            installPariData(appContext, pariEngine)
            viewModel.startEngine()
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
}

private fun installPariData(context: Context, engine: PariEngine) {
    val dest = File(context.filesDir, "pari")
    @Suppress("DEPRECATION")
    val packageUpdatedAt = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
    preparePariData(dest, packageUpdatedAt) { copyAssetDir(context.assets, "pari", dest) }
    engine.setDataDir(dest.absolutePath)
}

private fun copyAssetDir(assets: AssetManager, assetPath: String, dest: File) {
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
        copyAssetDir(assets, "$assetPath/$child", File(dest, child))
    }
}
