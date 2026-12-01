package dev.kevin.kevamarre.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Thème du jeu : palette de jour ou de nuit, typographie embarquée, Material 3 pour les composants système. */
@Composable
fun KevAmarreTheme(
    night: Boolean = false,
    content: @Composable () -> Unit,
) {
    val p = if (night) NightPalette else DayPalette
    val scheme =
        if (night) {
            darkColorScheme(primary = p.action, onPrimary = p.onAction, background = p.seaBottom, surface = p.paper, onSurface = p.ink)
        } else {
            lightColorScheme(primary = p.action, onPrimary = p.onAction, background = p.seaTop, surface = p.paper, onSurface = p.ink)
        }
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalPalette provides p, LocalKevTypography provides kevTypography(p), content = content)
    }
}

/** Accès court : `KevTheme.type.title`, `KevTheme.colors.ink`. */
object KevTheme {
    val type: KevTypography
        @Composable @ReadOnlyComposable
        get() = LocalKevTypography.current

    val colors: Palette
        @Composable @ReadOnlyComposable
        get() = LocalPalette.current
}
