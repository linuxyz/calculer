package local.paricalc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import local.paricalc.docs.FileGpDocumentStore
import local.paricalc.examples.AssetReader
import local.paricalc.examples.ExampleRepository
import local.paricalc.pari.PariEngine
import local.paricalc.settings.DataStoreSettingsStore
import local.paricalc.ui.CalculerScreen
import local.paricalc.ui.theme.PariCalcTheme
import java.io.File

class MainActivity : ComponentActivity() {
    private val engine = PariEngine()
    private val settingsStore by lazy { DataStoreSettingsStore(this) }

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
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        installPariData()
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            PariCalcTheme(themeMode = state.settings.theme) {
                CalculerScreen(viewModel)
            }
        }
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
