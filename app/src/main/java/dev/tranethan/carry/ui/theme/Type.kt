package dev.tranethan.carry.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import dev.tranethan.carry.R

@OptIn(ExperimentalTextApi::class)
private fun gabarito(weight: FontWeight) = Font(
    resId = R.font.gabarito,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

private val Gabarito = FontFamily(
    gabarito(FontWeight.Normal),
    gabarito(FontWeight.SemiBold),
    gabarito(FontWeight.Bold),
)

private fun style(size: Int, line: Int, weight: FontWeight) = TextStyle(
    fontFamily = Gabarito,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

object CarryType {
    val question = style(76, 80, FontWeight.SemiBold)
    val answer = style(56, 64, FontWeight.SemiBold)
    val key = style(32, 40, FontWeight.SemiBold)
    val title = style(30, 34, FontWeight.Bold)
    val heading = style(20, 26, FontWeight.SemiBold)
    val body = style(16, 24, FontWeight.Normal)
    val bodyStrong = style(16, 24, FontWeight.Bold)
    val small = style(14, 20, FontWeight.Normal)

    val headline = style(36, 38, FontWeight.Bold).copy(lineBreak = LineBreak.Heading)
    val button = style(18, 24, FontWeight.Bold)
}

internal val CarryTypography = Typography(
    displayLarge = CarryType.question,
    displayMedium = CarryType.answer,
    displaySmall = CarryType.headline,
    headlineLarge = CarryType.key,
    headlineMedium = CarryType.title,
    headlineSmall = CarryType.heading,
    titleLarge = CarryType.heading,
    titleMedium = CarryType.bodyStrong,
    titleSmall = CarryType.bodyStrong,
    bodyLarge = CarryType.body,
    bodyMedium = CarryType.body,
    bodySmall = CarryType.small,
    labelLarge = CarryType.button,
    labelMedium = CarryType.small,
    labelSmall = CarryType.small,
)
