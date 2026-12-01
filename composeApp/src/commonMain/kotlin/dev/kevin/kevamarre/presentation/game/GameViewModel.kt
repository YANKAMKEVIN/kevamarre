package dev.kevin.kevamarre.presentation.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevamarre.domain.model.Move
import dev.kevin.kevamarre.domain.model.MoveResult
import dev.kevin.kevamarre.domain.model.PuzzleSource
import dev.kevin.kevamarre.domain.progress.Progression
import dev.kevin.kevamarre.domain.rules.Rules
import dev.kevin.kevamarre.domain.session.Session
import dev.kevin.kevamarre.domain.touch.BoardHit
import dev.kevin.kevamarre.domain.touch.Grab
import dev.kevin.kevamarre.domain.touch.Refusal
import dev.kevin.kevamarre.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevamarre.domain.usecase.RecordWinUseCase
import dev.kevin.kevamarre.domain.usecase.ResumePuzzleUseCase
import dev.kevin.kevamarre.domain.usecase.SaveCurrentPuzzleUseCase
import dev.kevin.kevamarre.domain.usecase.StartPuzzleUseCase
import dev.kevin.kevamarre.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kevamarre.domain.usecase.UseHintUseCase
import dev.kevin.kevamarre.presentation.AppConfig
import dev.kevin.kevamarre.presentation.feedback.GameFeedback
import dev.kevin.kevamarre.presentation.navigation.AppNavigator
import dev.kevin.kevamarre.presentation.navigation.Route
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Ce dont une partie a besoin (regroupé pour l'injection : la liste est longue, mais c'est son rôle). */
@Suppress("LongParameterList")
class GameDeps(
    val observeProgress: ObserveProgressUseCase,
    val startPuzzle: StartPuzzleUseCase,
    val resumePuzzle: ResumePuzzleUseCase,
    val saveCurrent: SaveCurrentPuzzleUseCase,
    val recordWin: RecordWinUseCase,
    val useHint: UseHintUseCase,
    val updateSettings: UpdateSettingsUseCase,
    val feedback: GameFeedback,
    val navigator: AppNavigator,
    val config: AppConfig,
    /** Fil de calcul (solveur, génération du quai du jour). */
    val background: CoroutineDispatcher,
)

/**
 * Une partie : charge (ou reprend) le casse-tête, joue les gestes, explique les refus, donne les indices,
 * enregistre à chaque geste et célèbre la victoire.
 */
class GameViewModel(
    private val source: PuzzleSource,
    private val deps: GameDeps,
) : ViewModel() {
    private val fast = deps.config.fast
    private val ui = MutableStateFlow(GameUiState(source = source, fast = fast, night = settingsNight()))
    private var session: Session? = null
    private var nextId = 1L
    private var freedSounds = 0
    private var idleJob: Job? = null

    val state: StateFlow<GameUiState> = ui.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded =
                if (source is PuzzleSource.Campaign) load() else withContext(deps.background) { load() }
            if (loaded == null) {
                deps.navigator.home()
                return@launch
            }
            session = loaded
            publish(BoardFx.Reset(nextId++))
            ui.update { it.copy(isLoading = false, ruleCard = ruleCard()) }
            if (isTutorial()) showFreeHint()
            armIdle()
        }
        viewModelScope.launch {
            deps.observeProgress().collect { p -> ui.update { it.copy(hints = p.hints, night = p.settings.night) } }
        }
    }

    private fun load(): Session? = deps.resumePuzzle(source) ?: deps.startPuzzle(source)

    private fun settingsNight() =
        deps
            .observeProgress()
            .value.settings.night

    private fun isTutorial(): Boolean =
        source == PuzzleSource.Campaign(1) && (
            deps
                .observeProgress()
                .value.levels[1]
                ?.stars ?: 0
        ) == 0

    private fun ruleCard(): RuleCard? =
        when ((source as? PuzzleSource.Campaign)?.number) {
            1 -> RuleCard.CROSS
            2, 3 -> RuleCard.TOP_FIRST
            RUST_FIRST, RUST_FIRST + 1 -> RuleCard.RUST
            CAPSTAN_FIRST, CAPSTAN_FIRST + 1 -> RuleCard.CAPSTAN
            CHAIN_FIRST, CHAIN_FIRST + 1 -> RuleCard.CHAIN
            else -> null
        }

    fun onEvent(event: GameEvent) {
        when (event) {
            GameEvent.EndGrabbed -> deps.feedback.grab()
            is GameEvent.MoveRequested -> play(event.move)
            is GameEvent.GrabRefused -> refuseGrab(event.grab)
            is GameEvent.DropRefused -> refuseDrop(event.bollard, event.refusal)
            is GameEvent.BollardTapped -> tapBollard(event.bollard)
            is GameEvent.HubTapped -> play(Move.Turn(event.capstan, 1))
            GameEvent.UndoClicked -> undo()
            GameEvent.RestartClicked, GameEvent.ReplayClicked -> restart()
            GameEvent.HintClicked -> hint()
            GameEvent.NightToggled -> deps.updateSettings { it.copy(night = !it.night) }
            else -> onMenuEvent(event)
        }
    }

    /** Pause et chemins de sortie de la partie. */
    private fun onMenuEvent(event: GameEvent) {
        when (event) {
            GameEvent.PauseClicked, GameEvent.BackPressed -> togglePause()
            GameEvent.ResumeClicked -> ui.update { it.copy(isPaused = false) }
            GameEvent.HomeClicked -> deps.navigator.home()
            GameEvent.LevelsClicked -> deps.navigator.home(Route.Levels)
            GameEvent.SettingsClicked -> deps.navigator.open(Route.Settings)
            GameEvent.NextClicked -> next()
            else -> Unit
        }
    }

    private fun togglePause() {
        if (ui.value.win != null) deps.navigator.home() else ui.update { it.copy(isPaused = !it.isPaused) }
    }

    private fun play(move: Move) {
        val s = session ?: return
        if (ui.value.win != null || ui.value.isPaused) return
        val played = s.play(move)
        if (played == null) {
            refuse(ToastKind.OCCUPIED, bollard = (move as? Move.Shift)?.to)
            return
        }
        session = played.first
        sounds(move, played.second, s)
        publish(BoardFx.Played(nextId++, s.board, move, played.second.waves))
        if (played.first.isWon) win(played.first) else afterMove()
    }

    private fun afterMove() {
        deps.saveCurrent(session)
        if (isTutorial()) showFreeHint()
        armIdle()
    }

    private fun sounds(
        move: Move,
        result: MoveResult,
        before: Session,
    ) {
        if (move is Move.Turn) deps.feedback.turn() else deps.feedback.moor()
        val freed = result.freed
        if (freed.isEmpty()) return
        val opensChain =
            before.level.chains.values
                .any { it in freed }
        viewModelScope.launch {
            freed.forEachIndexed { i, _ ->
                if (!fast) delay(if (i == 0) FREE_DELAY_MS else FREE_STAGGER_MS)
                deps.feedback.free(freedSounds++)
            }
            if (opensChain) deps.feedback.chain()
        }
    }

    private fun win(won: Session) {
        idleJob?.cancel()
        val summary = deps.recordWin(won)
        val number = (source as? PuzzleSource.Campaign)?.number
        val win =
            WinUiState(
                summary = summary,
                titleIndex = ((number ?: (source as PuzzleSource.Daily).day.toInt()) + won.moveCount) % WIN_TITLES,
                isDaily = source is PuzzleSource.Daily,
                isLastLevel = number != null && summary.next == null,
            )
        viewModelScope.launch {
            if (!fast) delay(WIN_DELAY_MS)
            deps.feedback.victory()
            ui.update { it.copy(win = win, hint = null, selection = null, toast = null, isHintNudged = false) }
            if (fast) return@launch
            delay(STEP_MS)
            repeat(summary.stars) {
                deps.feedback.star(it)
                delay(STEP_MS)
            }
            if (summary.chest != null) {
                delay((CHEST_STEP - summary.stars) * STEP_MS)
                deps.feedback.chest()
            }
        }
    }

    private fun refuseGrab(grab: Grab) {
        when (grab) {
            is Grab.Pinned -> refuse(ToastKind.PINNED, ropes = grab.by)
            is Grab.Locked -> refuse(ToastKind.LOCKED, bollard = session?.board?.end(grab.rope, grab.end))
            is Grab.Chained -> refuse(ToastKind.CHAINED, ropes = listOf(grab.key), bollard = grab.bollard)
            else -> Unit
        }
    }

    private fun refuseDrop(
        bollard: Int,
        refusal: Refusal,
    ) {
        val key = session?.level?.chains?.get(bollard)
        if (refusal == Refusal.CHAINED && key != null) {
            refuse(ToastKind.CHAINED, ropes = listOf(key), bollard = bollard)
        } else {
            refuse(ToastKind.OCCUPIED, bollard = bollard)
        }
    }

    private fun refuse(
        kind: ToastKind,
        ropes: List<Int> = emptyList(),
        bollard: Int? = null,
    ) {
        deps.feedback.refuse()
        ui.update { it.copy(fx = BoardFx.Refused(nextId++, ropes, bollard), toast = ToastUi(nextId++, kind), selection = null) }
        armIdle()
    }

    /** Jouer sans glisser : toucher un bout le choisit, toucher une bitte libre l'y amarre. */
    private fun tapBollard(bollard: Int) {
        val board = session?.board ?: return
        if (ui.value.win != null) return
        val selection = ui.value.selection
        val grab = BoardHit.atBollard(board, bollard)
        when {
            grab is Grab.End -> {
                deps.feedback.grab()
                val picked = Selection(grab.rope, grab.end)
                ui.update { it.copy(selection = picked.takeIf { p -> p != selection }, toast = null) }
            }
            selection != null && Rules.canMoor(board, bollard) -> play(Move.Shift(selection.rope, selection.end, bollard))
            grab is Grab.Hub -> play(Move.Turn(grab.capstan, 1))
            grab is Grab.Free -> {
                deps.feedback.ui()
                ui.update { it.copy(toast = ToastUi(nextId++, ToastKind.SELECT_FIRST)) }
            }
            else -> refuseGrab(grab)
        }
    }

    private fun undo() {
        val s = session ?: return
        if (!s.canUndo) return
        session = s.undo()
        publish(BoardFx.Reset(nextId++))
        afterMove()
    }

    private fun restart() {
        val s = session ?: return
        session = s.restart()
        freedSounds = 0
        ui.update { it.copy(win = null, isPaused = false) }
        publish(BoardFx.Reset(nextId++))
        afterMove()
    }

    private fun hint() {
        val s = session ?: return
        if (ui.value.win != null || ui.value.isHintLoading) return
        if (ui.value.hint != null) return
        if (ui.value.hints <= 0) {
            deps.feedback.refuse()
            ui.update { it.copy(toast = ToastUi(nextId++, ToastKind.NO_HINT)) }
            return
        }
        ui.update { it.copy(isHintLoading = true, isHintNudged = false) }
        viewModelScope.launch {
            val move = withContext(deps.background) { deps.useHint(s) }
            val stillCurrent = session === s
            ui.update {
                it.copy(
                    isHintLoading = false,
                    hint = move.takeIf { stillCurrent },
                    selection = null,
                    toast = if (move == null) ToastUi(nextId++, ToastKind.HINT_FAILED) else it.toast,
                )
            }
        }
    }

    private fun showFreeHint() {
        val s = session ?: return
        viewModelScope.launch {
            val move = withContext(deps.background) { deps.useHint(s, free = true) }
            if (session === s) ui.update { it.copy(hint = move, isTutorial = true) }
        }
    }

    private fun next() {
        val next =
            ui.value.win
                ?.summary
                ?.next
        if (next != null) deps.navigator.replace(Route.Game(PuzzleSource.Campaign(next))) else deps.navigator.home()
    }

    /** Recopie la partie dans l'état d'écran, avec l'effet à animer. */
    private fun publish(fx: BoardFx) {
        val s = session ?: return
        ui.update {
            it.copy(
                board = s.board,
                moveCount = s.moveCount,
                par = s.level.par,
                canUndo = s.canUndo,
                selection = null,
                hint = null,
                toast = null,
                fx = fx,
                isTutorial = isTutorial(),
                isHintNudged = false,
            )
        }
    }

    /** Après un moment sans geste, le bouton d'indice se signale de lui-même. */
    private fun armIdle() {
        idleJob?.cancel()
        if (fast || isTutorial()) return
        idleJob =
            viewModelScope.launch {
                delay(IDLE_MS)
                ui.update { it.copy(isHintNudged = it.win == null && it.hint == null) }
            }
    }

    /** Étoiles que vaudrait la partie si elle s'arrêtait maintenant (affichées en cours de jeu). */
    fun starsNow(): Int = session?.let { Progression.stars(it.level.par, it.moveCount) } ?: 0

    /** Cordages qui gênent le cordage [rope] (pour les descriptions d'accessibilité). */
    fun pinnedBy(rope: Int): List<Int> = session?.board?.let { Rules.pinnedBy(it, rope) } ?: emptyList()

    companion object {
        const val WIN_TITLES = 8
        const val RUST_FIRST = 21
        const val CAPSTAN_FIRST = 41
        const val CHAIN_FIRST = 61
        private const val FREE_DELAY_MS = 200L
        private const val FREE_STAGGER_MS = 150L
        private const val WIN_DELAY_MS = 750L

        /** Cadence de la célébration : un élément toutes les 300 ms (l'écran de victoire suit la même). */
        const val STEP_MS = 300L
        private const val CHEST_STEP = 4
        private const val IDLE_MS = 12_000L
    }
}
