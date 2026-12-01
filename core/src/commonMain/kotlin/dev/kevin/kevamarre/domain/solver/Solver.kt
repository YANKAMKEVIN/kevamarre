package dev.kevin.kevamarre.domain.solver

import dev.kevin.kevamarre.domain.model.Board
import dev.kevin.kevamarre.domain.model.Move
import dev.kevin.kevamarre.domain.rules.Rules

/** Solution la plus courte trouvée, ou null si la recherche a dépassé son budget. */
data class Solution(
    val moves: List<Move>,
    val visited: Int,
)

/**
 * Solveur exact (A*) : trouve une solution en un minimum de gestes. Sert à vérifier chaque niveau,
 * à fixer son « par » et à donner les indices en cours de partie.
 */
object Solver {
    const val DEFAULT_BUDGET = 400_000

    private class Node(
        val board: Board,
        val parent: Node?,
        val move: Move?,
        val g: Int,
    )

    fun solve(
        start: Board,
        budget: Int = DEFAULT_BUDGET,
    ): Solution? {
        val settled = Rules.settle(start).board
        if (settled.isSolved) return Solution(emptyList(), 0)
        val best = HashMap<StateKey, Int>()
        val buckets = ArrayList<ArrayDeque<Node>>()

        fun push(n: Node) {
            val f = n.g + heuristic(n.board)
            while (buckets.size <= f) buckets += ArrayDeque<Node>()
            buckets[f].addLast(n)
        }
        best[key(settled)] = 0
        push(Node(settled, null, null, 0))
        var visited = 0
        var f = 0
        while (f < buckets.size) {
            val node = buckets[f].removeFirstOrNull()
            if (node == null) {
                f++
                continue
            }
            if ((best[key(node.board)] ?: Int.MAX_VALUE) < node.g) continue
            if (node.board.isSolved) return Solution(path(node), visited)
            if (++visited > budget) return null
            for (move in Rules.legalMoves(node.board)) {
                val next = Rules.apply(node.board, move)?.board ?: continue
                val k = key(next)
                val g = node.g + 1
                if ((best[k] ?: Int.MAX_VALUE) <= g) continue
                best[k] = g
                push(Node(next, node, move, g))
                if (g + heuristic(next) < f) f = g + heuristic(next)
            }
        }
        return null
    }

    private fun path(end: Node): List<Move> {
        val out = ArrayList<Move>()
        var n: Node? = end
        while (n != null) {
            n.move?.let { out += it }
            n = n.parent
        }
        return out.asReversed().toList()
    }

    /** Clé compacte d'un état : 4 bits par bout (15 = libéré), et l'empilement sur 3 bits par cordage. */
    data class StateKey(
        val ends: Long,
        val stack: Int,
    )

    fun key(board: Board): StateKey {
        var k = 0L
        for (e in board.ends) k = (k shl 4) or (if (e == Board.FREED) 15L else e.toLong())
        var s = 1
        for (r in board.stack) s = (s shl 3) or r
        return StateKey(k, s)
    }

    /**
     * Minorant du nombre de gestes restants. Sans cabestan, chaque geste ne déplace qu'un cordage : il faut
     * au moins déplacer un cordage de chaque croisement (couverture minimale du graphe des croisements).
     * Avec cabestan, un geste peut tout dénouer : le minorant vaut 1.
     */
    fun heuristic(board: Board): Int {
        val pairs = Rules.crossingPairs(board)
        if (pairs.isEmpty()) return 0
        if (board.level.capstans.isNotEmpty()) return 1
        return minCover(pairs, 0, 0)
    }

    private fun minCover(
        pairs: List<Pair<Int, Int>>,
        index: Int,
        chosen: Int,
    ): Int {
        var i = index
        while (i < pairs.size && ((chosen shr pairs[i].first) and 1 == 1 || (chosen shr pairs[i].second) and 1 == 1)) i++
        if (i == pairs.size) return 0
        val (a, b) = pairs[i]
        return 1 + minOf(minCover(pairs, i + 1, chosen or (1 shl a)), minCover(pairs, i + 1, chosen or (1 shl b)))
    }
}
