package dev.kevin.kevamarre.domain.level

import dev.kevin.kevamarre.domain.model.Capstan
import dev.kevin.kevamarre.domain.model.Level
import dev.kevin.kevamarre.domain.model.Point
import dev.kevin.kevamarre.domain.model.RopeSpec

/**
 * Écriture compacte d'un niveau sur une ligne : `bittes|cordages|cabestans|chaînes|pile|par`.
 * Exemple : `20,30 80,30 50,90|0-1 2!-0||2>0|01|3` (un `!` marque un bout rouillé, `2>0` : la bitte 2 est
 * enchaînée jusqu'à la libération du cordage 0).
 */
object LevelCodec {
    fun encode(level: Level): String {
        val bollards = level.bollards.joinToString(" ") { "${num(it.x)},${num(it.y)}" }
        val ropes = level.ropes.joinToString(" ") { rope(it) }
        val capstans = level.capstans.joinToString(" ") { it.slots.joinToString(".") }
        val chains = level.chains.entries.joinToString(" ") { "${it.key}>${it.value}" }
        return "$bollards|$ropes|$capstans|$chains|${level.stack.joinToString("")}|${level.par}"
    }

    fun decode(text: String): Level {
        val parts = text.split('|')
        require(parts.size == 6) { "Niveau mal formé : $text" }
        val bollards =
            words(parts[0]).map {
                val (x, y) = it.split(',')
                Point(x.toDouble(), y.toDouble())
            }
        val ropes =
            words(parts[1]).map {
                val (a, b) = it.split('-')
                RopeSpec(a.trimEnd('!').toInt(), b.trimEnd('!').toInt(), a.endsWith('!'), b.endsWith('!'))
            }
        val capstans = words(parts[2]).map { c -> Capstan(c.split('.').map { it.toInt() }) }
        val chains =
            words(parts[3]).associate {
                val (bollard, rope) = it.split('>')
                bollard.toInt() to rope.toInt()
            }
        return Level(bollards, ropes, capstans, chains, parts[4].map { it.digitToInt() }, parts[5].toInt())
    }

    private fun rope(r: RopeSpec): String = "${r.a}${if (r.lockedA) "!" else ""}-${r.b}${if (r.lockedB) "!" else ""}"

    private fun words(s: String) = s.split(' ').filter { it.isNotEmpty() }

    private fun num(v: Double): String = if (v == v.toLong().toDouble()) v.toLong().toString() else v.toString()
}
