package com.marks2games.gravitygame.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.marks2games.gravitygame.R

private val displayFont = FontFamily(Font(R.font.audiowide))
private val baseline = Typography()

internal val AppTypography = baseline.copy(
    displayLarge = baseline.displayLarge.copy(fontFamily = displayFont),
    displayMedium = baseline.displayMedium.copy(fontFamily = displayFont),
    displaySmall = baseline.displaySmall.copy(fontFamily = displayFont),
    headlineLarge = baseline.headlineLarge.copy(fontFamily = displayFont),
    headlineMedium = baseline.headlineMedium.copy(fontFamily = displayFont),
    headlineSmall = baseline.headlineSmall.copy(fontFamily = displayFont),
    titleLarge = baseline.titleLarge.copy(fontFamily = displayFont, letterSpacing = 0.3.sp),
    titleMedium = baseline.titleMedium.copy(fontFamily = displayFont, letterSpacing = 0.2.sp),
    labelLarge = baseline.labelLarge.copy(letterSpacing = 0.65.sp)
)
