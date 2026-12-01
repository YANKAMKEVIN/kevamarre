package dev.kevin.kevamarre.outils

import dev.kevin.kevamarre.domain.level.Inner
import dev.kevin.kevamarre.domain.level.LevelCodec
import dev.kevin.kevamarre.domain.level.LevelGenerator
import dev.kevin.kevamarre.domain.level.Recipe
import dev.kevin.kevamarre.domain.model.Level
import dev.kevin.kevamarre.domain.model.Move
import dev.kevin.kevamarre.domain.rules.Rules
import dev.kevin.kevamarre.domain.solver.Solver
import java.io.File
import kotlin.test.Test

/**
 * L'atelier des niveaux : pour chaque case de la campagne, cherche parmi des milliers de quais tirés au hasard
 * celui qui a exactement la difficulté voulue (nombre de gestes du solveur), assez de nœuds pour être beau,
 * et qui met en jeu l'idée du quai (cabestan utile, chaîne utile). Écrit `LevelData.kt`.
 *
 *     ./gradlew :core:jvmTest --tests '*Atelier*' -Pkev.atelier=1
 */
class Atelier {
    private class Slot(
        val recipe: Recipe,
        val par: Int,
    )

    private fun s(
        ropes: Int,
        spare: Int,
        par: Int,
        inner: Inner = Inner.NONE,
        locked: Int = 0,
        chained: Int = 0,
    ) = Slot(Recipe(ropes, spare, inner, locked, chained), par)

    private val c = Inner.CAPSTAN
    private val two = Inner.TWO_CAPSTANS
    private val buoy = Inner.BUOY
    private val ring = Inner.RING

    private val port =
        listOf(
            s(3, 1, 2),
            s(3, 2, 2),
            s(3, 1, 3),
            s(4, 2, 2),
            s(4, 2, 3),
            s(4, 1, 3),
            s(4, 2, 3, buoy),
            s(4, 1, 4),
            s(5, 2, 3),
            s(5, 2, 4),
            s(5, 1, 4),
            s(5, 2, 4, buoy),
            s(5, 1, 5),
            s(5, 2, 4, ring),
            s(5, 2, 5),
            s(6, 2, 5),
            s(5, 1, 6),
            s(6, 1, 6),
            s(6, 2, 7),
        )
    private val rust =
        listOf(
            s(3, 1, 2, locked = 1),
            s(4, 2, 3, locked = 1),
            s(4, 1, 3, locked = 2),
            s(4, 1, 4, locked = 2),
            s(5, 2, 4, locked = 2),
            s(5, 1, 4, locked = 2),
            s(5, 2, 5, buoy, 2),
            s(5, 1, 5, locked = 3),
            s(5, 1, 6, locked = 3),
            s(6, 2, 5, locked = 2),
            s(5, 2, 5, locked = 3),
            s(6, 1, 6, locked = 2),
            s(5, 1, 6, locked = 4),
            s(6, 2, 6, locked = 3),
            s(6, 1, 7, locked = 3),
            s(5, 2, 5, ring, 2),
            s(6, 1, 7, locked = 4),
            s(6, 2, 7, locked = 3),
            s(6, 1, 8, locked = 3),
            s(6, 1, 8, locked = 4),
        )
    private val capstan =
        listOf(
            s(3, 1, 1, c),
            s(3, 1, 2, c),
            s(4, 1, 2, c),
            s(4, 1, 3, c),
            s(3, 2, 3, c),
            s(4, 1, 3, c),
            s(4, 1, 4, c),
            s(4, 1, 3, two),
            s(4, 2, 3, two),
            s(4, 1, 4, c),
            s(5, 1, 3, two),
            s(4, 1, 4, c, 1),
            s(5, 1, 4, two),
            s(4, 2, 4, two),
            s(4, 1, 5, c, 1),
            s(5, 1, 4, two, 1),
            s(5, 1, 5, two),
            s(4, 1, 5, c, 2),
            s(5, 1, 5, two, 1),
            s(5, 1, 6, two, 2),
        )
    private val chain =
        listOf(
            s(4, 1, 3, chained = 1),
            s(4, 1, 4, chained = 1),
            s(5, 1, 4, chained = 1),
            s(5, 1, 5, chained = 1),
            s(5, 1, 5, chained = 2),
            s(5, 1, 5, locked = 1, chained = 1),
            s(5, 2, 5, buoy, chained = 1),
            s(6, 1, 6, chained = 1),
            s(5, 1, 6, locked = 2, chained = 2),
            s(5, 2, 6, buoy, 1, 1),
            s(6, 1, 6, locked = 2, chained = 1),
            s(5, 1, 6, locked = 1, chained = 2),
            s(6, 1, 7, locked = 2, chained = 1),
            s(6, 1, 7, chained = 1),
            s(6, 1, 7, locked = 3, chained = 1),
            s(5, 1, 7, locked = 2, chained = 2),
            s(6, 1, 8, locked = 2, chained = 1),
            s(6, 1, 8, locked = 3, chained = 1),
            s(6, 1, 9, locked = 3, chained = 1),
            s(6, 1, 9, locked = 4, chained = 1),
        )

    /** Niveau 1, fait main : deux cordages croisés, une bitte libre ; un seul geste dénoue tout. */
    private val first = "22,30 78,30 22,90 78,90 50,106|0-3 1-2|||01|1"

    @Test
    fun fabriquer() {
        if (System.getProperty("kev.atelier") == null) return
        val lines = ArrayList<String>()
        check(Solver.solve(Rules.start(LevelCodec.decode(first)))?.moves?.size == 1)
        lines += first
        (port + rust + capstan + chain).forEachIndexed { i, slot ->
            val number = i + 2
            val level = pick(slot, number)
            println("niveau $number : ${slot.recipe.ropes} cordages, par ${level.par} (visé ${slot.par}) ${LevelCodec.encode(level)}")
            lines += LevelCodec.encode(level)
        }
        val body = lines.joinToString(",\n") { "            \"$it\"" }
        val text =
            "@file:Suppress(\"MaxLineLength\")\n\npackage dev.kevin.kevamarre.domain.level\n\n" +
                "/**\n * Les niveaux de la campagne, écrits par l'atelier (`core/src/jvmTest/.../outils/Atelier.kt`).\n" +
                " * Ne pas modifier à la main : relancer l'atelier.\n */\n" +
                "internal object LevelData {\n    val ALL: List<String> =\n        listOf(\n$body,\n        )\n}\n"
        File(System.getProperty("kev.root"), "core/src/commonMain/kotlin/dev/kevin/kevamarre/domain/level/LevelData.kt").writeText(text)
    }

    private fun pick(
        slot: Slot,
        number: Int,
    ): Level {
        var fallback: Level? = null
        for (i in 0 until SEEDS) {
            val level = LevelGenerator.generate(slot.recipe, number * 100_003L + i, attempts = 1) ?: continue
            if (!isGood(level)) continue
            if (level.par == slot.par) return level
            val f = fallback
            if (level.par < slot.par && (f == null || level.par > f.par)) fallback = level
        }
        return checkNotNull(fallback) { "Aucun quai pour le niveau $number" }
    }

    /** Assez de nœuds, et l'idée du quai sert vraiment : sans elle, la solution serait autre. */
    @Suppress("ReturnCount")
    private fun isGood(level: Level): Boolean {
        val start = Rules.start(level)
        if (Rules.crossingPairs(start).size < level.ropeCount) return false
        val solution = Solver.solve(start)?.moves ?: return false
        if (level.capstans.isNotEmpty() && solution.none { it is Move.Turn }) return false
        if (level.chains.isNotEmpty()) {
            val open = Solver.solve(Rules.start(level.copy(chains = emptyMap())))?.moves?.size ?: return false
            if (open >= solution.size) return false
        }
        return true
    }

    private companion object {
        const val SEEDS = 6000
    }
}
