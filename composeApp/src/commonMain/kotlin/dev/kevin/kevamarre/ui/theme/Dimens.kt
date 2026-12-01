package dev.kevin.kevamarre.ui.theme

import androidx.compose.ui.unit.dp

/** Espacements (jetons) : jamais de valeur en dur dans les écrans. */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp
}

/** Tailles des éléments récurrents. Toute cible tactile fait au moins 48 dp. */
object Dimens {
    val mainButtonWidth = 264.dp
    val mainButtonHeight = 60.dp
    val buttonHeight = 52.dp
    val buttonLip = 5.dp
    val iconButton = 52.dp
    val icon = 24.dp
    val chip = 36.dp
    val tile = 58.dp
    val star = 18.dp
    val starBig = 54.dp
    val token = 26.dp
    val mascot = 132.dp
    val mascotSmall = 54.dp
    val flag = 84.dp
    val border = 2.dp
    val contentMaxWidth = 520.dp
    val cardRadius = 22.dp
    val sheetRadius = 28.dp
    val minTouch = 48.dp

    /** Hauteur de l'écran où se pose le haut du bouton principal (son centre tombe vers 75 %). */
    const val MAIN_BUTTON_AT = 0.715f
}
