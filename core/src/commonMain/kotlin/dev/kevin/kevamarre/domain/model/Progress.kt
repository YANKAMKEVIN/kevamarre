package dev.kevin.kevamarre.domain.model

/** D'où vient le casse-tête en cours. */
sealed interface PuzzleSource {
    /** Niveau de la campagne (numéro à partir de 1). */
    data class Campaign(
        val number: Int,
    ) : PuzzleSource

    /** Quai du jour (jour compté depuis le 1er janvier 1970, heure locale). */
    data class Daily(
        val day: Long,
    ) : PuzzleSource
}

data class GameSettings(
    val music: Double = 0.5,
    val sfx: Double = 0.8,
    val haptics: Boolean = true,
    /** Quai de nuit (mode sombre), en un toucher depuis le jeu. */
    val night: Boolean = false,
)

/** Meilleur résultat sur un niveau. */
data class LevelRecord(
    val stars: Int = 0,
    val best: Int = 0,
)

/** Suivi du quai du jour. */
data class DailyState(
    /** Dernier jour gagné (-1 : jamais). */
    val lastDay: Long = -1,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val wins: Int = 0,
)

/** Partie en cours, enregistrée comme la liste de ses gestes (rejouée à la reprise). */
data class SavedPuzzle(
    val source: PuzzleSource,
    val moves: List<Move>,
)

/** Toute la progression du joueur. */
data class Progress(
    val levels: Map<Int, LevelRecord> = emptyMap(),
    val hints: Int = START_HINTS,
    /** Coffres déjà ouverts (un tous les dix niveaux réussis). */
    val chests: Int = 0,
    val daily: DailyState = DailyState(),
    val settings: GameSettings = GameSettings(),
    val current: SavedPuzzle? = null,
    /** Cordages libérés depuis le début. */
    val ropesFreed: Long = 0,
    /** Nombre d'écritures : sert à vérifier qu'une sauvegarde plus ancienne n'écrase pas une plus récente. */
    val writes: Long = 0,
) {
    companion object {
        const val START_HINTS = 3
        const val MAX_HINTS = 99
    }
}
