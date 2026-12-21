package dev.keel.launcher.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.keel.launcher.repository.AppRepository
import dev.keel.launcher.repository.ThemeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

class ConfigViewModel @Inject constructor(
    private val themeRepository: ThemeRepository
) : ViewModel() {

    private val _themeSettings = MutableStateFlow<ThemeRepository.ThemeSettings>(
        ThemeRepository.ThemeSettings()
    )
    val themeSettings: StateFlow<ThemeRepository.ThemeSettings> = _themeSettings.asStateFlow()

    init {
        viewModelScope.launch {
            themeRepository.observeThemeSettings().collect { settings ->
                _themeSettings.value = settings
            }
        }
    }

    fun updateThemeSettings(settings: ThemeRepository.ThemeSettings) {
        viewModelScope.launch {
            themeRepository.saveThemeSettings(settings)
        }
    }
}
