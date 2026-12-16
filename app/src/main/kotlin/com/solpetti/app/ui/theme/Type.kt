package com.solpetti.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.solpetti.app.R
import com.solpetti.app.domain.search.DetectedScript
import com.solpetti.app.domain.search.LanguageDetector

/**
 * Two separate bundled families, one per script - NOT one [FontFamily] mixing both. A single
 * [FontFamily] with two different [Font] entries declared at the *same* [FontWeight] has
 * undefined/inconsistent font-matching behaviour (it is not a cross-script fallback mechanism);
 * the two-family-plus-[scriptAwareFontFamily] approach below is what actually guarantees
 * correctly-rendered Tamil glyphs regardless of OEM/system font fallback quality, which is the
 * whole reason these fonts are bundled in the first place.
 */
val SolPettiTamilFontFamily = FontFamily(
    Font(R.font.noto_sans_tamil_regular, FontWeight.Normal),
    Font(R.font.noto_sans_tamil_medium, FontWeight.Medium),
    Font(R.font.noto_sans_tamil_bold, FontWeight.Bold),
)

val SolPettiLatinFontFamily = FontFamily(
    Font(R.font.noto_sans_regular, FontWeight.Normal),
    Font(R.font.noto_sans_medium, FontWeight.Medium),
    Font(R.font.noto_sans_bold, FontWeight.Bold),
)

/** Picks the bundled Tamil or Latin family based on the actual characters in [text], so a
 * single headword/body Text() always renders in the font built for its script. Falls back to
 * the Latin family (which still benefits from normal Android per-glyph system fallback) for
 * mixed or script-less text. */
fun scriptAwareFontFamily(text: String): FontFamily =
    if (LanguageDetector.detect(text) == DetectedScript.TAMIL) SolPettiTamilFontFamily else SolPettiLatinFontFamily

/**
 * Builds Material3 [Typography] scaled by the user's chosen font-size multiplier
 * (Settings > Font size), so every screen in the app respects it uniformly.
 */
fun solPettiTypography(scale: Float = 1f): Typography {
    fun style(size: Float, weight: FontWeight, lineHeight: Float, letterSpacing: Float = 0f) = TextStyle(
        fontFamily = SolPettiLatinFontFamily,
        fontWeight = weight,
        fontSize = (size * scale).sp,
        lineHeight = (lineHeight * scale).sp,
        letterSpacing = letterSpacing.sp,
    )
    return Typography(
        displayLarge = style(40f, FontWeight.Bold, 48f),
        displayMedium = style(32f, FontWeight.Bold, 40f),
        headlineLarge = style(28f, FontWeight.Bold, 34f),
        headlineMedium = style(24f, FontWeight.Bold, 30f),
        headlineSmall = style(20f, FontWeight.Bold, 26f),
        titleLarge = style(20f, FontWeight.Medium, 26f),
        titleMedium = style(17f, FontWeight.Medium, 23f),
        titleSmall = style(15f, FontWeight.Medium, 20f),
        bodyLarge = style(16f, FontWeight.Normal, 23f),
        bodyMedium = style(14f, FontWeight.Normal, 20f),
        bodySmall = style(12f, FontWeight.Normal, 17f),
        labelLarge = style(14f, FontWeight.Medium, 19f),
        labelMedium = style(12f, FontWeight.Medium, 16f),
        labelSmall = style(11f, FontWeight.Medium, 14f),
    )
}
