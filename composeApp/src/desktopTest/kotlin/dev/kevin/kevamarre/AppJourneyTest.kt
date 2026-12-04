package dev.kevin.kevamarre

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import dev.kevin.kevamarre.domain.level.Levels
import dev.kevin.kevamarre.domain.model.LevelRecord
import dev.kevin.kevamarre.domain.model.Progress
import dev.kevin.kevamarre.domain.model.PuzzleSource
import dev.kevin.kevamarre.domain.rules.Rules
import dev.kevin.kevamarre.domain.session.Session
import dev.kevin.kevamarre.domain.solver.Solver
import dev.kevin.kevamarre.domain.touch.BoardHit
import dev.kevin.kevamarre.domain.touch.Grab
import dev.kevin.kevamarre.domain.usecase.LoadLevelUseCase
import dev.kevin.kevamarre.presentation.navigation.Route
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Parcours de l'interface complète (cible bureau, écran de téléphone) : premier lancement, niveaux joués
 * au doigt jusqu'à la victoire, pause, reprise, carte des quais, album, réglages, quai du jour.
 */
@OptIn(ExperimentalTestApi::class)
class AppJourneyTest {
    @AfterTest
    fun stop() = stopKoin()

    private fun campaign(n: Int) = Session.start(PuzzleSource.Campaign(n), Levels.get(n))

    private fun stars(n: Int) =
        repo()
            .progress.value.levels[n]
            ?.stars

    @Test
    fun `premier lancement - le niveau 1 se joue tout de suite et se gagne en un geste`() {
        startTestGame()
        phoneTest {
            // Aucun écran avant de jouer : ni logo, ni menu.
            waitTag("ecran-partie")
            waitTag("quai")
            assertFalse(exists("ecran-accueil"))
            assertTrue(exists("regle"))
            assertEquals(1, solve(campaign(1)))
            assertTrue(exists("victoire-titre") && exists("victoire-etoiles") && exists("victoire-gestes"))
            assertEquals(3, stars(1))

            click("suivant")
            waitGone("victoire")
            assertEquals(Route.Game(PuzzleSource.Campaign(2)), navigator().current)
        }
    }

    @Test
    fun `un geste qui ne prend pas est toujours explique`() {
        startTestGame(Progress(levels = mapOf(1 to LevelRecord(3, 1))))
        phoneTest {
            click("jouer", then = "quai")
            val board = Rules.start(Levels.get(2))
            val pinned =
                board.level.bollards.indices
                    .first { BoardHit.atBollard(board, it) is Grab.Pinned }
            assertFalse(exists("bandeau"))
            // Horloge à la main : le bandeau s'efface de lui-même après quelques instants.
            mainClock.autoAdvance = false
            onNodeWithTag("bitte-$pinned").performSemanticsAction(SemanticsActions.OnClick)
            mainClock.advanceTimeBy(BANNER_IN_MS)
            assertTrue(exists("bandeau"))
            mainClock.autoAdvance = true
            assertNull(repo().progress.value.current)
        }
    }

    @Test
    fun `partie quittee puis reprise - elle n est jamais ecrasee sans demander`() {
        startTestGame(Progress(levels = mapOf(1 to LevelRecord(3, 1))))
        phoneTest {
            click("jouer", then = "quai")
            val first = assertNotNull(Solver.solve(campaign(2).board)).moves.first()
            play(campaign(2), first)
            click("pause", then = "pause-fenetre")
            click("reprendre")
            waitGone("pause-fenetre")
            click("pause", then = "pause-fenetre")
            click("pause-accueil", then = "ecran-accueil")
            val saved = assertNotNull(repo().progress.value.current)
            assertEquals(PuzzleSource.Campaign(2), saved.source)
            assertEquals(listOf(first), saved.moves)

            // Le quai du jour remplacerait la partie : on demande d'abord.
            click("quotidien", then = "remplacer")
            click("remplacer-non")
            waitGone("remplacer")
            assertEquals(Route.Home, navigator().current)

            click("jouer", then = "quai")
            solve(assertNotNull(Session.replay(saved.source, Levels.get(2), saved.moves)))
            assertEquals(3, stars(2))
            assertNull(repo().progress.value.current)
            click("victoire-accueil", then = "ecran-accueil")
        }
    }

    @Test
    fun `annuler recommencer indice et mode nuit en cours de partie`() {
        startTestGame(Progress(levels = mapOf(1 to LevelRecord(3, 1))))
        phoneTest {
            click("jouer", then = "quai")
            val first = assertNotNull(Solver.solve(campaign(2).board)).moves.first()
            play(campaign(2), first)
            assertEquals(
                1,
                repo()
                    .progress.value.current
                    ?.moves
                    ?.size,
            )
            click("annuler")
            waitFor { repo().progress.value.current == null }
            play(campaign(2), first)
            click("recommencer")
            waitFor { repo().progress.value.current == null }

            click("indice")
            waitFor { repo().progress.value.hints == Progress.START_HINTS - 1 }
            click("nuit")
            waitFor {
                repo()
                    .progress.value.settings.night
            }
            click("nuit")
            waitFor {
                !repo()
                    .progress.value.settings.night
            }
            solve(campaign(2))
            click("rejouer")
            waitGone("victoire")
            solve(campaign(2))
        }
    }

    @Test
    fun `carte des quais album et reglages`() {
        startTestGame(Progress(levels = (1..10).associateWith { LevelRecord(3, 2) }, chests = 1))
        phoneTest {
            waitTag("ecran-accueil")
            assertTrue(listOf("etoiles", "indices", "coffre", "quotidien", "niveaux", "album", "reglages").all { exists(it) })

            click("niveaux", then = "ecran-niveaux")
            click("niveau-13")
            assertEquals(Route.Levels, navigator().current)
            click("niveau-4", then = "quai")
            assertEquals(Route.Game(PuzzleSource.Campaign(4)), navigator().current)
            click("pause", then = "pause-fenetre")
            click("pause-niveaux", then = "ecran-niveaux")
            click("retour", then = "ecran-accueil")

            click("album", then = "ecran-album")
            assertTrue(exists("pavillon-0") && exists("pavillon-7"))
            click("retour", then = "ecran-accueil")

            click("reglages", then = "ecran-reglages")
            onNodeWithTag("musique").performSemanticsAction(SemanticsActions.SetProgress) { it(0.25f) }
            waitFor {
                repo()
                    .progress.value.settings.music == 0.25
            }
            onNodeWithTag("effets").performClick()
            waitFor {
                repo()
                    .progress.value.settings.sfx == 0.5
            }
            click("mode-nuit")
            waitFor {
                repo()
                    .progress.value.settings.night
            }
            click("vibrations")
            waitFor {
                !repo()
                    .progress.value.settings.haptics
            }
            click("effacer")
            assertEquals(
                10,
                repo()
                    .progress.value.levels.size,
            )
            click("effacer", then = "ecran-accueil")
            assertEquals(Progress(), repo().progress.value.copy(writes = 0))
        }
    }

    @Test
    fun `le quai du jour se gagne et lance la serie`() {
        startTestGame(Progress(levels = mapOf(1 to LevelRecord(3, 1))))
        phoneTest {
            waitTag("ecran-accueil")
            assertFalse(exists("serie"))
            click("quotidien", then = "quai")
            val source = assertIs<PuzzleSource.Daily>(assertIs<Route.Game>(navigator().current).source)
            solve(Session.start(source, assertNotNull(LoadLevelUseCase()(source))))
            val daily = repo().progress.value.daily
            assertEquals(source.day, daily.lastDay)
            assertEquals(1, daily.streak)
            click("suivant", then = "ecran-accueil")
            waitTag("serie")
        }
    }

    @Test
    fun `un monde entier se joue au doigt - rouille cabestan et chaine compris`() {
        val samples = listOf(21, 41, 42, 61, Levels.COUNT)
        for (n in samples) {
            startTestGame(Progress(levels = (1 until n).associateWith { LevelRecord(3, 2) }))
            phoneTest {
                click("jouer", then = "quai")
                assertEquals(Route.Game(PuzzleSource.Campaign(n)), navigator().current)
                solve(campaign(n))
                assertEquals(3, stars(n))
            }
            stopKoin()
        }
    }

    private companion object {
        const val BANNER_IN_MS = 500L
    }
}
