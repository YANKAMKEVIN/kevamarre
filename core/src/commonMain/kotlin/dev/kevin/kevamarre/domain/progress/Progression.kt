package dev.kevin.kevamarre.domain.progress

import dev.kevin.kevamarre.domain.level.Levels
import dev.kevin.kevamarre.domain.model.DailyState
import dev.kevin.kevamarre.domain.model.LevelRecord
import dev.kevin.kevamarre.domain.model.Progress
import dev.kevin.kevamarre.domain.model.PuzzleSource

/** Ce que rapporte un coffre. */
data class ChestReward(
    /** Numéro du coffre (1 = premier), qui donne aussi le pavillon gagné. */
    val number: Int,
    val hints: Int,
)

/** Bilan d'une victoire, une fois enregistrée. */
data class WinSummary(
    val stars: Int,
    val moves: Int,
    val par: Int,
    /** Vrai si ce résultat bat le précédent sur ce niveau (ou si c'est la première réussite). */
    val improved: Boolean,
    val firstTime: Boolean,
    val chest: ChestReward?,
    /** Niveaux encore à réussir avant le prochain coffre (0 s'il n'y en a plus). */
    val toNextChest: Int,
    /** Niveau suivant de la campagne, ou null (dernier niveau, ou quai du jour). */
    val next: Int?,
    /** Série de quais du jour après cette victoire (0 hors quai du jour). */
    val streak: Int,
    val hintsEarned: Int,
)

/** Règles de progression : étoiles, déblocages, coffres, série quotidienne. */
object Progression {
    const val CHEST_EVERY = 10
    const val CHEST_HINTS = 3
    const val DAILY_HINTS = 1
    const val MAX_STARS = 3
    private const val TWO_STAR_MARGIN = 2

    /** 3 étoiles au par, 2 jusqu'à deux gestes de plus, 1 au-delà. */
    fun stars(
        par: Int,
        moves: Int,
    ): Int =
        when {
            moves <= par -> MAX_STARS
            moves <= par + TWO_STAR_MARGIN -> 2
            else -> 1
        }

    fun completed(p: Progress): Int = p.levels.count { it.value.stars > 0 }

    fun totalStars(p: Progress): Int = p.levels.values.sumOf { it.stars }

    /** Un niveau s'ouvre quand le précédent est réussi. */
    fun isUnlocked(
        p: Progress,
        number: Int,
    ): Boolean = number == 1 || (Levels.exists(number) && (p.levels[number - 1]?.stars ?: 0) > 0)

    /** Niveau proposé par le gros bouton de l'accueil : le premier pas encore réussi. */
    fun nextLevel(p: Progress): Int = (1..Levels.COUNT).firstOrNull { (p.levels[it]?.stars ?: 0) == 0 } ?: Levels.COUNT

    fun isCampaignDone(p: Progress): Boolean = completed(p) >= Levels.COUNT

    fun chestsTotal(): Int = Levels.COUNT / CHEST_EVERY

    fun toNextChest(p: Progress): Int {
        val done = completed(p)
        return if (done >= chestsTotal() * CHEST_EVERY) 0 else CHEST_EVERY - done % CHEST_EVERY
    }

    /** Série en cours, vue d'aujourd'hui : elle tombe à zéro si un jour a été manqué. */
    fun liveStreak(
        d: DailyState,
        today: Long,
    ): Int = if (d.lastDay >= today - 1) d.streak else 0

    fun isDailyDone(
        d: DailyState,
        today: Long,
    ): Boolean = d.lastDay == today

    /** Enregistre une victoire et dit ce qu'elle rapporte. */
    fun recordWin(
        p: Progress,
        source: PuzzleSource,
        par: Int,
        moves: Int,
        ropes: Int,
    ): Pair<Progress, WinSummary> {
        val stars = stars(par, moves)
        val base = p.copy(current = null, ropesFreed = p.ropesFreed + ropes)
        return when (source) {
            is PuzzleSource.Campaign -> recordCampaign(base, source.number, stars, par, moves)
            is PuzzleSource.Daily -> recordDaily(base, source.day, stars, par, moves)
        }
    }

    private fun recordCampaign(
        p: Progress,
        number: Int,
        stars: Int,
        par: Int,
        moves: Int,
    ): Pair<Progress, WinSummary> {
        val old = p.levels[number]
        val firstTime = old == null || old.stars == 0
        val improved = firstTime || stars > old.stars || moves < old.best
        val record = LevelRecord(maxOf(stars, old?.stars ?: 0), if (firstTime) moves else minOf(moves, old.best))
        var next = p.copy(levels = p.levels + (number to record))
        var chest: ChestReward? = null
        val earned = completed(next) / CHEST_EVERY
        if (earned > next.chests) {
            chest = ChestReward(next.chests + 1, CHEST_HINTS)
            next = next.copy(chests = next.chests + 1, hints = (next.hints + CHEST_HINTS).coerceAtMost(Progress.MAX_HINTS))
        }
        val summary =
            WinSummary(
                stars = stars,
                moves = moves,
                par = par,
                improved = improved,
                firstTime = firstTime,
                chest = chest,
                toNextChest = toNextChest(next),
                next = (number + 1).takeIf { Levels.exists(it) },
                streak = 0,
                hintsEarned = chest?.hints ?: 0,
            )
        return next to summary
    }

    private fun recordDaily(
        p: Progress,
        day: Long,
        stars: Int,
        par: Int,
        moves: Int,
    ): Pair<Progress, WinSummary> {
        val d = p.daily
        val firstToday = d.lastDay != day
        val streak =
            when {
                !firstToday -> d.streak
                d.lastDay == day - 1 -> d.streak + 1
                else -> 1
            }
        val daily =
            if (firstToday) DailyState(day, streak, maxOf(d.bestStreak, streak), d.wins + 1) else d
        val gain = if (firstToday) DAILY_HINTS else 0
        val next = p.copy(daily = daily, hints = (p.hints + gain).coerceAtMost(Progress.MAX_HINTS))
        val summary =
            WinSummary(
                stars = stars,
                moves = moves,
                par = par,
                improved = firstToday,
                firstTime = firstToday,
                chest = null,
                toNextChest = toNextChest(next),
                next = null,
                streak = streak,
                hintsEarned = gain,
            )
        return next to summary
    }
}
