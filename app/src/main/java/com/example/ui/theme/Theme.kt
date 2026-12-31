package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

private fun buildColorScheme(palette: StudioPalette, isDark: Boolean): ColorScheme = if (isDark) {
    darkColorScheme(
        primary = palette.accent,
        onPrimary = palette.onAccent,
        primaryContainer = palette.accentSoft,
        onPrimaryContainer = palette.accent,
        secondary = palette.ink,
        onSecondary = palette.bg,
        secondaryContainer = palette.subtle,
        onSecondaryContainer = palette.ink,
        tertiary = palette.success,
        onTertiary = palette.bg,
        tertiaryContainer = palette.successSoft,
        onTertiaryContainer = palette.success,
        error = palette.danger,
        onError = palette.bg,
        errorContainer = palette.dangerSoft,
        onErrorContainer = palette.danger,
        background = palette.bg,
        onBackground = palette.ink,
        surface = palette.surface,
        onSurface = palette.ink,
        surfaceVariant = palette.subtle,
        onSurfaceVariant = palette.inkMuted,
        outline = palette.border,
        outlineVariant = palette.borderStrong
    )
} else {
    lightColorScheme(
        primary = palette.accent,
        onPrimary = palette.onAccent,
        primaryContainer = palette.accentSoft,
        onPrimaryContainer = palette.accent,
        secondary = palette.ink,
        onSecondary = palette.surface,
        secondaryContainer = palette.subtle,
        onSecondaryContainer = palette.ink,
        tertiary = palette.success,
        onTertiary = palette.surface,
        tertiaryContainer = palette.successSoft,
        onTertiaryContainer = palette.success,
        error = palette.danger,
        onError = palette.surface,
        errorContainer = palette.dangerSoft,
        onErrorContainer = palette.danger,
        background = palette.bg,
        onBackground = palette.ink,
        surface = palette.surface,
        onSurface = palette.ink,
        surfaceVariant = palette.subtle,
        onSurfaceVariant = palette.inkMuted,
        outline = palette.border,
        outlineVariant = palette.borderStrong
    )
}

private val StudioShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun MyApplicationTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val palette = paletteForMode(themeMode)
    val colorScheme = buildColorScheme(palette, themeMode.isDark)
    CompositionLocalProvider(LocalStudioPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StudioTypography,
            shapes = StudioShapes,
            content = content
        )
    }
}
