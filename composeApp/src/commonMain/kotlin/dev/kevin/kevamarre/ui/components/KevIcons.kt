package dev.kevin.kevamarre.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Icônes vectorielles au trait épais et rond, sans dépendance (teintées à l'affichage). */
object KevIcons {
    val Pause: ImageVector by lazy { stroke("pause", "M9 5v14M15 5v14") }
    val Play: ImageVector by lazy { fill("play", "M8 5.2v13.6a1 1 0 0 0 1.5 .9l11-6.8a1 1 0 0 0 0 -1.8l-11-6.8a1 1 0 0 0 -1.5 .9z") }
    val Undo: ImageVector by lazy { stroke("undo", "M9 14L4 9l5-5", "M4 9h10a6 6 0 0 1 0 12h-3") }
    val Restart: ImageVector by lazy { stroke("restart", "M20 12a8 8 0 1 1 -2.6 -5.9", "M20 4v5h-5") }
    val Hint: ImageVector by lazy {
        stroke("hint", "M9 18h6M10 21h4", "M12 3a6 6 0 0 0 -3.5 10.9c.6.5 1 1.2 1 2.1h5c0-.9.4-1.6 1-2.1A6 6 0 0 0 12 3z")
    }
    val Back: ImageVector by lazy { stroke("back", "M15 18l-6-6 6-6") }
    val Lock: ImageVector by lazy {
        stroke("lock", "M7 11h10a2 2 0 0 1 2 2v6a2 2 0 0 1 -2 2H7a2 2 0 0 1 -2 -2v-6a2 2 0 0 1 2 -2z", "M8 11V7a4 4 0 0 1 8 0v4")
    }
    val Moon: ImageVector by lazy { stroke("moon", "M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5z") }
    val Sun: ImageVector by lazy {
        stroke(
            "sun",
            "M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0 -8z",
            "M12 2v2M12 20v2M2 12h2M20 12h2M5 5l1.4 1.4M17.6 17.6L19 19M5 19l1.4-1.4M17.6 6.4L19 5",
        )
    }
    val Gear: ImageVector by lazy {
        stroke(
            "gear",
            "M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0 -6z",
            "M19 12a7 7 0 0 0 -.1 -1.3l2-1.5-2-3.4-2.3.9a7 7 0 0 0 -2.3 -1.3L14 3h-4l-.3 2.4" +
                "a7 7 0 0 0 -2.3 1.3l-2.3-.9-2 3.4 2 1.5A7 7 0 0 0 5 12c0 .4 0 .9.1 1.3l-2 1.5 2 3.4 2.3-.9" +
                "a7 7 0 0 0 2.3 1.3L10 21h4l.3-2.4a7 7 0 0 0 2.3 -1.3l2.3.9 2-3.4-2-1.5c.1-.4.1-.9.1-1.3z",
        )
    }
    val Home: ImageVector by lazy { stroke("home", "M4 11l8-7 8 7", "M6 10v9h12v-9", "M10 19v-5h4v5") }
    val Grid: ImageVector by lazy { stroke("grid", "M5 5h5v5H5zM14 5h5v5h-5zM5 14h5v5H5zM14 14h5v5h-5z") }
    val Flag: ImageVector by lazy { stroke("flag", "M6 21V4", "M6 5h11l-2.5 4L17 13H6") }
    val Calendar: ImageVector by lazy { stroke("calendar", "M5 6h14v14H5z", "M5 10h14M9 3v4M15 3v4") }
    val Check: ImageVector by lazy { stroke("check", "M5 12.5l4.5 4.5L19 7.5") }
    val Flame: ImageVector by lazy {
        fill(
            "flame",
            "M12 2.5c.6 3.2-1 4.6-2.6 6.6C7.9 11 7 12.700 7 14.6 7 18 9.200 21 12 21s5-3 5-6.400" +
                "c0-2.200-1-3.800-2-5.100-.4 1.300-1 2-1.900 2.500.5-3.600-.5-7.200-1.100-9.500z",
        )
    }
    val Star: ImageVector by lazy { fill("star", STAR) }

    /** Toutes les icônes (pour les tests). */
    internal val all: List<ImageVector>
        get() = listOf(Pause, Play, Undo, Restart, Hint, Back, Lock, Moon, Sun, Gear, Home, Grid, Flag, Calendar, Check, Flame, Star)

    const val STAR = "M12 2.5l2.9 6.1 6.6.8-4.900 4.600 1.300 6.600L12 17.300l-5.900 3.300 1.300-6.600-4.900-4.600 6.600-.8z"

    /** Tracés de chaque icône (vérifiés par les tests : arcs écrits sans drapeaux collés). */
    internal val sources = LinkedHashMap<String, List<String>>()

    private fun fill(
        name: String,
        path: String,
    ): ImageVector =
        ImageVector
            .Builder(name, 24.dp, 24.dp, 24f, 24f)
            .also { sources[name] = listOf(path) }
            .addPath(pathData = addPathNodes(path), fill = SolidColor(Color.White))
            .build()

    private fun stroke(
        name: String,
        vararg paths: String,
    ): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        sources[name] = paths.toList()
        paths.forEach {
            b.addPath(
                pathData = addPathNodes(it),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return b.build()
    }
}
