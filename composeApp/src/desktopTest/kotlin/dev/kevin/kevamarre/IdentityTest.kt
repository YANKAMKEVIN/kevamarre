package dev.kevin.kevamarre

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.kevin.kevamarre.domain.model.LevelRecord
import dev.kevin.kevamarre.domain.model.Progress
import dev.kevin.kevamarre.presentation.home.HomeUiState
import dev.kevin.kevamarre.ui.components.LocalFast
import dev.kevin.kevamarre.ui.home.BuoySway
import dev.kevin.kevamarre.ui.home.HomeScreenContent
import dev.kevin.kevamarre.ui.theme.KevAmarreTheme
import org.koin.core.context.stopKoin
import java.awt.image.BufferedImage
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * L'identité « quai et nœuds marins » : le verbe du jeu sur la plaque principale, les trois nœuds de la
 * planche (boutons accessibles et assez grands), le titre peint sur bouée lu comme un titre, et le tangage
 * de la bouée : présent à l'ouverture, coupé quand les animations le sont, jamais au repos.
 */
@OptIn(ExperimentalTestApi::class)
class IdentityTest {
    @AfterTest
    fun stop() = stopKoin()

    private val isButton = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    @Test
    fun `la plaque principale porte le verbe Demeler et le niveau qu'elle lance`() {
        startTestGame(Progress(levels = mapOf(1 to LevelRecord(3, 1))))
        phoneTest {
            waitTag("ecran-accueil")
            onNodeWithTag("jouer").assert(hasText("Démêler")).assert(hasText("Niveau 2")).assert(isButton)
            onNodeWithTag("titre").assert(hasContentDescription("Méli-Mélo Marin"))
            onNodeWithTag("titre").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        }
    }

    @Test
    fun `la planche a noeuds porte les trois entrees du menu etiquetees`() {
        startTestGame(Progress(levels = mapOf(1 to LevelRecord(3, 1))))
        phoneTest {
            waitTag("ecran-accueil")
            val entries =
                mapOf(
                    "quotidien" to listOf("Quai du jour", "nœud de chaise"),
                    "niveaux" to listOf("Les quais", "nœud de huit"),
                    "album" to listOf("Pavillons", "nœud plat"),
                )
            for ((tag, texts) in entries) {
                val node = onNodeWithTag(tag)
                node.assert(isButton).assert(hasClickAction())
                texts.forEach { node.assert(hasText(it)) }
                val size = node.fetchSemanticsNode().size
                assertTrue(size.width >= MIN_TOUCH && size.height >= MIN_TOUCH, "$tag : ${size.width} x ${size.height} dp")
            }
            click("niveaux", then = "ecran-niveaux")
        }
    }

    @Test
    fun `la bouee du titre tangue a l'ouverture puis l'accueil ne se redessine plus`() =
        runDesktopComposeUiTest(WIDTH, HEIGHT) {
            mainClock.autoAdvance = false
            setContent { Home(fast = false) }
            mainClock.advanceTimeBy(SWAYING_MS)
            val swaying = shot()
            // Seul le haut de l'écran (ressources et titre) : Pince sautille aussi à l'arrivée, plus bas.
            val title = onNodeWithTag("titre").fetchSemanticsNode().boundsInRoot
            val top = (title.bottom + MARGIN).toInt().coerceAtMost(HEIGHT)
            mainClock.advanceTimeBy(SETTLE_MS)
            val settled = shot()
            mainClock.advanceTimeBy(SETTLE_MS)
            val later = shot()
            assertFalse(same(swaying, settled, top), "la bouée ne tangue pas à l'ouverture")
            assertTrue(same(settled, later), "l'accueil bouge encore au repos")
        }

    @Test
    fun `animations coupees - la bouee est posee d'emblee`() =
        runDesktopComposeUiTest(WIDTH, HEIGHT) {
            mainClock.autoAdvance = false
            setContent { Home(fast = true) }
            mainClock.advanceTimeBy(FRAME_MS)
            val first = shot()
            mainClock.advanceTimeBy(SWAYING_MS)
            assertTrue(same(first, shot()), "la bouée bouge alors que les animations sont coupées")
        }

    @Composable
    private fun Home(fast: Boolean) {
        TestHost {
            CompositionLocalProvider(LocalDensity provides Density(1f), LocalFast provides fast) {
                KevAmarreTheme {
                    Box(Modifier.size(WIDTH.dp, HEIGHT.dp)) {
                        HomeScreenContent(
                            HomeUiState(level = 12, stars = 30, maxStars = 240, hints = 3, toNextChest = 4, chestProgress = 0.6f),
                            {},
                        )
                    }
                }
            }
        }
    }

    private fun ComposeUiTest.shot(): BufferedImage = onRoot().captureToImage().toAwtImage()

    /** Mêmes pixels (un sur [STRIDE]) sur les [rows] premières lignes. */
    private fun same(
        a: BufferedImage,
        b: BufferedImage,
        rows: Int = a.height,
    ): Boolean =
        a.width == b.width &&
            a.height == b.height &&
            (0 until a.width step STRIDE).all { x ->
                (0 until minOf(rows, a.height) step STRIDE).all { y -> a.getRGB(x, y) == b.getRGB(x, y) }
            }

    private companion object {
        const val WIDTH = 360
        const val HEIGHT = 800
        const val MIN_TOUCH = 48
        const val STRIDE = 4
        const val FRAME_MS = 16L
        const val SWAYING_MS = 300L
        const val SETTLE_MS = BuoySway.DURATION_MS + 9_000L
        const val MARGIN = 8f
    }
}
