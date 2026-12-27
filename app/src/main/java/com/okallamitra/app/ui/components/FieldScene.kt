package com.okallamitra.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.sin

/** Colours of the field at one time of day. [skyTop] is always dark enough for white text. */
data class SkyGrade(
    val skyTop: Color, val skyMid: Color, val horizon: Color,
    val sun: Color, val hillFar: Color, val hillNear: Color, val crop: Color, val cropLight: Color
)

private val Night = SkyGrade(
    Color(0xFF07182C), Color(0xFF123253), Color(0xFF2F5876),
    Color(0xFFF3F0DC), Color(0xFF17394B), Color(0xFF0E2C35), Color(0xFF0C3A2D), Color(0xFF14503B)
)
private val Dawn = SkyGrade(
    Color(0xFF1B4C73), Color(0xFF5E86A0), Color(0xFFFFCF8A),
    Color(0xFFFFE3A0), Color(0xFF55807F), Color(0xFF2F6655), Color(0xFF1E6B45), Color(0xFF6FA646)
)
private val Day = SkyGrade(
    Color(0xFF14628F), Color(0xFF3F92BB), Color(0xFFCBE9EA),
    Color(0xFFFFE27A), Color(0xFF5E9C95), Color(0xFF2F7F5C), Color(0xFF1F7A45), Color(0xFF7DB74A)
)
private val Dusk = SkyGrade(
    Color(0xFF2B2C5E), Color(0xFF8A4A6D), Color(0xFFFFAA5C),
    Color(0xFFFFC44D), Color(0xFF5B4A6B), Color(0xFF2F4A4A), Color(0xFF1C5439), Color(0xFF7A8F3C)
)

private val Stops = listOf(0f to Night, 4.5f to Night, 6.5f to Dawn, 9f to Day, 15.5f to Day, 18.2f to Dusk, 19.8f to Night, 24f to Night)

/** Blends between the grades, so the sky at 7:30 really is between dawn and day. */
fun skyGradeAt(hour: Float): SkyGrade {
    val h = hour.coerceIn(0f, 24f)
    val next = Stops.indexOfFirst { it.first >= h }.coerceAtLeast(1)
    val (fromHour, from) = Stops[next - 1]
    val (toHour, to) = Stops[next]
    val t = (h - fromHour) / (toHour - fromHour)
    return SkyGrade(
        lerp(from.skyTop, to.skyTop, t), lerp(from.skyMid, to.skyMid, t), lerp(from.horizon, to.horizon, t),
        lerp(from.sun, to.sun, t), lerp(from.hillFar, to.hillFar, t), lerp(from.hillNear, to.hillNear, t),
        lerp(from.crop, to.crop, t), lerp(from.cropLight, to.cropLight, t)
    )
}

fun currentHour(): Float = Calendar.getInstance().run { get(Calendar.HOUR_OF_DAY) + get(Calendar.MINUTE) / 60f }

/**
 * A flooded paddy field under the sky of [hour]: crop rows run to the horizon with water between them.
 * [horizon] is how far down the ground starts. [rise] (0..1) lifts the sun into place and [wind] (any phase) sways the crop; both are read while
 * drawing, so animating them never recomposes the screen.
 */
@Composable
fun FieldScene(
    modifier: Modifier = Modifier,
    hour: Float = remember { currentHour() },
    horizon: Float = 0.68f,
    rise: () -> Float = { 1f },
    wind: () -> Float = { 0f }
) {
    val grade = remember(hour) { skyGradeAt(hour) }
    val path = remember { Path() }
    Canvas(modifier.clipToBounds()) {
        val horizonY = size.height * horizon
        drawRect(
            Brush.verticalGradient(
                0f to grade.skyTop, 0.4f to grade.skyTop, 0.75f to grade.skyMid, 1f to grade.horizon, endY = horizonY
            ),
            size = Size(size.width, horizonY + 1f)
        )
        drawSun(grade, hour, horizonY, rise())
        drawHills(path, horizonY, grade.hillFar, height = size.height * 0.13f, waves = 1.3f, phase = 0.6f)
        drawHills(path, horizonY, grade.hillNear, height = size.height * 0.07f, waves = 2.1f, phase = 2.4f)
        drawPaddy(path, grade, horizonY, wind())
    }
}

/** End padding for text over a [FieldScene], so it never runs across the sun. */
val SunRoom = 88.dp

private fun DrawScope.drawSun(grade: SkyGrade, hour: Float, horizonY: Float, rise: Float) {
    val isNight = hour < 5.2f || hour > 19.2f
    // The sun stays in the right fifth; text over the scene keeps out of it with [SunRoom].
    val across = if (isNight) 0.75f else ((hour - 5.2f) / 14f).coerceIn(0f, 1f)
    val height = if (isNight) 0.45f else sin(across * PI).toFloat() * 0.26f + 0.16f
    val radius = size.width.coerceAtMost(size.height) * if (isNight) 0.06f else 0.1f
    val center = Offset(size.width * (0.82f + across * 0.08f), horizonY - horizonY * height * rise + radius * (1f - rise) * 2f)
    drawCircle(
        Brush.radialGradient(listOf(grade.sun.copy(alpha = 0.55f), grade.sun.copy(alpha = 0f)), center, radius * 4.5f),
        radius * 4.5f, center
    )
    drawCircle(grade.sun, radius, center)
}

private fun DrawScope.drawHills(path: Path, base: Float, color: Color, height: Float, waves: Float, phase: Float) {
    path.rewind()
    path.moveTo(0f, base + 1f)
    for (i in 0..32) {
        val x = i / 32f
        val y = (sin(x * waves * 2 * PI + phase) * 0.5 + 0.5).toFloat() * 0.75f + 0.25f
        path.lineTo(x * size.width, base - y * height)
    }
    path.lineTo(size.width, base + 1f)
    path.close()
    drawPath(path, color)
}

private fun DrawScope.drawPaddy(path: Path, grade: SkyGrade, horizonY: Float, wind: Float) {
    val depth = size.height - horizonY
    // Water between the rows mirrors the sky.
    drawRect(
        Brush.verticalGradient(listOf(grade.horizon, grade.skyMid), horizonY, size.height),
        Offset(0f, horizonY), Size(size.width, depth)
    )
    val rows = 11
    val vanishX = size.width * 0.58f
    val spread = size.width * 2.6f
    for (row in 0 until rows) {
        val at = (row - (rows - 1) / 2f) / rows
        val sway = sin(wind + row * 0.9f) * size.width * 0.012f
        val half = spread / rows * 0.31f
        val bottomX = vanishX + at * spread
        path.rewind()
        path.moveTo(vanishX + at * size.width * 0.5f, horizonY)
        path.lineTo(bottomX + half + sway, size.height)
        path.lineTo(bottomX - half + sway, size.height)
        path.close()
        drawPath(path, Brush.verticalGradient(listOf(grade.crop, grade.cropLight), horizonY, size.height))
    }
}
