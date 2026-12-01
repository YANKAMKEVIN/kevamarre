package dev.kevin.kevamarre.domain.model

/** Un cordage au départ : ses deux bouts, chacun sur une bitte ; un bout rouillé ne se déplace pas. */
data class RopeSpec(
    val a: Int,
    val b: Int,
    val lockedA: Boolean = false,
    val lockedB: Boolean = false,
) {
    fun end(i: Int): Int = if (i == 0) a else b

    fun locked(i: Int): Boolean = if (i == 0) lockedA else lockedB
}

/** Un cabestan : plateau tournant qui porte plusieurs bittes, dans le sens des aiguilles d'une montre. */
data class Capstan(
    val slots: List<Int>,
) {
    fun center(bollards: List<Point>): Point =
        Point(
            slots.sumOf { bollards[it].x } / slots.size,
            slots.sumOf { bollards[it].y } / slots.size,
        )
}

/**
 * Un niveau : des bittes d'amarrage, des cordages emmêlés, parfois des cabestans (bittes tournantes)
 * et des bittes enchaînées (fermées tant qu'un cordage donné n'est pas libéré).
 */
data class Level(
    val bollards: List<Point>,
    val ropes: List<RopeSpec>,
    val capstans: List<Capstan> = emptyList(),
    /** Bitte enchaînée -> cordage dont la libération fait tomber la chaîne. */
    val chains: Map<Int, Int> = emptyMap(),
    /** Empilement de départ, du dessous vers le dessus (vide = dans l'ordre des cordages). */
    val stack: List<Int> = emptyList(),
    /** Nombre de gestes de la meilleure solution (calculé par le solveur). */
    val par: Int = 0,
) {
    val bollardCount: Int get() = bollards.size

    val ropeCount: Int get() = ropes.size

    private val crossTable: BooleanArray by lazy { buildCrossTable() }

    /** Vrai si un cordage tendu entre a et b croise un cordage tendu entre c et d. */
    fun cross(
        a: Int,
        b: Int,
        c: Int,
        d: Int,
    ): Boolean {
        val n = bollards.size
        return crossTable[((a * n + b) * n + c) * n + d]
    }

    fun capstanOf(bollard: Int): Int = capstans.indexOfFirst { bollard in it.slots }

    private fun buildCrossTable(): BooleanArray {
        val n = bollards.size
        val table = BooleanArray(n * n * n * n)
        for (a in 0 until n) for (b in 0 until n) if (a != b) fillCrossRow(table, a, b)
        return table
    }

    /** Remplit, pour le cordage tendu entre a et b, les croisements avec tous les autres couples de bittes. */
    private fun fillCrossRow(
        table: BooleanArray,
        a: Int,
        b: Int,
    ) {
        val n = bollards.size
        for (c in 0 until n) {
            for (d in 0 until n) {
                val distinct = c != d && c != a && c != b && d != a && d != b
                if (distinct) {
                    table[((a * n + b) * n + c) * n + d] =
                        Geometry.segmentsCross(bollards[a], bollards[b], bollards[c], bollards[d])
                }
            }
        }
    }

    companion object {
        const val MAX_BOLLARDS = 15
        const val MAX_ROPES = 7
    }
}
