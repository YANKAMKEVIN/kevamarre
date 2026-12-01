package dev.kevin.kevamarre

import dev.kevin.kevamarre.domain.model.Board
import dev.kevin.kevamarre.domain.model.Geometry
import dev.kevin.kevamarre.domain.model.Move
import dev.kevin.kevamarre.domain.model.Point
import dev.kevin.kevamarre.domain.rules.Rules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RulesTest {
    private val cross = Fixtures.board(Fixtures.cross)

    @Test
    fun `deux segments qui se coupent se croisent`() {
        assertTrue(Geometry.segmentsCross(Point(0.0, 0.0), Point(10.0, 10.0), Point(0.0, 10.0), Point(10.0, 0.0)))
        assertFalse(Geometry.segmentsCross(Point(0.0, 0.0), Point(10.0, 0.0), Point(0.0, 5.0), Point(10.0, 5.0)))
        val at = Geometry.intersection(Point(0.0, 0.0), Point(10.0, 10.0), Point(0.0, 10.0), Point(10.0, 0.0))
        assertNotNull(at)
        assertEquals(5.0, at.x, 1e-9)
        assertEquals(5.0, at.y, 1e-9)
    }

    @Test
    fun `la distance a un segment se mesure au point le plus proche`() {
        val a = Point(0.0, 0.0)
        val b = Point(10.0, 0.0)
        assertEquals(3.0, Geometry.distanceToSegment(Point(5.0, 3.0), a, b), 1e-9)
        assertEquals(5.0, Geometry.distanceToSegment(Point(-3.0, 4.0), a, b), 1e-9)
        assertEquals(2.0, Geometry.distanceToSegment(Point(12.0, 0.0), a, b), 1e-9)
        assertEquals(1.0, Geometry.distanceToSegment(Point(1.0, 0.0), a, a), 1e-9)
    }

    @Test
    fun `au depart les deux cordages se croisent et celui du dessus coince l autre`() {
        assertTrue(Rules.crossing(cross, 0, 1))
        assertEquals(listOf(0 to 1), Rules.crossingPairs(cross))
        assertEquals(listOf(1), Rules.pinnedBy(cross, 0))
        assertEquals(emptyList(), Rules.pinnedBy(cross, 1))
        assertFalse(Rules.canGrab(cross, 0, 0))
        assertTrue(Rules.canGrab(cross, 1, 0))
        assertEquals(1, cross.height(1))
        assertEquals(2, cross.remaining)
        assertFalse(cross.isSolved)
    }

    @Test
    fun `tirer le bon bout libere tout le quai`() {
        val result = Rules.apply(cross, Move.Shift(1, 0, 4))
        assertNotNull(result)
        assertEquals(listOf(listOf(0, 1)), result.waves)
        assertEquals(listOf(0, 1), result.freed)
        assertTrue(result.board.isSolved)
        assertEquals(0, result.board.remaining)
        assertEquals(-1, result.board.height(0))
        assertNull(result.board.endAt(4))
    }

    @Test
    fun `un geste interdit est refuse`() {
        assertNull(Rules.apply(cross, Move.Shift(0, 0, 4)), "cordage coincé")
        assertNull(Rules.apply(cross, Move.Shift(1, 0, 0)), "bitte prise")
        assertNull(Rules.apply(cross, Move.Shift(1, 0, 9)), "bitte inconnue")
        assertNull(Rules.apply(cross, Move.Shift(5, 0, 4)), "cordage inconnu")
        assertNull(Rules.apply(cross, Move.Shift(1, 2, 4)), "bout inconnu")
        assertNull(Rules.apply(cross, Move.Turn(0, 1)), "pas de cabestan")
    }

    @Test
    fun `un bout rouille ne se tire pas mais l autre oui`() {
        val board = Fixtures.board(Fixtures.rusty)
        assertFalse(Rules.canGrab(board, 1, 0))
        assertTrue(Rules.canGrab(board, 1, 1))
        assertNull(Rules.apply(board, Move.Shift(1, 0, 4)))
        assertNotNull(Rules.apply(board, Move.Shift(1, 1, 4)))
    }

    @Test
    fun `une bitte enchainee refuse les bouts tant que son cordage n est pas libere`() {
        val board = Fixtures.board(Fixtures.chained)
        assertTrue(Rules.isChained(board, 4))
        assertFalse(Rules.isChained(board, 5))
        assertFalse(Rules.canMoor(board, 4))
        assertTrue(Rules.canMoor(board, 5))
        assertNull(Rules.apply(board, Move.Shift(1, 0, 4)))
        val opened = Board(board.level, listOf(Board.FREED, Board.FREED, 1, 2), listOf(1))
        assertFalse(Rules.isChained(opened, 4))
        assertTrue(Rules.canMoor(opened, 4))
    }

    @Test
    fun `tourner un cabestan emporte ses cordages sans changer la pile`() {
        val board = Fixtures.board(Fixtures.capstan)
        assertEquals(listOf(0, 5, 1, 4), Rules.turned(board, Move.Turn(0, 1)))
        assertEquals(listOf(0, 3, 1, 5), Rules.turned(board, Move.Turn(0, 2)))
        assertFalse(Rules.isLegal(board, Move.Turn(0, 0)))
        assertFalse(Rules.isLegal(board, Move.Turn(0, 3)))
        assertFalse(Rules.isLegal(board, Move.Turn(1, 1)))
        val result = Rules.apply(board, Move.Turn(0, 1))
        assertNotNull(result)
        assertTrue(result.board.isSolved)
    }

    @Test
    fun `un cabestan vide ne tourne pas`() {
        val board = Fixtures.board(Fixtures.capstan)
        val empty = Board(board.level, listOf(0, 2, Board.FREED, Board.FREED), listOf(0))
        assertFalse(Rules.isLegal(empty, Move.Turn(0, 1)))
    }

    @Test
    fun `les gestes permis ne concernent que les cordages du dessus`() {
        val moves = Rules.legalMoves(cross)
        assertEquals(setOf<Move>(Move.Shift(1, 0, 4), Move.Shift(1, 1, 4)), moves.toSet())
        val withCapstan = Rules.legalMoves(Fixtures.board(Fixtures.capstan))
        assertTrue(Move.Turn(0, 1) in withCapstan)
        assertTrue(Move.Turn(0, 2) in withCapstan)
        assertTrue(withCapstan.all { it is Move.Turn || (it as Move.Shift).rope == 1 })
    }

    @Test
    fun `un cordage tire repasse au dessus des autres`() {
        val board = Fixtures.board(Fixtures.three)
        assertEquals(listOf(2), Rules.pinnedBy(board, 0))
        assertEquals(setOf(0, 1), Rules.crossings(board, 2).toSet())
        // Le cordage 2 (dessus) glisse d'une bitte à l'autre en croisant toujours les deux autres.
        val moved = Rules.apply(board, Move.Shift(2, 1, 6))
        assertNotNull(moved)
        assertEquals(2, moved.board.stack.last())
        assertTrue(moved.waves.isEmpty() || moved.board.remaining < 3)
    }

    @Test
    fun `un quai deja demele se libere tout seul`() {
        val level = Fixtures.cross
        val untangled = Board(level, listOf(0, 1, 2, 3), listOf(0, 1))
        val settled = Rules.settle(untangled)
        assertTrue(settled.board.isSolved)
        assertEquals(1, settled.waves.size)
    }
}
