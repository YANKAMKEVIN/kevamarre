package dev.kevin.kevamarre.presentation

import dev.kevin.kevamarre.domain.level.Levels
import dev.kevin.kevamarre.domain.model.DailyState
import dev.kevin.kevamarre.domain.model.GameSettings
import dev.kevin.kevamarre.domain.model.LevelRecord
import dev.kevin.kevamarre.domain.model.Progress
import dev.kevin.kevamarre.domain.model.PuzzleSource
import dev.kevin.kevamarre.domain.model.SavedPuzzle
import dev.kevin.kevamarre.domain.progress.Progression
import dev.kevin.kevamarre.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevamarre.domain.usecase.ResetProgressUseCase
import dev.kevin.kevamarre.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kevamarre.presentation.album.AlbumEvent
import dev.kevin.kevamarre.presentation.album.AlbumViewModel
import dev.kevin.kevamarre.presentation.home.HomeEvent
import dev.kevin.kevamarre.presentation.home.HomeViewModel
import dev.kevin.kevamarre.presentation.levels.LevelsEvent
import dev.kevin.kevamarre.presentation.levels.LevelsViewModel
import dev.kevin.kevamarre.presentation.navigation.AppNavigator
import dev.kevin.kevamarre.presentation.navigation.GameStartGuard
import dev.kevin.kevamarre.presentation.navigation.Route
import dev.kevin.kevamarre.presentation.settings.SettingsEvent
import dev.kevin.kevamarre.presentation.settings.SettingsViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MenuViewModelsTest {
    private val today = 20_000L
    private val nav = AppNavigator()

    private fun done(count: Int) = (1..count).associateWith { LevelRecord(stars = 3, best = 2) }

    private fun home(repo: FakeProgressRepository): HomeViewModel {
        val observe = ObserveProgressUseCase(repo)
        return HomeViewModel(observe, nav, GameStartGuard(observe, nav), { today }, AppConfig(version = "9.9"))
    }

    private fun levels(repo: FakeProgressRepository): LevelsViewModel {
        val observe = ObserveProgressUseCase(repo)
        return LevelsViewModel(observe, nav, GameStartGuard(observe, nav))
    }

    @Test
    fun `l accueil d un nouveau joueur propose le niveau 1`() =
        withMain {
            val vm = home(FakeProgressRepository())
            val s = vm.state.value
            assertEquals(1, s.level)
            assertFalse(s.isResume)
            assertFalse(s.isCampaignDone)
            assertEquals(0, s.stars)
            assertEquals(Levels.COUNT * 3, s.maxStars)
            assertEquals(Progress.START_HINTS, s.hints)
            assertEquals(Progression.CHEST_EVERY, s.toNextChest)
            assertEquals(0f, s.chestProgress)
            assertEquals(0, s.streak)
            assertFalse(s.isDailyDone)
            assertEquals("9.9", s.version)
            vm.onEvent(HomeEvent.PlayClicked)
            assertEquals(Route.Game(PuzzleSource.Campaign(1)), nav.current)
        }

    @Test
    fun `l accueil suit la progression - etoiles coffre serie et mode nuit`() =
        withMain {
            val repo =
                FakeProgressRepository(
                    Progress(
                        levels = done(13),
                        chests = 1,
                        daily = DailyState(lastDay = today, streak = 4, bestStreak = 6, wins = 9),
                        settings = GameSettings(night = true),
                    ),
                )
            val vm = home(repo)
            val s = vm.state.value
            assertEquals(14, s.level)
            assertEquals(39, s.stars)
            assertEquals(7, s.toNextChest)
            assertEquals(0.3f, s.chestProgress)
            assertEquals(4, s.streak)
            assertTrue(s.isDailyDone)
            assertEquals(1, s.flags)
            assertTrue(s.night)
            repo.update { it.copy(daily = it.daily.copy(lastDay = today - 2)) }
            assertEquals(0, vm.state.value.streak)
            assertFalse(vm.state.value.isDailyDone)
        }

    @Test
    fun `l accueil reprend la partie en cours et protege son remplacement`() =
        withMain {
            val saved = SavedPuzzle(PuzzleSource.Campaign(5), emptyList())
            val vm = home(FakeProgressRepository(Progress(levels = done(8), current = saved)))
            assertEquals(5, vm.state.value.level)
            assertTrue(vm.state.value.isResume)
            vm.onEvent(HomeEvent.DailyClicked)
            assertTrue(vm.state.value.isReplaceAsked)
            assertEquals(Route.Home, nav.current)
            vm.onEvent(HomeEvent.ReplaceCancelled)
            assertFalse(vm.state.value.isReplaceAsked)
            vm.onEvent(HomeEvent.DailyClicked)
            vm.onEvent(HomeEvent.ReplaceConfirmed)
            assertFalse(vm.state.value.isReplaceAsked)
            assertEquals(Route.Game(PuzzleSource.Daily(today)), nav.current)
            nav.back()
            vm.onEvent(HomeEvent.PlayClicked)
            assertEquals(Route.Game(PuzzleSource.Campaign(5)), nav.current)
        }

    @Test
    fun `l accueil ouvre chaque ecran et fete la fin de la campagne`() =
        withMain {
            val vm = home(FakeProgressRepository(Progress(levels = done(Levels.COUNT), chests = Progression.chestsTotal())))
            assertTrue(vm.state.value.isCampaignDone)
            assertEquals(0, vm.state.value.toNextChest)
            assertEquals(1f, vm.state.value.chestProgress)
            val expected =
                mapOf(
                    HomeEvent.LevelsClicked to Route.Levels,
                    HomeEvent.AlbumClicked to Route.Album,
                    HomeEvent.SettingsClicked to Route.Settings,
                )
            for ((event, route) in expected) {
                vm.onEvent(event)
                assertEquals(route, nav.current)
                nav.back()
            }
        }

    @Test
    fun `la carte des quais ouvre les niveaux debloques et refuse les autres`() =
        withMain {
            val vm = levels(FakeProgressRepository(Progress(levels = done(2))))
            val s = vm.state.value
            assertEquals(4, s.worlds.size)
            assertEquals(Levels.COUNT, s.worlds.sumOf { it.tiles.size })
            assertEquals(6, s.stars)
            assertEquals(6, s.worlds[0].stars)
            assertEquals(60, s.worlds[0].maxStars)
            val tiles = s.worlds.flatMap { it.tiles }
            assertEquals((1..Levels.COUNT).toList(), tiles.map { it.number })
            assertEquals(listOf(1, 2, 3), tiles.filter { it.isUnlocked }.map { it.number })
            assertEquals(listOf(3), tiles.filter { it.isNext }.map { it.number })
            assertNull(s.refused)

            vm.onEvent(LevelsEvent.LevelClicked(7))
            assertEquals(7, vm.state.value.refused)
            assertEquals(1L, vm.state.value.refusedId)
            vm.onEvent(LevelsEvent.LevelClicked(7))
            assertEquals(2L, vm.state.value.refusedId)
            assertEquals(Route.Home, nav.current)

            vm.onEvent(LevelsEvent.LevelClicked(3))
            assertEquals(Route.Game(PuzzleSource.Campaign(3)), nav.current)
        }

    @Test
    fun `la carte des quais demande avant de remplacer une partie`() =
        withMain {
            val saved = SavedPuzzle(PuzzleSource.Campaign(2), emptyList())
            nav.open(Route.Levels)
            val vm = levels(FakeProgressRepository(Progress(levels = done(2), current = saved)))
            vm.onEvent(LevelsEvent.LevelClicked(1))
            assertTrue(vm.state.value.isReplaceAsked)
            vm.onEvent(LevelsEvent.ReplaceCancelled)
            assertFalse(vm.state.value.isReplaceAsked)
            assertEquals(Route.Levels, nav.current)
            vm.onEvent(LevelsEvent.LevelClicked(1))
            vm.onEvent(LevelsEvent.ReplaceConfirmed)
            assertEquals(Route.Game(PuzzleSource.Campaign(1)), nav.current)
            nav.back()
            vm.onEvent(LevelsEvent.BackClicked)
            assertEquals(Route.Home, nav.current)
        }

    @Test
    fun `les reglages s enregistrent aussitot`() =
        withMain {
            val repo = FakeProgressRepository()
            val observe = ObserveProgressUseCase(repo)
            nav.open(Route.Settings)
            val vm = SettingsViewModel(observe, UpdateSettingsUseCase(repo), ResetProgressUseCase(repo), nav, AppConfig(version = "1.0.0"))
            assertEquals(0.5f, vm.state.value.music)
            assertEquals("1.0.0", vm.state.value.version)
            vm.onEvent(SettingsEvent.MusicChanged(0.25f))
            vm.onEvent(SettingsEvent.SfxChanged(2f))
            vm.onEvent(SettingsEvent.HapticsToggled)
            vm.onEvent(SettingsEvent.NightToggled)
            assertEquals(GameSettings(music = 0.25, sfx = 1.0, haptics = false, night = true), repo.progress.value.settings)
            val s = vm.state.value
            assertEquals(0.25f, s.music)
            assertEquals(1f, s.sfx)
            assertFalse(s.haptics)
            assertTrue(s.night)
            vm.onEvent(SettingsEvent.BackClicked)
            assertEquals(Route.Home, nav.current)
        }

    @Test
    fun `effacer la progression demande deux appuis`() =
        withMain {
            val repo = FakeProgressRepository(Progress(levels = done(4)))
            nav.open(Route.Settings)
            val vm =
                SettingsViewModel(ObserveProgressUseCase(repo), UpdateSettingsUseCase(repo), ResetProgressUseCase(repo), nav, AppConfig())
            vm.onEvent(SettingsEvent.ResetClicked)
            assertTrue(vm.state.value.isResetArmed)
            assertEquals(0, repo.resets)
            assertEquals(4, repo.progress.value.levels.size)
            vm.onEvent(SettingsEvent.ResetClicked)
            assertEquals(1, repo.resets)
            assertTrue(
                repo.progress.value.levels
                    .isEmpty(),
            )
            assertEquals(Route.Home, nav.current)
        }

    @Test
    fun `l album montre les pavillons gagnes`() =
        withMain {
            val repo = FakeProgressRepository(Progress(levels = done(23), chests = 2))
            nav.open(Route.Album)
            val vm = AlbumViewModel(ObserveProgressUseCase(repo), nav)
            assertEquals(2, vm.state.value.owned)
            assertEquals(Levels.COUNT / Progression.CHEST_EVERY, vm.state.value.total)
            assertEquals(7, vm.state.value.toNextChest)
            repo.update { it.copy(chests = 3) }
            assertEquals(3, vm.state.value.owned)
            vm.onEvent(AlbumEvent.BackClicked)
            assertEquals(Route.Home, nav.current)
        }
}
