package dev.kevin.kevamarre

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.kevin.kevamarre.di.appModules
import dev.kevin.kevamarre.domain.level.Levels
import dev.kevin.kevamarre.domain.model.LevelRecord
import dev.kevin.kevamarre.domain.model.Progress
import dev.kevin.kevamarre.domain.model.PuzzleSource
import dev.kevin.kevamarre.domain.session.Session
import dev.kevin.kevamarre.presentation.AppConfig
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Captures d'écran de l'appli entière (densité 2, comme un téléphone), en portrait 360 x 800 dp et en
 * paysage 800 x 360 dp : accueil, quais, réglages, pavillons, partie, pause et victoire. Les PNG vont dans
 * `composeApp/build/captures` pour qu'on les regarde ; le test vérifie seulement qu'ils ne sont pas vides
 * (une image d'une seule couleur trahit un écran qui ne s'est pas dessiné).
 */
@OptIn(ExperimentalTestApi::class)
class CapturesTest {
    private val played = Progress(levels = (1 until PLAYED_LEVEL).associateWith { LevelRecord(2, 3) }, hints = 4)

    @AfterTest
    fun stop() = stopKoin()

    @Test
    fun `accueil en portrait et en paysage`() {
        capture("accueil", progress = played)
        capture("accueil-paysage", width = HEIGHT, height = WIDTH, progress = played)
        capture("accueil-nuit", progress = played.copy(settings = played.settings.copy(night = true)))
    }

    @Test
    fun `menus - quais reglages pavillons`() {
        capture("niveaux", progress = played) { click("niveaux", then = "ecran-niveaux") }
        capture("reglages", progress = played) { click("reglages", then = "ecran-reglages") }
        capture("pavillons", progress = played) { click("album", then = "ecran-album") }
    }

    @Test
    fun `partie pause et victoire`() {
        capture("partie", progress = played) { click("jouer", then = "quai") }
        capture("partie-paysage", width = HEIGHT, height = WIDTH, progress = played) { click("jouer", then = "quai") }
        capture("pause", progress = played) {
            click("jouer", then = "quai")
            click("pause", then = "pause-fenetre")
        }
        capture("victoire", progress = Progress(levels = mapOf(1 to LevelRecord(3, 1)))) {
            click("jouer", then = "quai")
            solve(Session.start(PuzzleSource.Campaign(2), Levels.get(2)))
        }
    }

    private fun capture(
        name: String,
        width: Int = WIDTH,
        height: Int = HEIGHT,
        progress: Progress,
        steps: ComposeUiTest.() -> Unit = { waitTag("ecran-accueil") },
    ) {
        stopKoin()
        startKoin {
            modules(
                appModules(
                    PlatformServices(MemoryStore(), NoHaptics, NoSounds, edgeSwipeBack = false),
                    AppConfig(fast = true, version = "captures"),
                ),
            )
        }
        repo().update { progress }
        runDesktopComposeUiTest(width * SCALE, height * SCALE) {
            setContent { Phone(width, height) { App() } }
            waitTag("ecran-accueil")
            steps()
            waitForIdle()
            val image = onRoot().captureToImage().toAwtImage()
            val colors =
                (0 until image.width step STRIDE)
                    .flatMap { x -> (0 until image.height step STRIDE).map { y -> image.getRGB(x, y) } }
                    .toSet()
            assertTrue(colors.size > MIN_COLORS, "$name : capture vide")
            ImageIO.write(image, "png", File("build/captures/$name.png").apply { parentFile.mkdirs() })
        }
        stopKoin()
    }

    private companion object {
        const val WIDTH = 360
        const val HEIGHT = 800
        const val SCALE = 2
        const val STRIDE = 16
        const val MIN_COLORS = 8
        const val PLAYED_LEVEL = 12
    }
}

/** Un téléphone de [width] x [height] dp, à la densité 2. */
@Composable
private fun Phone(
    width: Int,
    height: Int,
    content: @Composable () -> Unit,
) {
    TestHost {
        CompositionLocalProvider(LocalDensity provides Density(SCALE_DENSITY)) {
            Box(Modifier.size(width.dp, height.dp)) { content() }
        }
    }
}

private const val SCALE_DENSITY = 2f
