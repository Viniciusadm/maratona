package com.archieapps.maratona.ui.design

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.archieapps.maratona.R

@OptIn(ExperimentalTextApi::class)
private fun variableFont(resId: Int, weight: FontWeight, style: FontStyle = FontStyle.Normal) = Font(
    resId = resId,
    weight = weight,
    style = style,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

private fun family(resId: Int, style: FontStyle = FontStyle.Normal, vararg weights: FontWeight) =
    FontFamily(weights.map { variableFont(resId, it, style) })

val Body = family(
    R.font.nunito_sans_variable,
    FontStyle.Normal,
    FontWeight.Light, FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold, FontWeight.Black,
)

val Display = Body

val Storybook = family(
    R.font.fraunces_italic_variable,
    FontStyle.Italic,
    FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold,
)

val Rounded = family(
    R.font.quicksand_variable,
    FontStyle.Normal,
    FontWeight.Light, FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold,
)

private fun body(
    size: Int,
    lineHeight: Int,
    weight: FontWeight = FontWeight.Normal,
    tracking: TextUnit = 0.sp,
    tabular: Boolean = false,
) = TextStyle(
    fontFamily = Body,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = tracking,
    fontFeatureSettings = if (tabular) "tnum" else null,
)

private fun display(
    size: Int,
    lineHeight: Int,
    weight: FontWeight = FontWeight.Bold,
    tracking: TextUnit = 0.sp,
    tabular: Boolean = false,
) = TextStyle(
    fontFamily = Display,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = tracking,
    fontFeatureSettings = if (tabular) "tnum" else null,
)

val MaratonaTypography = Typography(
    displayLarge = display(36, 42, FontWeight.Black, (-0.6).sp),
    displayMedium = display(30, 36, FontWeight.ExtraBold, (-0.4).sp),
    displaySmall = display(26, 32, FontWeight.ExtraBold, (-0.3).sp),
    headlineLarge = display(24, 30, FontWeight.ExtraBold, (-0.2).sp),
    headlineMedium = display(22, 28, FontWeight.ExtraBold, (-0.2).sp),
    headlineSmall = display(19, 25, FontWeight.ExtraBold),
    titleLarge = display(20, 26, FontWeight.ExtraBold),
    titleMedium = body(16, 22, FontWeight.Bold),
    titleSmall = body(14, 20, FontWeight.Bold),
    bodyLarge = body(16, 24),
    bodyMedium = body(15, 22),
    bodySmall = body(13, 18),
    labelLarge = body(14, 18, FontWeight.SemiBold),
    labelMedium = body(12, 16, FontWeight.SemiBold),
    labelSmall = body(11, 14, FontWeight.Bold, 0.6.sp),
)

val StoryTitleStyle = TextStyle(
    fontFamily = Storybook,
    fontStyle = FontStyle.Italic,
    fontWeight = FontWeight.Medium,
    fontSize = 32.sp,
    lineHeight = 38.sp,
    letterSpacing = (-0.3).sp,
)

val StoryBodyStyle = TextStyle(
    fontFamily = Rounded,
    fontWeight = FontWeight.Medium,
    fontSize = 17.sp,
    lineHeight = 26.sp,
)

val MetricNumberStyle = display(30, 34, FontWeight.Black, (-0.6).sp, tabular = true)
val CounterStyle = body(13, 16, FontWeight.SemiBold, tabular = true)
