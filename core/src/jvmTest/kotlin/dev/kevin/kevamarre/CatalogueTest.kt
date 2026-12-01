package dev.kevin.kevamarre

import dev.kevin.kevamarre.domain.level.Daily
import dev.kevin.kevamarre.domain.level.Levels
import dev.kevin.kevamarre.domain.model.PuzzleSource
import dev.kevin.kevamarre.domain.rules.Rules
import dev.kevin.kevamarre.domain.session.Session
import dev.kevin.kevamarre.domain.solver.Solver
import dev.kevin.kevamarre.domain.usecase.LoadLevelUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Vérifications lourdes (solveur sur tout le catalogue), réservées à la JVM. */
class CatalogueTest {
    @Test
    fun `chaque niveau est resolu par le solveur en exactement son par`() {
        for (n in 1..Levels.COUNT) {
            val level = Levels.get(n)
            val solution = Solver.solve(Rules.start(level))
            assertNotNull(solution, "niveau $n : sans solution")
            assertEquals(level.par, solution.moves.size, "niveau $n : par")
            // La solution, rejouée geste par geste, gagne bien la partie.
            var session = Session.start(PuzzleSource.Campaign(n), level)
            for (move in solution.moves) session = assertNotNull(session.play(move), "niveau $n : geste refusé").first
            assertTrue(session.isWon, "niveau $n : la solution ne gagne pas")
        }
    }

    @Test
    fun `le quai du jour est le meme pour un jour donne et se resout`() {
        for (day in listOf(20_000L, 20_002L, 20_005L)) {
            val level = Daily.level(day)
            assertEquals(level, LoadLevelUseCase()(PuzzleSource.Daily(day)))
            assertTrue(level.par in 1..9, "jour $day : par ${level.par}")
            assertEquals(level.par, Solver.solve(Rules.start(level))?.moves?.size, "jour $day")
        }
    }
}
