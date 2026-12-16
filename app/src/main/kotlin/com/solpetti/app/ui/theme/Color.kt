package com.solpetti.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * SolPetti colour tokens. Light and dark values are resolved from res/values(-night)/colors.xml
 * via [SolPettiColors] so both XML-level surfaces (status bar, splash) and Compose stay in sync.
 */
data class SolPettiColorScheme(
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val primary: Color,
    val primaryVariant: Color,
    val onPrimary: Color,
    val border: Color,
    val success: Color,
    val onSuccess: Color,
    val error: Color,
    val onError: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textDisabled: Color,
    val divider: Color,
    val scrim: Color,
)

val LightSolPettiColors = SolPettiColorScheme(
    background = Color(0xFFF0ECE1),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFF6F3EA),
    primary = Color(0xFF94C2C2),
    primaryVariant = Color(0xFF6FA3A3),
    onPrimary = Color(0xFF1E1B16),
    border = Color(0xFF1E1B16),
    success = Color(0xFFACD580),
    onSuccess = Color(0xFF223312),
    error = Color(0xFFF69585),
    onError = Color(0xFF3A140C),
    textPrimary = Color(0xFF1E1B16),
    textSecondary = Color(0xFF6B6559),
    textDisabled = Color(0xFFA8A196),
    divider = Color(0xFFE2DCCB),
    scrim = Color(0x66201D16),
)

val DarkSolPettiColors = SolPettiColorScheme(
    background = Color(0xFF1B1915),
    surface = Color(0xFF262319),
    surfaceAlt = Color(0xFF2E2A1F),
    primary = Color(0xFF7FB8B8),
    primaryVariant = Color(0xFF5E9393),
    onPrimary = Color(0xFF0E1515),
    border = Color(0xFFEDE8D9),
    success = Color(0xFF9CCB6E),
    onSuccess = Color(0xFF13200A),
    error = Color(0xFFE8826F),
    onError = Color(0xFF2C0F09),
    textPrimary = Color(0xFFF0ECE1),
    textSecondary = Color(0xFFB7AF9D),
    textDisabled = Color(0xFF716B5C),
    divider = Color(0xFF3A3528),
    scrim = Color(0x99000000),
)
