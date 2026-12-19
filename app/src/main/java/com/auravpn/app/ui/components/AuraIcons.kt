package com.auravpn.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Line icons taken from docs/design-b.html (24×24, round stroke). */
object AuraIcons {
    private fun circle(cx: Float, cy: Float, r: Float) =
        "M${cx - r},${cy} a$r,$r 0 1,0 ${2 * r},0 a$r,$r 0 1,0 ${-2 * r},0"

    private fun stroke(name: String, width: Float, vararg paths: String) =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            paths.forEach {
                addPath(addPathNodes(it), fill = null, stroke = SolidColor(Color.White), strokeLineWidth = width,
                    strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }
        }.build()

    val Home = stroke("home", 1.9f, "M3 11l9-7 9 7v9a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z")
    val Globe = stroke("globe", 1.9f, circle(12f, 12f, 9f), "M3 12h18M12 3c3 3.5 3 14.5 0 18M12 3c-3 3.5-3 14.5 0 18")
    val Settings = stroke("settings", 1.9f, circle(12f, 12f, 3f),
        "M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-2.9 1.2V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-2.9-1.2l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1A1.7 1.7 0 0 0 3 14H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.2-2.9l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1A1.7 1.7 0 0 0 10 3V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 2.9 1.2l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1A1.7 1.7 0 0 0 21 10h.1a2 2 0 1 1 0 4z")
    val Power = stroke("power", 2.2f, "M12 3v8", "M6.3 6.3a8 8 0 1 0 11.4 0")
    val Search = stroke("search", 2f, circle(11f, 11f, 7f), "M20 20l-3.5-3.5")
    val Refresh = stroke("refresh", 2f, "M20 11a8 8 0 1 0-2.3 5.7", "M20 4v7h-7")
    val ExpandMore = stroke("expand", 2.2f, "M7 10l5 5 5-5")
    /** Points right: "back" in a right-to-left layout. */
    val Back = stroke("back", 2.2f, "M10 6l6 6-6 6")
    /** Points left: "open" in a right-to-left layout. */
    val Forward = stroke("forward", 2.2f, "M14 6l-6 6 6 6")
    val Heart = stroke("heart", 1.8f, "M12 20s-7-4.4-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.6-7 10-7 10z")
    val HeartFilled = ImageVector.Builder("heartFilled", 24.dp, 24.dp, 24f, 24f)
        .addPath(addPathNodes("M12 20s-7-4.4-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.6-7 10-7 10z"), fill = SolidColor(Color.White))
        .build()
}
