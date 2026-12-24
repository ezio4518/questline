package io.github.ezio4518.questline.feature.components.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** Space Grotesk where the platform has it. */
internal expect val questlineFont: FontFamily

// The five sizes of the product spec, section 8.
private val Display = TextStyle(
    fontFamily = questlineFont,
    fontWeight = FontWeight.SemiBold,
    fontSize = 32.sp,
    lineHeight = 36.sp,
    letterSpacing = (-0.03).em
)
private val Title = TextStyle(
    fontFamily = questlineFont,
    fontWeight = FontWeight.SemiBold,
    fontSize = 22.sp,
    lineHeight = 28.sp,
    letterSpacing = (-0.02).em
)
private val Body = TextStyle(
    fontFamily = questlineFont,
    fontWeight = FontWeight.Normal,
    fontSize = 16.sp,
    lineHeight = 20.sp
)
private val Label = TextStyle(
    fontFamily = questlineFont,
    fontWeight = FontWeight.Normal,
    fontSize = 13.sp,
    lineHeight = 18.sp
)
private val Caption = TextStyle(
    fontFamily = questlineFont,
    fontWeight = FontWeight.Normal,
    fontSize = 11.sp,
    lineHeight = 16.sp
)

/** Material has 15 styles. All of them use one of the five sizes, so no sixth one can slip in. */
internal val QuestlineTypography = Typography(
    displayLarge = Display,
    displayMedium = Display,
    displaySmall = Display,
    headlineLarge = Title,
    headlineMedium = Title,
    headlineSmall = Title,
    titleLarge = Title,
    titleMedium = Body.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = Label.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = Body,
    bodyMedium = Body,
    bodySmall = Label,
    labelLarge = Label.copy(fontWeight = FontWeight.SemiBold),
    labelMedium = Label,
    labelSmall = Caption
)
