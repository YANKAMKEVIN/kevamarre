package dev.kevin.kevamarre.presentation.navigation

import dev.kevin.kevamarre.domain.model.PuzzleSource
import dev.kevin.kevamarre.domain.usecase.ObserveProgressUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Ne jamais écraser une partie en cours sans demander : si une autre partie est enregistrée,
 * le lancement attend la confirmation du joueur ([pending] alimente la fenêtre de confirmation).
 */
class GameStartGuard(
    private val observeProgress: ObserveProgressUseCase,
    private val navigator: AppNavigator,
) {
    private val waiting = MutableStateFlow<PuzzleSource?>(null)

    /** Partie demandée qui en remplacerait une autre, en attente de confirmation. */
    val pending: StateFlow<PuzzleSource?> = waiting.asStateFlow()

    /** Partie en cours qui serait perdue. */
    val inProgress: PuzzleSource? get() = observeProgress().value.current?.source

    fun request(source: PuzzleSource) {
        val current = inProgress
        if (current != null && current != source) waiting.value = source else launch(source)
    }

    fun confirm() {
        waiting.value?.let(::launch)
        waiting.value = null
    }

    fun cancel() {
        waiting.value = null
    }

    private fun launch(source: PuzzleSource) = navigator.open(Route.Game(source))
}
