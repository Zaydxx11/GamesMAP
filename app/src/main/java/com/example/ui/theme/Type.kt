package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val SilkscreenFontFamily = FontFamily(Font(R.font.silkscreen, FontWeight.Normal))
val OrbitronFontFamily = FontFamily(Font(R.font.orbitron, FontWeight.Bold))
val RajdhaniFontFamily = FontFamily(Font(R.font.rajdhani, FontWeight.Bold))
val FredokaFontFamily = FontFamily(Font(R.font.fredoka, FontWeight.SemiBold))
val BebasNeueFontFamily = FontFamily(Font(R.font.bebas_neue, FontWeight.Normal))
val PlusJakartaSansFontFamily = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Medium))
val JetBrainsMonoFontFamily = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Medium))

fun buildGameTypography(
  displayFont: FontFamily,
  bodyFont: FontFamily,
): Typography =
  Typography(
    displaySmall = TextStyle(
      fontFamily = displayFont,
      fontWeight = FontWeight.Bold,
      fontSize = 30.sp,
      lineHeight = 36.sp,
      letterSpacing = 0.5.sp,
    ),
    headlineMedium = TextStyle(
      fontFamily = displayFont,
      fontWeight = FontWeight.Bold,
      fontSize = 24.sp,
      lineHeight = 30.sp,
      letterSpacing = 0.4.sp,
    ),
    headlineSmall = TextStyle(
      fontFamily = displayFont,
      fontWeight = FontWeight.Bold,
      fontSize = 20.sp,
      lineHeight = 26.sp,
      letterSpacing = 0.3.sp,
    ),
    titleLarge = TextStyle(
      fontFamily = displayFont,
      fontWeight = FontWeight.Bold,
      fontSize = 18.sp,
      lineHeight = 24.sp,
      letterSpacing = 0.3.sp,
    ),
    titleMedium = TextStyle(
      fontFamily = displayFont,
      fontWeight = FontWeight.SemiBold,
      fontSize = 15.sp,
      lineHeight = 20.sp,
      letterSpacing = 0.2.sp,
    ),
    bodyLarge = TextStyle(
      fontFamily = bodyFont,
      fontWeight = FontWeight.Medium,
      fontSize = 15.sp,
      lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
      fontFamily = bodyFont,
      fontWeight = FontWeight.Normal,
      fontSize = 13.sp,
      lineHeight = 19.sp,
    ),
    labelLarge = TextStyle(
      fontFamily = displayFont,
      fontWeight = FontWeight.Bold,
      fontSize = 13.sp,
      lineHeight = 18.sp,
      letterSpacing = 0.4.sp,
    ),
    labelMedium = TextStyle(
      fontFamily = bodyFont,
      fontWeight = FontWeight.SemiBold,
      fontSize = 11.sp,
      lineHeight = 15.sp,
      letterSpacing = 0.3.sp,
    ),
    labelSmall = TextStyle(
      fontFamily = JetBrainsMonoFontFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 10.sp,
      lineHeight = 14.sp,
      letterSpacing = 0.4.sp,
    ),
  )

val Typography = buildGameTypography(PlusJakartaSansFontFamily, PlusJakartaSansFontFamily)
