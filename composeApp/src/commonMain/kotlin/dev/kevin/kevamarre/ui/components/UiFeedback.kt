package dev.kevin.kevamarre.ui.components

import androidx.compose.runtime.staticCompositionLocalOf

/** Son et vibration d'interface, joués par tous les boutons. */
val LocalUiFeedback = staticCompositionLocalOf<() -> Unit> { {} }

/** Mode rapide (parcours automatisés) : aucune animation décorative. */
val LocalFast = staticCompositionLocalOf { false }
