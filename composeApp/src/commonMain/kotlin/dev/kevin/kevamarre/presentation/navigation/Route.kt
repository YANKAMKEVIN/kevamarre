package dev.kevin.kevamarre.presentation.navigation

import dev.kevin.kevamarre.domain.model.PuzzleSource

/** Les écrans du jeu. */
sealed interface Route {
    data object Home : Route

    /** La carte des quais : tous les niveaux, pour rejouer. */
    data object Levels : Route

    /** L'album des pavillons gagnés dans les coffres. */
    data object Album : Route

    data object Settings : Route

    data class Game(
        val source: PuzzleSource,
    ) : Route
}

/** Une entrée de la pile : un écran et son identifiant unique (durée de vie de ses ViewModels). */
data class Entry(
    val id: Long,
    val route: Route,
)
