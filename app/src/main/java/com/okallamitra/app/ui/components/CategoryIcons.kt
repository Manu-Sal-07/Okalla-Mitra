package com.okallamitra.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** A picture for each kind of farm work, so the job can be recognised without reading. */
fun categoryIcon(category: String): ImageVector = when (category) {
    "All" -> Icons.Rounded.GridView
    "Transplanting" -> Seedling
    "Harvesting" -> Sickle
    "Weeding" -> Hoe
    "Spraying" -> Sprayer
    else -> Basket
}

private fun icon(name: String, fill: String = "", stroke: String = "", heavy: String = ""): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        val ink = SolidColor(Color.Black)
        if (fill.isNotEmpty()) addPath(addPathNodes(fill), fill = ink)
        if (stroke.isNotEmpty()) addPath(
            addPathNodes(stroke), stroke = ink, strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round
        )
        if (heavy.isNotEmpty()) addPath(addPathNodes(heavy), stroke = ink, strokeLineWidth = 3f, strokeLineCap = StrokeCap.Round)
    }.build()

private val Seedling = icon(
    "Seedling",
    fill = "M12 11.5C12 7.8 9 5.7 4.8 5.7C4.8 9.5 7.6 11.5 12 11.5Z M12 9.2C12 5.6 14.8 3 19.4 3C19.4 7 16.6 9.2 12 9.2Z",
    stroke = "M12 15.5V9 M3 18C4.5 16.5 6 16.5 7.5 18S10.5 19.5 12 18S15 16.5 16.5 18S19.5 19.5 21 18 M7.5 21.6C9 20.6 10.5 20.6 12 21.6S15 22.4 16.5 21.6"
)
private val Sickle = icon(
    "Sickle",
    fill = "M7.6 15.2C2.6 9.4 7 2.2 13.6 2.4C19.8 2.6 22.8 8.6 20 14.2C19.4 9 15 6.2 11.4 7.8C8.6 9 8 11.8 9.8 13.6Z",
    heavy = "M7.4 16L4.2 20.8"
)
private val Hoe = icon(
    "Hoe",
    fill = "M12.2 4.6L15.4 2.2L21.6 6.8C21.8 9.2 21 11.6 19.4 13.4C18 10 15.6 7 12.2 4.6Z",
    stroke = "M15.6 5.6L4.6 20.6 M10.5 21H20.5"
)
private val Sprayer = icon(
    "Sprayer",
    fill = "M4 9.5C4 8.7 4.7 8 5.5 8H10.5C11.3 8 12 8.7 12 9.5V20C12 21 11.2 21.8 10.2 21.8H5.8C4.8 21.8 4 21 4 20Z",
    stroke = "M8 7.5V4.5H14 M17 4.5H17.01 M20.4 2.6H20.41 M20.8 5.6H20.81 M17.4 8.2H17.41 M20.6 9.4H20.61"
)
private val Basket = icon(
    "Basket",
    fill = "M3.6 11H20.4L18.6 19.6C18.4 20.4 17.7 21 16.9 21H7.1C6.3 21 5.6 20.4 5.4 19.6Z",
    stroke = "M6.5 10.5C7.2 1.8 16.8 1.8 17.5 10.5"
)
