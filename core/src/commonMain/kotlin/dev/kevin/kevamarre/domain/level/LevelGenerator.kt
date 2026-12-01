package dev.kevin.kevamarre.domain.level

import dev.kevin.kevamarre.domain.model.Level
import dev.kevin.kevamarre.domain.model.RopeSpec
import dev.kevin.kevamarre.domain.rules.Rules
import dev.kevin.kevamarre.domain.solver.Solver
import dev.kevin.kit.random.Mulberry32

/** Recette d'un niveau : ce que le générateur doit y mettre et la difficulté visée. */
data class Recipe(
    val ropes: Int,
    /** Bittes libres au départ (hors bittes enchaînées). */
    val spare: Int,
    val inner: Inner = Inner.NONE,
    /** Bouts rouillés (indéplaçables). */
    val locked: Int = 0,
    /** Bittes enchaînées. */
    val chained: Int = 0,
    val minPar: Int = 1,
    val maxPar: Int = 99,
)

/**
 * Générateur de niveaux : tire une disposition et un emmêlement au hasard (reproductible), puis ne garde
 * que ce que le solveur résout dans la fourchette de gestes demandée. Chaque niveau du jeu vient d'ici,
 * a été choisi à la main parmi les candidats, et son « par » est celui du solveur.
 */
object LevelGenerator {
    private const val ATTEMPTS = 400

    fun generate(
        recipe: Recipe,
        seed: Long,
        budget: Int = Solver.DEFAULT_BUDGET,
        attempts: Int = ATTEMPTS,
    ): Level? {
        val rng = Mulberry32(seed)
        repeat(attempts) {
            val level = candidate(recipe, rng) ?: return@repeat
            val start = Rules.start(level)
            if (Rules.settle(start).waves.isNotEmpty()) return@repeat
            val solution = Solver.solve(start, budget) ?: return@repeat
            if (solution.moves.size in recipe.minPar..recipe.maxPar) return level.copy(par = solution.moves.size)
        }
        return null
    }

    private fun candidate(
        recipe: Recipe,
        rng: Mulberry32,
    ): Level? {
        val total = recipe.ropes * 2 + recipe.spare + recipe.chained
        if (total > Level.MAX_BOLLARDS || recipe.ropes > Level.MAX_ROPES) return null
        val layout = Layouts.build(total, recipe.inner, rng) ?: return null
        val order = shuffled(total, rng)
        val onCapstan = layout.capstans.flatMap { it.slots }.toSet()
        var lockedLeft = recipe.locked
        val ropes =
            List(recipe.ropes) { r ->
                val a = order[r * 2]
                val b = order[r * 2 + 1]
                val lockA = lockedLeft > 0 && a !in onCapstan
                if (lockA) lockedLeft--
                RopeSpec(a, b, lockedA = lockA)
            }
        val empties = order.drop(recipe.ropes * 2)
        val chainable = empties.filter { it !in onCapstan }
        if (chainable.size < recipe.chained) return null
        val chains = chainable.take(recipe.chained).associateWith { rng.nextInt(recipe.ropes) }
        return Level(layout.bollards, ropes, layout.capstans, chains, shuffled(recipe.ropes, rng))
    }

    private fun shuffled(
        n: Int,
        rng: Mulberry32,
    ): List<Int> {
        val a = MutableList(n) { it }
        for (i in n - 1 downTo 1) {
            val j = rng.nextInt(i + 1)
            val t = a[i]
            a[i] = a[j]
            a[j] = t
        }
        return a
    }
}
