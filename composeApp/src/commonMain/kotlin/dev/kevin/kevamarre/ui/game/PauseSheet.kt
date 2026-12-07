package dev.kevin.kevamarre.ui.game

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.kevin.kevamarre.presentation.game.GameEvent
import dev.kevin.kevamarre.resources.Res
import dev.kevin.kevamarre.resources.pause_home
import dev.kevin.kevamarre.resources.pause_levels
import dev.kevin.kevamarre.resources.pause_restart
import dev.kevin.kevamarre.resources.pause_resume
import dev.kevin.kevamarre.resources.pause_settings
import dev.kevin.kevamarre.resources.pause_title
import dev.kevin.kevamarre.ui.components.AppButton
import dev.kevin.kevamarre.ui.components.BuoyLettering
import dev.kevin.kevamarre.ui.components.ButtonStyle
import dev.kevin.kevamarre.ui.components.KevIcons
import dev.kevin.kevamarre.ui.components.Modal
import dev.kevin.kevamarre.ui.theme.KevTheme
import org.jetbrains.compose.resources.stringResource

/** La pause : reprendre d'abord, puis les autres chemins. La partie est déjà enregistrée. */
@Composable
fun PauseSheet(onEvent: (GameEvent) -> Unit) {
    Modal({ onEvent(GameEvent.ResumeClicked) }, Modifier.testTag("pause-fenetre")) {
        BuoyLettering(stringResource(Res.string.pause_title), KevTheme.type.title, Modifier.semantics { heading() })
        AppButton(
            stringResource(Res.string.pause_resume),
            { onEvent(GameEvent.ResumeClicked) },
            Modifier.fillMaxWidth().testTag("reprendre"),
            ButtonStyle.MAIN,
            KevIcons.Play,
        )
        AppButton(
            stringResource(Res.string.pause_restart),
            { onEvent(GameEvent.RestartClicked) },
            Modifier.fillMaxWidth().testTag("pause-recommencer"),
            icon = KevIcons.Restart,
        )
        AppButton(
            stringResource(Res.string.pause_levels),
            { onEvent(GameEvent.LevelsClicked) },
            Modifier.fillMaxWidth().testTag("pause-niveaux"),
            icon = KevIcons.Grid,
        )
        AppButton(
            stringResource(Res.string.pause_settings),
            { onEvent(GameEvent.SettingsClicked) },
            Modifier.fillMaxWidth().testTag("pause-reglages"),
            icon = KevIcons.Gear,
        )
        AppButton(
            stringResource(Res.string.pause_home),
            { onEvent(GameEvent.HomeClicked) },
            Modifier.fillMaxWidth().testTag("pause-accueil"),
            icon = KevIcons.Home,
        )
    }
}
