package io.github.samuellct.odalo.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.samuellct.odalo.R

/** Tabular figures everywhere, so numbers line up in rows and columns. */
private const val TABULAR = "tnum"

/** Body text: the variable Roboto Flex file at normal width, one Font per weight. */
private fun robotoFlex(weight: Int) = Font(
    resId = R.font.roboto_flex,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

private val RobotoFlex = FontFamily(
    robotoFlex(400),
    robotoFlex(500),
    robotoFlex(600),
    robotoFlex(700),
    robotoFlex(800),
)

// Condensed styles use static instances cut from the same font (fontTools varLib.instancer):
// the width axis of the variable file is not applied on the phone, measured on the S21.
// figure: wght 900, wdth 70, opsz 144; unit: wght 700, wdth 75; title: wght 800, wdth 85.
private val RobotoFlexTitle = FontFamily(Font(R.font.roboto_flex_title, FontWeight(800)))
private val RobotoFlexUnit = FontFamily(Font(R.font.roboto_flex_unit, FontWeight(700)))
private val RobotoFlexFigure = FontFamily(Font(R.font.roboto_flex_figure, FontWeight(900)))

private fun style(
    size: Int,
    weight: Int,
    lineHeight: Float = 1.4f,
    tracking: Float = 0f,
    family: FontFamily = RobotoFlex,
) = TextStyle(
    fontFamily = family,
    fontWeight = FontWeight(weight),
    fontSize = size.sp,
    lineHeight = (size * lineHeight).sp,
    letterSpacing = tracking.em,
    fontFeatureSettings = TABULAR,
)

/** Styles outside the Material type scale, named after their role in DESIGN.md. */
object OdaloTextStyles {
    /** The one large figure of a screen, condensed. */
    val figureHero = style(size = 64, weight = 900, lineHeight = 1f, family = RobotoFlexFigure)

    /** The unit next to the large figure. */
    val figureUnit = style(size = 22, weight = 700, lineHeight = 1f, family = RobotoFlexUnit)

    /** Section titles and event labels, written in capitals. */
    val sectionLabel = style(size = 12, weight = 700, tracking = 0.12f)

    /** Table column headers, written in capitals. */
    val tableHeader = style(size = 11, weight = 700, tracking = 0.1f)
}

val OdaloTypography = Typography(
    titleLarge = style(size = 24, weight = 800, lineHeight = 1.2f, family = RobotoFlexTitle),
    titleMedium = style(size = 18, weight = 700, lineHeight = 1.3f),
    titleSmall = style(size = 16, weight = 600, lineHeight = 1.3f),
    bodyLarge = style(size = 16, weight = 400),
    bodyMedium = style(size = 14, weight = 400),
    bodySmall = style(size = 12, weight = 400),
    labelLarge = style(size = 14, weight = 600, lineHeight = 1.3f),
    labelMedium = style(size = 12, weight = 500, lineHeight = 1.3f),
    labelSmall = style(size = 11, weight = 500, lineHeight = 1.3f),
)
