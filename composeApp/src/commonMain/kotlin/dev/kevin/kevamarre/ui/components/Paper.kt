package dev.kevin.kevamarre.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevamarre.ui.theme.Dimens
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Spacing

/** Carte de papier crème (ou d'ardoise la nuit) aux coins ronds. */
@Composable
fun PaperCard(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val p = KevTheme.colors
    val shape = RoundedCornerShape(Dimens.cardRadius)
    Box(modifier.clip(shape).background(p.paper).border(Dimens.border, p.paperEdge, shape), content = content)
}

/** Pastille d'information : une icône et une valeur (étoiles, indices, série). */
@Composable
fun StatChip(
    icon: ImageVector,
    text: String,
    description: String,
    modifier: Modifier = Modifier,
    tint: Color = KevTheme.colors.ink,
) {
    val p = KevTheme.colors
    Row(
        modifier
            .defaultMinSize(minHeight = Dimens.chip)
            .clip(CircleShape)
            .background(p.paper)
            .border(Dimens.border, p.paperEdge, CircleShape)
            .padding(horizontal = Spacing.m, vertical = Spacing.xs)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(Dimens.star))
        Text(text, style = KevTheme.type.number)
    }
}

/** En-tête des écrans secondaires : retour, titre, et un élément à droite. */
@Composable
fun ScreenHeader(
    title: String,
    backDescription: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        RoundIconButton(KevIcons.Back, backDescription, onBack, Modifier.testTag("retour"))
        Text(
            title,
            style = KevTheme.type.title.copy(color = KevTheme.colors.paper),
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}
