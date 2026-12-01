package dev.kevin.kevamarre.domain.level

import dev.kevin.kevamarre.domain.model.Level

/**
 * Le quai du jour : un casse-tête par jour, le même pour tout le monde, tiré d'une graine qui est la date.
 * La recette tourne avec les jours pour varier les plaisirs ; le solveur garantit qu'il a une solution.
 */
object Daily {
    private const val BUDGET = 60_000
    private const val ATTEMPTS = 60
    private const val SEEDS = 20

    val RECIPES: List<Recipe> =
        listOf(
            Recipe(5, 1, minPar = 4, maxPar = 6),
            Recipe(5, 1, locked = 2, minPar = 4, maxPar = 6),
            Recipe(4, 1, Inner.CAPSTAN, minPar = 3, maxPar = 5),
            Recipe(5, 1, chained = 1, minPar = 4, maxPar = 6),
            Recipe(5, 2, Inner.BUOY, minPar = 4, maxPar = 6),
            Recipe(5, 1, Inner.TWO_CAPSTANS, locked = 1, minPar = 3, maxPar = 5),
            Recipe(6, 1, minPar = 5, maxPar = 7),
        )

    fun recipe(day: Long): Recipe = RECIPES[(((day % RECIPES.size) + RECIPES.size) % RECIPES.size).toInt()]

    /** Casse-tête du jour [day] ; toujours le même pour un jour donné. */
    fun level(day: Long): Level {
        val recipe = recipe(day)
        for (i in 0 until SEEDS) {
            LevelGenerator.generate(recipe, day * 31 + i * 7919 + 17, BUDGET, ATTEMPTS)?.let { return it }
        }
        // Filet de sécurité : un niveau de la campagne, choisi par la date.
        return Levels.get((((day % Levels.COUNT) + Levels.COUNT) % Levels.COUNT).toInt() + 1)
    }
}
