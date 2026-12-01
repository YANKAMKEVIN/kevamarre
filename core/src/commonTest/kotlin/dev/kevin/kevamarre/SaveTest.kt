package dev.kevin.kevamarre

import dev.kevin.kevamarre.data.repository.ProgressRepositoryImpl
import dev.kevin.kevamarre.data.repository.SAVE_KEY
import dev.kevin.kevamarre.data.save.ProgressFormat
import dev.kevin.kevamarre.domain.model.DailyState
import dev.kevin.kevamarre.domain.model.GameSettings
import dev.kevin.kevamarre.domain.model.LevelRecord
import dev.kevin.kevamarre.domain.model.Move
import dev.kevin.kevamarre.domain.model.Progress
import dev.kevin.kevamarre.domain.model.PuzzleSource
import dev.kevin.kevamarre.domain.model.SavedPuzzle
import dev.kevin.kevamarre.domain.session.Session
import dev.kevin.kevamarre.domain.usecase.LoadLevelUseCase
import dev.kevin.kevamarre.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevamarre.domain.usecase.RecordWinUseCase
import dev.kevin.kevamarre.domain.usecase.ResetProgressUseCase
import dev.kevin.kevamarre.domain.usecase.ResumePuzzleUseCase
import dev.kevin.kevamarre.domain.usecase.SaveCurrentPuzzleUseCase
import dev.kevin.kevamarre.domain.usecase.StartPuzzleUseCase
import dev.kevin.kevamarre.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kevamarre.domain.usecase.UseHintUseCase
import dev.kevin.kit.save.MemoryStore
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SaveTest {
    private val full =
        Progress(
            levels = mapOf(1 to LevelRecord(3, 1), 2 to LevelRecord(2, 5)),
            hints = 7,
            chests = 0,
            daily = DailyState(20000, 3, 5, 9),
            settings = GameSettings(music = 0.25, sfx = 0.0, haptics = false, night = true),
            current = SavedPuzzle(PuzzleSource.Campaign(3), listOf(Move.Shift(1, 0, 4), Move.Turn(0, 2))),
            ropesFreed = 42,
            writes = 12,
        )

    private fun sanitize(json: String) = ProgressFormat.sanitize(Json.parseToJsonElement(json).jsonObject)

    @Test
    fun `la progression s ecrit et se relit a l identique`() {
        assertEquals(full, sanitize(ProgressFormat.encode(full)))
        val daily = full.copy(current = SavedPuzzle(PuzzleSource.Daily(20001), emptyList()))
        assertEquals(daily, sanitize(ProgressFormat.encode(daily)))
        assertEquals(Progress(), sanitize(ProgressFormat.encode(Progress())))
        assertEquals(Progress(), ProgressFormat.default())
        assertEquals(1, ProgressFormat.version)
        assertTrue(ProgressFormat.migrations.isEmpty())
    }

    @Test
    fun `une sauvegarde abimee donne des valeurs sures`() {
        val p =
            sanitize(
                """{"levels":{"1":{"s":9,"b":-4},"2":{"s":0,"b":3},"999":{"s":3,"b":3},"x":{"s":3},"3":7},
                "hints":5000,"chests":40,"daily":{"day":"hier","streak":4,"best":1,"wins":-3},
                "settings":{"music":7,"sfx":"fort","haptics":"oui","night":1},"current":{"kind":"c","id":3,"moves":[[0,1,0,4],[9,9]]},
                "freed":-5,"writes":"beaucoup"}""",
            )
        assertEquals(mapOf(1 to LevelRecord(3, 1)), p.levels)
        assertEquals(Progress.MAX_HINTS, p.hints)
        assertEquals(0, p.chests)
        assertEquals(DailyState(-1, 4, 4, 0), p.daily)
        assertEquals(1.0, p.settings.music)
        assertEquals(GameSettings().sfx, p.settings.sfx)
        assertNull(p.current, "un geste illisible fait oublier la partie en cours")
        assertEquals(0, p.ropesFreed)
        assertEquals(0, p.writes)
        assertEquals(Progress(), sanitize("{}"))
    }

    @Test
    fun `une partie en cours invalide est oubliee`() {
        fun current(json: String) = sanitize("""{"current":$json}""").current
        assertNull(current("""{"kind":"c","id":999,"moves":[]}"""))
        assertNull(current("""{"kind":"d","id":-4,"moves":[]}"""))
        assertNull(current("""{"kind":"z","id":1,"moves":[]}"""))
        assertNull(current("""{"kind":"c","moves":[]}"""))
        assertNull(current("""{"kind":"c","id":1}"""))
        assertNull(current("""{"kind":"c","id":1,"moves":[7]}"""))
        assertNull(current("""{"kind":"c","id":1,"moves":[[0,-1,0,4]]}"""))
        assertNull(current("\"rien\""))
        assertEquals(SavedPuzzle(PuzzleSource.Campaign(1), listOf(Move.Turn(1, 2))), current("""{"kind":"c","id":1,"moves":[[1,1,2]]}"""))
    }

    @Test
    fun `le depot ecrit a chaque changement et relit au demarrage`() {
        val store = MemoryStore()
        val repo = ProgressRepositoryImpl(store)
        assertEquals(Progress(), repo.progress.value)
        assertTrue(repo.update { it.copy(hints = 9) })
        assertEquals(1, repo.progress.value.writes)
        assertNotNull(store.read(SAVE_KEY))
        val again = ProgressRepositoryImpl(store)
        assertEquals(9, again.progress.value.hints)
        assertNotNull(again.source)
        again.reset()
        assertEquals(Progress(), again.progress.value)
        assertEquals(Progress(), ProgressRepositoryImpl(store).progress.value)
    }

    @Test
    fun `un fichier illisible redonne une progression neuve`() {
        val store = MemoryStore()
        store.write(SAVE_KEY, "pas du json")
        assertEquals(Progress(), ProgressRepositoryImpl(store).progress.value)
    }

    @Test
    fun `les cas d usage font vivre une partie de bout en bout`() {
        val repo = ProgressRepositoryImpl(MemoryStore())
        val load = LoadLevelUseCase()
        val source = PuzzleSource.Campaign(1)
        assertEquals(Progress(), ObserveProgressUseCase(repo)().value)
        assertNull(load(PuzzleSource.Campaign(0)))
        assertNull(StartPuzzleUseCase(load)(PuzzleSource.Campaign(999)))
        val session = StartPuzzleUseCase(load)(source)
        assertNotNull(session)
        val save = SaveCurrentPuzzleUseCase(repo)
        assertTrue(save(session), "une partie vierge ne s'enregistre pas")
        assertNull(repo.progress.value.current)
        assertFailsWith<IllegalArgumentException> { RecordWinUseCase(repo)(session) }

        val hint = UseHintUseCase(repo)(session)
        assertNotNull(hint)
        assertEquals(Progress.START_HINTS - 1, repo.progress.value.hints)
        assertNotNull(UseHintUseCase(repo)(session, free = true))
        assertEquals(Progress.START_HINTS - 1, repo.progress.value.hints)
        repo.update { it.copy(hints = 0) }
        assertNull(UseHintUseCase(repo)(session))

        val won = session.play(hint)!!.first
        assertTrue(won.isWon)
        assertNull(UseHintUseCase(repo)(won, free = true))
        val summary = RecordWinUseCase(repo)(won)
        assertEquals(3, summary.stars)
        assertEquals(
            3,
            repo.progress.value.levels[1]
                ?.stars,
        )
        assertTrue(save(won))
        assertNull(repo.progress.value.current)
    }

    @Test
    fun `une partie commencee se reprend et une partie incoherente s oublie`() {
        val repo = ProgressRepositoryImpl(MemoryStore())
        val load = LoadLevelUseCase()
        val source = PuzzleSource.Campaign(5)
        val resume = ResumePuzzleUseCase(repo, load)
        assertNull(resume(source))
        val start = StartPuzzleUseCase(load)(source)!!
        val played = start.play(start.hint()!!)!!.first
        assertTrue(SaveCurrentPuzzleUseCase(repo)(played))
        assertEquals(played.toSaved(), repo.progress.value.current)
        assertTrue(SaveCurrentPuzzleUseCase(repo)(played), "rien à réécrire")
        assertNull(resume(PuzzleSource.Campaign(6)), "autre niveau")
        assertEquals(played.board, resume(source)?.board)
        repo.update { it.copy(current = SavedPuzzle(source, listOf(Move.Shift(0, 0, 99)))) }
        assertNull(resume(source))
        assertNull(repo.progress.value.current)
        assertTrue(SaveCurrentPuzzleUseCase(repo)(null))
    }

    @Test
    fun `les reglages se modifient et tout s efface`() {
        val repo = ProgressRepositoryImpl(MemoryStore())
        assertTrue(UpdateSettingsUseCase(repo).invoke { it.copy(night = true, music = 0.1) })
        assertEquals(GameSettings(music = 0.1, night = true), repo.progress.value.settings)
        ResetProgressUseCase(repo)()
        assertEquals(Progress(), repo.progress.value)
    }

    @Test
    fun `une session se demarre aussi sur un niveau fabrique`() {
        val session = Session.start(PuzzleSource.Daily(3), Fixtures.cross)
        assertEquals(PuzzleSource.Daily(3), session.toSaved().source)
    }
}
