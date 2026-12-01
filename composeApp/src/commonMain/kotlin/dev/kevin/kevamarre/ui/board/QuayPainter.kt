package dev.kevin.kevamarre.ui.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.kevin.kevamarre.domain.model.Board
import dev.kevin.kevamarre.domain.model.Level
import dev.kevin.kevamarre.domain.model.Point
import dev.kevin.kevamarre.domain.rules.Rules
import dev.kevin.kevamarre.domain.scene.Frame
import dev.kevin.kevamarre.ui.theme.Palette
import dev.kevin.kevamarre.ui.theme.RopeColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Le ponton de bois qui porte les cabestans (en bas du quai). */
internal fun DrawScope.paintDeck(
    geo: BoardGeometry,
    level: Level,
    p: Palette,
) {
    if (level.capstans.isEmpty()) return
    val u = geo.scale
    val top = geo.px(Point(DECK_LEFT, DECK_TOP))
    val size = Size((DECK_RIGHT - DECK_LEFT).toFloat() * u, (DECK_BOTTOM - DECK_TOP).toFloat() * u)
    val r = CornerRadius(DECK_RADIUS * u)
    drawRoundRect(Color.Black.copy(alpha = SHADOW), top + Offset(0f, u), size, r)
    drawRoundRect(p.woodDark, top, size, r)
    drawRoundRect(p.wood, top + Offset(INSET * u, INSET * u), Size(size.width - 2 * INSET * u, size.height - 2 * INSET * u), r)
    for (i in 1 until PLANKS) {
        val y = top.y + size.height * i / PLANKS
        drawLine(p.woodDark.copy(alpha = PLANK_ALPHA), Offset(top.x + 2 * u, y), Offset(top.x + size.width - 2 * u, y), PLANK_STROKE * u)
    }
}

/** Le plateau d'un cabestan, ses rayons vers ses bittes et son moyeu fléché (il se touche pour tourner). */
internal fun DrawScope.paintCapstan(
    geo: BoardGeometry,
    level: Level,
    capstan: Int,
    angle: Double,
    p: Palette,
) {
    val u = geo.scale
    val c = level.capstans[capstan]
    val center = geo.px(c.center(level.bollards))
    drawCircle(Color.Black.copy(alpha = SHADOW), Sizes.PLATE * u, center + Offset(0f, u))
    drawCircle(p.ironDark, Sizes.PLATE * u, center)
    drawCircle(p.woodLight, (Sizes.PLATE - INSET) * u, center)
    drawCircle(p.wood, (Sizes.PLATE - 3 * INSET) * u, center)
    val angles = List(level.capstans.size) { if (it == capstan) angle else 0.0 }
    c.slots.forEach { slot ->
        drawLine(p.woodDark, center, geo.px(bollardAt(level, slot, angles)), SPOKE * u, StrokeCap.Round)
    }
    drawCircle(p.ironDark, (Sizes.HUB + INSET) * u, center)
    drawCircle(p.gold, Sizes.HUB * u, center)
    // Flèche tournante : le moyeu se touche (ou se fait glisser) pour tourner d'un cran.
    val r = Sizes.HUB * ARROW_R * u
    val turn = (angle * 180 / PI).toFloat()
    val box = Offset(center.x - r, center.y - r)
    drawArc(
        p.ironDark,
        turn - ARROW_START,
        ARROW_SWEEP,
        false,
        box,
        Size(2 * r, 2 * r),
        style = Stroke(ARROW_STROKE * u, cap = StrokeCap.Round),
    )
    val tip = angle + (ARROW_SWEEP - ARROW_START) * PI / 180
    val at = center + Offset(cos(tip).toFloat(), sin(tip).toFloat()) * r
    // Pointe : deux traits qui reviennent en arrière le long de la tangente.
    for (side in listOf(-1.0, 1.0)) {
        val back = tip - PI / 2 + side * ARROW_OPEN
        drawLine(
            p.ironDark,
            at,
            at + Offset(cos(back).toFloat(), sin(back).toFloat()) * (ARROW_HEAD * u),
            ARROW_STROKE * u,
            StrokeCap.Round,
        )
    }
}

/** Une bitte d'amarrage sur son pieu de bois ; rouillée si un bout y est grippé. */
internal fun DrawScope.paintBollard(
    at: Offset,
    u: Float,
    p: Palette,
    rusty: Boolean,
    onCapstan: Boolean,
) {
    if (!onCapstan) {
        drawCircle(Color.Black.copy(alpha = SHADOW), Sizes.PILE * u, at + Offset(0.4f * u, 1.1f * u))
        drawCircle(p.woodDark, Sizes.PILE * u, at)
        drawCircle(p.wood, (Sizes.PILE - INSET) * u, at)
        drawCircle(p.woodLight, (Sizes.PILE - INSET) * u * RING, at, style = Stroke(RING_STROKE * u))
    }
    val body = if (rusty) p.rust else p.iron
    drawCircle(p.ironDark, (Sizes.IRON + 0.4f) * u, at)
    drawCircle(body, Sizes.IRON * u, at)
    drawCircle(if (rusty) p.woodLight else p.ironLight, Sizes.CAP * u, at + Offset(-0.5f * u, -0.6f * u))
    if (rusty) {
        // Rivets de rouille : ce bout ne bougera pas.
        for (i in 0 until RIVETS) {
            val a = 2 * PI * i / RIVETS + PI / 4
            drawCircle(p.ironDark, RIVET * u, at + Offset(cos(a).toFloat(), sin(a).toFloat()) * (Sizes.IRON * RIVET_AT * u))
        }
    }
}

/** Chaîne et cadenas sur une bitte fermée ; l'anneau prend la couleur du cordage qui l'ouvre. */
internal fun DrawScope.paintChain(
    at: Offset,
    u: Float,
    p: Palette,
    key: Int,
) {
    val r = Sizes.PILE * u
    val links = PathEffect.dashPathEffect(floatArrayOf(LINK * u, LINK_GAP * u))
    for (sign in listOf(-1f, 1f)) {
        val d = Offset(r, r * sign) * CHAIN_SPAN
        drawLine(p.ironDark, at - d, at + d, CHAIN_STROKE * u, StrokeCap.Round)
        drawLine(p.ironLight, at - d, at + d, CHAIN_STROKE * u * 0.5f, StrokeCap.Round, pathEffect = links)
    }
    drawCircle(RopeColors.shade(key), (Sizes.IRON + 0.5f) * u, at)
    drawCircle(RopeColors.of(key), Sizes.IRON * u, at)
    // Cadenas
    val w = PADLOCK * u
    drawArc(
        p.ironDark,
        180f,
        180f,
        false,
        Offset(at.x - w * 0.5f, at.y - w * 1.05f),
        Size(w, w * 1.1f),
        style = Stroke(0.7f * u, cap = StrokeCap.Round),
    )
    drawRoundRect(p.ironDark, Offset(at.x - w * 0.8f, at.y - w * 0.5f), Size(w * 1.6f, w * 1.25f), CornerRadius(0.5f * u))
}

/** Bitte où un bout peut s'amarrer : anneau qui respire ; plein quand le doigt la vise. */
internal fun DrawScope.paintTarget(
    at: Offset,
    u: Float,
    p: Palette,
    aimed: Boolean,
    pulse: Float,
) {
    val r = (Sizes.TARGET + pulse * TARGET_PULSE) * u
    if (aimed) drawCircle(p.glow.copy(alpha = AIM_FILL), r * AIM_SCALE, at)
    drawCircle(
        p.glow.copy(alpha = if (aimed) 1f else TARGET_ALPHA),
        r * if (aimed) AIM_SCALE else 1f,
        at,
        style = Stroke(TARGET_STROKE * u, pathEffect = if (aimed) null else PathEffect.dashPathEffect(floatArrayOf(1.6f * u, 1.3f * u))),
    )
}

/** Bittes rouillées (un bout grippé y est amarré) de l'état [board]. */
internal fun rustyBollards(board: Board): Set<Int> {
    val out = HashSet<Int>()
    board.level.ropes.forEachIndexed { r, spec ->
        if (!board.isFreed(r)) for (e in 0..1) if (spec.locked(e)) out += board.end(r, e)
    }
    return out
}

/** Dessine les pieux, bittes et cabestans (sous les cordages). */
internal fun DrawScope.paintQuay(
    geo: BoardGeometry,
    board: Board,
    frame: Frame,
    p: Palette,
) {
    val level = board.level
    val u = geo.scale
    paintDeck(geo, level, p)
    level.capstans.indices.forEach { paintCapstan(geo, level, it, frame.capstanAngles.getOrElse(it) { 0.0 }, p) }
    val rusty = rustyBollards(board)
    for (i in level.bollards.indices) {
        var at = geo.px(bollardAt(level, i, frame.capstanAngles))
        if (frame.shaken == i) at += Offset(frame.shake.toFloat() * u, 0f)
        paintBollard(at, u, p, i in rusty, level.capstanOf(i) >= 0)
    }
}

/** Dessine les chaînes des bittes encore fermées (par-dessus les cordages). */
internal fun DrawScope.paintChains(
    geo: BoardGeometry,
    board: Board,
    frame: Frame,
    p: Palette,
) {
    board.level.chains.forEach { (bollard, key) ->
        if (!Rules.isChained(board, bollard)) return@forEach
        var at = geo.px(board.level.bollards[bollard])
        if (frame.shaken == bollard) at += Offset(frame.shake.toFloat() * geo.scale, 0f)
        paintChain(at, geo.scale, p, key)
    }
}

private const val DECK_LEFT = 3.0
private const val DECK_RIGHT = 97.0
private const val DECK_TOP = 86.5
private const val DECK_BOTTOM = 119.0
private const val DECK_RADIUS = 4f
private const val PLANKS = 5
private const val PLANK_ALPHA = 0.45f
private const val PLANK_STROKE = 0.35f
private const val SHADOW = 0.2f
private const val INSET = 0.8f
private const val SPOKE = 2.2f
private const val RING = 0.62f
private const val RING_STROKE = 0.45f
private const val RIVETS = 4
private const val RIVET = 0.55f
private const val RIVET_AT = 0.68f
private const val ARROW_R = 0.56f
private const val ARROW_START = 60f
private const val ARROW_SWEEP = 250f
private const val ARROW_STROKE = 0.9f
private const val ARROW_HEAD = 1.5f
private const val ARROW_OPEN = 0.6
private const val LINK = 1.1f
private const val LINK_GAP = 0.8f
private const val CHAIN_SPAN = 0.95f
private const val CHAIN_STROKE = 1.7f
private const val PADLOCK = 1.9f
private const val TARGET_PULSE = 0.9f
private const val TARGET_ALPHA = 0.8f
private const val TARGET_STROKE = 0.75f
private const val AIM_FILL = 0.3f
private const val AIM_SCALE = 1.12f
