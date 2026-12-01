package dev.kevin.kevamarre.data.save

import dev.kevin.kevamarre.domain.level.Levels
import dev.kevin.kevamarre.domain.model.DailyState
import dev.kevin.kevamarre.domain.model.GameSettings
import dev.kevin.kevamarre.domain.model.LevelRecord
import dev.kevin.kevamarre.domain.model.Move
import dev.kevin.kevamarre.domain.model.Progress
import dev.kevin.kevamarre.domain.model.PuzzleSource
import dev.kevin.kevamarre.domain.model.SavedPuzzle
import dev.kevin.kevamarre.domain.progress.Progression
import dev.kevin.kit.save.Lenient
import dev.kevin.kit.save.SaveFormat
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

private const val BIG = 1_000_000_000L
private const val MAX_MOVES = 5000
private const val MAX_DAY = 1_000_000L
private const val SHIFT = 0L
private const val TURN = 1L

/**
 * Format de sauvegarde (version 1). Chaque champ est relu avec tolérance : une sauvegarde abîmée ou
 * trafiquée donne au pire des valeurs par défaut, jamais un plantage.
 */
object ProgressFormat : SaveFormat<Progress> {
    override val version = 1

    override val migrations: Map<Int, (JsonObject) -> JsonObject> = emptyMap()

    override fun default() = Progress()

    override fun sanitize(raw: JsonObject): Progress {
        val levels = LinkedHashMap<Int, LevelRecord>()
        (raw["levels"] as? JsonObject)?.forEach { (key, e) ->
            val number = key.toIntOrNull()?.takeIf { Levels.exists(it) } ?: return@forEach
            val rec = e as? JsonObject ?: return@forEach
            val stars = Lenient.int(rec["s"], 0, Progression.MAX_STARS.toLong(), 0).toInt()
            if (stars > 0) levels[number] = LevelRecord(stars, Lenient.int(rec["b"], 1, BIG, 1).toInt())
        }
        val chestsEarned = levels.size / Progression.CHEST_EVERY
        val daily = raw["daily"] as? JsonObject
        val streak = Lenient.int(daily?.get("streak"), 0, BIG, 0).toInt()
        val settings = raw["settings"] as? JsonObject
        val defaults = GameSettings()
        return Progress(
            levels = levels,
            hints = Lenient.int(raw["hints"], 0, Progress.MAX_HINTS.toLong(), Progress.START_HINTS.toLong()).toInt(),
            chests = Lenient.int(raw["chests"], 0, chestsEarned.toLong(), chestsEarned.toLong()).toInt(),
            daily =
                DailyState(
                    lastDay = Lenient.int(daily?.get("day"), -1, MAX_DAY, -1),
                    streak = streak,
                    bestStreak = maxOf(streak, Lenient.int(daily?.get("best"), 0, BIG, 0).toInt()),
                    wins = Lenient.int(daily?.get("wins"), 0, BIG, 0).toInt(),
                ),
            settings =
                GameSettings(
                    music = Lenient.num(settings?.get("music"), 0.0, 1.0, defaults.music),
                    sfx = Lenient.num(settings?.get("sfx"), 0.0, 1.0, defaults.sfx),
                    haptics = Lenient.bool(settings?.get("haptics"), defaults.haptics),
                    night = Lenient.bool(settings?.get("night"), defaults.night),
                ),
            current = current(raw["current"]),
            ropesFreed = Lenient.int(raw["freed"], 0, Long.MAX_VALUE / 2, 0),
            writes = Lenient.int(raw["writes"], 0, Long.MAX_VALUE / 2, 0),
        )
    }

    private fun current(e: JsonElement?): SavedPuzzle? {
        val o = e as? JsonObject
        val source = o?.let(::source)
        val list = (o?.get("moves") as? JsonArray)?.takeIf { it.size <= MAX_MOVES }
        if (source == null || list == null) return null
        val moves = list.map { move(it) ?: return null }
        return SavedPuzzle(source, moves)
    }

    private fun source(o: JsonObject): PuzzleSource? {
        val id = Lenient.integer(o["id"]) ?: return null
        return when (Lenient.string(o["kind"])) {
            "c" -> PuzzleSource.Campaign(id.toInt()).takeIf { Levels.exists(it.number) }
            "d" -> PuzzleSource.Daily(id).takeIf { id in 0..MAX_DAY }
            else -> null
        }
    }

    private fun move(e: JsonElement): Move? {
        val a = (e as? JsonArray)?.map { Lenient.integer(it)?.takeIf { v -> v in 0..BIG }?.toInt() ?: return null } ?: return null
        return when {
            a.size == 4 && a[0].toLong() == SHIFT -> Move.Shift(a[1], a[2], a[3])
            a.size == 3 && a[0].toLong() == TURN -> Move.Turn(a[1], a[2])
            else -> null
        }
    }

    override fun encode(data: Progress): String =
        buildJsonObject {
            put("version", version)
            putJsonObject("levels") {
                data.levels.entries.sortedBy { it.key }.forEach { (n, r) ->
                    putJsonObject(n.toString()) {
                        put("s", r.stars)
                        put("b", r.best)
                    }
                }
            }
            put("hints", data.hints)
            put("chests", data.chests)
            putJsonObject("daily") {
                put("day", data.daily.lastDay)
                put("streak", data.daily.streak)
                put("best", data.daily.bestStreak)
                put("wins", data.daily.wins)
            }
            putJsonObject("settings") {
                put("music", data.settings.music)
                put("sfx", data.settings.sfx)
                put("haptics", data.settings.haptics)
                put("night", data.settings.night)
            }
            data.current?.let { c ->
                putJsonObject("current") {
                    when (val s = c.source) {
                        is PuzzleSource.Campaign -> {
                            put("kind", "c")
                            put("id", s.number)
                        }
                        is PuzzleSource.Daily -> {
                            put("kind", "d")
                            put("id", s.day)
                        }
                    }
                    putJsonArray("moves") {
                        c.moves.forEach { m ->
                            addJsonArray {
                                when (m) {
                                    is Move.Shift -> listOf(SHIFT.toInt(), m.rope, m.end, m.to)
                                    is Move.Turn -> listOf(TURN.toInt(), m.capstan, m.steps)
                                }.forEach { add(it) }
                            }
                        }
                    }
                }
            }
            put("freed", data.ropesFreed)
            put("writes", data.writes)
        }.toString()
}
