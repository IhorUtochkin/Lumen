package com.ihor.lumen.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.ihor.lumen.R

// Both fonts are variable fonts (one file for all weights). Without FontVariation the weight is ignored
// and Nunito Sans came out really thin, so each weight is set here explicitly.
@OptIn(ExperimentalTextApi::class)
private fun variableFont(resId: Int, weight: FontWeight) = Font(
    resId = resId,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
)

val Fredoka = FontFamily(
    variableFont(R.font.fredoka, FontWeight.Normal),
    variableFont(R.font.fredoka, FontWeight.Medium)
)

val NunitoSans = FontFamily(
    variableFont(R.font.nunito_sans, FontWeight.Normal),
    variableFont(R.font.nunito_sans, FontWeight.Medium)
)

private val baseline = Typography()

// Same sizes as the default M3 type scale, just Fredoka for headings/titles and Nunito Sans for body text
// and labels (matches the text styles in Figma).
val LumenTypography = Typography(
    displayLarge = baseline.displayLarge.copy(fontFamily = Fredoka),
    displayMedium = baseline.displayMedium.copy(fontFamily = Fredoka),
    displaySmall = baseline.displaySmall.copy(fontFamily = Fredoka),
    headlineLarge = baseline.headlineLarge.copy(fontFamily = Fredoka),
    headlineMedium = baseline.headlineMedium.copy(fontFamily = Fredoka),
    headlineSmall = baseline.headlineSmall.copy(fontFamily = Fredoka),
    titleLarge = baseline.titleLarge.copy(fontFamily = Fredoka),
    titleMedium = baseline.titleMedium.copy(fontFamily = Fredoka),
    titleSmall = baseline.titleSmall.copy(fontFamily = Fredoka),
    bodyLarge = baseline.bodyLarge.copy(fontFamily = NunitoSans),
    bodyMedium = baseline.bodyMedium.copy(fontFamily = NunitoSans),
    bodySmall = baseline.bodySmall.copy(fontFamily = NunitoSans),
    labelLarge = baseline.labelLarge.copy(fontFamily = NunitoSans),
    labelMedium = baseline.labelMedium.copy(fontFamily = NunitoSans),
    labelSmall = baseline.labelSmall.copy(fontFamily = NunitoSans)
)
