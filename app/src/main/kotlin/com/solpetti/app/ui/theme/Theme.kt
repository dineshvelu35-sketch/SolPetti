package com.solpetti.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.serialization.Serializable

@Serializable
enum class AppThemeMode { LIGHT, DARK, SYSTEM }

val LocalSolPettiColors = staticCompositionLocalOf { LightSolPettiColors }
val LocalFontScale = compositionLocalOf { 1f }

@Composable
fun resolveDarkTheme(mode: AppThemeMode): Boolean = when (mode) {
    AppThemeMode.LIGHT -> false
    AppThemeMode.DARK -> true
    AppThemeMode.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun SolPettiTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    fontScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val darkTheme = resolveDarkTheme(themeMode)
    val solPettiColors = if (darkTheme) DarkSolPettiColors else LightSolPettiColors

    // Bridge our bespoke palette into Material3's ColorScheme so standard M3 components
    // (buttons, dialogs, snackbars) automatically pick up the retro-pastel palette too.
    val materialScheme = if (darkTheme) {
        darkColorScheme(
            primary = solPettiColors.primary,
            onPrimary = solPettiColors.onPrimary,
            secondary = solPettiColors.primaryVariant,
            background = solPettiColors.background,
            onBackground = solPettiColors.textPrimary,
            surface = solPettiColors.surface,
            onSurface = solPettiColors.textPrimary,
            surfaceVariant = solPettiColors.surfaceAlt,
            error = solPettiColors.error,
            onError = solPettiColors.onError,
            outline = solPettiColors.divider,
        )
    } else {
        lightColorScheme(
            primary = solPettiColors.primary,
            onPrimary = solPettiColors.onPrimary,
            secondary = solPettiColors.primaryVariant,
            background = solPettiColors.background,
            onBackground = solPettiColors.textPrimary,
            surface = solPettiColors.surface,
            onSurface = solPettiColors.textPrimary,
            surfaceVariant = solPettiColors.surfaceAlt,
            error = solPettiColors.error,
            onError = solPettiColors.onError,
            outline = solPettiColors.divider,
        )
    }

    CompositionLocalProvider(
        LocalSolPettiColors provides solPettiColors,
        LocalFontScale provides fontScale,
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = solPettiTypography(fontScale),
            shapes = SolPettiShapes,
            content = content,
        )
    }
}

/** Shorthand accessor used across screens: `SolPettiTheme.colors.primary` */
object SolPetti {
    val colors: SolPettiColorScheme
        @Composable get() = LocalSolPettiColors.current
}
