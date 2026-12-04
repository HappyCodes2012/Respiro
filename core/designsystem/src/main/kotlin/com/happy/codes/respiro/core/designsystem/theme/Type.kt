package com.happy.codes.respiro.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.happy.codes.respiro.core.designsystem.R

val Barlow = FontFamily(
    Font(R.font.barlow_medium, FontWeight.Medium),
    Font(R.font.barlow_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_bold, FontWeight.Bold),
)

val BarlowCondensed = FontFamily(
    Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_condensed_bold, FontWeight.Bold),
    Font(R.font.barlow_condensed_extrabold, FontWeight.ExtraBold),
)

private const val TABULAR = "tnum"

private fun cond(weight: FontWeight, size: TextUnit, spacing: TextUnit = 0.sp, line: TextUnit = size) = TextStyle(
    fontFamily = BarlowCondensed,
    fontWeight = weight,
    fontSize = size,
    lineHeight = line,
    letterSpacing = spacing,
    fontFeatureSettings = TABULAR,
)

private fun body(weight: FontWeight, size: TextUnit, spacing: TextUnit = 0.sp, line: TextUnit = size * 1.25f) = TextStyle(
    fontFamily = Barlow,
    fontWeight = weight,
    fontSize = size,
    lineHeight = line,
    letterSpacing = spacing,
)

/** Named styles from the token sheet. Caps styles are upper-cased at the call site. */
object RespiroType {
    val Timer = cond(FontWeight.Bold, 132.sp, (-0.01).em)
    val Hero = cond(FontWeight.ExtraBold, 92.sp)
    val Total = cond(FontWeight.Bold, 64.sp)
    val Field = cond(FontWeight.Bold, 50.sp)
    val FieldSmall = cond(FontWeight.Bold, 44.sp)
    val Headline = cond(FontWeight.ExtraBold, 46.sp, 0.01.em, 47.sp)
    val Takeover = cond(FontWeight.ExtraBold, 34.sp, 0.1.em)
    val Numeral = cond(FontWeight.Bold, 28.sp)
    val NumeralSmall = cond(FontWeight.Bold, 22.sp, line = 24.sp)
    val Chip = cond(FontWeight.Bold, 24.sp)
    val Button = cond(FontWeight.ExtraBold, 28.sp, 0.06.em)
    val ButtonSmall = cond(FontWeight.ExtraBold, 24.sp, 0.08.em)
    val AppBar = cond(FontWeight.ExtraBold, 25.sp, 0.14.em)
    val Badge = cond(FontWeight.ExtraBold, 13.sp, 0.1.em)

    val Body = body(FontWeight.SemiBold, 17.sp, line = 21.sp)
    val Status = body(FontWeight.SemiBold, 20.sp, 0.16.em)
    val Overline = body(FontWeight.SemiBold, 13.sp, 0.12.em)
    val Label = body(FontWeight.SemiBold, 12.sp, 0.1.em)
    val Caption = body(FontWeight.Medium, 15.sp)
    val CaptionSmall = body(FontWeight.Medium, 13.sp)
    val TextButton = body(FontWeight.SemiBold, 16.sp, 0.1.em)
    val Nav = body(FontWeight.SemiBold, 13.sp)
    val Unit = body(FontWeight.SemiBold, 20.sp)
}

val Typography = Typography().run {
    copy(
        displayLarge = displayLarge.copy(fontFamily = BarlowCondensed),
        displayMedium = displayMedium.copy(fontFamily = BarlowCondensed),
        displaySmall = displaySmall.copy(fontFamily = BarlowCondensed),
        headlineLarge = headlineLarge.copy(fontFamily = BarlowCondensed),
        headlineMedium = headlineMedium.copy(fontFamily = BarlowCondensed),
        headlineSmall = headlineSmall.copy(fontFamily = BarlowCondensed),
        titleLarge = titleLarge.copy(fontFamily = Barlow, fontWeight = FontWeight.Bold),
        titleMedium = titleMedium.copy(fontFamily = Barlow, fontWeight = FontWeight.SemiBold),
        titleSmall = titleSmall.copy(fontFamily = Barlow, fontWeight = FontWeight.SemiBold),
        bodyLarge = RespiroType.Body,
        bodyMedium = bodyMedium.copy(fontFamily = Barlow, fontWeight = FontWeight.Medium),
        bodySmall = bodySmall.copy(fontFamily = Barlow, fontWeight = FontWeight.Medium),
        labelLarge = labelLarge.copy(fontFamily = Barlow, fontWeight = FontWeight.SemiBold),
        labelMedium = labelMedium.copy(fontFamily = Barlow, fontWeight = FontWeight.SemiBold),
        labelSmall = labelSmall.copy(fontFamily = Barlow, fontWeight = FontWeight.SemiBold),
    )
}
