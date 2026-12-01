package dev.kevin.kevamarre

import dev.kevin.kevamarre.domain.level.Daily
import dev.kevin.kevamarre.domain.level.Inner
import dev.kevin.kevamarre.domain.level.Layouts
import dev.kevin.kevamarre.domain.level.LevelCodec
import dev.kevin.kevamarre.domain.level.LevelGenerator
import dev.kevin.kevamarre.domain.level.Levels
import dev.kevin.kevamarre.domain.level.Recipe
import dev.kevin.kevamarre.domain.level.World
import dev.kevin.kevamarre.domain.model.Level
import dev.kevin.kevamarre.domain.model.Move
import dev.kevin.kevamarre.domain.rules.Rules
import dev.kevin.kevamarre.domain.solver.Solver
import dev.kevin.kit.random.Mulberry32
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LevelsTest {
    @Test
    fun `un niveau s ecrit et se relit a l identique`() {
        for (level in listOf(Fixtures.cross, Fixtures.rusty, Fixtures.chained, Fixtures.capstan, Fixtures.three)) {
            assertEquals(level, LevelCodec.decode(LevelCodec.encode(level)))
        }
        assertEquals("22,30 78,30 22,90 78,90 50,106|0-3 1!-2|||01|2", LevelCodec.encode(Fixtures.rusty))
        val half = LevelCodec.decode("1.5,2 3,4|0-1||||1")
        assertEquals("1.5,2 3,4|0-1||||1", LevelCodec.encode(half))
        assertFailsWith<IllegalArgumentException> { LevelCodec.decode("1,2|0-1") }
    }

    @Test
    fun `la campagne compte quatre mondes de vingt niveaux`() {
        assertEquals(80, Levels.COUNT)
        assertTrue(Levels.exists(1))
        assertTrue(Levels.exists(80))
        assertFalse(Levels.exists(0))
        assertFalse(Levels.exists(81))
        assertEquals(World.PORT, Levels.world(1))
        assertEquals(World.RUST, Levels.world(21))
        assertEquals(World.CAPSTAN, Levels.world(60))
        assertEquals(World.CHAIN, Levels.world(80))
        assertEquals(World.CHAIN, Levels.world(500))
        assertEquals(41, Levels.first(World.CAPSTAN))
        assertEquals(61..80, Levels.numbers(World.CHAIN))
        assertFailsWith<IllegalArgumentException> { Levels.get(0) }
    }

    @Test
    fun `le premier niveau se gagne en un geste`() {
        val level = Levels.get(1)
        assertEquals(1, level.par)
        val solution = Solver.solve(Rules.start(level))
        assertNotNull(solution)
        assertEquals(1, solution.moves.size)
    }

    @Test
    fun `chaque niveau est lisible emmele et de la bonne taille`() {
        for (n in 1..Levels.COUNT) {
            val level = Levels.get(n)
            val start = Rules.start(level)
            assertTrue(level.par >= 1, "niveau $n : par")
            assertTrue(level.ropeCount in 2..Level.MAX_ROPES, "niveau $n : cordages")
            assertTrue(level.bollardCount <= Level.MAX_BOLLARDS, "niveau $n : bittes")
            assertTrue(Layouts.isReadable(level.bollards, level.capstans), "niveau $n : lisibilité")
            assertTrue(Rules.settle(start).waves.isEmpty(), "niveau $n : un cordage est libre dès le départ")
            assertTrue(Rules.legalMoves(start).isNotEmpty(), "niveau $n : aucun geste possible")
            assertEquals(level.ropeCount, level.stack.toSet().size, "niveau $n : pile")
        }
    }

    @Test
    fun `chaque monde apporte son idee et la difficulte monte`() {
        assertTrue(Levels.numbers(World.PORT).all { n -> Levels.get(n).let { it.capstans.isEmpty() && it.chains.isEmpty() } })
        assertTrue(Levels.numbers(World.RUST).all { n -> Levels.get(n).ropes.any { it.lockedA || it.lockedB } })
        assertTrue(Levels.numbers(World.CAPSTAN).all { Levels.get(it).capstans.isNotEmpty() })
        assertTrue(Levels.numbers(World.CHAIN).all { Levels.get(it).chains.isNotEmpty() })
        val easy = (1..10).sumOf { Levels.get(it).par }
        val hard = (71..80).sumOf { Levels.get(it).par }
        assertTrue(hard > easy * 2, "la fin doit demander bien plus de gestes que le début ($easy puis $hard)")
    }

    @Test
    fun `les dispositions respectent le nombre de bittes et restent lisibles`() {
        assertEquals(0, Layouts.innerCount(Inner.NONE, 8))
        assertEquals(1, Layouts.innerCount(Inner.BUOY, 8))
        assertEquals(3, Layouts.innerCount(Inner.RING, 10))
        assertEquals(4, Layouts.innerCount(Inner.RING, 11))
        assertEquals(3, Layouts.innerCount(Inner.CAPSTAN, 8))
        assertEquals(6, Layouts.innerCount(Inner.TWO_CAPSTANS, 10))
        val cases = listOf(Inner.NONE to 9, Inner.BUOY to 9, Inner.RING to 9, Inner.CAPSTAN to 8, Inner.TWO_CAPSTANS to 10)
        for ((inner, total) in cases) {
            val layout = Layouts.build(total, inner, Mulberry32(11))
            assertNotNull(layout, "$inner")
            assertEquals(total, layout.bollards.size)
            assertTrue(Layouts.isReadable(layout.bollards, layout.capstans))
            assertEquals(
                if (inner == Inner.TWO_CAPSTANS) {
                    2
                } else if (inner == Inner.CAPSTAN) {
                    1
                } else {
                    0
                },
                layout.capstans.size,
            )
        }
        assertNull(Layouts.build(40, Inner.NONE, Mulberry32(1)), "quarante bittes ne tiennent pas")
    }

    @Test
    fun `le generateur est reproductible et respecte la recette`() {
        val recipe = Recipe(ropes = 3, spare = 2, minPar = 1, maxPar = 3)
        val a = LevelGenerator.generate(recipe, 42)
        val b = LevelGenerator.generate(recipe, 42)
        assertNotNull(a)
        assertEquals(a, b)
        assertEquals(3, a.ropeCount)
        assertEquals(3 * 2 + 2, a.bollardCount)
        assertTrue(a.par in 1..3)
        assertEquals(a.par, Solver.solve(Rules.start(a))?.moves?.size)
        assertNull(LevelGenerator.generate(recipe.copy(minPar = 60), 42, attempts = 5))
    }

    @Test
    fun `le generateur sait poser rouille chaines et cabestans`() {
        val rusty = LevelGenerator.generate(Recipe(3, 2, locked = 2, maxPar = 4), 5)
        assertNotNull(rusty)
        assertEquals(2, rusty.ropes.sumOf { (if (it.lockedA) 1 else 0) + (if (it.lockedB) 1 else 0) })
        val chained = LevelGenerator.generate(Recipe(3, 2, chained = 1, maxPar = 4), 5)
        assertNotNull(chained)
        assertEquals(1, chained.chains.size)
        val capstan = LevelGenerator.generate(Recipe(3, 1, Inner.CAPSTAN, maxPar = 4), 5)
        assertNotNull(capstan)
        assertEquals(1, capstan.capstans.size)
    }

    @Test
    fun `le quai du jour suit une rotation de recettes`() {
        assertEquals(Daily.RECIPES[0], Daily.recipe(0))
        assertEquals(Daily.RECIPES[3], Daily.recipe(3))
        assertEquals(Daily.RECIPES[0], Daily.recipe(7))
        assertEquals(Daily.RECIPES[6], Daily.recipe(-1))
    }

    @Test
    fun `le solveur rend la solution la plus courte ou renonce`() {
        val solved = Solver.solve(Fixtures.board(Fixtures.cross))
        assertTrue(solved?.moves == listOf<Move>(Move.Shift(1, 0, 4)) || solved?.moves == listOf<Move>(Move.Shift(1, 1, 4)))
        assertEquals(0, Solver.solve(Rules.apply(Fixtures.board(Fixtures.cross), Move.Shift(1, 0, 4))!!.board)?.moves?.size)
        assertNull(Solver.solve(Rules.start(Levels.get(80)), budget = 3))
        assertEquals(1, Solver.heuristic(Fixtures.board(Fixtures.cross)))
        assertEquals(1, Solver.heuristic(Fixtures.board(Fixtures.three)))
        assertEquals(Solver.key(Fixtures.board(Fixtures.cross)), Solver.key(Fixtures.board(Fixtures.cross)))
    }
}
