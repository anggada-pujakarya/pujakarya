package com.pujakarya.tracker.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.pujakarya.tracker.R

/** Fraunces: headers and titles. */
val Fraunces = FontFamily(
    Font(R.font.fraunces_regular, FontWeight.Normal),
    Font(R.font.fraunces_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.fraunces_semibold, FontWeight.SemiBold),
    Font(R.font.fraunces_bold, FontWeight.Bold),
)

/** Garuda: descriptions, body copy and labels. */
val Garuda = FontFamily(
    Font(R.font.garuda_regular, FontWeight.Normal),
    Font(R.font.garuda_oblique, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.garuda_bold, FontWeight.Bold),
)

private fun head(size: Int, line: Int, weight: FontWeight = FontWeight.SemiBold, spacing: Double = 0.0) =
    TextStyle(fontFamily = Fraunces, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp)

private fun body(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, spacing: Double = 0.0) =
    TextStyle(fontFamily = Garuda, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp)

/** The phone's own font (whatever the user picked in system settings), same sizes. */
fun typographyFor(systemFont: Boolean): Typography = if (!systemFont) PujakaryaTypography else PujakaryaTypography.let { t ->
    fun TextStyle.sys() = copy(fontFamily = FontFamily.Default)
    Typography(
        displayLarge = t.displayLarge.sys(), displayMedium = t.displayMedium.sys(), displaySmall = t.displaySmall.sys(),
        headlineLarge = t.headlineLarge.sys(), headlineMedium = t.headlineMedium.sys(), headlineSmall = t.headlineSmall.sys(),
        titleLarge = t.titleLarge.sys(), titleMedium = t.titleMedium.sys(), titleSmall = t.titleSmall.sys(),
        bodyLarge = t.bodyLarge.sys(), bodyMedium = t.bodyMedium.sys(), bodySmall = t.bodySmall.sys(),
        labelLarge = t.labelLarge.sys(), labelMedium = t.labelMedium.sys(), labelSmall = t.labelSmall.sys(),
    )
}

val PujakaryaTypography = Typography(
    displayLarge = head(52, 60, spacing = 1.0),
    displayMedium = head(42, 50, spacing = 0.8),
    displaySmall = head(34, 42, spacing = 0.6),
    headlineLarge = head(30, 38),
    headlineMedium = head(26, 34),
    headlineSmall = head(22, 30),
    titleLarge = head(20, 28),
    titleMedium = head(17, 24),
    titleSmall = head(15, 21),
    bodyLarge = body(15, 23),
    bodyMedium = body(14, 21),
    bodySmall = body(12, 18),
    labelLarge = body(14, 20, FontWeight.Bold, 0.2),
    labelMedium = body(12, 17, FontWeight.Bold, 0.3),
    labelSmall = body(11, 15, FontWeight.Normal, 0.4),
)
