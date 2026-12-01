package dev.kevin.kevamarre.presentation.game

import dev.kevin.kevamarre.domain.model.Board
import dev.kevin.kevamarre.domain.model.Move
import dev.kevin.kevamarre.domain.model.PuzzleSource
import dev.kevin.kevamarre.domain.progress.WinSummary
import dev.kevin.kevamarre.domain.touch.Grab
import dev.kevin.kevamarre.domain.touch.Refusal

/** Effet du dernier geste, à animer par le quai (un identifiant croissant par effet). */
sealed interface BoardFx {
    val id: Long

    /** Un geste joué : le quai anime le passage de [before] à l'état courant, puis les cordages libérés. */
    data class Played(
        override val id: Long,
        val before: Board,
        val move: Move,
        val waves: List<List<Int>>,
    ) : BoardFx

    /** Un geste refusé : les cordages [ropes] clignotent, la bitte [bollard] tremble. */
    data class Refused(
        override val id: Long,
        val ropes: List<Int> = emptyList(),
        val bollard: Int? = null,
    ) : BoardFx

    /** Annulation ou nouveau départ : le quai se recale sans animation de libération. */
    data class Reset(
        override val id: Long,
    ) : BoardFx
}

/** Petits messages qui expliquent un geste refusé (jamais de toucher sans réponse). */
enum class ToastKind { PINNED, LOCKED, CHAINED, OCCUPIED, NO_HINT, SELECT_FIRST, HINT_FAILED }

data class ToastUi(
    val id: Long,
    val kind: ToastKind,
)

/** Règle rappelée en haut du quai quand une idée apparaît. */
enum class RuleCard { CROSS, TOP_FIRST, RUST, CAPSTAN, CHAIN }

/** Bout de cordage choisi par un toucher simple (l'autre façon de jouer, sans glisser). */
data class Selection(
    val rope: Int,
    val end: Int,
)

data class WinUiState(
    val summary: WinSummary,
    /** Numéro du titre de victoire (il change à chaque fois). */
    val titleIndex: Int,
    val isDaily: Boolean,
    val isLastLevel: Boolean,
)

data class GameUiState(
    val source: PuzzleSource,
    val isLoading: Boolean = true,
    val board: Board? = null,
    val moveCount: Int = 0,
    val par: Int = 0,
    val hints: Int = 0,
    val canUndo: Boolean = false,
    val selection: Selection? = null,
    /** Geste conseillé, montré sur le quai (main fantôme). */
    val hint: Move? = null,
    val isHintLoading: Boolean = false,
    /** Niveau 1 : le conseil est gratuit et permanent, le reste du quai est assombri. */
    val isTutorial: Boolean = false,
    val ruleCard: RuleCard? = null,
    val night: Boolean = false,
    val fx: BoardFx? = null,
    val toast: ToastUi? = null,
    val win: WinUiState? = null,
    val isPaused: Boolean = false,
    /** Le bouton d'indice se signale après un moment sans geste. */
    val isHintNudged: Boolean = false,
    val fast: Boolean = false,
) {
    val levelNumber: Int? get() = (source as? PuzzleSource.Campaign)?.number

    val ropeCount: Int get() = board?.level?.ropeCount ?: 0

    val freedCount: Int get() = board?.let { it.level.ropeCount - it.remaining } ?: 0
}

sealed interface GameEvent {
    /** Le doigt vient de saisir un bout (son et vibration immédiats). */
    data object EndGrabbed : GameEvent

    data class MoveRequested(
        val move: Move,
    ) : GameEvent

    /** Le doigt s'est posé sur quelque chose qui ne se déplace pas. */
    data class GrabRefused(
        val grab: Grab,
    ) : GameEvent

    /** Le bout a été lâché sur une bitte qui le refuse. */
    data class DropRefused(
        val bollard: Int,
        val refusal: Refusal,
    ) : GameEvent

    /** Toucher simple d'une bitte (sélection puis destination). */
    data class BollardTapped(
        val bollard: Int,
    ) : GameEvent

    data class HubTapped(
        val capstan: Int,
    ) : GameEvent

    data object UndoClicked : GameEvent

    data object RestartClicked : GameEvent

    data object HintClicked : GameEvent

    data object NightToggled : GameEvent

    data object PauseClicked : GameEvent

    data object ResumeClicked : GameEvent

    data object HomeClicked : GameEvent

    data object LevelsClicked : GameEvent

    data object SettingsClicked : GameEvent

    data object NextClicked : GameEvent

    data object ReplayClicked : GameEvent

    data object BackPressed : GameEvent
}
