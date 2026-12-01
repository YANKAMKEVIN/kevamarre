package dev.kevin.kevamarre.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevamarre.domain.level.Levels
import dev.kevin.kevamarre.domain.model.Progress
import dev.kevin.kevamarre.domain.model.PuzzleSource
import dev.kevin.kevamarre.domain.progress.Progression
import dev.kevin.kevamarre.domain.repository.DayClock
import dev.kevin.kevamarre.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevamarre.presentation.AppConfig
import dev.kevin.kevamarre.presentation.navigation.AppNavigator
import dev.kevin.kevamarre.presentation.navigation.GameStartGuard
import dev.kevin.kevamarre.presentation.navigation.Route
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    /** Niveau lancé par le gros bouton. */
    val level: Int = 1,
    /** Vrai si ce niveau a une partie en cours à reprendre. */
    val isResume: Boolean = false,
    val isCampaignDone: Boolean = false,
    val stars: Int = 0,
    val maxStars: Int = 0,
    val hints: Int = 0,
    /** Niveaux à réussir avant le prochain coffre (0 : plus de coffre). */
    val toNextChest: Int = 0,
    val chestProgress: Float = 0f,
    val streak: Int = 0,
    val isDailyDone: Boolean = false,
    val flags: Int = 0,
    val night: Boolean = false,
    val version: String = "",
    /** Une autre partie est en cours : demander avant de la remplacer. */
    val isReplaceAsked: Boolean = false,
)

sealed interface HomeEvent {
    data object PlayClicked : HomeEvent

    data object DailyClicked : HomeEvent

    data object LevelsClicked : HomeEvent

    data object AlbumClicked : HomeEvent

    data object SettingsClicked : HomeEvent

    data object ReplaceConfirmed : HomeEvent

    data object ReplaceCancelled : HomeEvent
}

class HomeViewModel(
    private val observeProgress: ObserveProgressUseCase,
    private val navigator: AppNavigator,
    private val guard: GameStartGuard,
    private val clock: DayClock,
    private val config: AppConfig,
) : ViewModel() {
    val state: StateFlow<HomeUiState> =
        combine(observeProgress(), guard.pending) { p, pending -> toUiState(p, pending != null) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(observeProgress().value, false))

    fun onEvent(event: HomeEvent) {
        when (event) {
            HomeEvent.PlayClicked -> guard.request(PuzzleSource.Campaign(state.value.level))
            HomeEvent.DailyClicked -> guard.request(PuzzleSource.Daily(clock.today()))
            HomeEvent.LevelsClicked -> navigator.open(Route.Levels)
            HomeEvent.AlbumClicked -> navigator.open(Route.Album)
            HomeEvent.SettingsClicked -> navigator.open(Route.Settings)
            HomeEvent.ReplaceConfirmed -> guard.confirm()
            HomeEvent.ReplaceCancelled -> guard.cancel()
        }
    }

    private fun toUiState(
        p: Progress,
        asked: Boolean,
    ): HomeUiState {
        val saved = (p.current?.source as? PuzzleSource.Campaign)?.number
        val toChest = Progression.toNextChest(p)
        return HomeUiState(
            level = saved ?: Progression.nextLevel(p),
            isResume = saved != null,
            isCampaignDone = saved == null && Progression.isCampaignDone(p),
            stars = Progression.totalStars(p),
            maxStars = Levels.COUNT * Progression.MAX_STARS,
            hints = p.hints,
            toNextChest = toChest,
            chestProgress = if (toChest == 0) 1f else (Progression.CHEST_EVERY - toChest) / Progression.CHEST_EVERY.toFloat(),
            streak = Progression.liveStreak(p.daily, clock.today()),
            isDailyDone = Progression.isDailyDone(p.daily, clock.today()),
            flags = p.chests,
            night = p.settings.night,
            version = config.version,
            isReplaceAsked = asked,
        )
    }
}
