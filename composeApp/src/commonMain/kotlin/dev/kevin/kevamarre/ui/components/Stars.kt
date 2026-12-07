package dev.kevin.kevamarre.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import dev.kevin.kevamarre.ui.theme.Dimens
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Spacing

/** Rangée d'étoiles : gagnées en or, les autres en creux ([empty], plus clair sur la planche). */
@Composable
fun StarRow(
    stars: Int,
    modifier: Modifier = Modifier,
    max: Int = 3,
    size: Dp = Dimens.star,
    empty: Color = KevTheme.colors.inkFaint,
) {
    val p = KevTheme.colors
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
        repeat(max) { i ->
            Icon(KevIcons.Star, contentDescription = null, tint = if (i < stars) p.gold else empty, modifier = Modifier.size(size))
        }
    }
}
