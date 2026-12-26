package local.paricalc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import local.paricalc.ui.PariCalcScreen
import local.paricalc.ui.theme.PariCalcTheme

class MainActivity : ComponentActivity() {
    private val viewModel: PariViewModel by viewModels { PariViewModel.factory() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PariCalcTheme {
                PariCalcScreen(viewModel)
            }
        }
    }
}
