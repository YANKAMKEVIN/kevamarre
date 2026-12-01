package dev.kevin.kevamarre

import dev.kevin.kevamarre.domain.level.LevelCodec
import dev.kevin.kevamarre.domain.model.Board
import dev.kevin.kevamarre.domain.model.Level
import dev.kevin.kevamarre.domain.rules.Rules

/** Petits quais écrits à la main pour les tests. */
object Fixtures {
    /** Deux cordages en croix, une bitte libre en bas : tirer le bout 0 du cordage 1 vers la bitte 4 libère tout. */
    val cross: Level = LevelCodec.decode("22,30 78,30 22,90 78,90 50,106|0-3 1-2|||01|1")

    /** La même croix, mais le bout 0 du cordage 1 est rouillé. */
    val rusty: Level = LevelCodec.decode("22,30 78,30 22,90 78,90 50,106|0-3 1!-2|||01|2")

    /** La croix, avec la bitte 4 enchaînée au cordage 0 et une bitte libre (5) à gauche. */
    val chained: Level = LevelCodec.decode("22,30 78,30 22,90 78,90 50,106 8,60|0-3 1-2||4>0|01|1")

    /** Deux cordages croisés dont un bout chacun est sur un cabestan (bittes 3, 4, 5) : un cran les démêle. */
    val capstan: Level = LevelCodec.decode("20,20 80,20 50,60 40,95 60,95 50,112|0-4 1-3|3.4.5||01|1")

    /** Trois cordages : 2 croise 0 et 1, qui ne se croisent pas. */
    val three: Level = LevelCodec.decode("10,20 90,20 10,60 90,60 50,10 50,110 10,100 90,100|0-1 2-3 4-5|||012|1")

    fun board(level: Level): Board = Rules.start(level)
}
