package dev.kevin.kevamarre.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevamarre.presentation.home.HomeEvent
import dev.kevin.kevamarre.presentation.home.HomeUiState
import dev.kevin.kevamarre.presentation.home.HomeViewModel
import dev.kevin.kevamarre.resources.Res
import dev.kevin.kevamarre.resources.action_settings
import dev.kevin.kevamarre.resources.home_done
import dev.kevin.kevamarre.resources.home_in_progress
import dev.kevin.kevamarre.resources.home_play
import dev.kevin.kevamarre.resources.home_tagline
import dev.kevin.kevamarre.resources.home_title
import dev.kevin.kevamarre.resources.home_verb
import dev.kevin.kevamarre.resources.stat_hints
import dev.kevin.kevamarre.resources.stat_stars
import dev.kevin.kevamarre.resources.stat_streak
import dev.kevin.kevamarre.ui.components.AppButton
import dev.kevin.kevamarre.ui.components.ButtonStyle
import dev.kevin.kevamarre.ui.components.Crab
import dev.kevin.kevamarre.ui.components.CrabPose
import dev.kevin.kevamarre.ui.components.KevIcons
import dev.kevin.kevamarre.ui.components.KnotTag
import dev.kevin.kevamarre.ui.components.ReplaceGameDialog
import dev.kevin.kevamarre.ui.components.RoundIconButton
import dev.kevin.kevamarre.ui.components.SeaBackground
import dev.kevin.kevamarre.ui.theme.Dimens
import dev.kevin.kevamarre.ui.theme.KevAmarreTheme
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(viewModel: HomeViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreenContent(state, viewModel::onEvent)
}

/**
 * L'accueil, un coin de quai : le nom du jeu peint sur des bouées, Pince, la ligne de loch du prochain coffre,
 * la plaque cordée « Démêler » toujours au même endroit sous le pouce, et la planche à nœuds (quai du jour,
 * quais, pavillons). En paysage, le titre passe à gauche et les commandes à droite.
 */
@Composable
fun HomeScreenContent(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxSize().testTag("ecran-accueil")) {
        val wide = maxWidth > maxHeight
        SeaBackground(horizon = if (wide) HORIZON_WIDE else HORIZON) {
            if (wide) HomeWide(state, onEvent) else HomeTall(state, onEvent)
            if (state.isReplaceAsked) {
                ReplaceGameDialog({ onEvent(HomeEvent.ReplaceConfirmed) }, { onEvent(HomeEvent.ReplaceCancelled) })
            }
        }
    }
}

/** Portrait : la plaque principale se pose à hauteur fixe (son centre vers 75 % de l'écran). */
@Composable
private fun HomeTall(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        val buttonTop = maxHeight * Dimens.MAIN_BUTTON_AT
        Column(
            Modifier.fillMaxWidth().height(buttonTop).padding(horizontal = Spacing.l),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HomeHud(state, onEvent)
            BuoyTitle(stringResource(Res.string.home_title))
            Text(stringResource(Res.string.home_tagline), style = KevTheme.type.body, textAlign = TextAlign.Center)
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Crab(if (state.isCampaignDone) CrabPose.HAPPY else CrabPose.IDLE, Modifier.height(Dimens.mascot))
            }
            ChestLogLine(state, Modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxWidth())
            Spacer(Modifier.height(Spacing.l))
        }
        PlayPlank(state, onEvent, Modifier.align(Alignment.TopCenter).offset(y = buttonTop))
        HomeKnotBoard(
            state,
            onEvent,
            Modifier.align(Alignment.BottomCenter).padding(horizontal = Spacing.l).padding(bottom = Spacing.m),
        )
    }
}

/** Paysage : le titre et Pince à gauche, la ligne de loch, la plaque et la planche à nœuds à droite. */
@Composable
private fun HomeWide(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    Row(
        Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = Spacing.l, vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xl),
    ) {
        Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            HomeHud(state, onEvent)
            BuoyTitle(stringResource(Res.string.home_title))
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Crab(if (state.isCampaignDone) CrabPose.HAPPY else CrabPose.IDLE, Modifier.height(Dimens.mascotSmall * 2))
            }
        }
        Column(
            Modifier.weight(1f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
        ) {
            ChestLogLine(state, Modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxWidth())
            PlayPlank(state, onEvent)
            HomeKnotBoard(state, onEvent)
        }
    }
}

/** Ressources (étiquettes de nœud) et réglages (une galette de cordage). */
@Composable
private fun HomeHud(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    val p = KevTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(top = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        KnotTag(
            "${state.stars}",
            stringResource(Res.string.stat_stars, state.stars, state.maxStars),
            Modifier.testTag("etoiles"),
            KevIcons.Star,
            p.goldDeep,
        )
        KnotTag("${state.hints}", stringResource(Res.string.stat_hints, state.hints), Modifier.testTag("indices"), KevIcons.Hint)
        if (state.streak > 0) {
            KnotTag(
                "${state.streak}",
                stringResource(Res.string.stat_streak, state.streak),
                Modifier.testTag("serie"),
                KevIcons.Flame,
                p.buoy,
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

/** La plaque cordée principale : le verbe du jeu, et dessous le niveau qu'elle lance. */
@Composable
private fun PlayPlank(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val caption =
        when {
            state.isResume -> stringResource(Res.string.home_in_progress, state.level)
            state.isCampaignDone -> stringResource(Res.string.home_done)
            else -> stringResource(Res.string.home_play, state.level)
        }
    AppButton(
        stringResource(Res.string.home_verb),
        { onEvent(HomeEvent.PlayClicked) },
        modifier.widthIn(min = Dimens.mainButtonWidth).testTag("jouer"),
        ButtonStyle.MAIN,
        caption = caption,
    )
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
private const val HORIZON_WIDE = 0.55f
