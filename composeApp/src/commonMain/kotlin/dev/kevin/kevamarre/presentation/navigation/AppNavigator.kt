package dev.kevin.kevamarre.presentation.navigation

import dev.kevin.kit.navigation.BackStack
import kotlinx.coroutines.flow.StateFlow

/**
 * Navigation du jeu, en Kotlin pur. En partie, le retour ouvre la pause (géré par l'écran de jeu) ;
 * ailleurs, il revient à l'écran précédent ; à l'accueil, il laisse le système fermer l'appli.
 * [first] : écrans ouverts dès le lancement par-dessus l'accueil (le niveau 1 au tout premier lancement).
 */
class AppNavigator(
    first: List<Route> = emptyList(),
) {
    private var nextId = 0L
    private val stack = BackStack(entry(Route.Home))

    init {
        first.forEach(::open)
    }

    val entries: StateFlow<List<Entry>> = stack.stack

    val current: Route get() = stack.current.route

    val lastWasPop: Boolean get() = stack.lastWasPop

    val canGoBack: Boolean get() = stack.canPop

    fun open(route: Route) = stack.push(entry(route))

    /** Remplace l'écran courant (le niveau suivant remplace le précédent). */
    fun replace(route: Route) = stack.replaceTop(entry(route))

    /** Revient à l'accueil, puis ouvre éventuellement des écrans. */
    fun home(vararg then: Route) = stack.resetTo(*then.map(::entry).toTypedArray())

    fun back(): Boolean = stack.pop()

    private fun entry(route: Route) = Entry(nextId++, route)
}
