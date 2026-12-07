package dev.kevin.kevamarre.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.kevin.kevamarre.domain.progress.Progression
import dev.kevin.kevamarre.presentation.game.GameEvent
import dev.kevin.kevamarre.presentation.game.GameUiState
import dev.kevin.kevamarre.presentation.game.RuleCard
import dev.kevin.kevamarre.resources.Res
import dev.kevin.kevamarre.resources.action_day
import dev.kevin.kevamarre.resources.action_hint
import dev.kevin.kevamarre.resources.action_night
import dev.kevin.kevamarre.resources.action_pause
import dev.kevin.kevamarre.resources.action_restart
import dev.kevin.kevamarre.resources.action_undo
import dev.kevin.kevamarre.resources.game_daily
import dev.kevin.kevamarre.resources.game_level
import dev.kevin.kevamarre.resources.game_moves
import dev.kevin.kevamarre.resources.game_ropes
import dev.kevin.kevamarre.ui.board.glyphPath
import dev.kevin.kevamarre.ui.components.Crab
import dev.kevin.kevamarre.ui.components.CrabPose
import dev.kevin.kevamarre.ui.components.KevIcons
import dev.kevin.kevamarre.ui.components.KnotBoard
import dev.kevin.kevamarre.ui.components.RoundIconButton
import dev.kevin.kevamarre.ui.components.StarRow
import dev.kevin.kevamarre.ui.components.drawRope
import dev.kevin.kevamarre.ui.text.ruleText
import dev.kevin.kevamarre.ui.theme.Dimens
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.RopeColors
import dev.kevin.kevamarre.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * Haut de l'écran de jeu : pause, le tableau du quai (une petite planche où sont écrits le niveau et les
 * gestes), bascule jour/nuit en un toucher.
 */
@Composable
fun GameHeader(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        RoundIconButton(
            KevIcons.Pause,
            stringResource(Res.string.action_pause),
            { onEvent(GameEvent.PauseClicked) },
            Modifier.testTag("pause"),
        )
        val ink = KevTheme.colors.onBoard
        KnotBoard(Modifier.weight(1f), screws = false) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = Spacing.m, vertical = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    val number = state.levelNumber
                    Text(
                        if (number != null) stringResource(Res.string.game_level, number) else stringResource(Res.string.game_daily),
                        style = KevTheme.type.heading.copy(color = ink, fontSize = HEADER_SIZE),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("titre-niveau"),
                    )
                    Text(
                        stringResource(Res.string.game_moves, state.moveCount, state.par),
                        style = KevTheme.type.label.copy(color = ink),
                        maxLines = 1,
                        modifier = Modifier.testTag("gestes"),
                    )
                }
                StarRow(
                    if (state.par > 0) Progression.stars(state.par, state.moveCount) else 0,
                    empty = ink.copy(alpha = EMPTY_STAR),
                )
            }
        }
        RoundIconButton(
            if (state.night) KevIcons.Sun else KevIcons.Moon,
            stringResource(if (state.night) Res.string.action_day else Res.string.action_night),
            { onEvent(GameEvent.NightToggled) },
            Modifier.testTag("nuit"),
        )
    }
}

/** Un jeton par cordage, à sa couleur et à sa forme ; il se coche quand le cordage est libéré. */
@Composable
fun RopeTracker(
    state: GameUiState,
    modifier: Modifier = Modifier,
) {
    val board = state.board ?: return
    val p = KevTheme.colors
    val description = stringResource(Res.string.game_ropes, state.freedCount, state.ropeCount)
    Row(
        modifier
            .fillMaxWidth()
            .testTag("cordages")
            .semantics(mergeDescendants = true) { contentDescription = description }
            .drawBehind {
                // Les jetons sont enfilés sur un cordage tendu d'un bord à l'autre.
                val y = size.height / 2
                val rope =
                    Path().apply {
                        moveTo(0f, y)
                        lineTo(size.width, y)
                    }
                drawRope(rope, TRACK.toPx(), p)
            },
        horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(state.ropeCount) { rope ->
            val freed = board.isFreed(rope)
            Canvas(Modifier.size(Dimens.token)) {
                val r = size.minDimension / 2
                drawCircle(p.rope, r, center)
                drawCircle(if (freed) p.good else RopeColors.shade(rope), r, center, style = Stroke(r * RIM))
                if (freed) {
                    val w = Stroke(r * CHECK, cap = StrokeCap.Round)
                    drawLine(p.good, center + Offset(-r * 0.42f, 0f), center + Offset(-r * 0.1f, r * 0.34f), w.width, StrokeCap.Round)
                    drawLine(
                        p.good,
                        center + Offset(-r * 0.1f, r * 0.34f),
                        center + Offset(r * 0.45f, -r * 0.32f),
                        w.width,
                        StrokeCap.Round,
                    )
                } else {
                    val glyph = glyphPath(rope, center, r * GLYPH)
                    drawPath(glyph, RopeColors.shade(rope), style = Stroke(r * RIM))
                    drawPath(glyph, RopeColors.of(rope))
                }
            }
        }
    }
}

/** Pince rappelle la règle du moment, en une phrase écrite sur la planche du quai. */
@Composable
fun RuleBanner(
    card: RuleCard,
    modifier: Modifier = Modifier,
) {
    KnotBoard(modifier.fillMaxWidth().testTag("regle"), screws = false) {
        Row(
            Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Crab(CrabPose.THINK, Modifier.size(Dimens.mascotSmall))
            Text(ruleText(card), style = KevTheme.type.bodySmall.copy(color = KevTheme.colors.onBoard), modifier = Modifier.weight(1f))
        }
    }
}

/** Bas de l'écran : annuler (gratuit, sans limite), indice, recommencer. */
@Composable
fun GameActions(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().padding(bottom = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xl, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundIconButton(
            KevIcons.Undo,
            stringResource(Res.string.action_undo),
            { onEvent(GameEvent.UndoClicked) },
            Modifier.testTag("annuler"),
            enabled = state.canUndo,
        )
        RoundIconButton(
            KevIcons.Hint,
            stringResource(Res.string.action_hint),
            { onEvent(GameEvent.HintClicked) },
            Modifier.testTag("indice"),
            enabled = !state.isHintLoading,
            badge = state.hints.toString(),
            highlighted = state.isHintNudged,
        )
        RoundIconButton(
            KevIcons.Restart,
            stringResource(Res.string.action_restart),
            { onEvent(GameEvent.RestartClicked) },
            Modifier.testTag("recommencer"),
            enabled = state.moveCount > 0,
        )
    }
}

private const val RIM = 0.16f
private const val EMPTY_STAR = 0.4f
private val TRACK = 5.dp
private val HEADER_SIZE = 17.sp
private const val CHECK = 0.22f
private const val GLYPH = 0.5f
