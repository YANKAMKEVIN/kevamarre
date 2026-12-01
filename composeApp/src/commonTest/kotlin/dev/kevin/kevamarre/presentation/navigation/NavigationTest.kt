package dev.kevin.kevamarre.presentation.navigation

import dev.kevin.kevamarre.domain.model.Progress
import dev.kevin.kevamarre.domain.model.PuzzleSource
import dev.kevin.kevamarre.domain.model.SavedPuzzle
import dev.kevin.kevamarre.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevamarre.presentation.FakeProgressRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NavigationTest {
    private val one = PuzzleSource.Campaign(1)
    private val two = PuzzleSource.Campaign(2)

    @Test
    fun `l accueil est la racine et le retour depile`() {
        val nav = AppNavigator()
        assertEquals(Route.Home, nav.current)
        assertFalse(nav.canGoBack)
        assertFalse(nav.back())
        nav.open(Route.Levels)
        nav.open(Route.Settings)
        assertEquals(Route.Settings, nav.current)
        assertFalse(nav.lastWasPop)
        assertTrue(nav.back())
        assertTrue(nav.lastWasPop)
        assertEquals(Route.Levels, nav.current)
    }

    @Test
    fun `le premier lancement ouvre le niveau 1 par-dessus l accueil`() {
        val nav = AppNavigator(listOf(Route.Game(one)))
        assertEquals(Route.Game(one), nav.current)
        assertEquals(listOf(Route.Home, Route.Game(one)), nav.entries.value.map { it.route })
        assertTrue(nav.back())
        assertEquals(Route.Home, nav.current)
    }

    @Test
    fun `le niveau suivant remplace le precedent avec un nouvel identifiant`() {
        val nav = AppNavigator(listOf(Route.Game(one)))
        val before =
            nav.entries.value
                .last()
                .id
        nav.replace(Route.Game(two))
        assertEquals(2, nav.entries.value.size)
        assertEquals(Route.Game(two), nav.current)
        assertTrue(
            nav.entries.value
                .last()
                .id != before,
        )
        assertEquals(
            nav.entries.value.size,
            nav.entries.value
                .map { it.id }
                .toSet()
                .size,
        )
    }

    @Test
    fun `le retour a l accueil peut rouvrir un ecran`() {
        val nav = AppNavigator(listOf(Route.Game(one)))
        nav.open(Route.Settings)
        nav.home(Route.Levels)
        assertEquals(listOf(Route.Home, Route.Levels), nav.entries.value.map { it.route })
        nav.home()
        assertEquals(listOf<Route>(Route.Home), nav.entries.value.map { it.route })
    }

    @Test
    fun `sans partie en cours la partie demandee s ouvre aussitot`() {
        val nav = AppNavigator()
        val guard = GameStartGuard(ObserveProgressUseCase(FakeProgressRepository()), nav)
        assertNull(guard.inProgress)
        guard.request(two)
        assertNull(guard.pending.value)
        assertEquals(Route.Game(two), nav.current)
    }

    @Test
    fun `reprendre la partie en cours ne demande rien`() {
        val nav = AppNavigator()
        val repo = FakeProgressRepository(Progress(current = SavedPuzzle(two, emptyList())))
        val guard = GameStartGuard(ObserveProgressUseCase(repo), nav)
        guard.request(two)
        assertNull(guard.pending.value)
        assertEquals(Route.Game(two), nav.current)
    }

    @Test
    fun `une autre partie en cours n est jamais ecrasee sans confirmation`() {
        val nav = AppNavigator()
        val repo = FakeProgressRepository(Progress(current = SavedPuzzle(two, emptyList())))
        val guard = GameStartGuard(ObserveProgressUseCase(repo), nav)
        guard.request(one)
        assertEquals(one, guard.pending.value)
        assertEquals(two, guard.inProgress)
        assertEquals(Route.Home, nav.current)
        guard.cancel()
        assertNull(guard.pending.value)
        assertEquals(Route.Home, nav.current)
        guard.request(one)
        guard.confirm()
        assertNull(guard.pending.value)
        assertEquals(Route.Game(one), nav.current)
        guard.confirm()
        assertEquals(2, nav.entries.value.size)
    }
}
