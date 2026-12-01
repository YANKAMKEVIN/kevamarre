package dev.kevin.kevamarre.presentation.feedback

import dev.kevin.kevamarre.domain.model.GameSettings
import dev.kevin.kit.ui.Haptics
import dev.kevin.kit.ui.SoundPlayer

/** Noms des sons de la banque (synthétisés par `outils/sons.py`). */
object Sounds {
    const val MUSIC = "musique"
    const val UI = "interface"
    const val GRAB = "prise"
    const val MOOR = "amarrage"
    const val REFUSE = "refus"
    const val TURN = "cabestan"
    const val CHAIN = "chaine"
    const val VICTORY = "victoire"
    const val CHEST = "coffre"
    const val FREE_VARIANTS = 5

    fun free(i: Int) = "libere_$i"

    fun star(i: Int) = "etoile_$i"

    val ALL: List<String> =
        listOf(MUSIC, UI, GRAB, MOOR, REFUSE, TURN, CHAIN, VICTORY, CHEST) + (0 until FREE_VARIANTS).map(::free) + (0..2).map(::star)
}

/** Sons et vibrations du jeu, selon les réglages du joueur. */
class GameFeedback(
    private val sounds: SoundPlayer,
    private val haptics: Haptics,
    private val settings: () -> GameSettings,
) {
    private val sfx: Float get() = settings().sfx.toFloat()
    private val hapticsOn: Boolean get() = settings().haptics

    fun ui() {
        sounds.play(Sounds.UI, sfx)
        if (hapticsOn) haptics.tick()
    }

    /** Le doigt saisit un bout de cordage. */
    fun grab() {
        sounds.play(Sounds.GRAB, sfx)
        if (hapticsOn) haptics.tick()
    }

    /** Le bout s'amarre à une bitte. */
    fun moor() {
        sounds.play(Sounds.MOOR, sfx)
        if (hapticsOn) haptics.click()
    }

    /** Un geste qui ne prend pas : son mat et vibration sourde, jamais de silence. */
    fun refuse() {
        sounds.play(Sounds.REFUSE, sfx)
        if (hapticsOn) haptics.thud(REFUSE_STRENGTH)
    }

    fun turn() {
        sounds.play(Sounds.TURN, sfx)
        if (hapticsOn) haptics.click()
    }

    fun chain() {
        sounds.play(Sounds.CHAIN, sfx)
        if (hapticsOn) haptics.click()
    }

    /** Un cordage se libère : la note monte d'un cran à chaque cordage de la partie. */
    fun free(index: Int) {
        sounds.play(Sounds.free(index.coerceIn(0, Sounds.FREE_VARIANTS - 1)), sfx)
        if (hapticsOn) haptics.thud(FREE_STRENGTH)
    }

    fun victory() {
        sounds.play(Sounds.VICTORY, sfx)
        if (hapticsOn) haptics.success()
    }

    fun star(i: Int) {
        sounds.play(Sounds.star(i.coerceIn(0, 2)), sfx)
        if (hapticsOn) haptics.click()
    }

    fun chest() {
        sounds.play(Sounds.CHEST, sfx)
        if (hapticsOn) haptics.success()
    }

    /** Musique d'ambiance (coupée si le volume est nul). */
    fun music() {
        val v = settings().music.toFloat()
        if (v <= 0f) sounds.stopLoop() else sounds.loop(Sounds.MUSIC, v)
    }

    fun suspend(background: Boolean) = sounds.suspendAll(background)

    private companion object {
        const val REFUSE_STRENGTH = 0.3f
        const val FREE_STRENGTH = 0.7f
    }
}
