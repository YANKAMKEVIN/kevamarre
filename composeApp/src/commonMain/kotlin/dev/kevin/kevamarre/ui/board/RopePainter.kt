package dev.kevin.kevamarre.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.kevin.kevamarre.domain.scene.Pop
import dev.kevin.kevamarre.domain.scene.RopeSprite
import dev.kevin.kevamarre.ui.theme.Palette
import dev.kevin.kevamarre.ui.theme.RopeColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Tailles du dessin, en unités de quai. */
internal object Sizes {
    const val ROPE = 2.7f
    const val ROPE_EDGE = 3.7f
    const val LOOP = 4.4f
    const val LOOP_STROKE = 1.9f
    const val GLYPH = 2.1f
    const val PILE = 5.3f
    const val IRON = 3.5f
    const val CAP = 1.9f
    const val TARGET = 7.2f
    const val HUB = 4.6f
    const val PLATE = 16.5f
}

/**
 * Un cordage : ombre portée, gaine sombre, âme colorée, torons (motif propre au cordage),
 * puis une boucle et une forme à chaque bout. Couleur + motif + forme : lisible sans distinguer les couleurs.
 */
internal fun DrawScope.paintRope(
    geo: BoardGeometry,
    s: RopeSprite,
    p: Palette,
    grabbable: Boolean,
) {
    val u = geo.scale
    val a = geo.px(s.a)
    val b = geo.px(s.b)
    val color = RopeColors.of(s.rope)
    val shade = RopeColors.shade(s.rope)
    val lift = if (s.held >= 0) HELD_LIFT else 1f
    drawLine(
        Color.Black.copy(alpha = SHADOW_ALPHA * s.alpha),
        a + shadow(u, lift),
        b + shadow(u, lift),
        Sizes.ROPE_EDGE * u,
        StrokeCap.Round,
    )
    drawLine(shade.copy(alpha = s.alpha), a, b, Sizes.ROPE_EDGE * u, StrokeCap.Round)
    drawLine(color.copy(alpha = s.alpha), a, b, Sizes.ROPE * u, StrokeCap.Round)
    val pattern = PATTERNS[s.rope % PATTERNS.size]
    drawLine(
        shade.copy(alpha = STRAND_ALPHA * s.alpha),
        a,
        b,
        Sizes.ROPE * u,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(pattern.first * u, pattern.second * u)),
    )
    if (s.flash > 0f) drawLine(Color.White.copy(alpha = s.flash * s.alpha), a, b, Sizes.ROPE_EDGE * u, StrokeCap.Round)
    paintEnd(a, s, u, p, grabbable, held = s.held == 0)
    paintEnd(b, s, u, p, grabbable, held = s.held == 1)
}

private fun shadow(
    u: Float,
    lift: Float,
) = Offset(SHADOW_X * u * lift, SHADOW_Y * u * lift)

private fun DrawScope.paintEnd(
    at: Offset,
    s: RopeSprite,
    u: Float,
    p: Palette,
    grabbable: Boolean,
    held: Boolean,
) {
    val color = RopeColors.of(s.rope).copy(alpha = s.alpha)
    val shade = RopeColors.shade(s.rope).copy(alpha = s.alpha)
    val r = Sizes.LOOP * u * if (held) HELD_SCALE else 1f
    if (held) drawCircle(p.glow.copy(alpha = HELD_GLOW), r * HELD_HALO, at)
    drawCircle(shade, r, at, style = Stroke((Sizes.LOOP_STROKE + EDGE) * u))
    drawCircle(color, r, at, style = Stroke(Sizes.LOOP_STROKE * u))
    if (grabbable &&
        !held
    ) {
        drawCircle(p.glow.copy(alpha = GRAB_ALPHA * s.alpha), r + (Sizes.LOOP_STROKE + EDGE) * u, at, style = Stroke(EDGE * u))
    }
    val glyph = glyphPath(s.rope, at, Sizes.GLYPH * u)
    drawPath(glyph, shade, style = Stroke(EDGE * u * 2))
    drawPath(glyph, color)
    if (s.flash > 0f) drawCircle(Color.White.copy(alpha = s.flash * s.alpha), r, at, style = Stroke(Sizes.LOOP_STROKE * u))
}

/** Éclat d'un cordage qui se libère : un anneau qui s'ouvre et des étincelles. */
internal fun DrawScope.paintPop(
    geo: BoardGeometry,
    pop: Pop,
) {
    val u = geo.scale
    val at = geo.px(pop.at)
    val color = RopeColors.of(pop.rope)
    val fade = 1f - pop.progress
    val r = (Sizes.LOOP + POP_GROW * pop.progress) * u
    drawCircle(color.copy(alpha = fade), r, at, style = Stroke(POP_STROKE * u * fade + 1f))
    for (i in 0 until SPARKS) {
        val angle = 2 * PI * i / SPARKS + pop.rope
        val dir = Offset(cos(angle).toFloat(), sin(angle).toFloat())
        drawLine(Color.White.copy(alpha = fade), at + dir * (r * SPARK_FROM), at + dir * (r * SPARK_TO), SPARK_STROKE * u, StrokeCap.Round)
    }
}

/** Longueurs (trait, vide) des torons de chaque cordage, en unités de quai. */
private val PATTERNS = listOf(1.0f to 1.8f, 2.4f to 1.4f, 0.6f to 1.1f, 3.4f to 1.2f, 1.6f to 0.9f, 0.9f to 2.8f, 2.0f to 2.0f)

private const val SHADOW_ALPHA = 0.2f
private const val SHADOW_X = 0.5f
private const val SHADOW_Y = 0.9f
private const val STRAND_ALPHA = 0.5f
private const val EDGE = 0.5f
private const val HELD_LIFT = 2.4f
private const val HELD_SCALE = 1.25f
private const val HELD_HALO = 1.9f
private const val HELD_GLOW = 0.35f
private const val GRAB_ALPHA = 0.75f
private const val POP_GROW = 9f
private const val POP_STROKE = 1.6f
private const val SPARKS = 6
private const val SPARK_FROM = 1.15f
private const val SPARK_TO = 1.5f
private const val SPARK_STROKE = 0.7f
