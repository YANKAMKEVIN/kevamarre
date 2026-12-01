package dev.kevin.kevamarre.domain.scene

import dev.kevin.kevamarre.domain.model.Board
import dev.kevin.kevamarre.domain.model.Move
import dev.kevin.kevamarre.domain.model.Point
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.round
import kotlin.math.sin

/** Un cordage tel qu'il se dessine à un instant donné (en unités de quai). */
data class RopeSprite(
    val rope: Int,
    val a: Point,
    val b: Point,
    val alpha: Float = 1f,
    /** Éclat du refus, de 0 à 1 (le cordage clignote). */
    val flash: Float = 0f,
    /** Bout tenu par le doigt (0 ou 1), ou -1. */
    val held: Int = -1,
)

/** Anneau qui s'ouvre là où un cordage vient de se libérer. */
data class Pop(
    val rope: Int,
    val at: Point,
    val progress: Float,
)

/** Une image du quai. */
data class Frame(
    /** Cordages du dessous vers le dessus. */
    val ropes: List<RopeSprite>,
    val pops: List<Pop> = emptyList(),
    /** Bitte qui tremble (refus) et son décalage horizontal, en unités de quai. */
    val shaken: Int? = null,
    val shake: Double = 0.0,
    /** Angle de rotation en cours de chaque cabestan (radians), pour dessiner son plateau. */
    val capstanAngles: List<Double> = emptyList(),
)

/**
 * La scène du quai : transforme l'état du jeu et les gestes en images, en fonction du temps seulement
 * (aucune dépendance à l'écran). Un geste joué glisse jusqu'à sa bitte, puis les cordages libérés
 * se rétractent l'un après l'autre ; un geste refusé fait clignoter ce qui gêne.
 */
class BoardScene(
    board: Board,
) {
    var board: Board = board
        private set

    private var play: Play? = null
    private var refusal: Refused? = null
    private var dragEnd: DragEnd? = null
    private var dragTurn: DragTurn? = null

    private class Play(
        val start: Long,
        val before: Board,
        val move: Move,
        val freed: List<Int>,
        /** Point de départ du bout tiré (là où le doigt l'a lâché), ou angle de départ du cabestan. */
        val from: Point?,
        val fromAngle: Double,
    )

    private class Refused(
        val start: Long,
        val ropes: List<Int>,
        val bollard: Int?,
    )

    private class DragEnd(
        val rope: Int,
        val end: Int,
        val at: Point,
    )

    private class DragTurn(
        val capstan: Int,
        val angle: Double,
    )

    /** Recale la scène sur [board], sans animation (annulation, nouveau départ, mode rapide). */
    fun reset(board: Board) {
        this.board = board
        play = null
        refusal = null
        dragEnd = null
        dragTurn = null
    }

    /** Le doigt tient le bout [end] du cordage [rope] en [at]. */
    fun hold(
        rope: Int,
        end: Int,
        at: Point,
    ) {
        dragEnd = DragEnd(rope, end, at)
    }

    /** Le doigt fait tourner le cabestan de [angle] radians. */
    fun twist(
        capstan: Int,
        angle: Double,
    ) {
        dragTurn = DragTurn(capstan, angle)
    }

    /** Le doigt lâche sans jouer : tout revient en place. */
    fun release() {
        dragEnd = null
        dragTurn = null
    }

    val isHeld: Boolean get() = dragEnd != null || dragTurn != null

    /** Anime le geste [move] joué depuis [before] ; [after] est l'état une fois les cordages libérés. */
    fun play(
        before: Board,
        move: Move,
        freed: List<Int>,
        after: Board,
        now: Long,
    ) {
        val held = dragEnd?.takeIf { move is Move.Shift && it.rope == move.rope && it.end == move.end }
        val turned = dragTurn?.takeIf { move is Move.Turn && it.capstan == move.capstan }
        play = Play(now, before, move, freed, held?.at, turned?.angle ?: 0.0)
        board = after
        refusal = null
        dragEnd = null
        dragTurn = null
    }

    fun refuse(
        ropes: List<Int>,
        bollard: Int?,
        now: Long,
    ) {
        refusal = Refused(now, ropes, bollard)
    }

    /** Vrai tant qu'une animation est en cours (il faut continuer à redessiner). */
    fun isBusy(now: Long): Boolean {
        val p = play
        val r = refusal
        return (p != null && now - p.start < duration(p)) || (r != null && now - r.start < REFUSE_MS)
    }

    private fun duration(p: Play): Long = if (p.freed.isEmpty()) MOVE_MS else FREE_DELAY_MS + (p.freed.size - 1) * FREE_STAGGER_MS + FREE_MS

    fun frame(now: Long): Frame {
        val p = play
        val base = if (p != null && now - p.start < duration(p)) playing(p, now - p.start) else resting()
        val r = refusal?.takeIf { now - it.start < REFUSE_MS } ?: return base
        val t = (now - r.start).toDouble() / REFUSE_MS
        val fade = 1.0 - t
        val flash = (abs(sin(t * PI * FLASHES)) * fade).toFloat()
        return base.copy(
            ropes = base.ropes.map { if (it.rope in r.ropes) it.copy(flash = flash) else it },
            shaken = r.bollard,
            shake = sin(t * PI * SHAKES) * fade * SHAKE_UNITS,
        )
    }

    private fun resting(): Frame {
        val level = board.level
        val d = dragEnd?.takeIf { !board.isFreed(it.rope) }
        val turn = dragTurn
        val order = if (d == null) board.stack else board.stack - d.rope + d.rope
        val ropes =
            order.map { r ->
                var a = level.bollards[board.end(r, 0)]
                var b = level.bollards[board.end(r, 1)]
                if (turn != null) {
                    a = rotated(board, turn.capstan, board.end(r, 0), turn.angle)
                    b = rotated(board, turn.capstan, board.end(r, 1), turn.angle)
                }
                if (d != null && d.rope == r) {
                    if (d.end == 0) a = d.at else b = d.at
                    RopeSprite(r, a, b, held = d.end)
                } else {
                    RopeSprite(r, a, b)
                }
            }
        return Frame(ropes, capstanAngles = angles(turn?.capstan, turn?.angle ?: 0.0))
    }

    private fun angles(
        capstan: Int?,
        angle: Double,
    ): List<Double> =
        board.level.capstans.indices
            .map { if (it == capstan) angle else 0.0 }

    private fun rotated(
        on: Board,
        capstan: Int,
        bollard: Int,
        angle: Double,
    ): Point {
        val level = on.level
        val c = level.capstans[capstan]
        val p = level.bollards[bollard]
        if (bollard !in c.slots) return p
        val o = c.center(level.bollards)
        val dx = p.x - o.x
        val dy = p.y - o.y
        return Point(o.x + dx * cos(angle) - dy * sin(angle), o.y + dx * sin(angle) + dy * cos(angle))
    }

    private fun playing(
        p: Play,
        elapsed: Long,
    ): Frame {
        val before = p.before
        val level = before.level
        val progress = (elapsed.toDouble() / MOVE_MS).coerceIn(0.0, 1.0)
        val t = easeOut(progress)
        val move = p.move
        val order = if (move is Move.Shift) before.stack - move.rope + move.rope else before.stack
        val sprites = ArrayList<RopeSprite>()
        val pops = ArrayList<Pop>()
        var turnAngle = 0.0
        for (r in order) {
            var a = level.bollards[before.end(r, 0)]
            var b = level.bollards[before.end(r, 1)]
            when (move) {
                is Move.Shift ->
                    if (move.rope == r) {
                        val from = p.from ?: level.bollards[before.end(r, move.end)]
                        val at = lerp(from, level.bollards[move.to], t)
                        if (move.end == 0) a = at else b = at
                    }
                is Move.Turn -> {
                    val full = 2 * PI * move.steps / level.capstans[move.capstan].slots.size
                    // Le plateau rejoint son cran par le plus court chemin depuis l'angle où le doigt l'a lâché.
                    val from = p.fromAngle + 2 * PI * round((full - p.fromAngle) / (2 * PI))
                    turnAngle = from + (full - from) * t
                    a = rotated(before, move.capstan, before.end(r, 0), turnAngle)
                    b = rotated(before, move.capstan, before.end(r, 1), turnAngle)
                }
            }
            val k = p.freed.indexOf(r)
            if (k < 0) {
                sprites += RopeSprite(r, a, b)
                continue
            }
            val leaving = (elapsed - FREE_DELAY_MS - k * FREE_STAGGER_MS).toDouble() / FREE_MS
            if (leaving >= 1.0) continue
            if (leaving <= 0.0) {
                sprites += RopeSprite(r, a, b)
                continue
            }
            val mid = lerp(a, b, 0.5)
            val shrink = leaving * leaving
            sprites += RopeSprite(r, lerp(a, mid, shrink), lerp(b, mid, shrink), alpha = (1.0 - leaving).toFloat())
            pops += Pop(r, a, leaving.toFloat())
            pops += Pop(r, b, leaving.toFloat())
        }
        val turning = (move as? Move.Turn)?.capstan
        // Le plateau finit sa course sur un cran : il se dessine alors comme au repos.
        return Frame(sprites, pops, capstanAngles = angles(turning, if (progress >= 1.0) 0.0 else turnAngle))
    }

    companion object {
        const val MOVE_MS = 220L
        const val FREE_DELAY_MS = 200L
        const val FREE_STAGGER_MS = 150L
        const val FREE_MS = 380L
        const val REFUSE_MS = 480L
        private const val FLASHES = 3
        private const val SHAKES = 6
        private const val SHAKE_UNITS = 1.3

        fun lerp(
            a: Point,
            b: Point,
            t: Double,
        ): Point = Point(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

        /** Arrivée douce avec un léger dépassement (le bout « claque » sur sa bitte). */
        fun easeOut(t: Double): Double {
            val u = t - 1.0
            return 1.0 + OVERSHOOT_3 * u * u * u + OVERSHOOT * u * u
        }

        private const val OVERSHOOT = 1.4
        private const val OVERSHOOT_3 = OVERSHOOT + 1.0
    }
}
