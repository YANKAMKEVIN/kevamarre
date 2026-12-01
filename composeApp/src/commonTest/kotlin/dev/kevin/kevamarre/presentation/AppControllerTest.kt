package dev.kevin.kevamarre.presentation

import dev.kevin.kevamarre.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevamarre.presentation.feedback.Sounds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AppControllerTest {
    private val repo = FakeProgressRepository()
    private val sounds = RecordingSounds()
    private val controller = AppController(ObserveProgressUseCase(repo), feedbackFor(repo, sounds), sounds)

    @Test
    fun `charge toute la banque de sons - un fichier manquant n empeche rien`() =
        runTest {
            assertFalse(controller.isLoaded)
            controller.loadSounds { path ->
                if (path.endsWith("${Sounds.VICTORY}.wav")) error("absent") else path.encodeToByteArray()
            }
            assertTrue(controller.isLoaded)
            assertEquals(Sounds.ALL.size - 1, sounds.loaded.size)
            assertEquals("files/sons/prise.wav", sounds.loaded[Sounds.GRAB]?.decodeToString())
        }

    @Test
    fun `la musique suit le reglage de volume et se coupe a zero`() =
        runTest(UnconfinedTestDispatcher()) {
            val job = launch { controller.followMusic() }
            assertEquals(Sounds.MUSIC, sounds.looping?.first)
            repo.update { it.copy(settings = it.settings.copy(music = 0.0)) }
            assertNull(sounds.looping)
            repo.update { it.copy(settings = it.settings.copy(music = 0.25)) }
            assertEquals(0.25f, sounds.looping?.second)
            job.cancel()
        }

    @Test
    fun `l arriere-plan suspend le son`() {
        controller.onBackground(true)
        assertTrue(sounds.suspended)
        controller.onBackground(false)
        assertFalse(sounds.suspended)
        controller.uiTap()
        assertEquals(Sounds.UI, sounds.played.last())
    }

    @Test
    fun `la banque contient un son par evenement du jeu`() {
        assertEquals(Sounds.ALL.size, Sounds.ALL.toSet().size)
        assertEquals(17, Sounds.ALL.size)
        assertEquals("files/sons/libere_2.wav", AppController.soundPath(Sounds.free(2)))
    }
}
