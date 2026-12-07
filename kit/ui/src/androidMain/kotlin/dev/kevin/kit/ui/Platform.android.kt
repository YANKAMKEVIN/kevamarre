package dev.kevin.kit.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

@Composable
actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    BackHandler(enabled = enabled, onBack = onBack)
}

@Composable
actual fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        AwakeUsers.count++
        view.keepScreenOn = true
        onDispose { if (--AwakeUsers.count == 0) view.keepScreenOn = false }
    }
}

@Composable
actual fun ImmersiveMode() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        ImmersiveUsers.count++
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            // Pendant une transition, l'écran suivant demande déjà le plein écran : ne le rendre qu'au dernier.
            if (--ImmersiveUsers.count == 0) controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

/** Écrans affichés qui gardent l'écran allumé (même raison que le plein écran). */
private object AwakeUsers {
    var count = 0
}

/** Écrans affichés qui demandent le plein écran (le niveau suivant remplace le précédent en fondu). */
private object ImmersiveUsers {
    var count = 0
}

private fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}
