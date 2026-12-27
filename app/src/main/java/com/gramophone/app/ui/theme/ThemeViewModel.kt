package com.gramophone.app.ui.theme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gramophone.app.data.preferences.ThemeMode
import com.gramophone.app.data.preferences.ThemePreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ThemeUiState {
    data object Loading : ThemeUiState
    data class Success(val themeMode: ThemeMode) : ThemeUiState
}

class ThemeViewModel(
    private val repository: ThemePreferencesRepository,
) : ViewModel() {

    val uiState: StateFlow<ThemeUiState> = repository.themeMode
        .map<ThemeMode, ThemeUiState> { ThemeUiState.Success(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
            initialValue = ThemeUiState.Loading,
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    class Factory(
        private val repository: ThemePreferencesRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(ThemeViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return ThemeViewModel(repository) as T
        }
    }
}
