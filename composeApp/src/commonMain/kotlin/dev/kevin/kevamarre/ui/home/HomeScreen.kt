package dev.kevin.kevamarre.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevamarre.presentation.home.HomeEvent
import dev.kevin.kevamarre.presentation.home.HomeUiState
import dev.kevin.kevamarre.presentation.home.HomeViewModel
import dev.kevin.kevamarre.resources.Res
import dev.kevin.kevamarre.resources.action_settings
import dev.kevin.kevamarre.resources.home_album
import dev.kevin.kevamarre.resources.home_chest
import dev.kevin.kevamarre.resources.home_chest_done
import dev.kevin.kevamarre.resources.home_daily
import dev.kevin.kevamarre.resources.home_daily_done
import dev.kevin.kevamarre.resources.home_done
import dev.kevin.kevamarre.resources.home_in_progress
import dev.kevin.kevamarre.resources.home_levels
import dev.kevin.kevamarre.resources.home_play
import dev.kevin.kevamarre.resources.home_tagline
import dev.kevin.kevamarre.resources.home_title
import dev.kevin.kevamarre.resources.stat_hints
import dev.kevin.kevamarre.resources.stat_stars
import dev.kevin.kevamarre.resources.stat_streak
import dev.kevin.kevamarre.ui.components.AppButton
import dev.kevin.kevamarre.ui.components.ButtonStyle
import dev.kevin.kevamarre.ui.components.Crab
import dev.kevin.kevamarre.ui.components.CrabPose
import dev.kevin.kevamarre.ui.components.KevIcons
import dev.kevin.kevamarre.ui.components.LocalUiFeedback
import dev.kevin.kevamarre.ui.components.PaperCard
import dev.kevin.kevamarre.ui.components.ReplaceGameDialog
import dev.kevin.kevamarre.ui.components.RoundIconButton
import dev.kevin.kevamarre.ui.components.SeaBackground
import dev.kevin.kevamarre.ui.components.StatChip
import dev.kevin.kevamarre.ui.components.drawChest
import dev.kevin.kevamarre.ui.theme.Dimens
import dev.kevin.kevamarre.ui.theme.KevAmarreTheme
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(viewModel: HomeViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreenContent(state, viewModel::onEvent)
}

/**
 * L'accueil : un seul gros bouton, toujours au même endroit sous le pouce, qui lance le prochain niveau.
 * Le reste (quai du jour, quais, pavillons) tient en trois tuiles.
 */
@Composable
fun HomeScreenContent(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    SeaBackground(modifier.testTag("ecran-accueil"), horizon = HORIZON) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val buttonTop = maxHeight * Dimens.MAIN_BUTTON_AT
            Column(
                Modifier.fillMaxWidth().height(buttonTop).padding(horizontal = Spacing.l),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HomeStats(state, onEvent)
                Spacer(Modifier.height(Spacing.l))
                Text(stringResource(Res.string.home_title), style = KevTheme.type.display, textAlign = TextAlign.Center)
                Text(stringResource(Res.string.home_tagline), style = KevTheme.type.body, textAlign = TextAlign.Center)
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Crab(if (state.isCampaignDone) CrabPose.HAPPY else CrabPose.IDLE, Modifier.height(Dimens.mascot))
                }
                ChestProgress(state)
                Spacer(Modifier.height(Spacing.l))
            }
            Column(
                Modifier.align(Alignment.TopCenter).offset(y = buttonTop),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                AppButton(
                    stringResource(Res.string.home_play, state.level),
                    { onEvent(HomeEvent.PlayClicked) },
                    Modifier.width(Dimens.mainButtonWidth).testTag("jouer"),
                    ButtonStyle.MAIN,
                    KevIcons.Play,
                )
                val caption =
                    when {
                        state.isResume -> stringResource(Res.string.home_in_progress)
                        state.isCampaignDone -> stringResource(Res.string.home_done)
                        else -> ""
                    }
                Text(caption, style = KevTheme.type.label.copy(color = KevTheme.colors.ink), textAlign = TextAlign.Center)
            }
            HomeTiles(state, onEvent, Modifier.align(Alignment.BottomCenter).padding(bottom = Spacing.m))
        }
        if (state.isReplaceAsked) {
            ReplaceGameDialog({ onEvent(HomeEvent.ReplaceConfirmed) }, { onEvent(HomeEvent.ReplaceCancelled) })
        }
    }
}

@Composable
private fun HomeStats(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    val p = KevTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(top = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        StatChip(
            KevIcons.Star,
            "${state.stars}",
            stringResource(Res.string.stat_stars, state.stars, state.maxStars),
            Modifier.testTag("etoiles"),
            p.goldDeep,
        )
        StatChip(KevIcons.Hint, "${state.hints}", stringResource(Res.string.stat_hints, state.hints), Modifier.testTag("indices"))
        if (state.streak > 0) {
            StatChip(
                KevIcons.Flame,
                "${state.streak}",
                stringResource(Res.string.stat_streak, state.streak),
                Modifier.testTag("serie"),
                p.action,
            )
        }
        Spacer(Modifier.weight(1f))
        RoundIconButton(
            KevIcons.Gear,
            stringResource(Res.string.action_settings),
            { onEvent(HomeEvent.SettingsClicked) },
            Modifier.testTag("reglages"),
        )
    }
}

/** Le prochain coffre : il se remplit à chaque niveau réussi, il s'ouvre tous les dix. */
@Composable
private fun ChestProgress(state: HomeUiState) {
    val p = KevTheme.colors
    PaperCard(Modifier.widthIn(max = Dimens.mainButtonWidth).testTag("coffre")) {
        Row(
            Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Canvas(Modifier.size(Dimens.chip)) { drawChest(p, open = false) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(
                    if (state.toNextChest > 0) {
                        pluralStringResource(Res.plurals.home_chest, state.toNextChest, state.toNextChest)
                    } else {
                        stringResource(Res.string.home_chest_done)
                    },
                    style = KevTheme.type.label.copy(color = p.ink),
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(Spacing.s)
                        .clip(CircleShape)
                        .background(p.paperEdge),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(state.chestProgress.coerceIn(0f, 1f))
                            .height(Spacing.s)
                            .clip(CircleShape)
                            .background(p.gold),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeTiles(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        HomeTile(
            if (state.isDailyDone) KevIcons.Check else KevIcons.Calendar,
            stringResource(if (state.isDailyDone) Res.string.home_daily_done else Res.string.home_daily),
            { onEvent(HomeEvent.DailyClicked) },
            Modifier.testTag("quotidien"),
        )
        HomeTile(KevIcons.Grid, stringResource(Res.string.home_levels), { onEvent(HomeEvent.LevelsClicked) }, Modifier.testTag("niveaux"))
        HomeTile(KevIcons.Flag, stringResource(Res.string.home_album), { onEvent(HomeEvent.AlbumClicked) }, Modifier.testTag("album"))
    }
}

@Composable
private fun HomeTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    PaperCard(
        modifier
            .defaultMinSize(minWidth = Dimens.tile * TILE_WIDTH, minHeight = Dimens.tile)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button) {
                feedback()
                onClick()
            },
    ) {
        Column(
            Modifier.align(Alignment.Center).padding(horizontal = Spacing.s, vertical = Spacing.s),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
        ) {
            Icon(icon, contentDescription = null, tint = KevTheme.colors.ink, modifier = Modifier.size(Dimens.icon))
            Text(label, style = KevTheme.type.label.copy(color = KevTheme.colors.ink), maxLines = 1)
        }
    }
}

@Preview
@Composable
private fun HomeScreenPreview() {
    KevAmarreTheme {
        HomeScreenContent(
            HomeUiState(level = 12, stars = 30, maxStars = 240, hints = 3, toNextChest = 4, chestProgress = 0.6f, streak = 2),
            {},
        )
    }
}

private const val HORIZON = 0.3f
private const val TILE_WIDTH = 1.7f
