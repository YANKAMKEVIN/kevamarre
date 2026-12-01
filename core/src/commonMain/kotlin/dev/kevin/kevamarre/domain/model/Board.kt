package dev.kevin.kevamarre.domain.model

/** Un geste du joueur. */
sealed interface Move {
    /** Tirer le bout [end] (0 ou 1) du cordage [rope] jusqu'à la bitte [to]. */
    data class Shift(
        val rope: Int,
        val end: Int,
        val to: Int,
    ) : Move

    /** Tourner le cabestan de [steps] crans dans le sens des aiguilles d'une montre. */
    data class Turn(
        val capstan: Int,
        val steps: Int,
    ) : Move
}

/**
 * L'état du quai : pour chaque cordage, la bitte de ses deux bouts (`ends[2r]`, `ends[2r+1]`),
 * ou [FREED] quand le cordage est libéré ; et l'empilement des cordages restants, du dessous vers le dessus.
 */
data class Board(
    val level: Level,
    val ends: List<Int>,
    val stack: List<Int>,
) {
    /** Hauteur du cordage dans la pile (0 = tout en dessous), ou -1 s'il est libéré. */
    fun height(rope: Int): Int = stack.indexOf(rope)

    fun end(
        rope: Int,
        end: Int,
    ): Int = ends[rope * 2 + end]

    fun isFreed(rope: Int): Boolean = ends[rope * 2] == FREED

    val remaining: Int get() = (0 until level.ropeCount).count { !isFreed(it) }

    val isSolved: Boolean get() = ends.all { it == FREED }

    /** Cordage et bout amarrés à cette bitte, ou null si elle est libre. */
    fun endAt(bollard: Int): Pair<Int, Int>? {
        val i = ends.indexOf(bollard)
        return if (i < 0) null else (i / 2) to (i % 2)
    }

    companion object {
        const val FREED = -1
    }
}

/** Effet d'un geste : le nouvel état et les cordages libérés, vague après vague. */
data class MoveResult(
    val board: Board,
    val waves: List<List<Int>>,
) {
    val freed: List<Int> get() = waves.flatten()
}
