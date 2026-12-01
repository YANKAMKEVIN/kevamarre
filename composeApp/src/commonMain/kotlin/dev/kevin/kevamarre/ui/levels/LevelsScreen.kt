package dev.kevin.kevamarre.ui.levels

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevamarre.presentation.levels.LevelTile
import dev.kevin.kevamarre.presentation.levels.LevelsEvent
import dev.kevin.kevamarre.presentation.levels.LevelsUiState
import dev.kevin.kevamarre.presentation.levels.LevelsViewModel
import dev.kevin.kevamarre.presentation.levels.WorldUi
import dev.kevin.kevamarre.resources.Res
import dev.kevin.kevamarre.resources.action_back
import dev.kevin.kevamarre.resources.level_description
import dev.kevin.kevamarre.resources.level_locked_description
import dev.kevin.kevamarre.resources.levels_locked
import dev.kevin.kevamarre.resources.levels_title
import dev.kevin.kevamarre.resources.stat_stars
import dev.kevin.kevamarre.ui.components.KevIcons
import dev.kevin.kevamarre.ui.components.LocalFast
import dev.kevin.kevamarre.ui.components.LocalUiFeedback
import dev.kevin.kevamarre.ui.components.PaperCard
import dev.kevin.kevamarre.ui.components.ReplaceGameDialog
import dev.kevin.kevamarre.ui.components.ScreenHeader
import dev.kevin.kevamarre.ui.components.SeaBackground
import dev.kevin.kevamarre.ui.components.StarRow
import dev.kevin.kevamarre.ui.components.StatChip
import dev.kevin.kevamarre.ui.game.Banner
import dev.kevin.kevamarre.ui.text.worldName
import dev.kevin.kevamarre.ui.theme.Dimens
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LevelsScreen(viewModel: LevelsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LevelsScreenContent(state, viewModel::onEvent)
}

/** La carte des quais : quatre mondes de vingt niveaux, à rejouer pour gagner des étoiles. */
@Composable
fun LevelsScreenContent(
    state: LevelsUiState,
    onEvent: (LevelsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    SeaBackground(modifier.testTag("ecran-niveaux")) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = Spacing.l, vertical = Spacing.s),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            ScreenHeader(
                stringResource(Res.string.levels_title),
                stringResource(Res.string.action_back),
                { onEvent(LevelsEvent.BackClicked) },
            ) {
                StatChip(
                    KevIcons.Star,
                    "${state.stars}",
                    stringResource(Res.string.stat_stars, state.stars, state.maxStars),
                    tint = KevTheme.colors.goldDeep,
                )
            }
            Column(
                Modifier.weight(1f).widthIn(max = Dimens.contentMaxWidth).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.l),
            ) {
                state.worlds.forEach { WorldCard(it, state, onEvent) }
            }
        }
        val refused = state.refused
        Banner(
            state.refusedId.takeIf { refused != null },
            refused?.let { stringResource(Res.string.levels_locked, it - 1) },
            Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = Spacing.xl),
        )
        if (state.isReplaceAsked) {
            ReplaceGameDialog({ onEvent(LevelsEvent.ReplaceConfirmed) }, { onEvent(LevelsEvent.ReplaceCancelled) })
        }
    }
}

@Composable
private fun WorldCard(
    world: WorldUi,
    state: LevelsUiState,
    onEvent: (LevelsEvent) -> Unit,
) {
    PaperCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(worldName(world.world), style = KevTheme.type.heading, modifier = Modifier.weight(1f))
                Text("${world.stars} / ${world.maxStars}", style = KevTheme.type.label)
            }
            world.tiles.chunked(PER_ROW).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    row.forEach { tile ->
                        LevelTileView(
                            tile,
                            shakeId = state.refusedId.takeIf { state.refused == tile.number } ?: 0L,
                            onClick = { onEvent(LevelsEvent.LevelClicked(tile.number)) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/** Une tuile de niveau. Verrouillée, elle répond quand même : elle tremble et un bandeau explique pourquoi. */
@Composable
private fun LevelTileView(
    tile: LevelTile,
    shakeId: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = KevTheme.colors
    val feedback = LocalUiFeedback.current
    val fast = LocalFast.current
    val shake = remember { Animatable(0f) }
    LaunchedEffect(shakeId) {
        if (shakeId == 0L || fast) return@LaunchedEffect
        repeat(SHAKES) { i -> shake.animateTo(if (i % 2 == 0) SHAKE_PX else -SHAKE_PX, tween(SHAKE_MS)) }
        shake.animateTo(0f, tween(SHAKE_MS))
    }
    val shape = RoundedCornerShape(Spacing.l)
    val description =
        if (tile.isUnlocked) {
            stringResource(Res.string.level_description, tile.number, tile.stars)
        } else {
            stringResource(Res.string.level_locked_description, tile.number)
        }
    Box(
        modifier
            .aspectRatio(1f)
            .graphicsLayer { translationX = shake.value * density }
            .clip(shape)
            .background(if (tile.isUnlocked) p.skyBottom.copy(alpha = if (p.night) 0.35f else 1f) else p.paperEdge.copy(alpha = 0.5f))
            .border(Dimens.border, if (tile.isNext) p.action else p.paperEdge, shape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button) {
                feedback()
                onClick()
            }.testTag("niveau-${tile.number}")
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (tile.isUnlocked) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${tile.number}", style = KevTheme.type.heading)
                StarRow(tile.stars, size = Spacing.m)
            }
        } else {
            Icon(KevIcons.Lock, contentDescription = null, tint = p.inkFaint, modifier = Modifier.size(Dimens.icon))
        }
    }
}

private const val PER_ROW = 5
private const val SHAKES = 4
private const val SHAKE_PX = 5f
private const val SHAKE_MS = 45
