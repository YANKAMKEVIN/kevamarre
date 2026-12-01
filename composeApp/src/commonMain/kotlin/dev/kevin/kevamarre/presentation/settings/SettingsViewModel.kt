package dev.kevin.kevamarre.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevamarre.domain.model.GameSettings
import dev.kevin.kevamarre.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevamarre.domain.usecase.ResetProgressUseCase
import dev.kevin.kevamarre.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kevamarre.presentation.AppConfig
import dev.kevin.kevamarre.presentation.navigation.AppNavigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class SettingsUiState(
    val music: Float = 0.5f,
    val sfx: Float = 0.8f,
    val haptics: Boolean = true,
    val night: Boolean = false,
    /** Premier appui sur « Effacer » : le bouton demande confirmation. */
    val isResetArmed: Boolean = false,
    val version: String = "",
)

sealed interface SettingsEvent {
    data class MusicChanged(
        val value: Float,
    ) : SettingsEvent

    data class SfxChanged(
        val value: Float,
    ) : SettingsEvent

    data object HapticsToggled : SettingsEvent

    data object NightToggled : SettingsEvent

    data object ResetClicked : SettingsEvent

    data object BackClicked : SettingsEvent
}

class SettingsViewModel(
    observeProgress: ObserveProgressUseCase,
    private val updateSettings: UpdateSettingsUseCase,
    private val resetProgress: ResetProgressUseCase,
    private val navigator: AppNavigator,
    private val config: AppConfig,
) : ViewModel() {
    private val armed = MutableStateFlow(false)

    val state: StateFlow<SettingsUiState> =
        combine(observeProgress(), armed) { p, a -> toUiState(p.settings, a) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(observeProgress().value.settings, false))

    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.MusicChanged -> updateSettings { it.copy(music = event.value.toDouble().coerceIn(0.0, 1.0)) }
            is SettingsEvent.SfxChanged -> updateSettings { it.copy(sfx = event.value.toDouble().coerceIn(0.0, 1.0)) }
            SettingsEvent.HapticsToggled -> updateSettings { it.copy(haptics = !it.haptics) }
            SettingsEvent.NightToggled -> updateSettings { it.copy(night = !it.night) }
            SettingsEvent.ResetClicked ->
                if (armed.value) {
                    resetProgress()
                    navigator.home()
                } else {
                    armed.update { true }
                }
            SettingsEvent.BackClicked -> navigator.back()
        }
    }

    private fun toUiState(
        s: GameSettings,
        armed: Boolean,
    ) = SettingsUiState(s.music.toFloat(), s.sfx.toFloat(), s.haptics, s.night, armed, config.version)
}
