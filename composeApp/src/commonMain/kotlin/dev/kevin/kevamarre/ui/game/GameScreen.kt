package dev.kevin.kevamarre.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevamarre.domain.level.Levels
import dev.kevin.kevamarre.domain.model.PuzzleSource
import dev.kevin.kevamarre.domain.rules.Rules
import dev.kevin.kevamarre.presentation.game.GameEvent
import dev.kevin.kevamarre.presentation.game.GameUiState
import dev.kevin.kevamarre.presentation.game.GameViewModel
import dev.kevin.kevamarre.resources.Res
import dev.kevin.kevamarre.resources.game_loading
import dev.kevin.kevamarre.ui.board.BoardMarks
import dev.kevin.kevamarre.ui.board.BoardView
import dev.kevin.kevamarre.ui.components.SeaBackground
import dev.kevin.kevamarre.ui.navigation.LocalEdgeSwipeBack
import dev.kevin.kevamarre.ui.theme.KevAmarreTheme
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Spacing
import dev.kevin.kit.ui.ImmersiveMode
import dev.kevin.kit.ui.KeepScreenOn
import dev.kevin.kit.ui.PlatformBackHandler
import dev.kevin.kit.ui.edgeSwipeBack
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun GameScreen(
    source: PuzzleSource,
    viewModel: GameViewModel = koinViewModel { parametersOf(source) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    KeepScreenOn()
    ImmersiveMode()
    PlatformBackHandler(enabled = true) { viewModel.onEvent(GameEvent.BackPressed) }
    GameScreenContent(
        state = state,
        onEvent = viewModel::onEvent,
        modifier = Modifier.edgeSwipeBack(LocalEdgeSwipeBack.current) { viewModel.onEvent(GameEvent.BackPressed) },
    )
}

@Composable
fun GameScreenContent(
    state: GameUiState,
    onEvent: (GameEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    SeaBackground(modifier.testTag("ecran-partie")) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = Spacing.m, vertical = Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            // Le bandeau d'explication se pose sur l'en-tête, jamais sur le quai où il cacherait un cordage.
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    GameHeader(state, onEvent)
                    RopeTracker(state)
                    state.ruleCard?.let { RuleBanner(it) }
                }
                GameToast(state.toast)
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val board = state.board
                if (board == null) {
                    Text(stringResource(Res.string.game_loading), style = KevTheme.type.heading, modifier = Modifier.testTag("chargement"))
                } else {
                    BoardView(
                        board = board,
                        fx = state.fx,
                        marks = BoardMarks(state.selection, state.hint),
                        fast = state.fast,
                        onEvent = onEvent,
                        modifier = Modifier.fillMaxSize().testTag("quai"),
                    )
                }
            }
            GameActions(state, onEvent)
        }
        if (state.isPaused) PauseSheet(onEvent)
        state.win?.let { WinOverlay(it, state.fast, onEvent) }
    }
}

@Preview
@Composable
private fun GameScreenPreview() {
    val level = Levels.get(12)
    KevAmarreTheme {
        GameScreenContent(
            state =
                GameUiState(
                    source = PuzzleSource.Campaign(12),
                    isLoading = false,
                    board = Rules.start(level),
                    moveCount = 2,
                    par = level.par,
                    hints = 3,
                    canUndo = true,
                    fast = true,
                ),
            onEvent = {},
        )
    }
}
