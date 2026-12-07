package dev.kevin.kevamarre.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import dev.kevin.kevamarre.ui.components.ButtonStyle
import dev.kevin.kevamarre.ui.components.plankLook
import dev.kevin.kevamarre.ui.theme.DayPalette
import dev.kevin.kevamarre.ui.theme.NightPalette
import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Contrastes AA (4,5:1) de chaque écriture posée sur une matière du port, de jour comme de nuit. */
class PaletteContrastTest {
    private fun contrast(
        a: Color,
        b: Color,
    ): Float {
        val la = a.luminance()
        val lb = b.luminance()
        return (max(la, lb) + 0.05f) / (min(la, lb) + 0.05f)
    }

    @Test
    fun `chaque lettrage se lit sur sa matiere`() {
        for (p in listOf(DayPalette, NightPalette)) {
            val pairs =
                mapOf(
                    "corde sur planche" to (p.onBoard to p.board),
                    "corde sur planche sombre" to (p.onBoard to p.boardDeep),
                    "blanc sur bouée" to (p.buoyWhite to p.buoy),
                    "marine sur étiquette" to (p.navy to p.rope),
                    "pyrogravure sur pin" to (p.burnt to p.pine),
                )
            for ((name, colors) in pairs) {
                val ratio = contrast(colors.first, colors.second)
                assertTrue(ratio >= AA, "${if (p.night) "nuit" else "jour"} : $name à $ratio")
            }
            for (style in ButtonStyle.entries) {
                val look = plankLook(style, p)
                assertTrue(contrast(look.ink, look.face) >= AA, "plaque $style")
            }
        }
    }

    @Test
    fun `les quatre couleurs de la planche de direction`() {
        assertEquals(Color(0xFF1FA3B5), DayPalette.seaTop)
        assertEquals(Color(0xFFD7352D), DayPalette.buoy)
        assertEquals(Color(0xFF1F4FA0), DayPalette.navy)
        assertEquals(Color(0xFFF4E9C9), DayPalette.rope)
        assertEquals(DayPalette.buoy, DayPalette.action)
    }

    private companion object {
        const val AA = 4.5f
    }
}
