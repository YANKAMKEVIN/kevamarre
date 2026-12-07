package dev.kevin.kevamarre.ui.album

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevamarre.presentation.album.AlbumEvent
import dev.kevin.kevamarre.presentation.album.AlbumUiState
import dev.kevin.kevamarre.presentation.album.AlbumViewModel
import dev.kevin.kevamarre.resources.Res
import dev.kevin.kevamarre.resources.action_back
import dev.kevin.kevamarre.resources.album_count
import dev.kevin.kevamarre.resources.album_text
import dev.kevin.kevamarre.resources.album_title
import dev.kevin.kevamarre.resources.flag_locked
import dev.kevin.kevamarre.ui.components.KevIcons
import dev.kevin.kevamarre.ui.components.KnotBoard
import dev.kevin.kevamarre.ui.components.KnotTag
import dev.kevin.kevamarre.ui.components.ScreenHeader
import dev.kevin.kevamarre.ui.components.SeaBackground
import dev.kevin.kevamarre.ui.components.drawFlag
import dev.kevin.kevamarre.ui.text.flagName
import dev.kevin.kevamarre.ui.theme.Dimens
import dev.kevin.kevamarre.ui.theme.KevTheme
import dev.kevin.kevamarre.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AlbumScreen(viewModel: AlbumViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AlbumScreenContent(state, viewModel::onEvent)
}

/** L'album : un pavillon gagné dans chaque coffre. Les pavillons cachés restent une surprise. */
@Composable
fun AlbumScreenContent(
    state: AlbumUiState,
    onEvent: (AlbumEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    SeaBackground(modifier.testTag("ecran-album")) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = Spacing.l, vertical = Spacing.s),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            ScreenHeader(
                stringResource(Res.string.album_title),
                stringResource(Res.string.action_back),
                { onEvent(AlbumEvent.BackClicked) },
            ) {
                val count = stringResource(Res.string.album_count, state.owned, state.total)
                KnotTag(count, count, icon = KevIcons.Flag)
            }
            Text(stringResource(Res.string.album_text), style = KevTheme.type.body, textAlign = TextAlign.Center)
            Column(
                Modifier.weight(1f).widthIn(max = Dimens.contentMaxWidth).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                List(state.total) { it }.chunked(PER_ROW).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                        row.forEach { FlagCard(it, owned = it < state.owned, Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlagCard(
    index: Int,
    owned: Boolean,
    modifier: Modifier = Modifier,
) {
    val p = KevTheme.colors
    val name = if (owned) flagName(index) else stringResource(Res.string.flag_locked)
    KnotBoard(modifier.testTag("pavillon-$index").semantics(mergeDescendants = true) { contentDescription = name }) {
        Column(
            Modifier.fillMaxWidth().padding(Spacing.m),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Canvas(Modifier.size(Dimens.flag)) { drawFlag(index, p, owned) }
            Text(name, style = KevTheme.type.label.copy(color = p.onBoard), maxLines = 1)
        }
    }
}

private const val PER_ROW = 2
