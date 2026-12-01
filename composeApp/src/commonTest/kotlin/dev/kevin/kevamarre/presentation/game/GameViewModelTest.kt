package dev.kevin.kevamarre.presentation.game

import dev.kevin.kevamarre.domain.level.Levels
import dev.kevin.kevamarre.domain.model.Board
import dev.kevin.kevamarre.domain.model.LevelRecord
import dev.kevin.kevamarre.domain.model.Move
import dev.kevin.kevamarre.domain.model.Progress
import dev.kevin.kevamarre.domain.model.PuzzleSource
import dev.kevin.kevamarre.domain.model.SavedPuzzle
import dev.kevin.kevamarre.domain.rules.Rules
import dev.kevin.kevamarre.domain.solver.Solver
import dev.kevin.kevamarre.domain.touch.BoardHit
import dev.kevin.kevamarre.domain.touch.Grab
import dev.kevin.kevamarre.domain.touch.Refusal
import dev.kevin.kevamarre.domain.usecase.LoadLevelUseCase
import dev.kevin.kevamarre.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevamarre.domain.usecase.RecordWinUseCase
import dev.kevin.kevamarre.domain.usecase.ResumePuzzleUseCase
import dev.kevin.kevamarre.domain.usecase.SaveCurrentPuzzleUseCase
import dev.kevin.kevamarre.domain.usecase.StartPuzzleUseCase
import dev.kevin.kevamarre.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kevamarre.domain.usecase.UseHintUseCase
import dev.kevin.kevamarre.presentation.AppConfig
import dev.kevin.kevamarre.presentation.FakeProgressRepository
import dev.kevin.kevamarre.presentation.RecordingHaptics
import dev.kevin.kevamarre.presentation.RecordingSounds
import dev.kevin.kevamarre.presentation.feedback.Sounds
import dev.kevin.kevamarre.presentation.feedbackFor
import dev.kevin.kevamarre.presentation.navigation.AppNavigator
import dev.kevin.kevamarre.presentation.navigation.Route
import dev.kevin.kevamarre.presentation.pass
import dev.kevin.kevamarre.presentation.withMain
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameViewModelTest {
    private var repo = FakeProgressRepository()
    private val sounds = RecordingSounds()
    private val haptics = RecordingHaptics()
    private val nav = AppNavigator()

    /** Tout est calculé sur le fil du test ; en mode rapide, aucune attente. */
    private fun vm(
        source: PuzzleSource,
        fast: Boolean = true,
    ): GameViewModel {
        nav.open(Route.Game(source))
        val load = LoadLevelUseCase()
        val deps =
            GameDeps(
                observeProgress = ObserveProgressUseCase(repo),
                startPuzzle = StartPuzzleUseCase(load),
                resumePuzzle = ResumePuzzleUseCase(repo, load),
                saveCurrent = SaveCurrentPuzzleUseCase(repo),
                recordWin = RecordWinUseCase(repo),
                useHint = UseHintUseCase(repo),
                updateSettings = UpdateSettingsUseCase(repo),
                feedback = feedbackFor(repo, sounds, haptics),
                navigator = nav,
                config = AppConfig(fast = fast),
                background = Dispatchers.Main,
            )
        return GameViewModel(source, deps)
    }

    private fun level(n: Int) = PuzzleSource.Campaign(n)

    private fun solution(n: Int): List<Move> = assertNotNull(Solver.solve(Rules.start(Levels.get(n)))).moves

    private val GameViewModel.board: Board get() = assertNotNull(state.value.board)

    private fun GameViewModel.play(moves: List<Move>) = moves.forEach { onEvent(GameEvent.MoveRequested(it)) }

    /** Première bitte dont le toucher donne une prise de ce genre. */
    private inline fun <reified G : Grab> GameViewModel.bollardWith(): Int {
        val b = board
        return b.level.bollards.indices
            .first { BoardHit.atBollard(b, it) is G }
    }

    private fun done(count: Int) = (1..count).associateWith { LevelRecord(stars = 3, best = 2) }

    @Test
    fun `le niveau 1 est un tutoriel gagne en un geste`() =
        withMain {
            val vm = vm(level(1))
            val s = vm.state.value
            assertFalse(s.isLoading)
            assertTrue(s.isTutorial)
            assertEquals(RuleCard.CROSS, s.ruleCard)
            assertEquals(1, s.levelNumber)
            assertEquals(0, s.freedCount)
            assertIs<BoardFx.Reset>(s.fx)
            val advised = assertNotNull(s.hint)
            assertEquals(solution(1), listOf(advised))
            assertEquals(Progress.START_HINTS, repo.progress.value.hints)

            vm.onEvent(GameEvent.MoveRequested(advised))
            val win = assertNotNull(vm.state.value.win)
            assertEquals(3, win.summary.stars)
            assertEquals(2, win.summary.next)
            assertFalse(win.isDaily)
            assertFalse(win.isLastLevel)
            assertTrue(win.titleIndex in 0 until GameViewModel.WIN_TITLES)
            assertEquals(vm.state.value.ropeCount, vm.state.value.freedCount)
            assertNull(vm.state.value.hint)
            assertEquals(
                3,
                repo.progress.value.levels[1]
                    ?.stars,
            )
            assertNull(repo.progress.value.current)
            assertTrue(Sounds.VICTORY in sounds.played)
            assertTrue(Sounds.free(0) in sounds.played)

            vm.onEvent(GameEvent.NextClicked)
            assertEquals(Route.Game(level(2)), nav.current)
            assertEquals(2, nav.entries.value.size)
        }

    @Test
    fun `chaque geste est enregistre et s annule`() =
        withMain {
            val vm = vm(level(2))
            val moves = solution(2)
            assertEquals(RuleCard.TOP_FIRST, vm.state.value.ruleCard)
            assertFalse(vm.state.value.isTutorial)
            assertFalse(vm.state.value.canUndo)
            assertEquals(3, vm.starsNow())

            vm.onEvent(GameEvent.MoveRequested(moves[0]))
            val s = vm.state.value
            assertEquals(1, s.moveCount)
            assertEquals(Levels.get(2).par, s.par)
            assertTrue(s.canUndo)
            val fx = assertIs<BoardFx.Played>(s.fx)
            assertEquals(moves[0], fx.move)
            assertEquals(Rules.start(Levels.get(2)), fx.before)
            assertEquals(SavedPuzzle(level(2), listOf(moves[0])), repo.progress.value.current)
            assertEquals(Sounds.MOOR, sounds.played.first())

            vm.onEvent(GameEvent.UndoClicked)
            assertEquals(0, vm.state.value.moveCount)
            assertIs<BoardFx.Reset>(vm.state.value.fx)
            assertNull(repo.progress.value.current)
            vm.onEvent(GameEvent.UndoClicked)
            assertEquals(0, vm.state.value.moveCount)

            vm.play(moves)
            assertEquals(3, assertNotNull(vm.state.value.win).summary.stars)
            vm.onEvent(GameEvent.MoveRequested(moves[0]))
            assertEquals(moves.size, vm.state.value.moveCount)
        }

    @Test
    fun `recommencer remet le quai a zero - meme apres la victoire`() =
        withMain {
            val vm = vm(level(2))
            val moves = solution(2)
            vm.onEvent(GameEvent.MoveRequested(moves[0]))
            vm.onEvent(GameEvent.RestartClicked)
            assertEquals(0, vm.state.value.moveCount)
            assertEquals(Rules.start(Levels.get(2)), vm.board)
            assertNull(repo.progress.value.current)
            vm.play(moves)
            assertNotNull(vm.state.value.win)
            vm.onEvent(GameEvent.ReplayClicked)
            assertNull(vm.state.value.win)
            assertEquals(0, vm.state.value.moveCount)
            vm.play(moves)
            assertNotNull(vm.state.value.win)
        }

    @Test
    fun `une partie enregistree reprend la ou elle s est arretee`() =
        withMain {
            val first = solution(2).first()
            repo = FakeProgressRepository(Progress(current = SavedPuzzle(level(2), listOf(first))))
            val vm = vm(level(2))
            assertEquals(1, vm.state.value.moveCount)
            assertTrue(vm.state.value.canUndo)
            assertEquals(assertNotNull(Rules.apply(Rules.start(Levels.get(2)), first)).board, vm.board)
        }

    @Test
    fun `une sauvegarde incoherente est oubliee et le niveau repart de zero`() =
        withMain {
            repo = FakeProgressRepository(Progress(current = SavedPuzzle(level(2), listOf(Move.Shift(0, 0, 0)))))
            val vm = vm(level(2))
            assertEquals(0, vm.state.value.moveCount)
            assertNull(repo.progress.value.current)
            assertEquals(Rules.start(Levels.get(2)), vm.board)
        }

    @Test
    fun `un niveau inconnu ramene a l accueil`() =
        withMain {
            val vm = vm(level(Levels.COUNT + 1))
            assertTrue(vm.state.value.isLoading)
            assertEquals(Route.Home, nav.current)
            assertEquals(0, vm.starsNow())
            assertTrue(vm.pinnedBy(0).isEmpty())
        }

    @Test
    fun `on joue aussi sans glisser - un toucher choisit le bout puis la bitte`() =
        withMain {
            val vm = vm(level(2))
            val move = assertIs<Move.Shift>(solution(2).first())
            val from = vm.board.end(move.rope, move.end)

            vm.onEvent(GameEvent.BollardTapped(vm.bollardWith<Grab.Free>()))
            assertEquals(
                ToastKind.SELECT_FIRST,
                vm.state.value.toast
                    ?.kind,
            )
            assertEquals(0, vm.state.value.moveCount)

            vm.onEvent(GameEvent.BollardTapped(from))
            assertEquals(Selection(move.rope, move.end), vm.state.value.selection)
            assertNull(vm.state.value.toast)
            assertEquals(Sounds.GRAB, sounds.played.last())
            vm.onEvent(GameEvent.BollardTapped(from))
            assertNull(vm.state.value.selection)

            vm.onEvent(GameEvent.BollardTapped(from))
            vm.onEvent(GameEvent.BollardTapped(move.to))
            assertEquals(1, vm.state.value.moveCount)
            assertNull(vm.state.value.selection)
            assertEquals(move, assertIs<BoardFx.Played>(vm.state.value.fx).move)
        }

    @Test
    fun `un cordage coince dit lesquels le genent`() =
        withMain {
            val vm = vm(level(2))
            val bollard = vm.bollardWith<Grab.Pinned>()
            val rope = assertNotNull(vm.board.endAt(bollard)).first
            assertTrue(vm.pinnedBy(rope).isNotEmpty())

            vm.onEvent(GameEvent.BollardTapped(bollard))
            assertEquals(
                ToastKind.PINNED,
                vm.state.value.toast
                    ?.kind,
            )
            val fx = assertIs<BoardFx.Refused>(vm.state.value.fx)
            assertEquals(vm.pinnedBy(rope), fx.ropes)
            assertEquals(Sounds.REFUSE, sounds.played.last())
            assertEquals("thud", haptics.calls.last())
            assertEquals(0, vm.state.value.moveCount)

            val before = assertNotNull(vm.state.value.toast).id
            vm.onEvent(GameEvent.GrabRefused(Grab.Pinned(rope, vm.pinnedBy(rope))))
            assertTrue(assertNotNull(vm.state.value.toast).id > before)
            vm.onEvent(GameEvent.GrabRefused(Grab.Water))
            assertEquals(
                ToastKind.PINNED,
                vm.state.value.toast
                    ?.kind,
            )
        }

    @Test
    fun `un bout rouille ne bouge pas et l explique`() =
        withMain {
            val vm = vm(level(GameViewModel.RUST_FIRST))
            assertEquals(RuleCard.RUST, vm.state.value.ruleCard)
            val bollard = vm.bollardWith<Grab.Locked>()
            vm.onEvent(GameEvent.BollardTapped(bollard))
            assertEquals(
                ToastKind.LOCKED,
                vm.state.value.toast
                    ?.kind,
            )
            assertEquals(bollard, assertIs<BoardFx.Refused>(vm.state.value.fx).bollard)
            assertNull(vm.state.value.selection)
        }

    @Test
    fun `une bitte enchainee montre le cordage qui l ouvre`() =
        withMain {
            val vm = vm(level(GameViewModel.CHAIN_FIRST))
            assertEquals(RuleCard.CHAIN, vm.state.value.ruleCard)
            val bollard = vm.bollardWith<Grab.Chained>()
            val key =
                vm.board.level.chains
                    .getValue(bollard)
            vm.onEvent(GameEvent.BollardTapped(bollard))
            assertEquals(
                ToastKind.CHAINED,
                vm.state.value.toast
                    ?.kind,
            )
            assertEquals(BoardFx.Refused(assertNotNull(vm.state.value.fx).id, listOf(key), bollard), vm.state.value.fx)

            vm.onEvent(GameEvent.DropRefused(bollard, Refusal.CHAINED))
            assertEquals(
                ToastKind.CHAINED,
                vm.state.value.toast
                    ?.kind,
            )
            vm.onEvent(GameEvent.DropRefused(0, Refusal.OCCUPIED))
            assertEquals(
                ToastKind.OCCUPIED,
                vm.state.value.toast
                    ?.kind,
            )
            assertEquals(0, assertIs<BoardFx.Refused>(vm.state.value.fx).bollard)

            // Avec un bout en main, la bitte enchaînée refuse aussi le toucher simple.
            val grabbable = vm.bollardWith<Grab.End>()
            vm.onEvent(GameEvent.BollardTapped(grabbable))
            vm.onEvent(GameEvent.BollardTapped(bollard))
            assertEquals(
                ToastKind.CHAINED,
                vm.state.value.toast
                    ?.kind,
            )
            assertEquals(0, vm.state.value.moveCount)
            assertTrue(Sounds.CHAIN !in sounds.played)
        }

    @Test
    fun `liberer le cordage cle ouvre la chaine`() =
        withMain {
            val vm = vm(level(GameViewModel.CHAIN_FIRST))
            vm.play(solution(GameViewModel.CHAIN_FIRST))
            assertNotNull(vm.state.value.win)
            assertTrue(Sounds.CHAIN in sounds.played)
        }

    @Test
    fun `un geste interdit est refuse sans compter`() =
        withMain {
            val vm = vm(level(2))
            vm.onEvent(GameEvent.MoveRequested(Move.Shift(0, 0, 1)))
            assertEquals(0, vm.state.value.moveCount)
            assertEquals(
                ToastKind.OCCUPIED,
                vm.state.value.toast
                    ?.kind,
            )
            assertEquals(1, assertIs<BoardFx.Refused>(vm.state.value.fx).bollard)
            assertNull(repo.progress.value.current)
        }

    @Test
    fun `le cabestan tourne d un cran au toucher`() =
        withMain {
            val vm = vm(level(GameViewModel.CAPSTAN_FIRST))
            assertEquals(RuleCard.CAPSTAN, vm.state.value.ruleCard)
            assertEquals(listOf<Move>(Move.Turn(0, 1)), solution(GameViewModel.CAPSTAN_FIRST))
            vm.onEvent(GameEvent.HubTapped(0))
            assertNotNull(vm.state.value.win)
            assertEquals(Sounds.TURN, sounds.played.first())
        }

    @Test
    fun `un indice coute un indice et montre le geste`() =
        withMain {
            val vm = vm(level(2))
            assertEquals(3, vm.state.value.hints)
            vm.onEvent(GameEvent.HintClicked)
            assertEquals(solution(2).first(), vm.state.value.hint)
            assertFalse(vm.state.value.isHintLoading)
            assertEquals(2, vm.state.value.hints)
            vm.onEvent(GameEvent.HintClicked)
            assertEquals(2, repo.progress.value.hints)

            vm.onEvent(GameEvent.MoveRequested(solution(2).first()))
            assertNull(vm.state.value.hint)
        }

    @Test
    fun `sans indice le bouton l explique`() =
        withMain {
            repo = FakeProgressRepository(Progress(hints = 0))
            val vm = vm(level(2))
            vm.onEvent(GameEvent.HintClicked)
            assertNull(vm.state.value.hint)
            assertEquals(
                ToastKind.NO_HINT,
                vm.state.value.toast
                    ?.kind,
            )
            assertEquals(Sounds.REFUSE, sounds.played.last())
        }

    @Test
    fun `la pause bloque le quai et mene partout`() =
        withMain {
            val vm = vm(level(2))
            vm.onEvent(GameEvent.PauseClicked)
            assertTrue(vm.state.value.isPaused)
            vm.onEvent(GameEvent.MoveRequested(solution(2).first()))
            assertEquals(0, vm.state.value.moveCount)
            vm.onEvent(GameEvent.ResumeClicked)
            assertFalse(vm.state.value.isPaused)
            vm.onEvent(GameEvent.BackPressed)
            assertTrue(vm.state.value.isPaused)
            vm.onEvent(GameEvent.BackPressed)
            assertFalse(vm.state.value.isPaused)

            vm.onEvent(GameEvent.SettingsClicked)
            assertEquals(Route.Settings, nav.current)
            assertEquals(3, nav.entries.value.size)
            vm.onEvent(GameEvent.LevelsClicked)
            assertEquals(listOf(Route.Home, Route.Levels), nav.entries.value.map { it.route })
            vm.onEvent(GameEvent.HomeClicked)
            assertEquals(Route.Home, nav.current)
        }

    @Test
    fun `apres la victoire le retour ramene a l accueil`() =
        withMain {
            val vm = vm(level(2))
            vm.play(solution(2))
            vm.onEvent(GameEvent.BackPressed)
            assertFalse(vm.state.value.isPaused)
            assertEquals(Route.Home, nav.current)
        }

    @Test
    fun `le mode nuit bascule depuis la partie`() =
        withMain {
            val vm = vm(level(2))
            assertFalse(vm.state.value.night)
            vm.onEvent(GameEvent.NightToggled)
            assertTrue(vm.state.value.night)
            assertTrue(repo.progress.value.settings.night)
            vm.onEvent(GameEvent.EndGrabbed)
            assertEquals(Sounds.GRAB, sounds.played.last())
        }

    @Test
    fun `le dixieme niveau ouvre un coffre`() =
        withMain {
            repo = FakeProgressRepository(Progress(levels = done(9)))
            val vm = vm(level(10))
            vm.play(solution(10))
            val chest = assertNotNull(assertNotNull(vm.state.value.win).summary.chest)
            assertEquals(1, chest.number)
            assertEquals(1, repo.progress.value.chests)
            assertEquals(Progress.START_HINTS + chest.hints, vm.state.value.hints)
        }

    @Test
    fun `le dernier niveau termine la campagne`() =
        withMain {
            repo = FakeProgressRepository(Progress(levels = done(Levels.COUNT - 1)))
            val vm = vm(level(Levels.COUNT))
            vm.play(solution(Levels.COUNT))
            val win = assertNotNull(vm.state.value.win)
            assertTrue(win.isLastLevel)
            vm.onEvent(GameEvent.NextClicked)
            assertEquals(Route.Home, nav.current)
        }

    @Test
    fun `le quai du jour compte pour la serie`() =
        withMain {
            val day = 20_000L
            val source = PuzzleSource.Daily(day)
            val vm = vm(source)
            assertNull(vm.state.value.levelNumber)
            assertNull(vm.state.value.ruleCard)
            vm.play(assertNotNull(Solver.solve(vm.board)).moves)
            val win = assertNotNull(vm.state.value.win)
            assertTrue(win.isDaily)
            assertFalse(win.isLastLevel)
            assertEquals(1, win.summary.streak)
            assertEquals(day, repo.progress.value.daily.lastDay)
            assertEquals(Progress.START_HINTS + win.summary.hintsEarned, repo.progress.value.hints)
            vm.onEvent(GameEvent.NextClicked)
            assertEquals(Route.Home, nav.current)
        }

    @Test
    fun `hors mode rapide la victoire se deroule un element toutes les 300 ms`() =
        withMain { clock ->
            val vm = vm(level(2), fast = false)
            vm.play(solution(2))
            assertNull(vm.state.value.win)
            assertTrue(Sounds.free(0) !in sounds.played)
            clock.pass(800)
            assertNotNull(vm.state.value.win)
            assertEquals(Sounds.VICTORY, sounds.played.last())
            assertEquals(3, sounds.played.count { it.startsWith("libere_") })
            clock.pass(GameViewModel.STEP_MS)
            assertEquals(Sounds.star(0), sounds.played.last())
            clock.pass(GameViewModel.STEP_MS)
            assertEquals(Sounds.star(1), sounds.played.last())
            clock.pass(GameViewModel.STEP_MS)
            assertEquals(Sounds.star(2), sounds.played.last())
        }

    @Test
    fun `apres un moment sans geste le bouton d indice se signale`() =
        withMain { clock ->
            val vm = vm(level(2), fast = false)
            clock.pass(11_000)
            assertFalse(vm.state.value.isHintNudged)
            clock.pass(1_500)
            assertTrue(vm.state.value.isHintNudged)
            vm.onEvent(GameEvent.MoveRequested(solution(2).first()))
            assertFalse(vm.state.value.isHintNudged)
            clock.pass(12_500)
            assertTrue(vm.state.value.isHintNudged)
            vm.onEvent(GameEvent.HintClicked)
            assertFalse(vm.state.value.isHintNudged)
        }
}
