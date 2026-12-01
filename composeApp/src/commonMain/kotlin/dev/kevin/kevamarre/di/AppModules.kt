package dev.kevin.kevamarre.di

import dev.kevin.kevamarre.data.repository.ProgressRepositoryImpl
import dev.kevin.kevamarre.domain.model.PuzzleSource
import dev.kevin.kevamarre.domain.progress.Progression
import dev.kevin.kevamarre.domain.repository.DayClock
import dev.kevin.kevamarre.domain.repository.ProgressRepository
import dev.kevin.kevamarre.domain.usecase.LoadLevelUseCase
import dev.kevin.kevamarre.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevamarre.domain.usecase.RecordWinUseCase
import dev.kevin.kevamarre.domain.usecase.ResetProgressUseCase
import dev.kevin.kevamarre.domain.usecase.ResumePuzzleUseCase
import dev.kevin.kevamarre.domain.usecase.SaveCurrentPuzzleUseCase
import dev.kevin.kevamarre.domain.usecase.StartPuzzleUseCase
import dev.kevin.kevamarre.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kevamarre.domain.usecase.UseHintUseCase
import dev.kevin.kevamarre.presentation.AppConfig
import dev.kevin.kevamarre.presentation.AppController
import dev.kevin.kevamarre.presentation.album.AlbumViewModel
import dev.kevin.kevamarre.presentation.feedback.GameFeedback
import dev.kevin.kevamarre.presentation.game.GameDeps
import dev.kevin.kevamarre.presentation.game.GameViewModel
import dev.kevin.kevamarre.presentation.home.HomeViewModel
import dev.kevin.kevamarre.presentation.levels.LevelsViewModel
import dev.kevin.kevamarre.presentation.localEpochDay
import dev.kevin.kevamarre.presentation.navigation.AppNavigator
import dev.kevin.kevamarre.presentation.navigation.GameStartGuard
import dev.kevin.kevamarre.presentation.navigation.Route
import dev.kevin.kevamarre.presentation.settings.SettingsViewModel
import dev.kevin.kit.ui.PlatformServices
import kotlinx.coroutines.Dispatchers
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Services du système fournis par la plateforme (stockage, vibrations, sons) et réglages de lancement. */
fun platformModule(
    services: PlatformServices,
    config: AppConfig,
): Module =
    module {
        single { services }
        single { services.store }
        single { services.haptics }
        single { services.sounds }
        single { config }
        single<DayClock> { DayClock { localEpochDay() } }
    }

val dataModule: Module =
    module {
        single<ProgressRepository> { ProgressRepositoryImpl(get()) }
    }

val domainModule: Module =
    module {
        factory { ObserveProgressUseCase(get()) }
        factory { LoadLevelUseCase() }
        factory { StartPuzzleUseCase(get()) }
        factory { ResumePuzzleUseCase(get(), get()) }
        factory { SaveCurrentPuzzleUseCase(get()) }
        factory { RecordWinUseCase(get()) }
        factory { UseHintUseCase(get()) }
        factory { UpdateSettingsUseCase(get()) }
        factory { ResetProgressUseCase(get()) }
    }

val presentationModule: Module =
    module {
        single {
            // Tout premier lancement : on arrive directement sur le niveau 1, qui sert de tutoriel.
            val p = get<ObserveProgressUseCase>()().value
            val fresh = Progression.completed(p) == 0 && p.current == null
            AppNavigator(if (fresh) listOf(Route.Game(PuzzleSource.Campaign(1))) else emptyList())
        }
        single { GameStartGuard(get(), get()) }
        single {
            val progress = get<ObserveProgressUseCase>()
            GameFeedback(get(), get()) { progress().value.settings }
        }
        single { AppController(get(), get(), get()) }
        factory { GameDeps(get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), Dispatchers.Default) }
        viewModel { HomeViewModel(get(), get(), get(), get(), get()) }
        viewModel { LevelsViewModel(get(), get(), get()) }
        viewModel { AlbumViewModel(get(), get()) }
        viewModel { SettingsViewModel(get(), get(), get(), get(), get()) }
        viewModel { (source: PuzzleSource) -> GameViewModel(source, get()) }
    }

/** Tous les modules de l'appli. */
fun appModules(
    services: PlatformServices,
    config: AppConfig,
): List<Module> = listOf(platformModule(services, config), dataModule, domainModule, presentationModule)
