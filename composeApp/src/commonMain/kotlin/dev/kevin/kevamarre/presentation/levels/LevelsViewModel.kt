package dev.kevin.kevamarre.presentation.levels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevamarre.domain.level.Levels
import dev.kevin.kevamarre.domain.level.World
import dev.kevin.kevamarre.domain.model.Progress
import dev.kevin.kevamarre.domain.model.PuzzleSource
import dev.kevin.kevamarre.domain.progress.Progression
import dev.kevin.kevamarre.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevamarre.presentation.navigation.AppNavigator
import dev.kevin.kevamarre.presentation.navigation.GameStartGuard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class LevelTile(
    val number: Int,
    val stars: Int,
    val isUnlocked: Boolean,
    /** Le prochain niveau à réussir. */
    val isNext: Boolean,
)

data class WorldUi(
    val world: World,
    val stars: Int,
    val maxStars: Int,
    val tiles: List<LevelTile>,
)

data class LevelsUiState(
    val worlds: List<WorldUi> = emptyList(),
    val stars: Int = 0,
    val maxStars: Int = 0,
    /** Niveau verrouillé que le joueur vient de toucher (il tremble et un message l'explique). */
    val refused: Int? = null,
    val refusedId: Long = 0,
    val isReplaceAsked: Boolean = false,
    val night: Boolean = false,
)

sealed interface LevelsEvent {
    data class LevelClicked(
        val number: Int,
    ) : LevelsEvent

    data object BackClicked : LevelsEvent

    data object ReplaceConfirmed : LevelsEvent

    data object ReplaceCancelled : LevelsEvent
}

class LevelsViewModel(
    private val observeProgress: ObserveProgressUseCase,
    private val navigator: AppNavigator,
    private val guard: GameStartGuard,
) : ViewModel() {
    private val refused = MutableStateFlow<Pair<Int, Long>?>(null)

    val state: StateFlow<LevelsUiState> =
        combine(observeProgress(), refused, guard.pending) { p, r, pending -> toUiState(p, r, pending != null) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(observeProgress().value, null, false))

    fun onEvent(event: LevelsEvent) {
        when (event) {
            is LevelsEvent.LevelClicked ->
                if (Progression.isUnlocked(observeProgress().value, event.number)) {
                    guard.request(PuzzleSource.Campaign(event.number))
                } else {
                    refused.value = event.number to (refused.value?.second ?: 0L) + 1
                }
            LevelsEvent.BackClicked -> navigator.back()
            LevelsEvent.ReplaceConfirmed -> guard.confirm()
            LevelsEvent.ReplaceCancelled -> guard.cancel()
        }
    }

    private fun toUiState(
        p: Progress,
        r: Pair<Int, Long>?,
        asked: Boolean,
    ): LevelsUiState {
        val next = Progression.nextLevel(p)
        val worlds =
            World.entries.map { w ->
                val tiles =
                    Levels.numbers(w).map { n ->
                        LevelTile(n, p.levels[n]?.stars ?: 0, Progression.isUnlocked(p, n), n == next && (p.levels[n]?.stars ?: 0) == 0)
                    }
                WorldUi(w, tiles.sumOf { it.stars }, tiles.size * Progression.MAX_STARS, tiles)
            }
        return LevelsUiState(
            worlds = worlds,
            stars = Progression.totalStars(p),
            maxStars = Levels.COUNT * Progression.MAX_STARS,
            refused = r?.first,
            refusedId = r?.second ?: 0,
            isReplaceAsked = asked,
            night = p.settings.night,
        )
    }
}
