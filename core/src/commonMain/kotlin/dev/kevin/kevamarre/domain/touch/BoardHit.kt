package dev.kevin.kevamarre.domain.touch

import dev.kevin.kevamarre.domain.model.Board
import dev.kevin.kevamarre.domain.model.Geometry
import dev.kevin.kevamarre.domain.model.Level
import dev.kevin.kevamarre.domain.model.Point
import dev.kevin.kevamarre.domain.rules.Rules
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.roundToInt

/** Ce que le doigt a saisi en se posant sur le quai. Chaque cas a sa réponse : aucun toucher n'est muet. */
sealed interface Grab {
    /** Un bout de cordage libre de bouger. */
    data class End(
        val rope: Int,
        val end: Int,
    ) : Grab

    /** Un cordage coincé sous d'autres ([by]). */
    data class Pinned(
        val rope: Int,
        val by: List<Int>,
    ) : Grab

    /** Un bout rouillé. */
    data class Locked(
        val rope: Int,
        val end: Int,
    ) : Grab

    /** Le moyeu d'un cabestan (ou une de ses bittes libres) : on le fait tourner. */
    data class Hub(
        val capstan: Int,
    ) : Grab

    /** Une bitte enchaînée ; [key] est le cordage à libérer pour l'ouvrir. */
    data class Chained(
        val bollard: Int,
        val key: Int,
    ) : Grab

    /** Une bitte libre (rien à saisir). */
    data class Free(
        val bollard: Int,
    ) : Grab

    /** L'eau. */
    data object Water : Grab
}

/** Pourquoi une bitte refuse un bout. */
enum class Refusal { OCCUPIED, CHAINED }

/**
 * Lecture des gestes sur le quai, en unités de quai (indépendante de l'écran). Les rayons sont généreux :
 * au moins 48 dp de cible sur un téléphone, et on peut aussi attraper un cordage par son milieu.
 */
object BoardHit {
    const val END_RADIUS = 9.5
    const val ROPE_RADIUS = 5.0
    const val HUB_RADIUS = 7.5
    const val SNAP_RADIUS = 13.0
    private const val FULL_TURN = 2 * PI

    fun nearestBollard(
        level: Level,
        p: Point,
        radius: Double,
    ): Int? =
        level.bollards.indices
            .minByOrNull { level.bollards[it].distanceTo(p) }
            ?.takeIf { level.bollards[it].distanceTo(p) <= radius }

    /** Ce que saisit un doigt posé en [p]. */
    fun grab(
        board: Board,
        p: Point,
    ): Grab {
        val level = board.level
        level.capstans.forEachIndexed { i, c -> if (c.center(level.bollards).distanceTo(p) <= HUB_RADIUS) return Grab.Hub(i) }
        nearestBollard(level, p, END_RADIUS)?.let { return atBollard(board, it) }
        val rope = ropeNear(board, p) ?: return Grab.Water
        val ends = listOf(0, 1).sortedBy { level.bollards[board.end(rope, it)].distanceTo(p) }
        val end = ends.firstOrNull { !level.ropes[rope].locked(it) } ?: return Grab.Locked(rope, ends.first())
        return classify(board, rope, end)
    }

    /** Ce que désigne la bitte [bollard] (toucher simple, lecteur d'écran, tests). */
    fun atBollard(
        board: Board,
        bollard: Int,
    ): Grab {
        val level = board.level
        val at = board.endAt(bollard)
        if (at != null) return classify(board, at.first, at.second)
        if (Rules.isChained(board, bollard)) return Grab.Chained(bollard, level.chains.getValue(bollard))
        val capstan = level.capstanOf(bollard)
        return if (capstan >= 0) Grab.Hub(capstan) else Grab.Free(bollard)
    }

    private fun classify(
        board: Board,
        rope: Int,
        end: Int,
    ): Grab {
        if (board.level.ropes[rope].locked(end)) return Grab.Locked(rope, end)
        val by = Rules.pinnedBy(board, rope)
        return if (by.isEmpty()) Grab.End(rope, end) else Grab.Pinned(rope, by)
    }

    /** Cordage le plus haut dans la pile qui passe sous le doigt. */
    private fun ropeNear(
        board: Board,
        p: Point,
    ): Int? =
        board.stack.lastOrNull { r ->
            val b = board.level.bollards
            Geometry.distanceToSegment(p, b[board.end(r, 0)], b[board.end(r, 1)]) <= ROPE_RADIUS
        }

    /** Bitte où s'amarrerait un bout lâché en [p], ou null. */
    fun dropTarget(
        board: Board,
        p: Point,
    ): Int? =
        board.level.bollards.indices
            .filter { Rules.canMoor(board, it) && board.level.bollards[it].distanceTo(p) <= SNAP_RADIUS }
            .minByOrNull { board.level.bollards[it].distanceTo(p) }

    /** Bitte visée mais qui refuse le bout lâché en [p] (pour l'expliquer au joueur), ou null. */
    fun refusal(
        board: Board,
        p: Point,
        from: Int,
    ): Pair<Int, Refusal>? {
        val b = nearestBollard(board.level, p, END_RADIUS)?.takeIf { it != from } ?: return null
        return when {
            Rules.isChained(board, b) -> b to Refusal.CHAINED
            b in board.ends -> b to Refusal.OCCUPIED
            else -> null
        }
    }

    /** Angle (radians) du point [p] vu du moyeu du cabestan. */
    fun angle(
        level: Level,
        capstan: Int,
        p: Point,
    ): Double {
        val c = level.capstans[capstan].center(level.bollards)
        return atan2(p.y - c.y, p.x - c.x)
    }

    /** Écart d'angle signé entre deux positions du doigt, ramené dans ]-π, π]. */
    fun delta(
        from: Double,
        to: Double,
    ): Double {
        var d = (to - from) % FULL_TURN
        if (d > PI) d -= FULL_TURN
        if (d <= -PI) d += FULL_TURN
        return d
    }

    /**
     * Nombre de crans (sens des aiguilles d'une montre, entre 0 et slots-1) pour une rotation de [turned] radians.
     * L'axe y de l'écran descend : un angle positif tourne dans le sens des aiguilles.
     */
    fun steps(
        slots: Int,
        turned: Double,
    ): Int {
        val raw = (turned / (FULL_TURN / slots)).roundToInt()
        return ((raw % slots) + slots) % slots
    }
}
