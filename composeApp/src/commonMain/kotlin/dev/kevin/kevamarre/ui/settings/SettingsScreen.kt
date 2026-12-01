package dev.kevin.kevamarre.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevamarre.presentation.settings.SettingsEvent
import dev.kevin.kevamarre.presentation.settings.SettingsUiState
import dev.kevin.kevamarre.presentation.settings.SettingsViewModel
import dev.kevin.kevamarre.resources.Res
import dev.kevin.kevamarre.resources.action_back
import dev.kevin.kevamarre.resources.settings_haptics
import dev.kevin.kevamarre.resources.settings_music
import dev.kevin.kevamarre.resources.settings_night
import dev.kevin.kevamarre.resources.settings_reset
import dev.kevin.kevamarre.resources.settings_reset_confirm
import dev.kevin.kevamarre.resources.settings_sfx
import dev.kevin.kevamarre.resources.settings_title
import dev.kevin.kevamarre.resources.settings_version
import dev.kevin.kevamarre.ui.components.AppButton
import dev.kevin.kevamarre.ui.components.ButtonStyle
import dev.kevin.kevamarre.ui.components.LocalUiFeedback
import dev.kevin.kevamarre.ui.components.PaperCard
import dev.kevin.kevamarre.ui.components.ScreenHeader
import dev.kevin.kevamarre.ui.components.SeaBackground
import dev.kevin.kevamarre.ui.theme.Dimens
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SettingsScreenContent(state, viewModel::onEvent)
}

@Composable
fun SettingsScreenContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    SeaBackground(modifier.testTag("ecran-reglages")) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = Spacing.l, vertical = Spacing.s),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            ScreenHeader(
                stringResource(Res.string.settings_title),
                stringResource(Res.string.action_back),
                { onEvent(SettingsEvent.BackClicked) },
            )
            PaperCard(Modifier.widthIn(max = Dimens.contentMaxWidth)) {
                Column(Modifier.fillMaxWidth().padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    VolumeRow(stringResource(Res.string.settings_music), state.music, "musique") { onEvent(SettingsEvent.MusicChanged(it)) }
                    VolumeRow(stringResource(Res.string.settings_sfx), state.sfx, "effets") { onEvent(SettingsEvent.SfxChanged(it)) }
                    ToggleRow(
                        stringResource(Res.string.settings_haptics),
                        state.haptics,
                        "vibrations",
                    ) { onEvent(SettingsEvent.HapticsToggled) }
                    ToggleRow(stringResource(Res.string.settings_night), state.night, "mode-nuit") { onEvent(SettingsEvent.NightToggled) }
                }
            }
            AppButton(
                stringResource(if (state.isResetArmed) Res.string.settings_reset_confirm else Res.string.settings_reset),
                { onEvent(SettingsEvent.ResetClicked) },
                Modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxWidth().testTag("effacer"),
                if (state.isResetArmed) ButtonStyle.DANGER else ButtonStyle.SOFT,
            )
            Text(stringResource(Res.string.settings_version, state.version), style = KevTheme.type.label.copy(color = KevTheme.colors.ink))
        }
    }
}

@Composable
private fun VolumeRow(
    label: String,
    value: Float,
    tag: String,
    onChange: (Float) -> Unit,
) {
    val p = KevTheme.colors
    Column {
        Text(label, style = KevTheme.type.body)
        Slider(
            value = value,
            onValueChange = onChange,
            colors = SliderDefaults.colors(thumbColor = p.ink, activeTrackColor = p.ink, inactiveTrackColor = p.paperEdge),
            modifier = Modifier.fillMaxWidth().testTag(tag).semantics { contentDescription = label },
        )
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    tag: String,
    onToggle: () -> Unit,
) {
    val p = KevTheme.colors
    val feedback = LocalUiFeedback.current
    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = Dimens.minTouch)
            .toggleable(checked, role = Role.Switch) {
                feedback()
                onToggle()
            }.testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = KevTheme.type.body, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors =
                SwitchDefaults.colors(
                    checkedThumbColor = p.paper,
                    checkedTrackColor = p.ink,
                    uncheckedThumbColor = p.inkSoft,
                    uncheckedTrackColor = p.paperEdge,
                    uncheckedBorderColor = p.inkSoft,
                ),
        )
    }
}
