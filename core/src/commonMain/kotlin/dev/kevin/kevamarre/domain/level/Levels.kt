package dev.kevin.kevamarre.domain.level

import dev.kevin.kevamarre.domain.model.Level

/** Les quatre quais de la campagne : chacun apporte une idée nouvelle. */
enum class World {
    /** Les bases : croisements, cordage du dessus d'abord. */
    PORT,

    /** Des bouts rouillés, impossibles à déplacer. */
    RUST,

    /** Des cabestans : des bittes qui tournent ensemble. */
    CAPSTAN,

    /** Des bittes enchaînées, à ouvrir en libérant le bon cordage. */
    CHAIN,
}

/** La campagne : 80 niveaux, tous résolus par le solveur (le « par » de chacun est son minimum de gestes). */
object Levels {
    const val PER_WORLD = 20
    val COUNT: Int get() = LevelData.ALL.size

    private val cache = HashMap<Int, Level>()

    fun exists(number: Int): Boolean = number in 1..COUNT

    /** Niveau numéro [number] (à partir de 1). */
    fun get(number: Int): Level {
        require(exists(number)) { "Niveau inconnu : $number" }
        return cache.getOrPut(number) { LevelCodec.decode(LevelData.ALL[number - 1]) }
    }

    fun world(number: Int): World = World.entries[((number - 1) / PER_WORLD).coerceIn(0, World.entries.size - 1)]

    /** Premier niveau du quai. */
    fun first(world: World): Int = world.ordinal * PER_WORLD + 1

    fun numbers(world: World): IntRange = first(world)..minOf(COUNT, first(world) + PER_WORLD - 1)
}
