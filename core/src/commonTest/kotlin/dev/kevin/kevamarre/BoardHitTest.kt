package dev.kevin.kevamarre

import dev.kevin.kevamarre.domain.model.Point
import dev.kevin.kevamarre.domain.touch.BoardHit
import dev.kevin.kevamarre.domain.touch.Grab
import dev.kevin.kevamarre.domain.touch.Refusal
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BoardHitTest {
    private val cross = Fixtures.board(Fixtures.cross)

    @Test
    fun `le doigt saisit le bout le plus proche`() {
        assertEquals(Grab.End(1, 0), BoardHit.grab(cross, Point(79.0, 31.0)))
        assertEquals(Grab.End(1, 1), BoardHit.grab(cross, Point(22.0, 92.0)))
        assertEquals(Grab.Pinned(0, listOf(1)), BoardHit.grab(cross, Point(22.0, 30.0)))
        assertEquals(Grab.Free(4), BoardHit.grab(cross, Point(50.0, 104.0)))
        assertEquals(Grab.Water, BoardHit.grab(cross, Point(50.0, 20.0)))
    }

    @Test
    fun `un cordage s attrape aussi par son milieu et celui du dessus gagne`() {
        // Au croisement, c'est le cordage du dessus (1) qui vient.
        assertEquals(1, (BoardHit.grab(cross, Point(50.0, 60.0)) as Grab.End).rope)
        // Près du milieu du cordage 1, côté bitte 2 : son bout 1.
        assertEquals(Grab.End(1, 1), BoardHit.grab(cross, Point(36.0, 76.0)))
        assertEquals(Grab.Pinned(0, listOf(1)), BoardHit.grab(cross, Point(36.0, 44.0)))
    }

    @Test
    fun `un bout rouille une chaine et un cabestan ont chacun leur reponse`() {
        val rusty = Fixtures.board(Fixtures.rusty)
        assertEquals(Grab.Locked(1, 0), BoardHit.grab(rusty, Point(78.0, 30.0)))
        // Par le milieu d'un cordage rouillé d'un côté, on prend le bout qui bouge.
        assertEquals(Grab.End(1, 1), BoardHit.grab(rusty, Point(62.0, 47.0)))
        val chained = Fixtures.board(Fixtures.chained)
        assertEquals(Grab.Chained(4, 0), BoardHit.grab(chained, Point(50.0, 106.0)))
        assertEquals(Grab.Chained(4, 0), BoardHit.atBollard(chained, 4))
        val capstan = Fixtures.board(Fixtures.capstan)
        assertEquals(Grab.Hub(0), BoardHit.grab(capstan, Point(50.0, 100.0)))
        assertEquals(Grab.Hub(0), BoardHit.atBollard(capstan, 5))
        assertEquals(Grab.End(1, 1), BoardHit.atBollard(capstan, 3))
        assertEquals(Grab.Free(2), BoardHit.atBollard(capstan, 2))
    }

    @Test
    fun `un bout lache s amarre a la bitte libre la plus proche`() {
        assertEquals(4, BoardHit.dropTarget(cross, Point(55.0, 100.0)))
        assertNull(BoardHit.dropTarget(cross, Point(50.0, 60.0)))
        assertNull(BoardHit.dropTarget(cross, Point(22.0, 30.0)), "bitte prise")
        assertEquals(0 to Refusal.OCCUPIED, BoardHit.refusal(cross, Point(22.0, 30.0), from = 1))
        assertNull(BoardHit.refusal(cross, Point(78.0, 30.0), from = 1), "retour au point de départ")
        assertNull(BoardHit.refusal(cross, Point(50.0, 60.0), from = 1))
        assertNull(BoardHit.refusal(cross, Point(50.0, 106.0), from = 1), "bitte libre")
        val chained = Fixtures.board(Fixtures.chained)
        assertEquals(4 to Refusal.CHAINED, BoardHit.refusal(chained, Point(50.0, 106.0), from = 1))
        assertNull(BoardHit.dropTarget(chained, Point(50.0, 106.0)))
        assertEquals(5, BoardHit.nearestBollard(chained.level, Point(9.0, 61.0), 5.0))
        assertNull(BoardHit.nearestBollard(chained.level, Point(50.0, 60.0), 5.0))
    }

    @Test
    fun `la rotation du doigt se compte en crans`() {
        val level = Fixtures.capstan
        val centre = level.capstans[0].center(level.bollards)
        assertEquals(0.0, BoardHit.angle(level, 0, Point(centre.x + 5, centre.y)), 1e-9)
        assertEquals(PI / 2, BoardHit.angle(level, 0, Point(centre.x, centre.y + 5)), 1e-9)
        assertEquals(0.2, BoardHit.delta(3.1, -2.9832), 1e-3)
        assertEquals(-0.2, BoardHit.delta(-2.9832, 3.1), 1e-3)
        assertEquals(0.5, BoardHit.delta(0.25, 0.75), 1e-9)
        assertEquals(1, BoardHit.steps(3, 2 * PI / 3))
        assertEquals(2, BoardHit.steps(3, -2 * PI / 3))
        assertEquals(0, BoardHit.steps(3, 0.3))
        assertEquals(0, BoardHit.steps(3, 2 * PI))
        assertEquals(2, BoardHit.steps(3, 4.3))
    }
}
