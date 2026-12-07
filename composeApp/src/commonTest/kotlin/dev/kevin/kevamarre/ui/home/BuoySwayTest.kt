package dev.kevin.kevamarre.ui.home

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BuoySwayTest {
    private val duration = BuoySway.DURATION_MS.toFloat()

    @Test
    fun `la bouee part droite et se pose droite`() {
        assertEquals(0f, BuoySway.angle(0f))
        assertEquals(0f, BuoySway.lift(0f))
        assertEquals(0f, BuoySway.angle(duration))
        assertEquals(0f, BuoySway.lift(duration))
    }

    @Test
    fun `au repos plus rien ne bouge`() {
        for (ms in listOf(duration + 1, duration * 2, 60_000f, -5f)) {
            assertEquals(0f, BuoySway.angle(ms), "angle à $ms ms")
            assertEquals(0f, BuoySway.lift(ms), "soulèvement à $ms ms")
        }
    }

    @Test
    fun `elle tangue vraiment puis s'amortit`() {
        val samples = (1 until 240).map { it * duration / 240 }
        val angles = samples.map { BuoySway.angle(it) }
        assertTrue(angles.any { it > 1f } && angles.any { it < -1f }, "elle penche des deux côtés")
        assertTrue(angles.all { abs(it) <= BuoySway.MAX_DEGREES }, "jamais plus de ${BuoySway.MAX_DEGREES} degrés")
        assertTrue(samples.map { BuoySway.lift(it) }.all { it in 0f..BuoySway.MAX_LIFT })
        val firstHalf = angles.take(angles.size / 2).maxOf { abs(it) }
        val secondHalf = angles.drop(angles.size / 2).maxOf { abs(it) }
        assertTrue(secondHalf < firstHalf / 2, "le balancement s'amortit ($firstHalf puis $secondHalf)")
    }
}
