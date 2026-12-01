package dev.kevin.kevamarre.presentation

import dev.kevin.kevamarre.domain.model.Progress
import dev.kevin.kevamarre.domain.repository.ProgressRepository
import dev.kevin.kevamarre.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevamarre.presentation.feedback.GameFeedback
import dev.kevin.kit.ui.Haptics
import dev.kevin.kit.ui.SoundPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

class FakeProgressRepository(
    initial: Progress = Progress(),
) : ProgressRepository {
    private val state = MutableStateFlow(initial)
    var resets = 0

    override val progress: StateFlow<Progress> = state

    override fun update(transform: (Progress) -> Progress): Boolean {
        state.update(transform)
        return true
    }

    override fun reset() {
        resets++
        state.value = Progress()
    }
}

class RecordingSounds : SoundPlayer {
    val played = mutableListOf<String>()
    val volumes = mutableListOf<Float>()
    val loaded = mutableMapOf<String, ByteArray>()
    var looping: Pair<String, Float>? = null
    var suspended = false

    override suspend fun load(sounds: Map<String, ByteArray>) {
        loaded += sounds
    }

    override fun play(
        name: String,
        volume: Float,
    ) {
        played += name
        volumes += volume
    }

    override fun loop(
        name: String,
        volume: Float,
    ) {
        looping = name to volume
    }

    override fun stopLoop() {
        looping = null
    }

    override fun suspendAll(suspended: Boolean) {
        this.suspended = suspended
    }
}

class RecordingHaptics : Haptics {
    val calls = mutableListOf<String>()

    override fun tick() {
        calls += "tick"
    }

    override fun click() {
        calls += "click"
    }

    override fun thud(strength: Float) {
        calls += "thud"
    }

    override fun success() {
        calls += "success"
    }

    override fun failure() {
        calls += "failure"
    }
}

fun feedbackFor(
    repo: ProgressRepository,
    sounds: RecordingSounds = RecordingSounds(),
    haptics: RecordingHaptics = RecordingHaptics(),
): GameFeedback {
    val observe = ObserveProgressUseCase(repo)
    return GameFeedback(sounds, haptics) { observe().value.settings }
}

/**
 * Exécute un test avec un fil principal de test (les ViewModels lancent leurs tâches sur Dispatchers.Main).
 * L'horloge reçue fait avancer le temps des attentes (célébration, rappel de l'indice).
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun withMain(block: (TestCoroutineScheduler) -> Unit) {
    val scheduler = TestCoroutineScheduler()
    Dispatchers.setMain(UnconfinedTestDispatcher(scheduler))
    try {
        block(scheduler)
    } finally {
        Dispatchers.resetMain()
    }
}

/** Avance l'horloge de test de [ms] millisecondes et exécute ce qui est arrivé à échéance. */
@OptIn(ExperimentalCoroutinesApi::class)
fun TestCoroutineScheduler.pass(ms: Long) {
    advanceTimeBy(ms)
    runCurrent()
}
