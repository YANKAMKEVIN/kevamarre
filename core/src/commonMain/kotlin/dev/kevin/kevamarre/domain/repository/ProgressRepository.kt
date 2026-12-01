package dev.kevin.kevamarre.domain.repository

import dev.kevin.kevamarre.domain.model.Progress
import kotlinx.coroutines.flow.StateFlow

/** Progression du joueur, chargée au démarrage et écrite à chaque changement. */
interface ProgressRepository {
    val progress: StateFlow<Progress>

    /** Remplace la progression et l'écrit durablement ; renvoie faux si l'écriture a échoué. */
    fun update(transform: (Progress) -> Progress): Boolean

    /** Efface toute la progression. */
    fun reset()
}

/** Date du jour, en jours depuis le 1er janvier 1970 à l'heure locale. */
fun interface DayClock {
    fun today(): Long
}
