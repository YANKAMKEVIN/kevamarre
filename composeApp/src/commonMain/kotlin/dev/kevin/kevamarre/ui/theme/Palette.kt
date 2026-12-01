package dev.kevin.kevamarre.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Palette de la direction artistique : un port à l'aube (jour) ou sous la lune (nuit).
 * Une seule couleur d'action, le corail, réservée au bouton principal de chaque écran.
 */
@Immutable
data class Palette(
    val night: Boolean,
    val skyTop: Color,
    val skyBottom: Color,
    val sun: Color,
    val seaTop: Color,
    val seaBottom: Color,
    val seaLine: Color,
    val paper: Color,
    val paperEdge: Color,
    val ink: Color,
    val inkSoft: Color,
    val inkFaint: Color,
    val action: Color,
    val actionDeep: Color,
    val onAction: Color,
    val wood: Color,
    val woodDark: Color,
    val woodLight: Color,
    val iron: Color,
    val ironLight: Color,
    val ironDark: Color,
    val rust: Color,
    val gold: Color,
    val goldDeep: Color,
    val good: Color,
    val scrim: Color,
    val glow: Color,
)

val DayPalette =
    Palette(
        night = false,
        skyTop = Color(0xFFFFC98F),
        skyBottom = Color(0xFFFFEFD2),
        sun = Color(0xFFFFF6DC),
        seaTop = Color(0xFF45CFC4),
        seaBottom = Color(0xFF1787A0),
        seaLine = Color(0x55FFFFFF),
        paper = Color(0xFFFFF8EA),
        paperEdge = Color(0xFFE6D3AE),
        ink = Color(0xFF17324A),
        inkSoft = Color(0xFF526B80),
        inkFaint = Color(0x6617324A),
        action = Color(0xFFFF6B4A),
        actionDeep = Color(0xFFCF3F25),
        onAction = Color(0xFFFFFFFF),
        wood = Color(0xFFB98350),
        woodDark = Color(0xFF7A5130),
        woodLight = Color(0xFFDDAE78),
        iron = Color(0xFF2C4257),
        ironLight = Color(0xFF6F8EA6),
        ironDark = Color(0xFF14212E),
        rust = Color(0xFFB4552A),
        gold = Color(0xFFFFC53D),
        goldDeep = Color(0xFFD08A12),
        good = Color(0xFF2BAE78),
        scrim = Color(0xB30B2233),
        glow = Color(0xFFFFFFFF),
    )

val NightPalette =
    Palette(
        night = true,
        skyTop = Color(0xFF081528),
        skyBottom = Color(0xFF1A3352),
        sun = Color(0xFFE9F0FF),
        seaTop = Color(0xFF14506F),
        seaBottom = Color(0xFF07263F),
        seaLine = Color(0x33BFE6FF),
        paper = Color(0xFF1B3047),
        paperEdge = Color(0xFF34536F),
        ink = Color(0xFFF6EDD9),
        inkSoft = Color(0xFFA9BED1),
        inkFaint = Color(0x66F6EDD9),
        action = Color(0xFFFF7A59),
        actionDeep = Color(0xFFC9442A),
        onAction = Color(0xFFFFFFFF),
        wood = Color(0xFF85603E),
        woodDark = Color(0xFF4A3320),
        woodLight = Color(0xFFA98157),
        iron = Color(0xFF8FA9BD),
        ironLight = Color(0xFFD3E2EE),
        ironDark = Color(0xFF2B4155),
        rust = Color(0xFFC9673A),
        gold = Color(0xFFFFCB52),
        goldDeep = Color(0xFFC98A1C),
        good = Color(0xFF4FD39B),
        scrim = Color(0xCC030B16),
        glow = Color(0xFFBFE6FF),
    )

/** Couleurs des cordages (toujours doublées d'un motif et d'une forme : jamais la couleur seule). */
object RopeColors {
    val all: List<Color> =
        listOf(
            Color(0xFFD9304A),
            Color(0xFF2F7BEB),
            Color(0xFFF7B500),
            Color(0xFF27A567),
            Color(0xFF8E5BD9),
            Color(0xFFE86FB0),
            Color(0xFFF4F1E8),
        )

    fun of(rope: Int): Color = all[((rope % all.size) + all.size) % all.size]

    /** Teinte sombre du même cordage (torons, contour). */
    fun shade(rope: Int): Color {
        val c = of(rope)
        return Color(c.red * SHADE, c.green * SHADE, c.blue * SHADE, 1f)
    }

    private const val SHADE = 0.62f
}
