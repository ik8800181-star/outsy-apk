package pk.outsy.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import pk.outsy.app.data.remote.AppwriteClientProvider
import pk.outsy.app.navigation.OutsyApp
import pk.outsy.app.ui.theme.OutsyTheme
import pk.outsy.app.ui.viewmodel.OutsyViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppwriteClientProvider.initialize(applicationContext)
        setContent {
            val viewModel: OutsyViewModel = viewModel()
            val state by viewModel.uiState.collectAsState()
            val display = viewModel.displayState(state)

            OutsyTheme(darkTheme = display.session.darkThemeEnabled) {
                OutsyApp(state = display, viewModel = viewModel)
            }
        }
    }
}
