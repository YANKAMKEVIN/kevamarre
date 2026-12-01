package dev.kevin.kevamarre

import dev.kevin.kevamarre.domain.model.Move
import dev.kevin.kevamarre.domain.model.PuzzleSource
import dev.kevin.kevamarre.domain.model.SavedPuzzle
import dev.kevin.kevamarre.domain.session.Session
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class SessionTest {
    private val source = PuzzleSource.Campaign(1)
    private val start = Session.start(source, Fixtures.three)

    @Test
    fun `jouer avance annuler revient en arriere`() {
        assertFalse(start.canUndo)
        assertSame(start, start.undo())
        val played = start.play(Move.Shift(2, 1, 6))
        assertNotNull(played)
        val (next, _) = played
        assertEquals(1, next.moveCount)
        assertTrue(next.canUndo)
        assertEquals(start.board, next.undo().board)
        assertEquals(0, next.undo().moveCount)
        assertEquals(start, next.restart())
        assertNull(start.play(Move.Shift(0, 0, 6)), "cordage coincé")
    }

    @Test
    fun `une partie gagnee ne se joue plus et ne s annule plus`() {
        val won = Session.start(source, Fixtures.cross).play(Move.Shift(1, 0, 4))!!.first
        assertTrue(won.isWon)
        assertFalse(won.canUndo)
        assertNull(won.play(Move.Shift(1, 0, 0)))
        assertNull(won.hint())
    }

    @Test
    fun `l indice donne le premier geste d une solution`() {
        val hint = Session.start(source, Fixtures.cross).hint()
        assertTrue(hint == Move.Shift(1, 0, 4) || hint == Move.Shift(1, 1, 4))
        assertNull(
            Session
                .start(
                    source,
                    dev.kevin.kevamarre.domain.level.Levels
                        .get(80),
                ).hint(budget = 2),
        )
    }

    @Test
    fun `une partie enregistree se rejoue geste par geste`() {
        val moves = listOf<Move>(Move.Shift(2, 1, 6))
        val saved = start.play(moves[0])!!.first.toSaved()
        assertEquals(SavedPuzzle(source, moves), saved)
        val replayed = Session.replay(source, Fixtures.three, moves)
        assertNotNull(replayed)
        assertEquals(1, replayed.moveCount)
        assertTrue(replayed.canUndo)
        assertNull(Session.replay(source, Fixtures.three, listOf(Move.Shift(0, 0, 6))), "geste devenu invalide")
        assertNull(Session.replay(source, Fixtures.cross, listOf(Move.Shift(1, 0, 4))), "partie déjà gagnée")
    }
}
