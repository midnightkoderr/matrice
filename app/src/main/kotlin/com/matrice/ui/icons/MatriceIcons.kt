package com.matrice.ui.icons

import androidx.compose.ui.graphics.Color as GraphicsColor
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Line icons on a 24 x 24 grid. */
object MatriceIcons {
    val Create by icon("M4 4h6v6h-6zM14 4h6v6h-6zM4 14h6v6h-6zM17 14v6M14 17h6")
    val Scan by icon("M4 8v-4h4M16 4h4v4M20 16v4h-4M8 20h-4v-4M7 12h10")
    val History by icon("M4 12a8 8 0 1 0 2.5 -5.8M4 4v4h4M12 8v4l3 2")
    val Settings by icon("M4 7h9M17 7h3M15 5a2 2 0 1 0 0 4a2 2 0 1 0 0 -4zM4 17h3M11 17h9M9 15a2 2 0 1 0 0 4a2 2 0 1 0 0 -4z")
    val Chevron by icon("M9 6l6 6l-6 6")
    val Close by icon("M6 6l12 12M18 6l-12 12")

    val Barcode by icon("M4 5v14M7 5v14M11 5v14M13 5v14M17 5v14M20 5v14")

    val Add by icon("M12 5v14M5 12h14")

    val Data by icon("M4 20l1 -4l11 -11l3 3l-11 11zM14 7l3 3M13 20h7")
    val Template by icon("M4 4h16v5h-16zM4 13h7v7h-7zM15 13h5v7h-5z")
    val Color by icon("M12 3c4 5 6 7.5 6 11a6 6 0 0 1 -12 0c0 -3.5 2 -6 6 -11zM9 14a3 3 0 0 0 3 3")
    val Pixel by icon("M4 4h4v4h-4zM12 4h4v4h-4zM8 12h4v4h-4zM16 12h4v4h-4zM4 18h4M12 20h4")
    val Eye by icon("M4 4h16v16h-16zM9 9h6v6h-6z")
    val Pupil by icon("M12 8a4 4 0 1 0 0 8a4 4 0 1 0 0 -8zM12 3v1M12 20v1M3 12h1M20 12h1")
    val Frame by icon("M3 3h18v18h-18zM7 7h10v10h-10z")
    val Logo by icon("M4 5h16v14h-16zM4 16l5 -5l4 4l2 -2l5 4M15 9h0.01")
    val Correction by icon("M12 3l8 3v6c0 5 -4 8 -8 9c-4 -1 -8 -4 -8 -9v-6zM8 12l3 3l5 -6")

    val Link by icon("M10 14l4 -4M11 7l2 -2a4 4 0 0 1 6 6l-2 2M13 17l-2 2a4 4 0 0 1 -6 -6l2 -2")
    val Text by icon("M5 7v-2h14v2M12 5v14M9 19h6")
    val Wifi by icon("M3 9a13 13 0 0 1 18 0M6 13a8.5 8.5 0 0 1 12 0M9 16.5a4 4 0 0 1 6 0M12 20h0.01")
    val Email by icon("M3 6h18v12h-18zM3 7l9 7l9 -7")
    val Phone by icon("M7 3h10v18h-10zM11 18h2")
    val Sms by icon("M4 5h16v11h-9l-4 4v-4h-3zM8 9h8M8 12h5")
    val Contact by icon("M12 4a4 4 0 1 0 0 8a4 4 0 1 0 0 -8zM4 20c0 -7 16 -7 16 0")
    val Location by icon("M12 21c-5 -6 -7 -8.5 -7 -11a7 7 0 0 1 14 0c0 2.5 -2 5 -7 11zM12 8a2 2 0 1 0 0 4a2 2 0 1 0 0 -4z")
    val Event by icon("M4 6h16v14h-16zM4 10h16M8 3v4M16 3v4")
    val Otp by icon("M5 11h14v9h-14zM8 11v-3a4 4 0 0 1 8 0v3M12 15v2")

    val Moon by icon("M20 14a8 8 0 1 1 -10 -10a6.5 6.5 0 0 0 10 10z")
    val Sun by icon("M12 8a4 4 0 1 0 0 8a4 4 0 1 0 0 -8zM12 3v1M12 20v1M3 12h1M20 12h1M5.6 5.6l0.7 0.7M17.7 17.7l0.7 0.7M5.6 18.4l0.7 -0.7M17.7 6.3l0.7 -0.7")
    val Device by icon("M7 3h10v18h-10zM12 3v18M12 8h5M12 13h5")
    val Wallpaper by icon("M4 4h16v16h-16zM4 15l4 -4l4 4l3 -3l5 5M15 8h0.01")

    private fun icon(path: String) = lazy {
        ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addPath(
                pathData = addPathNodes(path),
                // Icon() replaces the color
                stroke = SolidColor(GraphicsColor.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
            .build()
    }
}
