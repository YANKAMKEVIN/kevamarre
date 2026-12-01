package dev.kevin.kevamarre

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import dev.kevin.kevamarre.domain.level.Levels
import dev.kevin.kevamarre.domain.model.LevelRecord
import dev.kevin.kevamarre.domain.model.Progress
import dev.kevin.kevamarre.domain.model.PuzzleSource
import dev.kevin.kevamarre.domain.session.Session
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Grille de qualité mesurée sur un écran de téléphone (412 x 915 dp) : bouton principal à portée de pouce
 * (centre entre 72 et 79 % de la hauteur, au moins 240 x 52 dp) et cibles tactiles d'au moins 48 dp.
 */
@OptIn(ExperimentalTestApi::class)
class DesignGridTest {
    private val started = Progress(levels = mapOf(1 to LevelRecord(3, 1)))

    @AfterTest
    fun stop() = stopKoin()

    private fun ComposeUiTest.assertMainButton(tag: String) {
        val box = onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        val center = (box.top + box.bottom) / 2 / PHONE.height
        assertTrue(box.width >= MAIN_MIN_WIDTH && box.height >= MAIN_MIN_HEIGHT, "$tag : ${box.width} x ${box.height} dp")
        assertTrue(center in MAIN_FROM..MAIN_TO, "$tag : centre à ${(center * PERCENT).toInt()} % de la hauteur")
    }

    private fun ComposeUiTest.assertTouchable(
        tags: List<String>,
        min: Int = MIN_TOUCH,
    ) {
        for (tag in tags) {
            val size = onNodeWithTag(tag).fetchSemanticsNode().size
            assertTrue(size.width >= min && size.height >= min, "$tag : ${size.width} x ${size.height} dp")
        }
    }

    @Test
    fun `accueil - bouton principal a portee de pouce et cibles larges`() {
        startTestGame(started)
        phoneTest {
            waitTag("ecran-accueil")
            assertMainButton("jouer")
            assertTouchable(listOf("jouer", "quotidien", "niveaux", "album", "reglages"))
        }
    }

    @Test
    fun `partie - chaque bitte et chaque bouton fait au moins 48 dp`() {
        startTestGame(started)
        phoneTest {
            click("jouer", then = "quai")
            val bollards =
                Levels
                    .get(2)
                    .bollards.indices
                    .map { "bitte-$it" }
            assertTouchable(listOf("pause", "nuit", "annuler", "indice", "recommencer") + bollards)
            click("pause", then = "pause-fenetre")
            assertTouchable(listOf("reprendre", "pause-recommencer", "pause-niveaux", "pause-reglages", "pause-accueil"))
        }
    }

    @Test
    fun `quai le plus charge - les bittes restent des cibles de 48 dp`() {
        val busiest = (1..Levels.COUNT).maxBy { Levels.get(it).bollardCount }
        startTestGame(Progress(levels = (1 until busiest).associateWith { LevelRecord(3, 2) }))
        phoneTest {
            click("jouer", then = "quai")
            assertTouchable(
                Levels
                    .get(busiest)
                    .bollards.indices
                    .map { "bitte-$it" },
            )
        }
    }

    @Test
    fun `victoire - le bouton suivant est au meme endroit que jouer`() {
        startTestGame(started)
        phoneTest {
            click("jouer", then = "quai")
            solve(Session.start(PuzzleSource.Campaign(2), Levels.get(2)))
            assertMainButton("suivant")
            assertTouchable(listOf("suivant", "rejouer", "victoire-accueil"))
        }
    }

    @Test
    fun `ecrans secondaires - retour tuiles et reglages sont des cibles larges`() {
        startTestGame(started)
        phoneTest {
            click("niveaux", then = "ecran-niveaux")
            assertTouchable(listOf("retour", "niveau-1", "niveau-2", "niveau-20"))
            click("retour", then = "ecran-accueil")
            click("reglages", then = "ecran-reglages")
            assertTouchable(listOf("retour", "vibrations", "mode-nuit", "effacer"))
            // Curseurs du système : 44 dp de haut, le minimum de la grille.
            assertTouchable(listOf("musique", "effets"), min = SLIDER_TOUCH)
        }
    }

    private companion object {
        const val MAIN_MIN_WIDTH = 240f
        const val MAIN_MIN_HEIGHT = 52f
        const val MAIN_FROM = 0.72f
        const val MAIN_TO = 0.79f
        const val MIN_TOUCH = 48
        const val SLIDER_TOUCH = 44
        const val PERCENT = 100
    }
}
