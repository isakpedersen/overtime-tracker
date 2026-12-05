package io.github.isakpedersen.overtimetracker.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.isakpedersen.overtimetracker.R

@OptIn(ExperimentalTextApi::class)
private fun interFont(weight: FontWeight) = Font(
    resId = R.font.inter,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

val Inter = FontFamily(
    interFont(FontWeight.Normal),
    interFont(FontWeight.Medium),
    interFont(FontWeight.Bold),
)

private const val TABULAR_FIGURES = "tnum"

private fun interStyle(sizeSp: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = Inter,
    fontSize = sizeSp.sp,
    fontWeight = weight,
)

object OvertidText {
    val Clock = interStyle(64, FontWeight.Medium).copy(
        letterSpacing = (-0.04).em,
        fontFeatureSettings = TABULAR_FIGURES,
    )
    val Action = interStyle(28, FontWeight.Bold).copy(letterSpacing = 0.12.em)
    val DateHeading = interStyle(26, FontWeight.Medium)
    val Balance = interStyle(40, FontWeight.Medium).copy(fontFeatureSettings = TABULAR_FIGURES)
    val MonthName = interStyle(24, FontWeight.Medium)
    val MonthTotal = interStyle(20, FontWeight.Medium).copy(fontFeatureSettings = TABULAR_FIGURES)
    val Body = interStyle(15).copy(fontFeatureSettings = TABULAR_FIGURES)
    val BodyStrong = Body.copy(fontWeight = FontWeight.Medium)
    val Numeric = Body
    val Weekday = interStyle(14)
    val Year = interStyle(13).copy(fontFeatureSettings = TABULAR_FIGURES)
    val Overline = interStyle(13).copy(letterSpacing = 0.14.em)
    val ColumnTitle = interStyle(12).copy(letterSpacing = 0.12.em)
    val TabLabel = interStyle(13, FontWeight.Medium)
}

val Typography = Typography(
    bodyLarge = OvertidText.Body,
    bodyMedium = OvertidText.Body,
    labelMedium = OvertidText.TabLabel,
)
