package dev.kevin.kevamarre.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Palette de la direction artistique « quai et nœuds marins » : l'eau du port (#1FA3B5), le rouge des
 * bouées (#D7352D), le bleu marine (#1F4FA0), la corde et la toile (#F4E9C9), le bois de la planche à nœuds.
 * Le rouge de bouée est réservé à l'action principale de chaque écran.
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
    /** Bouée : rouge et blanc peints. */
    val buoy: Color,
    val buoyDeep: Color,
    val buoyWhite: Color,
    /** Bleu marine des étiquettes. */
    val navy: Color,
    /** Corde et toile, avec leurs ombres (torons, contour). */
    val rope: Color,
    val ropeShade: Color,
    val ropeDark: Color,
    /** Planche à nœuds : bois sombre verni, joints, grain, et le texte qui s'y lit (couleur de corde). */
    val board: Color,
    val boardDeep: Color,
    val boardSeam: Color,
    val boardGrain: Color,
    val onBoard: Color,
    /** Plaque de pin clair (boutons secondaires) et son lettrage pyrogravé. */
    val pine: Color,
    val pineDeep: Color,
    val burnt: Color,
    /** Laiton des vis et des œillets. */
    val brass: Color,
)

val DayPalette =
    Palette(
        night = false,
        skyTop = Color(0xFFFFC98F),
        skyBottom = Color(0xFFFFEFD2),
        sun = Color(0xFFFFF6DC),
        seaTop = Color(0xFF1FA3B5),
        seaBottom = Color(0xFF137888),
        seaLine = Color(0x55FFFFFF),
        paper = Color(0xFFFFF8EA),
        paperEdge = Color(0xFFE6D3AE),
        ink = Color(0xFF132C47),
        inkSoft = Color(0xFF4A5F74),
        inkFaint = Color(0x66132C47),
        action = Color(0xFFD7352D),
        actionDeep = Color(0xFF9E2019),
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
        buoy = Color(0xFFD7352D),
        buoyDeep = Color(0xFF9E2019),
        buoyWhite = Color(0xFFFFFFFF),
        navy = Color(0xFF1F4FA0),
        rope = Color(0xFFF4E9C9),
        ropeShade = Color(0xFFD2BF92),
        ropeDark = Color(0xFF8C7447),
        board = Color(0xFF8A5529),
        boardDeep = Color(0xFF6B3F1C),
        boardSeam = Color(0xFF45260F),
        boardGrain = Color(0x33F4E9C9),
        onBoard = Color(0xFFF4E9C9),
        pine = Color(0xFFE7C590),
        pineDeep = Color(0xFFB98A52),
        burnt = Color(0xFF2E1A0B),
        brass = Color(0xFFD6B04F),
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
        action = Color(0xFFD7352D),
        actionDeep = Color(0xFF8E1D16),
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
        buoy = Color(0xFFD7352D),
        buoyDeep = Color(0xFF8E1D16),
        buoyWhite = Color(0xFFFFFFFF),
        navy = Color(0xFF1F4FA0),
        rope = Color(0xFFE6DAB6),
        ropeShade = Color(0xFFBFAB7E),
        ropeDark = Color(0xFF6E5A35),
        board = Color(0xFF6A4020),
        boardDeep = Color(0xFF4C2C14),
        boardSeam = Color(0xFF2A1708),
        boardGrain = Color(0x26E6DAB6),
        onBoard = Color(0xFFF1E6C6),
        pine = Color(0xFFCFAE7C),
        pineDeep = Color(0xFF9C7446),
        burnt = Color(0xFF26160A),
        brass = Color(0xFFC29B45),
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
