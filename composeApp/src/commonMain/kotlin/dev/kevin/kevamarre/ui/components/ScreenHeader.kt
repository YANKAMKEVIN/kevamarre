package dev.kevin.kevamarre.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Spacing

/** En-tête des écrans secondaires : retour (une galette de cordage), titre peint sur bouée, un élément à droite. */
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
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            BuoyLettering(title, KevTheme.type.title, Modifier.semantics { heading() })
        }
        trailing()
    }
}
