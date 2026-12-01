package dev.kevin.kevamarre

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevamarre.di.appModules
import dev.kevin.kevamarre.domain.model.Move
import dev.kevin.kevamarre.domain.model.Progress
import dev.kevin.kevamarre.domain.repository.ProgressRepository
import dev.kevin.kevamarre.domain.session.Session
import dev.kevin.kevamarre.domain.solver.Solver
import dev.kevin.kevamarre.presentation.AppConfig
import dev.kevin.kevamarre.presentation.navigation.AppNavigator
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import kotlin.time.Duration.Companion.minutes

/** Écran d'un téléphone courant, en dp (densité 1 : un pixel de test vaut un dp). */
val PHONE = Size(412f, 915f)

private const val TIMEOUT = 20_000L
private const val MAX_MOVES = 60

/** Démarre le jeu complet en mode rapide, sauvegarde en mémoire, sans son. */
fun startTestGame(progress: Progress? = null) {
    stopKoin()
    startKoin {
        modules(
            appModules(
                PlatformServices(MemoryStore(), NoHaptics, NoSounds, edgeSwipeBack = false),
                AppConfig(fast = true, version = "test"),
            ),
        )
    }
    if (progress != null) repo().update { progress }
}

fun repo(): ProgressRepository = GlobalContext.get().get()

fun navigator(): AppNavigator = GlobalContext.get().get()

/** Lance un test d'interface sur un écran de téléphone. */
@OptIn(ExperimentalTestApi::class)
fun phoneTest(block: SkikoComposeUiTest.() -> Unit) =
    runSkikoComposeUiTest(size = PHONE, testTimeout = 5.minutes) {
        setContent { TestHost { App() } }
        block()
    }

/** Cycle de vie « au premier plan » : la fenêtre de bureau le fournit, pas l'hôte de test. */
private class ResumedOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    init {
        registry.currentState = Lifecycle.State.RESUMED
    }
}

@Composable
fun TestHost(content: @Composable () -> Unit) {
    val owner = remember { ResumedOwner() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner, content = content)
}

@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.exists(tag: String): Boolean = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.waitTag(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { exists(tag) }

@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.waitGone(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { !exists(tag) }

/** Attend une condition qui dépend d'un calcul en arrière-plan. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.waitFor(condition: () -> Boolean) = waitUntil(timeoutMillis = TIMEOUT, condition = condition)

/** Appuie sur un bouton, puis attend l'écran ou l'élément [then]. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.click(
    tag: String,
    then: String? = null,
) {
    waitTag(tag)
    onNodeWithTag(tag).performClick()
    if (then != null) waitTag(then)
}

/** Toucher simple d'une bitte ou d'un moyeu (le même chemin que le lecteur d'écran). */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.touch(tag: String) {
    onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
    waitForIdle()
}

/** Joue un geste au doigt : toucher le bout puis la bitte, ou toucher le moyeu (un cran). */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.play(
    session: Session,
    move: Move,
): Session {
    val played =
        when (move) {
            is Move.Shift -> {
                touch("bitte-${session.board.end(move.rope, move.end)}")
                touch("bitte-${move.to}")
                move
            }
            is Move.Turn -> {
                touch("cabestan-${move.capstan}")
                Move.Turn(move.capstan, 1)
            }
        }
    return checkNotNull(session.play(played)) { "Geste refusé par les règles : $played" }.first
}

/** Résout le quai affiché en suivant le solveur, jusqu'à l'écran de victoire. Rend le nombre de gestes. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.solve(start: Session): Int {
    waitTag("quai")
    var session = start
    var moves = 0
    while (!session.isWon && moves++ < MAX_MOVES) {
        val next = checkNotNull(Solver.solve(session.board)) { "Quai sans solution" }.moves.first()
        session = play(session, next)
    }
    check(session.isWon) { "Quai non résolu en $MAX_MOVES gestes" }
    waitTag("victoire")
    return moves
}
