package dev.kevin.kevamarre.android

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.kevin.kevamarre.domain.level.Levels
import dev.kevin.kevamarre.domain.model.Move
import dev.kevin.kevamarre.domain.model.PuzzleSource
import dev.kevin.kevamarre.domain.repository.ProgressRepository
import dev.kevin.kevamarre.domain.rules.Rules
import dev.kevin.kevamarre.domain.session.Session
import dev.kevin.kevamarre.domain.solver.Solver
import dev.kevin.kevamarre.domain.touch.BoardHit
import dev.kevin.kevamarre.domain.touch.Grab
import dev.kevin.kevamarre.domain.usecase.LoadLevelUseCase
import dev.kevin.kevamarre.presentation.navigation.AppNavigator
import dev.kevin.kevamarre.presentation.navigation.Route
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import java.io.File

/**
 * Parcours complet sur un vrai Android, tout premier lancement : le niveau 1 s'ouvre sans menu et se gagne
 * en un geste, puis geste refusé, retour système (pause), mode nuit, accueil, carte des quais, album,
 * réglages et quai du jour. Captures d'écran à chaque étape (récupérées par la CI).
 */
@RunWith(AndroidJUnit4::class)
class GameJourneyTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Before
    fun launch() {
        context
            .getSharedPreferences(MainActivity.STORE, 0)
            .edit()
            .clear()
            .commit()
        scenario = ActivityScenario.launch(Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_FAST, true))
    }

    @After
    fun close() = scenario.close()

    private fun progress() =
        GlobalContext
            .get()
            .get<ProgressRepository>()
            .progress.value

    private fun ComposeTestRule.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeTestRule.waitTag(tag: String) = waitUntil(TIMEOUT) { exists(tag) }

    private fun ComposeTestRule.click(
        tag: String,
        then: String? = null,
    ) {
        waitTag(tag)
        onNodeWithTag(tag).performClick()
        if (then != null) waitTag(then)
    }

    private fun ComposeTestRule.touch(tag: String) {
        onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
    }

    /** Résout le quai affiché au doigt, en suivant le solveur, jusqu'à l'écran de victoire. */
    private fun ComposeTestRule.solve(start: Session) {
        waitTag("quai")
        var session = start
        var moves = 0
        while (!session.isWon && moves++ < MAX_MOVES) {
            val move = checkNotNull(Solver.solve(session.board)).moves.first()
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
            session = checkNotNull(session.play(played)).first
        }
        waitTag("victoire")
    }

    private fun campaign(n: Int) = Session.start(PuzzleSource.Campaign(n), Levels.get(n))

    private fun capture(name: String) {
        rule.waitForIdle()
        val shot: Bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        val dir = File(context.getExternalFilesDir(null), "captures").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
    }

    @Test
    fun duPremierLancementAuQuaiDuJour() {
        // Premier lancement : pas de menu, le niveau 1 est déjà là.
        rule.waitTag("quai")
        assertTrue(!rule.exists("ecran-accueil"))
        capture("01-premier-lancement")
        rule.solve(campaign(1))
        capture("02-victoire")
        assertEquals(3, progress().levels[1]?.stars)
        rule.click("suivant")
        rule.waitUntil(TIMEOUT) { !rule.exists("victoire") && rule.exists("quai") }
        capture("03-niveau-2")

        // Un cordage coincé : le geste est refusé et expliqué.
        val board = Rules.start(Levels.get(2))
        val pinned =
            board.level.bollards.indices
                .first { BoardHit.atBollard(board, it) is Grab.Pinned }
        rule.onNodeWithTag("bitte-$pinned").performSemanticsAction(SemanticsActions.OnClick)
        rule.waitTag("bandeau")
        capture("04-geste-refuse")

        // Retour système : la pause s'ouvre, « Reprendre » la referme.
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitTag("pause-fenetre")
        capture("05-pause")
        rule.click("reprendre")
        rule.waitUntil(TIMEOUT) { !rule.exists("pause-fenetre") }

        rule.solve(campaign(2))
        rule.click("suivant")
        rule.waitUntil(TIMEOUT) { !rule.exists("victoire") && rule.exists("quai") }
        rule.click("nuit")
        rule.waitUntil(TIMEOUT) { progress().settings.night }
        capture("06-niveau-3-de-nuit")
        rule.click("pause", then = "pause-fenetre")
        rule.click("pause-accueil", then = "ecran-accueil")
        capture("07-accueil-de-nuit")

        rule.click("reglages", then = "ecran-reglages")
        capture("08-reglages")
        rule.click("mode-nuit")
        rule.waitUntil(TIMEOUT) { !progress().settings.night }
        rule.click("retour", then = "ecran-accueil")
        capture("09-accueil")
        rule.click("niveaux", then = "ecran-niveaux")
        capture("10-carte-des-quais")
        rule.click("retour", then = "ecran-accueil")
        rule.click("album", then = "ecran-album")
        capture("11-album")
        rule.click("retour", then = "ecran-accueil")

        rule.click("quotidien", then = "quai")
        capture("12-quai-du-jour")
        val route = GlobalContext.get().get<AppNavigator>().current as Route.Game
        rule.solve(Session.start(route.source, checkNotNull(LoadLevelUseCase()(route.source))))
        capture("13-quai-du-jour-gagne")
        assertEquals(1, progress().daily.streak)
        assertNotNull(progress().levels[2])
        rule.click("suivant", then = "ecran-accueil")
        rule.waitTag("serie")
        capture("14-accueil-avec-serie")
    }

    private companion object {
        const val TIMEOUT = 30_000L
        const val MAX_MOVES = 60
        const val PNG_QUALITY = 100
    }
}
