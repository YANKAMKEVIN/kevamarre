package dev.kevin.kevamarre.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.dp
import dev.kevin.kevamarre.ui.components.BuoyLettering
import dev.kevin.kevamarre.ui.components.LocalFast
import dev.kevin.kevamarre.ui.components.drawRingBuoy
import dev.kevin.kevamarre.ui.components.drawRope
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Spacing

/**
 * Le titre du jeu en lettrage de bouée : deux flotteurs rouges et blancs enfilés sur un même cordage, et une
 * bouée couronne. À l'ouverture, l'ensemble tangue au bout de son cordage puis se pose ([BuoySway]) ;
 * en mode rapide (parcours automatisés, animations coupées), il est posé d'emblée. Au repos, rien ne bouge.
 * [title] : le nom sur deux lignes, séparées par un retour à la ligne.
 */
@Composable
fun BuoyTitle(
    title: String,
    modifier: Modifier = Modifier,
) {
    val p = KevTheme.colors
    val fast = LocalFast.current
    val clock = remember { Animatable(if (fast) BuoySway.DURATION_MS.toFloat() else 0f) }
    LaunchedEffect(fast) {
        if (fast) return@LaunchedEffect
        clock.animateTo(BuoySway.DURATION_MS.toFloat(), tween(BuoySway.DURATION_MS - clock.value.toInt(), easing = LinearEasing))
    }
    val lines = title.split('\n').map { it.trim().uppercase() }
    // Lu tel qu'écrit dans le texte (pas en capitales, que certaines voix épellent).
    val spoken = title.replace('\n', ' ')
    Column(
        modifier
            .clearAndSetSemantics {
                testTag = "titre"
                contentDescription = spoken
                heading()
            }.graphicsLayer {
                // Seule la couche bouge pendant le tangage : aucune recomposition, aucun redessin du contenu.
                val elapsed = clock.value
                rotationZ = BuoySway.angle(elapsed)
                translationY = -BuoySway.lift(elapsed) * size.height
                transformOrigin = TransformOrigin(0.5f, 0f)
            }.drawBehind {
                // Le cordage qui tient les flotteurs, du haut jusque sous le dernier.
                val x = size.width / 2
                val rope =
                    Path().apply {
                        moveTo(x, 0f)
                        lineTo(x, size.height - ROPE_END.toPx())
                    }
                drawRope(rope, ROPE.toPx(), p)
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Spacer(Modifier.height(HANG))
        BuoyLettering(lines.first(), KevTheme.type.display)
        if (lines.size > 1) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Spacer(Modifier.size(RING))
                BuoyLettering(lines.drop(1).joinToString(" "), KevTheme.type.title)
                Canvas(Modifier.size(RING)) { drawRingBuoy(Offset(size.width / 2, size.height / 2), size.minDimension / 2, p) }
            }
        }
    }
}

private val HANG = 10.dp
private val ROPE = 5.dp
private val ROPE_END = 12.dp
private val RING = 44.dp
