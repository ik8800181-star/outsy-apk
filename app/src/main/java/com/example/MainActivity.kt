package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.remote.AppwriteClientProvider
import com.example.navigation.OutsyApp
import com.example.ui.theme.OutsyTheme
import com.example.ui.viewmodel.OutsyViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppwriteClientProvider.initialize(applicationContext)
        setContent {
            val viewModel: OutsyViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            OutsyTheme(darkTheme = state.session.darkThemeEnabled) {
                OutsyApp(state = state, viewModel = viewModel)
            }
        }
    }
}
