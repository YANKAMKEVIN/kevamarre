package dev.kevin.kevamarre

import dev.kevin.kevamarre.domain.level.Levels
import dev.kevin.kevamarre.domain.model.DailyState
import dev.kevin.kevamarre.domain.model.LevelRecord
import dev.kevin.kevamarre.domain.model.Progress
import dev.kevin.kevamarre.domain.model.PuzzleSource
import dev.kevin.kevamarre.domain.progress.Progression
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProgressionTest {
    private fun done(count: Int) = Progress(levels = (1..count).associateWith { LevelRecord(3, 2) })

    private fun win(
        p: Progress,
        number: Int,
        moves: Int = 3,
        par: Int = 3,
    ) = Progression.recordWin(p, PuzzleSource.Campaign(number), par, moves, 4)

    @Test
    fun `les etoiles recompensent les solutions courtes`() {
        assertEquals(3, Progression.stars(4, 4))
        assertEquals(3, Progression.stars(4, 3))
        assertEquals(2, Progression.stars(4, 5))
        assertEquals(2, Progression.stars(4, 6))
        assertEquals(1, Progression.stars(4, 7))
    }

    @Test
    fun `un niveau s ouvre quand le precedent est reussi`() {
        val p = done(2)
        assertTrue(Progression.isUnlocked(Progress(), 1))
        assertFalse(Progression.isUnlocked(Progress(), 2))
        assertTrue(Progression.isUnlocked(p, 3))
        assertFalse(Progression.isUnlocked(p, 4))
        assertFalse(Progression.isUnlocked(done(80), 81))
        assertEquals(3, Progression.nextLevel(p))
        assertEquals(1, Progression.nextLevel(Progress()))
        assertEquals(Levels.COUNT, Progression.nextLevel(done(80)))
        assertEquals(2, Progression.completed(p))
        assertEquals(6, Progression.totalStars(p))
        assertFalse(Progression.isCampaignDone(p))
        assertTrue(Progression.isCampaignDone(done(80)))
    }

    @Test
    fun `une premiere reussite enregistre etoiles et record`() {
        val (next, summary) = win(Progress(current = null), 1, moves = 1, par = 1)
        assertEquals(LevelRecord(3, 1), next.levels[1])
        assertEquals(3, summary.stars)
        assertTrue(summary.firstTime)
        assertTrue(summary.improved)
        assertEquals(2, summary.next)
        assertNull(summary.chest)
        assertEquals(9, summary.toNextChest)
        assertEquals(4, next.ropesFreed)
        assertEquals(0, summary.streak)
    }

    @Test
    fun `rejouer garde le meilleur resultat`() {
        val p = Progress(levels = mapOf(1 to LevelRecord(2, 5)))
        val (worse, s1) = win(p, 1, moves = 9, par = 3)
        assertEquals(LevelRecord(2, 5), worse.levels[1])
        assertFalse(s1.improved)
        assertFalse(s1.firstTime)
        assertEquals(1, s1.stars)
        val (better, s2) = win(p, 1, moves = 3, par = 3)
        assertEquals(LevelRecord(3, 3), better.levels[1])
        assertTrue(s2.improved)
    }

    @Test
    fun `le dixieme niveau reussi ouvre un coffre une seule fois`() {
        val (next, summary) = win(done(9), 10)
        val chest = summary.chest
        assertNotNull(chest)
        assertEquals(1, chest.number)
        assertEquals(Progression.CHEST_HINTS, chest.hints)
        assertEquals(Progress.START_HINTS + Progression.CHEST_HINTS, next.hints)
        assertEquals(1, next.chests)
        assertEquals(10, summary.toNextChest)
        assertEquals(3, summary.hintsEarned)
        val (again, replay) = win(next, 10)
        assertNull(replay.chest)
        assertEquals(1, again.chests)
        assertEquals(next.hints, again.hints)
    }

    @Test
    fun `le dernier niveau n a pas de suivant et les coffres s arretent`() {
        val (next, summary) = win(done(79).copy(chests = 7), 80)
        assertNull(summary.next)
        assertEquals(8, next.chests)
        assertEquals(0, summary.toNextChest)
        assertEquals(0, Progression.toNextChest(next))
        assertEquals(8, Progression.chestsTotal())
        assertEquals(7, Progression.toNextChest(done(3)))
    }

    @Test
    fun `les indices sont plafonnes`() {
        val (next, _) = win(done(9).copy(hints = Progress.MAX_HINTS - 1), 10)
        assertEquals(Progress.MAX_HINTS, next.hints)
    }

    @Test
    fun `le quai du jour tient une serie`() {
        fun daily(
            p: Progress,
            day: Long,
        ) = Progression.recordWin(p, PuzzleSource.Daily(day), 4, 4, 5)
        val (d1, s1) = daily(Progress(), 100)
        assertEquals(1, s1.streak)
        assertEquals(1, s1.hintsEarned)
        assertTrue(s1.firstTime)
        assertEquals(Progress.START_HINTS + 1, d1.hints)
        val (d2, s2) = daily(d1, 101)
        assertEquals(2, s2.streak)
        assertEquals(DailyState(101, 2, 2, 2), d2.daily)
        val (same, s3) = daily(d2, 101)
        assertEquals(2, s3.streak)
        assertEquals(0, s3.hintsEarned)
        assertFalse(s3.firstTime)
        assertEquals(d2.daily, same.daily)
        val (d4, s4) = daily(d2, 105)
        assertEquals(1, s4.streak)
        assertEquals(2, d4.daily.bestStreak)
        assertNull(s4.next)
    }

    @Test
    fun `la serie s eteint apres un jour manque`() {
        val d = DailyState(lastDay = 10, streak = 4, bestStreak = 4, wins = 4)
        assertEquals(4, Progression.liveStreak(d, 10))
        assertEquals(4, Progression.liveStreak(d, 11))
        assertEquals(0, Progression.liveStreak(d, 12))
        assertTrue(Progression.isDailyDone(d, 10))
        assertFalse(Progression.isDailyDone(d, 11))
    }
}
