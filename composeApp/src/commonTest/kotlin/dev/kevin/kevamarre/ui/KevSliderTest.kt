package dev.kevin.kevamarre.ui

import dev.kevin.kevamarre.ui.components.fraction
import kotlin.test.Test
import kotlin.test.assertEquals

class KevSliderTest {
    @Test
    fun `la valeur suit le doigt et reste entre 0 et 1`() {
        assertEquals(0f, fraction(10f, 220f, 10f))
        assertEquals(0.5f, fraction(110f, 220f, 10f))
        assertEquals(1f, fraction(210f, 220f, 10f))
        assertEquals(0f, fraction(-40f, 220f, 10f))
        assertEquals(1f, fraction(900f, 220f, 10f))
        assertEquals(0f, fraction(5f, 10f, 10f))
    }
}
