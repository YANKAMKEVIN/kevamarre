package dev.kevin.kevamarre

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevamarre.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevamarre.presentation.AppConfig
import dev.kevin.kevamarre.presentation.AppController
import dev.kevin.kevamarre.presentation.navigation.AppNavigator
import dev.kevin.kevamarre.resources.Res
import dev.kevin.kevamarre.ui.components.LocalFast
import dev.kevin.kevamarre.ui.components.LocalUiFeedback
import dev.kevin.kevamarre.ui.navigation.AppNavHost
import dev.kevin.kevamarre.ui.navigation.LocalEdgeSwipeBack
import dev.kevin.kevamarre.ui.theme.KevAmarreTheme
import dev.kevin.kit.ui.PlatformServices
import org.koin.compose.koinInject

/** Point d'entrée Compose partagé par Android, iOS et le bureau (tests). Koin est démarré par la plateforme. */
@Composable
fun App(
    services: PlatformServices = koinInject(),
    controller: AppController = koinInject(),
    navigator: AppNavigator = koinInject(),
    config: AppConfig = koinInject(),
    observeProgress: ObserveProgressUseCase = koinInject(),
) {
    val progress by observeProgress().collectAsStateWithLifecycle()
    // Le jeu est jouable tout de suite : les sons se chargent pendant que le joueur regarde le premier quai.
    LaunchedEffect(Unit) {
        controller.loadSounds { path -> Res.readBytes(path) }
        controller.followMusic()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { controller.onBackground(true) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { controller.onBackground(false) }
    KevAmarreTheme(night = progress.settings.night) {
        CompositionLocalProvider(
            LocalUiFeedback provides controller::uiTap,
            LocalEdgeSwipeBack provides services.edgeSwipeBack,
            LocalFast provides config.fast,
        ) {
            AppNavHost(navigator)
        }
    }
}
