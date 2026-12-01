package dev.kevin.kevamarre.ui.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevamarre.presentation.game.ToastUi
import dev.kevin.kevamarre.ui.text.toastText
import dev.kevin.kevamarre.ui.theme.Dimens
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Spacing
import kotlinx.coroutines.delay

/** Bandeau éphémère qui explique un geste refusé. Chaque nouveau message rejoue l'apparition. */
@Composable
fun GameToast(
    toast: ToastUi?,
    modifier: Modifier = Modifier,
) {
    Banner(toast?.id, toast?.let { toastText(it.kind) }, modifier)
}

/** Bandeau sombre à texte clair, affiché quelques instants à chaque nouvel [id]. */
@Composable
fun Banner(
    id: Long?,
    text: String?,
    modifier: Modifier = Modifier,
) {
    var visible by remember { mutableStateOf(false) }
    var shown by remember { mutableStateOf(text) }
    LaunchedEffect(id) {
        if (id == null || text == null) {
            visible = false
            return@LaunchedEffect
        }
        shown = text
        visible = true
        delay(BANNER_MS)
        visible = false
    }
    AnimatedVisibility(
        visible && shown != null,
        modifier,
        enter = fadeIn() + scaleIn(initialScale = 0.85f),
        exit = fadeOut() + scaleOut(targetScale = 0.95f),
    ) {
        val p = KevTheme.colors
        Text(
            text = shown.orEmpty(),
            style = KevTheme.type.body.copy(color = if (p.night) p.ironDark else p.paper),
            textAlign = TextAlign.Center,
            modifier =
                Modifier
                    .widthIn(max = Dimens.contentMaxWidth)
                    .padding(horizontal = Spacing.l, vertical = Spacing.s)
                    .clip(CircleShape)
                    .background(p.ink)
                    .padding(horizontal = Spacing.xl, vertical = Spacing.m)
                    .testTag("bandeau")
                    .semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

private const val BANNER_MS = 2200L
