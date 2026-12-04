package dev.kevin.kevamarre.ui.board

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.kevin.kevamarre.domain.model.Board
import dev.kevin.kevamarre.domain.model.Move
import dev.kevin.kevamarre.domain.rules.Rules
import dev.kevin.kevamarre.domain.scene.BoardScene
import dev.kevin.kevamarre.domain.touch.BoardHit
import dev.kevin.kevamarre.presentation.game.BoardFx
import dev.kevin.kevamarre.presentation.game.GameEvent
import dev.kevin.kevamarre.presentation.game.Selection
import dev.kevin.kevamarre.resources.Res
import dev.kevin.kevamarre.resources.board_description
import dev.kevin.kevamarre.resources.bollard_chained
import dev.kevin.kevamarre.resources.bollard_free
import dev.kevin.kevamarre.resources.bollard_rope
import dev.kevin.kevamarre.resources.capstan_description
import dev.kevin.kevamarre.ui.text.ropeName
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Palette
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.stringResource
import kotlin.math.max
import kotlin.math.roundToInt

/** Ce que le quai montre en plus de l'état du jeu. */
data class BoardMarks(
    val selection: Selection? = null,
    val hint: Move? = null,
)

/** État d'affichage propre au quai : horloge des animations, compteur de redessins, bitte visée. */
private class BoardClock {
    val time: MutableLongState = mutableLongStateOf(0L)
    val redraws: MutableIntState = mutableIntStateOf(0)
    val aim: MutableIntState = mutableIntStateOf(-1)
    var handledFx = 0L
    var releaseIn = 0

    fun redraw() {
        redraws.intValue++
    }
}

/**
 * Le quai : pieux, bittes, cabestans et cordages, dessinés sur un seul calque redessiné seulement quand
 * quelque chose bouge (aucune recomposition par image). Les gestes sont lus en unités de quai, et chaque
 * bitte a son nœud accessible (lecteur d'écran, jeu sans glisser, tests automatisés).
 */
@Composable
fun BoardView(
    board: Board,
    fx: BoardFx?,
    marks: BoardMarks,
    fast: Boolean,
    onEvent: (GameEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = KevTheme.colors
    val scene = remember { BoardScene(board) }
    val clock = remember { BoardClock() }
    val latestBoard by rememberUpdatedState(board)
    val latestMarks by rememberUpdatedState(marks)
    val event by rememberUpdatedState(onEvent)
    SceneClock(scene, clock, board, fx, marks, fast)
    val description = stringResource(Res.string.board_description)
    BoxWithConstraints(modifier.semantics { contentDescription = description }) {
        val geo =
            remember(constraints.maxWidth, constraints.maxHeight) {
                BoardGeometry(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
            }
        val host =
            remember(geo) {
                GestureHost(
                    geo = geo,
                    scene = scene,
                    board = { latestBoard },
                    onEvent = { event(it) },
                    onAim = { clock.aim.intValue = it },
                    onPlayed = { clock.releaseIn = RELEASE_FRAMES },
                    redraw = clock::redraw,
                )
            }
        Spacer(
            Modifier.fillMaxSize().boardGestures(host).drawBehind {
                // Lire le compteur abonne ce calque aux redessins demandés par les gestes.
                if (clock.redraws.intValue < 0) return@drawBehind
                paintBoard(geo, scene, p, BoardLook(latestBoard, latestMarks, clock.time.longValue, clock.aim.intValue, !fast))
            },
        )
        BollardNodes(geo, board, onEvent)
    }
}

/** Ce qu'il faut dessiner à cet instant : l'état du jeu, les repères, l'heure et la bitte visée. */
private class BoardLook(
    val board: Board,
    val marks: BoardMarks,
    val time: Long,
    val aim: Int,
    val animated: Boolean,
)

private fun DrawScope.paintBoard(
    geo: BoardGeometry,
    scene: BoardScene,
    p: Palette,
    look: BoardLook,
) {
    val board = look.board
    val frame = scene.frame(look.time)
    val shown = scene.board
    val u = geo.scale
    val pulse = if (look.animated) triangle(look.time, PULSE_MS) else 0f
    paintQuay(geo, shown, frame, p)
    val held = frame.ropes.any { it.held >= 0 }
    if (held || look.marks.selection != null) {
        for (i in board.level.bollards.indices) {
            if (Rules.canMoor(board, i)) paintTarget(geo.px(board.level.bollards[i]), u, p, aimed = i == look.aim, pulse = pulse)
        }
    }
    frame.ropes.forEach { paintRope(geo, it, p, grabbable = Rules.pinnedBy(shown, it.rope).isEmpty()) }
    paintChains(geo, shown, frame, p)
    frame.pops.forEach { paintPop(geo, it) }
    look.marks.selection?.takeIf { !board.isFreed(it.rope) }?.let {
        paintSelection(geo.px(board.level.bollards[board.end(it.rope, it.end)]), u, p, pulse)
    }
    val hint = look.marks.hint
    if (hint != null && !held && !scene.isBusy(look.time)) {
        paintHint(geo, board, hint, p, if (look.animated) (look.time % HINT_MS) / HINT_MS.toFloat() else HINT_STILL)
    }
}

/** Va-et-vient entre 0 et 1 sur [period] millisecondes. */
private fun triangle(
    time: Long,
    period: Long,
): Float {
    val t = (time % period) / period.toFloat()
    return if (t < 0.5f) t * 2 else (1 - t) * 2
}

/**
 * Horloge de la scène. En jeu : à chaque image, elle prend les effets du dernier geste et ne redessine que si
 * quelque chose bouge. En mode rapide (parcours automatisés) : aucune image, recalage à chaque geste.
 */
@Composable
private fun SceneClock(
    scene: BoardScene,
    clock: BoardClock,
    board: Board,
    fx: BoardFx?,
    marks: BoardMarks,
    fast: Boolean,
) {
    val latestBoard by rememberUpdatedState(board)
    val latestFx by rememberUpdatedState(fx)
    val latestMarks by rememberUpdatedState(marks)
    if (fast) {
        LaunchedEffect(board, fx?.id, marks) {
            scene.reset(board)
            clock.redraw()
        }
        return
    }
    LaunchedEffect(Unit) {
        var wasBusy = false
        while (true) {
            val idle =
                withInfiniteAnimationFrameMillis { now ->
                    val changed = takeFx(scene, clock, latestFx, latestBoard, now)
                    if (clock.releaseIn > 0 && --clock.releaseIn == 0) {
                        scene.release()
                        clock.redraw()
                    }
                    val busy = scene.isBusy(now)
                    val m = latestMarks
                    val moving = changed || busy || wasBusy || scene.isHeld || clock.releaseIn > 0
                    val marked = m.hint != null || m.selection != null
                    if (moving || marked) clock.time.longValue = now
                    wasBusy = busy
                    !moving && !marked
                }
            // Quai immobile : plus aucune image n'est demandée jusqu'au prochain geste, effet ou repère.
            if (idle) {
                val calm = WakeKey(latestFx?.id, latestMarks, latestBoard, clock.redraws.intValue)
                snapshotFlow { WakeKey(latestFx?.id, latestMarks, latestBoard, clock.redraws.intValue) }.first { it != calm }
            }
        }
    }
}

/** Ce qui réveille l'horloge du quai : un effet, un repère, un nouvel état ou un geste en cours. */
private data class WakeKey(
    val fx: Long?,
    val marks: BoardMarks,
    val board: Board,
    val redraws: Int,
)

/** Passe à la scène l'effet du dernier geste, une seule fois. Vrai s'il y avait du nouveau. */
private fun takeFx(
    scene: BoardScene,
    clock: BoardClock,
    fx: BoardFx?,
    board: Board,
    now: Long,
): Boolean {
    if (fx == null || fx.id == clock.handledFx) {
        if (scene.board !== board && !scene.isBusy(now) && fx?.id == clock.handledFx) scene.reset(board)
        return false
    }
    clock.handledFx = fx.id
    when (fx) {
        is BoardFx.Played -> scene.play(fx.before, fx.move, fx.waves.flatten(), board, now)
        is BoardFx.Refused -> scene.refuse(fx.ropes, fx.bollard, now)
        is BoardFx.Reset -> scene.reset(board)
    }
    clock.releaseIn = 0
    return true
}

/** Nœuds invisibles posés sur chaque bitte et chaque moyeu : lecteur d'écran, jeu sans glisser, tests. */
@Composable
private fun BollardNodes(
    geo: BoardGeometry,
    board: Board,
    onEvent: (GameEvent) -> Unit,
) {
    val density = LocalDensity.current
    val side = with(density) { max(NODE_UNITS * geo.scale, MIN_NODE.dp.toPx()) }
    val sideDp = with(density) { side.toDp() }
    val level = board.level
    level.bollards.forEachIndexed { i, point ->
        val at = geo.px(point)
        val rope = board.endAt(i)?.first
        val text =
            when {
                rope != null -> stringResource(Res.string.bollard_rope, i + 1, ropeName(rope))
                Rules.isChained(board, i) -> stringResource(Res.string.bollard_chained, i + 1)
                else -> stringResource(Res.string.bollard_free, i + 1)
            }
        Box(
            Modifier
                .offset { IntOffset((at.x - side / 2).roundToInt(), (at.y - side / 2).roundToInt()) }
                .size(sideDp)
                .testTag("bitte-$i")
                .semantics {
                    contentDescription = text
                    role = Role.Button
                    onClick {
                        onEvent(GameEvent.BollardTapped(i))
                        true
                    }
                },
        )
    }
    level.capstans.forEachIndexed { i, capstan ->
        val at = geo.px(capstan.center(level.bollards))
        val text = stringResource(Res.string.capstan_description, i + 1)
        val hub = with(density) { max(BoardHit.HUB_RADIUS.toFloat() * 2 * geo.scale, MIN_NODE.dp.toPx()) }
        Box(
            Modifier
                .offset { IntOffset((at.x - hub / 2).roundToInt(), (at.y - hub / 2).roundToInt()) }
                .size(with(density) { hub.toDp() })
                .testTag("cabestan-$i")
                .semantics {
                    contentDescription = text
                    role = Role.Button
                    onClick {
                        onEvent(GameEvent.HubTapped(i))
                        true
                    }
                },
        )
    }
}

private const val RELEASE_FRAMES = 4
private const val PULSE_MS = 1100L
private const val HINT_MS = 1700L
private const val HINT_STILL = 0.5f
private const val NODE_UNITS = 12f
private const val MIN_NODE = 48
