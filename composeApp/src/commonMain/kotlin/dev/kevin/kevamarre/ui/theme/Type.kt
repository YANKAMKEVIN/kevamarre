package dev.kevin.kevamarre.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.kevin.kevamarre.resources.Res
import dev.kevin.kevamarre.resources.baloo_bold
import dev.kevin.kevamarre.resources.baloo_semibold
import dev.kevin.kevamarre.resources.nunito_bold
import dev.kevin.kevamarre.resources.nunito_extrabold
import dev.kevin.kevamarre.resources.nunito_regular
import org.jetbrains.compose.resources.Font

/** Typographie embarquée : Baloo 2 (titres ronds et joueurs) et Nunito (texte, chiffres). */
@Immutable
data class KevTypography(
    val display: TextStyle,
    val title: TextStyle,
    val heading: TextStyle,
    val body: TextStyle,
    val bodySmall: TextStyle,
    val label: TextStyle,
    val button: TextStyle,
    val buttonBig: TextStyle,
    val number: TextStyle,
    val caption: TextStyle,
)

@Composable
fun kevTypography(p: Palette): KevTypography {
    val round = FontFamily(Font(Res.font.baloo_semibold, FontWeight.SemiBold), Font(Res.font.baloo_bold, FontWeight.Bold))
    val sans =
        FontFamily(
            Font(Res.font.nunito_regular, FontWeight.Normal),
            Font(Res.font.nunito_bold, FontWeight.Bold),
            Font(Res.font.nunito_extrabold, FontWeight.ExtraBold),
        )
    return KevTypography(
        display = TextStyle(fontFamily = round, fontWeight = FontWeight.Bold, fontSize = 46.sp, lineHeight = 46.sp, color = p.ink),
        title = TextStyle(fontFamily = round, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 34.sp, color = p.ink),
        heading = TextStyle(fontFamily = round, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 26.sp, color = p.ink),
        body = TextStyle(fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp, color = p.ink),
        bodySmall = TextStyle(fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp, color = p.inkSoft),
        label = TextStyle(fontFamily = sans, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = p.inkSoft),
        button = TextStyle(fontFamily = round, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = p.ink),
        buttonBig = TextStyle(fontFamily = round, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = p.onAction),
        number = TextStyle(fontFamily = sans, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = p.ink),
        caption = TextStyle(fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 12.sp, color = p.inkFaint),
    )
}

val LocalKevTypography = staticCompositionLocalOf<KevTypography> { error("KevTheme absent") }
val LocalPalette = staticCompositionLocalOf { DayPalette }
