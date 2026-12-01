package dev.kevin.kevamarre.presentation.album

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevamarre.domain.progress.Progression
import dev.kevin.kevamarre.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevamarre.presentation.navigation.AppNavigator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class AlbumUiState(
    /** Pavillons gagnés (un par coffre). */
    val owned: Int = 0,
    val total: Int = 0,
    val toNextChest: Int = 0,
    val night: Boolean = false,
)

sealed interface AlbumEvent {
    data object BackClicked : AlbumEvent
}

class AlbumViewModel(
    observeProgress: ObserveProgressUseCase,
    private val navigator: AppNavigator,
) : ViewModel() {
    val state: StateFlow<AlbumUiState> =
        observeProgress()
            .map { AlbumUiState(it.chests, Progression.chestsTotal(), Progression.toNextChest(it), it.settings.night) }
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                observeProgress().value.let {
                    AlbumUiState(it.chests, Progression.chestsTotal(), Progression.toNextChest(it), it.settings.night)
                },
            )

    fun onEvent(event: AlbumEvent) {
        when (event) {
            AlbumEvent.BackClicked -> navigator.back()
        }
    }
}
