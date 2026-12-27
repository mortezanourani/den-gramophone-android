package com.gramophone.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gramophone.app.data.preferences.ThemeMode
import com.gramophone.app.ui.GramophoneViewModel
import com.gramophone.app.ui.navigation.GramophoneApp
import com.gramophone.app.ui.theme.GramophoneTheme
import com.gramophone.app.ui.theme.ThemeUiState

class MainActivity : ComponentActivity() {

    private val viewModel: GramophoneViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val themeUiState by viewModel.themeUiState.collectAsStateWithLifecycle()

            when (val state = themeUiState) {
                is ThemeUiState.Loading -> {
                    GramophoneTheme(themeMode = ThemeMode.SYSTEM) {
                        Surface(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.fillMaxSize())
                        }
                    }
                }
                is ThemeUiState.Success -> {
                    GramophoneTheme(themeMode = state.themeMode) {
                        GramophoneApp(
                            viewModel = viewModel,
                            themeMode = state.themeMode,
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresh permission state when returning from system Settings
        viewModel.refreshPermissionsAndScan()
    }
}
