package dev.kevin.kevamarre.domain.usecase

import dev.kevin.kevamarre.domain.level.Daily
import dev.kevin.kevamarre.domain.level.Levels
import dev.kevin.kevamarre.domain.model.GameSettings
import dev.kevin.kevamarre.domain.model.Level
import dev.kevin.kevamarre.domain.model.Move
import dev.kevin.kevamarre.domain.model.Progress
import dev.kevin.kevamarre.domain.model.PuzzleSource
import dev.kevin.kevamarre.domain.progress.Progression
import dev.kevin.kevamarre.domain.progress.WinSummary
import dev.kevin.kevamarre.domain.repository.ProgressRepository
import dev.kevin.kevamarre.domain.session.Session
import kotlinx.coroutines.flow.StateFlow

class ObserveProgressUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(): StateFlow<Progress> = repo.progress
}

/** Fabrique le niveau d'une source (campagne : lu dans le catalogue ; quai du jour : généré, donc coûteux). */
class LoadLevelUseCase {
    operator fun invoke(source: PuzzleSource): Level? =
        when (source) {
            is PuzzleSource.Campaign -> if (Levels.exists(source.number)) Levels.get(source.number) else null
            is PuzzleSource.Daily -> Daily.level(source.day)
        }
}

/** Démarre une partie neuve sur cette source. */
class StartPuzzleUseCase(
    private val loadLevel: LoadLevelUseCase,
) {
    operator fun invoke(source: PuzzleSource): Session? = loadLevel(source)?.let { Session.start(source, it) }
}

/** Reprend la partie enregistrée si elle porte sur cette source ; une partie incohérente est oubliée. */
class ResumePuzzleUseCase(
    private val repo: ProgressRepository,
    private val loadLevel: LoadLevelUseCase,
) {
    operator fun invoke(source: PuzzleSource): Session? {
        val saved =
            repo.progress.value.current
                ?.takeIf { it.source == source } ?: return null
        val session = loadLevel(source)?.let { Session.replay(source, it, saved.moves) }
        if (session == null) repo.update { it.copy(current = null) }
        return session
    }
}

/** Garde la partie en cours pour la reprendre après fermeture ; l'oublie quand elle est finie ou vierge. */
class SaveCurrentPuzzleUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(session: Session?): Boolean {
        val saved = session?.takeIf { !it.isWon && it.moveCount > 0 }?.toSaved()
        if (repo.progress.value.current == saved) return true
        return repo.update { it.copy(current = saved) }
    }
}

/** Enregistre une victoire : étoiles, coffre, série du quai du jour. */
class RecordWinUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(session: Session): WinSummary {
        require(session.isWon) { "Partie non terminée" }
        var summary: WinSummary? = null
        repo.update { p ->
            val (next, s) = Progression.recordWin(p, session.source, session.level.par, session.moveCount, session.level.ropeCount)
            summary = s
            next
        }
        return checkNotNull(summary)
    }
}

/** Dépense un indice et donne le prochain geste d'une solution ; null s'il n'y a plus d'indice ou rien à conseiller. */
class UseHintUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(
        session: Session,
        free: Boolean = false,
    ): Move? {
        if (!free && repo.progress.value.hints <= 0) return null
        val move = session.hint() ?: return null
        if (!free) repo.update { it.copy(hints = (it.hints - 1).coerceAtLeast(0)) }
        return move
    }
}

class UpdateSettingsUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke(transform: (GameSettings) -> GameSettings): Boolean = repo.update { it.copy(settings = transform(it.settings)) }
}

class ResetProgressUseCase(
    private val repo: ProgressRepository,
) {
    operator fun invoke() = repo.reset()
}
