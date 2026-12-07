package dev.kevin.kevamarre.ui

import dev.kevin.kevamarre.ui.components.Knot
import dev.kevin.kevamarre.ui.components.knotPaths
import dev.kevin.kevamarre.ui.home.LOG_KNOTS
import dev.kevin.kevamarre.ui.home.logKnots
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KnotsTest {
    @Test
    fun `chaque noeud de la planche tient dans sa case`() {
        for (knot in Knot.entries) {
            val strands = knotPaths(knot)
            assertTrue(strands.isNotEmpty(), "$knot sans brin")
            for (strand in strands) {
                assertTrue(strand.size >= 2, "$knot : brin trop court")
                assertTrue(strand.all { (x, y) -> x in 0f..1f && y in 0f..1f }, "$knot déborde de sa case")
            }
        }
    }

    @Test
    fun `trois noeuds differents pour trois entrees du menu`() {
        assertEquals(3, Knot.entries.size)
        val shapes = Knot.entries.map { knotPaths(it) }
        assertEquals(3, shapes.toSet().size)
    }

    @Test
    fun `la ligne de loch file un noeud par niveau jusqu'au coffre`() {
        assertEquals(0, logKnots(0f))
        assertEquals(6, logKnots(0.6f))
        assertEquals(LOG_KNOTS, logKnots(1f))
        assertEquals(LOG_KNOTS, logKnots(3f))
        assertEquals(0, logKnots(-1f))
    }
}
