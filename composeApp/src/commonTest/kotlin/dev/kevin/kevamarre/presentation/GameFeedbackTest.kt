package dev.kevin.kevamarre.presentation

import dev.kevin.kevamarre.domain.model.GameSettings
import dev.kevin.kevamarre.domain.model.Progress
import dev.kevin.kevamarre.presentation.feedback.Sounds
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameFeedbackTest {
    private val sounds = RecordingSounds()
    private val haptics = RecordingHaptics()

    private fun feedback(settings: GameSettings = GameSettings()) =
        feedbackFor(FakeProgressRepository(Progress(settings = settings)), sounds, haptics)

    @Test
    fun `chaque evenement a son son et sa vibration`() {
        val f = feedback()
        f.ui()
        f.grab()
        f.moor()
        f.refuse()
        f.turn()
        f.chain()
        f.free(0)
        f.victory()
        f.star(1)
        f.chest()
        assertEquals(
            listOf(
                Sounds.UI,
                Sounds.GRAB,
                Sounds.MOOR,
                Sounds.REFUSE,
                Sounds.TURN,
                Sounds.CHAIN,
                Sounds.free(0),
                Sounds.VICTORY,
                Sounds.star(1),
                Sounds.CHEST,
            ),
            sounds.played,
        )
        assertEquals(listOf("tick", "tick", "click", "thud", "click", "click", "thud", "success", "click", "success"), haptics.calls)
        assertTrue(sounds.volumes.all { it == 0.8f })
    }

    @Test
    fun `les notes de liberation et d etoile restent dans la banque`() {
        val f = feedback()
        f.free(42)
        f.free(-3)
        f.star(9)
        assertEquals(listOf(Sounds.free(Sounds.FREE_VARIANTS - 1), Sounds.free(0), Sounds.star(2)), sounds.played)
        assertTrue(sounds.played.all { it in Sounds.ALL })
    }

    @Test
    fun `les reglages coupent vibrations et musique`() {
        val f = feedback(GameSettings(music = 0.0, sfx = 0.25, haptics = false))
        f.moor()
        f.refuse()
        f.victory()
        assertTrue(haptics.calls.isEmpty())
        assertTrue(sounds.volumes.all { it == 0.25f })
        sounds.looping = Sounds.MUSIC to 1f
        f.music()
        assertNull(sounds.looping)
        f.suspend(true)
        assertTrue(sounds.suspended)
    }

    @Test
    fun `la musique tourne au volume choisi`() {
        feedback(GameSettings(music = 0.5)).music()
        assertEquals(Sounds.MUSIC to 0.5f, sounds.looping)
    }
}
