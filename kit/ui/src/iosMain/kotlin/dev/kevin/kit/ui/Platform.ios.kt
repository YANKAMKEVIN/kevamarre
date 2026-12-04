package dev.kevin.kit.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import platform.UIKit.UIApplication

/** Sur iOS, il n'y a pas de bouton retour : le glisser depuis le bord ([edgeSwipeBack]) en tient lieu. */
@Composable
actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) = Unit

@Composable
actual fun KeepScreenOn() {
    DisposableEffect(Unit) {
        AwakeUsers.count++
        UIApplication.sharedApplication.idleTimerDisabled = true
        onDispose { if (--AwakeUsers.count == 0) UIApplication.sharedApplication.idleTimerDisabled = false }
    }
}

/** Écrans affichés qui gardent l'écran allumé (le niveau suivant arrive avant que le précédent parte). */
private object AwakeUsers {
    var count = 0
}

/** La barre d'état et l'indicateur d'accueil sont réglés par la coquille SwiftUI (iosApp). */
@Composable
actual fun ImmersiveMode() = Unit
