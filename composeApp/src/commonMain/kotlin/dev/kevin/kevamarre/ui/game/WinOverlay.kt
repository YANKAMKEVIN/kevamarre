package dev.kevin.kevamarre.ui.game

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import dev.kevin.kevamarre.presentation.game.GameEvent
import dev.kevin.kevamarre.presentation.game.GameViewModel
import dev.kevin.kevamarre.presentation.game.WinUiState
import dev.kevin.kevamarre.resources.Res
import dev.kevin.kevamarre.resources.home_chest
import dev.kevin.kevamarre.resources.home_chest_done
import dev.kevin.kevamarre.resources.win_best
import dev.kevin.kevamarre.resources.win_campaign_done
import dev.kevin.kevamarre.resources.win_chest_open
import dev.kevin.kevamarre.resources.win_daily_hint
import dev.kevin.kevamarre.resources.win_home
import dev.kevin.kevamarre.resources.win_menu
import dev.kevin.kevamarre.resources.win_moves
import dev.kevin.kevamarre.resources.win_next
import dev.kevin.kevamarre.resources.win_par
import dev.kevin.kevamarre.resources.win_replay
import dev.kevin.kevamarre.resources.win_stars
import dev.kevin.kevamarre.resources.win_streak
import dev.kevin.kevamarre.ui.components.AppButton
import dev.kevin.kevamarre.ui.components.BuoyLettering
import dev.kevin.kevamarre.ui.components.ButtonStyle
import dev.kevin.kevamarre.ui.components.Crab
import dev.kevin.kevamarre.ui.components.CrabPose
import dev.kevin.kevamarre.ui.components.KevIcons
import dev.kevin.kevamarre.ui.components.KnotBoard
import dev.kevin.kevamarre.ui.components.drawChest
import dev.kevin.kevamarre.ui.text.winTitle
import dev.kevin.kevamarre.ui.theme.Dimens
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Spacing
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * La victoire. Les éléments arrivent un par un, toutes les 300 ms : Pince et le titre, les trois étoiles,
 * le bilan et les boutons, puis le coffre. Le bouton principal est toujours au même endroit, sous le pouce.
 */
@Composable
fun WinOverlay(
    win: WinUiState,
    fast: Boolean,
    onEvent: (GameEvent) -> Unit,
) {
    var step by remember { mutableIntStateOf(if (fast) LAST_STEP else 0) }
    LaunchedEffect(Unit) {
        while (step < LAST_STEP) {
            delay(GameViewModel.STEP_MS)
            step++
        }
    }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(KevTheme.colors.scrim)
            .pointerInput(Unit) { detectTapGestures { } }
            .safeDrawingPadding()
            .testTag("victoire"),
    ) {
        val buttonTop = maxHeight * Dimens.MAIN_BUTTON_AT
        Column(
            Modifier.fillMaxWidth().height(buttonTop).padding(horizontal = Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
        ) {
            Crab(CrabPose.HAPPY, Modifier.size(Dimens.mascot).reveal(step >= 0, fast))
            BuoyLettering(
                winTitle(win.titleIndex),
                KevTheme.type.title.copy(fontSize = WIN_TITLE),
                Modifier.reveal(step >= 0, fast).testTag("victoire-titre").semantics { heading() },
            )
            WinStars(win.summary.stars, step, fast)
            WinStats(win, Modifier.reveal(step >= STATS_STEP, fast))
            WinReward(win, Modifier.reveal(step >= REWARD_STEP, fast))
        }
        Column(
            Modifier.align(Alignment.TopCenter).offset(y = buttonTop).reveal(step >= STATS_STEP, fast),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            val next = win.summary.next != null
            AppButton(
                stringResource(if (next) Res.string.win_next else Res.string.win_home),
                { onEvent(GameEvent.NextClicked) },
                Modifier.width(Dimens.mainButtonWidth).testTag("suivant"),
                ButtonStyle.MAIN,
                if (next) KevIcons.Play else KevIcons.Home,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                AppButton(
                    stringResource(Res.string.win_replay),
                    { onEvent(GameEvent.ReplayClicked) },
                    Modifier.testTag("rejouer"),
                    icon = KevIcons.Restart,
                )
                if (next) {
                    AppButton(
                        stringResource(Res.string.win_menu),
                        { onEvent(GameEvent.HomeClicked) },
                        Modifier.testTag("victoire-accueil"),
                        icon = KevIcons.Home,
                    )
                }
            }
        }
    }
}

/** Apparition d'un élément : il grossit d'un coup de ressort et se dévoile. */
@Composable
private fun Modifier.reveal(
    visible: Boolean,
    fast: Boolean,
): Modifier {
    val t by animateFloatAsState(
        if (visible) 1f else 0f,
        if (fast) snap() else spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
    )
    return graphicsLayer {
        alpha = t.coerceIn(0f, 1f)
        scaleX = REVEAL_FROM + (1 - REVEAL_FROM) * t
        scaleY = REVEAL_FROM + (1 - REVEAL_FROM) * t
    }
}

@Composable
private fun WinStars(
    stars: Int,
    step: Int,
    fast: Boolean,
) {
    val p = KevTheme.colors
    val description = stringResource(Res.string.win_stars, stars)
    Row(
        Modifier.testTag("victoire-etoiles").semantics(mergeDescendants = true) { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalAlignment = Alignment.Bottom,
    ) {
        repeat(STARS) { i ->
            Icon(
                KevIcons.Star,
                contentDescription = null,
                tint = if (i < stars) p.gold else p.inkFaint,
                modifier =
                    Modifier
                        .size(if (i == 1) Dimens.starBig * MIDDLE_STAR else Dimens.starBig)
                        .reveal(step >= i + 1, fast),
            )
        }
    }
}

@Composable
private fun WinStats(
    win: WinUiState,
    modifier: Modifier = Modifier,
) {
    val s = win.summary
    val light = KevTheme.colors.let { if (it.night) it.ink else it.paper }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            pluralStringResource(Res.plurals.win_moves, s.moves, s.moves),
            style = KevTheme.type.heading.copy(color = light),
            modifier = Modifier.testTag("victoire-gestes"),
        )
        Text(
            if (s.improved && !s.firstTime) stringResource(Res.string.win_best) else stringResource(Res.string.win_par, s.par),
            style = KevTheme.type.body.copy(color = light),
        )
    }
}

/** Ce que la victoire rapporte : le coffre qui se remplit (ou s'ouvre), ou la série du quai du jour. */
@Composable
private fun WinReward(
    win: WinUiState,
    modifier: Modifier = Modifier,
) {
    val p = KevTheme.colors
    val s = win.summary
    val chest = s.chest
    val text =
        when {
            chest != null -> stringResource(Res.string.win_chest_open, chest.hints)
            win.isDaily && s.hintsEarned > 0 ->
                pluralStringResource(Res.plurals.win_streak, s.streak, s.streak) + "\n" +
                    stringResource(Res.string.win_daily_hint, s.hintsEarned)
            win.isDaily -> pluralStringResource(Res.plurals.win_streak, s.streak, s.streak)
            win.isLastLevel -> stringResource(Res.string.win_campaign_done)
            s.toNextChest > 0 -> pluralStringResource(Res.plurals.home_chest, s.toNextChest, s.toNextChest)
            else -> stringResource(Res.string.home_chest_done)
        }
    KnotBoard(modifier.widthIn(max = Dimens.contentMaxWidth).testTag("victoire-coffre")) {
        Row(
            Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Canvas(Modifier.size(Dimens.iconButton)) { drawChest(p, open = chest != null) }
            Text(text, style = KevTheme.type.body.copy(color = p.onBoard))
        }
    }
}

private const val STARS = 3
private const val STATS_STEP = 4
private const val REWARD_STEP = 5
private const val LAST_STEP = 5
private const val REVEAL_FROM = 0.6f
private const val MIDDLE_STAR = 1.25f
private val WIN_TITLE = 21.sp
