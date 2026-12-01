package dev.kevin.kevamarre.domain.rules

import dev.kevin.kevamarre.domain.model.Board
import dev.kevin.kevamarre.domain.model.Level
import dev.kevin.kevamarre.domain.model.Move
import dev.kevin.kevamarre.domain.model.MoveResult

/**
 * Règles du jeu. Un cordage qui ne croise plus aucun autre se libère tout seul ; sa libération peut
 * en libérer d'autres (vagues). On gagne quand le quai est vide.
 */
object Rules {
    /** État de départ d'un niveau (aucun cordage n'y est déjà libre : le générateur le garantit). */
    fun start(level: Level): Board =
        Board(level, level.ropes.flatMap { listOf(it.a, it.b) }, level.stack.ifEmpty { List(level.ropeCount) { it } })

    /** Cordages posés sur [rope] : tant qu'il y en a, on ne peut pas le tirer. */
    fun pinnedBy(
        board: Board,
        rope: Int,
    ): List<Int> {
        val h = board.height(rope)
        return crossings(board, rope).filter { board.height(it) > h }
    }

    fun crossing(
        board: Board,
        r1: Int,
        r2: Int,
    ): Boolean {
        if (r1 == r2 || board.isFreed(r1) || board.isFreed(r2)) return false
        return board.level.cross(board.end(r1, 0), board.end(r1, 1), board.end(r2, 0), board.end(r2, 1))
    }

    /** Cordages croisés par [rope]. */
    fun crossings(
        board: Board,
        rope: Int,
    ): List<Int> = (0 until board.level.ropeCount).filter { crossing(board, rope, it) }

    /** Toutes les paires de cordages qui se croisent (r1 < r2). */
    fun crossingPairs(board: Board): List<Pair<Int, Int>> {
        val n = board.level.ropeCount
        val out = ArrayList<Pair<Int, Int>>()
        for (i in 0 until n) for (j in i + 1 until n) if (crossing(board, i, j)) out += i to j
        return out
    }

    /** Vrai si la chaîne de cette bitte est encore fermée. */
    fun isChained(
        board: Board,
        bollard: Int,
    ): Boolean = board.level.chains[bollard]?.let { !board.isFreed(it) } ?: false

    /** Vrai si un bout peut s'amarrer à cette bitte : libre et sans chaîne. */
    fun canMoor(
        board: Board,
        bollard: Int,
    ): Boolean = bollard in 0 until board.level.bollardCount && bollard !in board.ends && !isChained(board, bollard)

    fun canGrab(
        board: Board,
        rope: Int,
        end: Int,
    ): Boolean = !board.isFreed(rope) && !board.level.ropes[rope].locked(end) && pinnedBy(board, rope).isEmpty()

    fun isLegal(
        board: Board,
        move: Move,
    ): Boolean =
        when (move) {
            is Move.Shift ->
                move.rope in 0 until board.level.ropeCount && move.end in 0..1 && canGrab(board, move.rope, move.end) &&
                    canMoor(board, move.to)
            is Move.Turn -> {
                val c = board.level.capstans.getOrNull(move.capstan)
                c != null && move.steps in 1 until c.slots.size && c.slots.any { it in board.ends }
            }
        }

    /** Position des bouts après un tour de cabestan (sans libération). */
    fun turned(
        board: Board,
        move: Move.Turn,
    ): List<Int> {
        val slots = board.level.capstans[move.capstan].slots
        return board.ends.map { e ->
            val at = slots.indexOf(e)
            if (at >= 0) slots[(at + move.steps) % slots.size] else e
        }
    }

    fun legalMoves(board: Board): List<Move> {
        val level = board.level
        val free = (0 until level.bollardCount).filter { canMoor(board, it) }
        val out = ArrayList<Move>()
        for (r in 0 until level.ropeCount) {
            if (board.isFreed(r) || pinnedBy(board, r).isNotEmpty()) continue
            for (e in 0..1) if (!level.ropes[r].locked(e)) free.forEach { out += Move.Shift(r, e, it) }
        }
        level.capstans.forEachIndexed { i, c ->
            if (c.slots.any { it in board.ends }) for (steps in 1 until c.slots.size) out += Move.Turn(i, steps)
        }
        return out
    }

    /** Joue un geste ; null s'il n'est pas permis. */
    fun apply(
        board: Board,
        move: Move,
    ): MoveResult? {
        if (!isLegal(board, move)) return null
        val next =
            when (move) {
                // Le cordage tiré se repose par-dessus tous les autres.
                is Move.Shift ->
                    Board(
                        board.level,
                        board.ends.toMutableList().also { it[move.rope * 2 + move.end] = move.to },
                        board.stack - move.rope + move.rope,
                    )
                // Le cabestan entraîne ses cordages sans changer l'empilement.
                is Move.Turn -> board.copy(ends = turned(board, move))
            }
        return settle(next)
    }

    /** Libère, vague après vague, les cordages qui ne croisent plus rien. */
    fun settle(board: Board): MoveResult {
        var current = board
        val waves = ArrayList<List<Int>>()
        while (true) {
            val wave = (0 until current.level.ropeCount).filter { !current.isFreed(it) && crossings(current, it).isEmpty() }
            if (wave.isEmpty()) break
            val ends = current.ends.toMutableList()
            wave.forEach {
                ends[it * 2] = Board.FREED
                ends[it * 2 + 1] = Board.FREED
            }
            current = Board(current.level, ends, current.stack - wave.toSet())
            waves += wave
        }
        return MoveResult(current, waves)
    }
}
