package com.okallamitra.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.okallamitra.app.R

@OptIn(ExperimentalTextApi::class)
private fun baloo(weight: FontWeight) = Font(
    R.font.baloo_tamma,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
)

/** Baloo Tamma 2, drawn for Kannada. Headings, buttons and amounts; running text uses the phone's font. */
val Display = FontFamily(baloo(FontWeight.Medium), baloo(FontWeight.SemiBold), baloo(FontWeight.Bold), baloo(FontWeight.ExtraBold))

private fun display(size: Int, line: Int, weight: FontWeight = FontWeight.Bold) =
    TextStyle(fontFamily = Display, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

private fun body(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

val Typography = Typography(
    headlineLarge = display(34, 44, FontWeight.ExtraBold),
    headlineMedium = display(27, 36),
    headlineSmall = display(23, 32),
    titleLarge = display(21, 29),
    titleMedium = display(18, 25, FontWeight.SemiBold),
    titleSmall = display(16, 22, FontWeight.SemiBold),
    bodyLarge = body(16, 24),
    bodyMedium = body(15, 22),
    bodySmall = body(13, 19),
    labelLarge = display(16, 22, FontWeight.SemiBold),
    labelMedium = body(13, 18, FontWeight.Medium),
    labelSmall = body(12, 16, FontWeight.Medium)
)
