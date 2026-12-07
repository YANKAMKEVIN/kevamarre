package dev.kevin.kevamarre.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevamarre.resources.Res
import dev.kevin.kevamarre.resources.replace_cancel
import dev.kevin.kevamarre.resources.replace_confirm
import dev.kevin.kevamarre.resources.replace_text
import dev.kevin.kevamarre.resources.replace_title
import dev.kevin.kevamarre.ui.theme.Dimens
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Fenêtre : une planche à nœuds posée sur un voile sombre ; toucher le voile la ferme. */
@Composable
fun Modal(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(KevTheme.colors.scrim)
            .pointerInput(Unit) { detectTapGestures { onDismiss() } }
            .safeDrawingPadding()
            .padding(Spacing.xl),
        contentAlignment = Alignment.Center,
    ) {
        KnotBoard(modifier.widthIn(max = Dimens.contentMaxWidth).pointerInput(Unit) { detectTapGestures { } }) {
            Column(
                Modifier.fillMaxWidth().padding(Spacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
                content = content,
            )
        }
    }
}

/** Ne jamais écraser une partie en cours sans demander. */
@Composable
fun ReplaceGameDialog(
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    Modal(onCancel, Modifier.testTag("remplacer")) {
        val ink = KevTheme.colors.onBoard
        Text(stringResource(Res.string.replace_title), style = KevTheme.type.heading.copy(color = ink), textAlign = TextAlign.Center)
        Text(stringResource(Res.string.replace_text), style = KevTheme.type.bodySmall.copy(color = ink), textAlign = TextAlign.Center)
        AppButton(
            stringResource(Res.string.replace_confirm),
            onConfirm,
            Modifier.fillMaxWidth().testTag("remplacer-oui"),
            ButtonStyle.MAIN,
        )
        AppButton(stringResource(Res.string.replace_cancel), onCancel, Modifier.fillMaxWidth().testTag("remplacer-non"))
    }
}
