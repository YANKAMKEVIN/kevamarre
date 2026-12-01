package dev.kevin.kevamarre.domain.session

import dev.kevin.kevamarre.domain.model.Board
import dev.kevin.kevamarre.domain.model.Level
import dev.kevin.kevamarre.domain.model.Move
import dev.kevin.kevamarre.domain.model.MoveResult
import dev.kevin.kevamarre.domain.model.PuzzleSource
import dev.kevin.kevamarre.domain.model.SavedPuzzle
import dev.kevin.kevamarre.domain.rules.Rules
import dev.kevin.kevamarre.domain.solver.Solver

/**
 * Une partie : le niveau, l'état du quai, et la liste des gestes joués (pour annuler et pour reprendre
 * plus tard). Immuable : chaque geste rend une nouvelle partie.
 */
data class Session(
    val source: PuzzleSource,
    val level: Level,
    val board: Board,
    val moves: List<Move> = emptyList(),
    private val past: List<Board> = emptyList(),
) {
    val moveCount: Int get() = moves.size

    val isWon: Boolean get() = board.isSolved

    val canUndo: Boolean get() = past.isNotEmpty() && !isWon

    /** Joue un geste ; null s'il n'est pas permis. */
    fun play(move: Move): Pair<Session, MoveResult>? {
        if (isWon) return null
        val result = Rules.apply(board, move) ?: return null
        return copy(board = result.board, moves = moves + move, past = past + board) to result
    }

    /** Annule le dernier geste (gratuit et illimité). */
    fun undo(): Session = if (!canUndo) this else copy(board = past.last(), moves = moves.dropLast(1), past = past.dropLast(1))

    fun restart(): Session = start(source, level)

    /** Prochain geste d'une solution la plus courte depuis l'état actuel, ou null (gagné, ou hors budget). */
    fun hint(budget: Int = HINT_BUDGET): Move? = if (isWon) null else Solver.solve(board, budget)?.moves?.firstOrNull()

    fun toSaved(): SavedPuzzle = SavedPuzzle(source, moves)

    companion object {
        const val HINT_BUDGET = 150_000

        fun start(
            source: PuzzleSource,
            level: Level,
        ): Session = Session(source, level, Rules.start(level))

        /** Rejoue une partie enregistrée ; null si un geste n'est plus valide (niveau modifié depuis). */
        fun replay(
            source: PuzzleSource,
            level: Level,
            moves: List<Move>,
        ): Session? {
            var s = start(source, level)
            for (m in moves) s = s.play(m)?.first ?: return null
            return if (s.isWon) null else s
        }
    }
}
