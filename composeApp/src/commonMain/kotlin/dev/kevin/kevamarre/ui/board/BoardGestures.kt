package dev.kevin.kevamarre.ui.board

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import dev.kevin.kevamarre.domain.model.Board
import dev.kevin.kevamarre.domain.model.Move
import dev.kevin.kevamarre.domain.model.Point
import dev.kevin.kevamarre.domain.scene.BoardScene
import dev.kevin.kevamarre.domain.touch.BoardHit
import dev.kevin.kevamarre.domain.touch.Grab
import dev.kevin.kevamarre.presentation.game.GameEvent
import kotlin.math.abs

/** Ce dont les gestes ont besoin : l'état du jeu, la scène à animer, et de quoi prévenir l'écran. */
internal class GestureHost(
    val geo: BoardGeometry,
    val scene: BoardScene,
    val board: () -> Board?,
    val onEvent: (GameEvent) -> Unit,
    /** Bitte visée par le bout tenu (-1 : aucune). */
    val onAim: (Int) -> Unit,
    /** Le doigt a lâché en jouant : la scène garde la pose jusqu'à l'animation du geste. */
    val onPlayed: () -> Unit,
    val redraw: () -> Unit,
)

/**
 * Les gestes du quai. Tirer un bout jusqu'à une bitte libre, tourner un cabestan (glisser autour du moyeu
 * ou le toucher), ou jouer sans glisser : toucher un bout puis une bitte. Tout toucher a une réponse.
 */
internal fun Modifier.boardGestures(host: GestureHost): Modifier =
    pointerInput(host.geo) {
        awaitEachGesture {
            val down = awaitFirstDown()
            val board = host.board() ?: return@awaitEachGesture
            val start = host.geo.units(down.position)
            when (val grab = BoardHit.grab(board, start)) {
                is Grab.End -> pullEnd(host, board, grab, down, start)
                is Grab.Hub -> turnHub(host, board, grab.capstan, down, start)
                is Grab.Free -> {
                    track(down) {}
                    host.onEvent(GameEvent.BollardTapped(grab.bollard))
                }
                Grab.Water -> Unit
                else -> host.onEvent(GameEvent.GrabRefused(grab))
            }
        }
    }

/** Suit le doigt jusqu'à ce qu'il se lève ; renvoie sa dernière position. */
private suspend fun AwaitPointerEventScope.track(
    down: PointerInputChange,
    onMove: (Offset) -> Unit,
): Offset {
    var last = down.position
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
        last = change.position
        if (!change.pressed) break
        onMove(last)
        change.consume()
    }
    return last
}

private suspend fun AwaitPointerEventScope.pullEnd(
    host: GestureHost,
    board: Board,
    grab: Grab.End,
    down: PointerInputChange,
    start: Point,
) {
    val origin = board.end(grab.rope, grab.end)
    var pulled = false
    host.scene.hold(grab.rope, grab.end, start)
    host.redraw()
    val last =
        track(down) { position ->
            val at = host.geo.units(position)
            if (!pulled && at.distanceTo(start) > TAP_SLOP) {
                pulled = true
                host.onEvent(GameEvent.EndGrabbed)
            }
            host.scene.hold(grab.rope, grab.end, at)
            host.onAim(if (pulled) BoardHit.dropTarget(board, at) ?: -1 else -1)
            host.redraw()
        }
    val at = host.geo.units(last)
    val target = BoardHit.dropTarget(board, at)
    host.onAim(-1)
    when {
        !pulled -> {
            host.scene.release()
            host.onEvent(GameEvent.BollardTapped(origin))
        }
        target != null -> {
            host.onPlayed()
            host.onEvent(GameEvent.MoveRequested(Move.Shift(grab.rope, grab.end, target)))
        }
        else -> {
            host.scene.release()
            BoardHit.refusal(board, at, origin)?.let { host.onEvent(GameEvent.DropRefused(it.first, it.second)) }
        }
    }
    host.redraw()
}

private suspend fun AwaitPointerEventScope.turnHub(
    host: GestureHost,
    board: Board,
    capstan: Int,
    down: PointerInputChange,
    start: Point,
) {
    val level = board.level
    var previous = BoardHit.angle(level, capstan, start)
    var turned = 0.0
    var twisting = false
    track(down) { position ->
        val angle = BoardHit.angle(level, capstan, host.geo.units(position))
        turned += BoardHit.delta(previous, angle)
        previous = angle
        if (abs(turned) > TWIST_SLOP) twisting = true
        if (twisting) {
            host.scene.twist(capstan, turned)
            host.redraw()
        }
    }
    val steps = BoardHit.steps(level.capstans[capstan].slots.size, turned)
    when {
        !twisting -> {
            // Sur le moyeu : un cran. Sur une bitte du plateau : comme toute bitte (on peut y amarrer un bout choisi).
            val onHub = level.capstans[capstan].center(level.bollards).distanceTo(start) <= BoardHit.HUB_RADIUS
            val bollard = BoardHit.nearestBollard(level, start, BoardHit.END_RADIUS)
            host.onEvent(if (onHub || bollard == null) GameEvent.HubTapped(capstan) else GameEvent.BollardTapped(bollard))
        }
        steps == 0 -> host.scene.release()
        else -> {
            host.onPlayed()
            host.onEvent(GameEvent.MoveRequested(Move.Turn(capstan, steps)))
        }
    }
    host.redraw()
}

/** En deçà (unités de quai), un appui est un toucher simple, pas un tirage. */
private const val TAP_SLOP = 2.6
private const val TWIST_SLOP = 0.14
