package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class ThemeMode(val label: String, val description: String) {
    LIGHT("Light", "Crisp studio daylight palette"),
    DARK("Dark", "Neutral low-glare studio dark"),
    NIGHT("Night", "Warm OLED eye-care reduces blue light");

    val isDark: Boolean get() = this != LIGHT

    fun next(): ThemeMode = when (this) {
        LIGHT -> DARK
        DARK -> NIGHT
        NIGHT -> LIGHT
    }
}

data class StudioPalette(
    val bg: Color,
    val surface: Color,
    val subtle: Color,
    val border: Color,
    val borderStrong: Color,
    val ink: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val accent: Color,
    val accentHover: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val success: Color,
    val successSoft: Color,
    val successBorder: Color,
    val danger: Color,
    val dangerSoft: Color,
    val dangerBorder: Color,
    val amber: Color,
    val amberSoft: Color,
    val amberBorder: Color,
    val info: Color,
    val infoSoft: Color,
    val codeBg: Color,
    val codeInk: Color,
    val codeMuted: Color
)

// 1. Light — Crisp Studio Palette
val LightStudioPalette = StudioPalette(
    bg = Color(0xFFF7F7F5),
    surface = Color(0xFFFFFFFF),
    subtle = Color(0xFFF0EFEA),
    border = Color(0xFFE5E5E0),
    borderStrong = Color(0xFFD0CFC8),
    ink = Color(0xFF141413),
    inkSecondary = Color(0xFF4A4945),
    inkMuted = Color(0xFF5F5F5A),
    accent = Color(0xFFE14D2A),
    accentHover = Color(0xFFC93E1E),
    accentSoft = Color(0xFFFCECE8),
    onAccent = Color(0xFFFFFFFF),
    success = Color(0xFF15803D),
    successSoft = Color(0xFFDCFCE7),
    successBorder = Color(0xFFBBF7D0),
    danger = Color(0xFFDC2626),
    dangerSoft = Color(0xFFFEE2E2),
    dangerBorder = Color(0xFFFECACA),
    amber = Color(0xFFB45309),
    amberSoft = Color(0xFFFEF3C7),
    amberBorder = Color(0xFFFDE68A),
    info = Color(0xFF1D4ED8),
    infoSoft = Color(0xFFDBEAFE),
    codeBg = Color(0xFF141413),
    codeInk = Color(0xFFF5F5F4),
    codeMuted = Color(0xFF9CA3AF)
)

// 2. Dark (Studio) — Neutral dark surfaces, NO purple/neon
val DarkStudioPalette = StudioPalette(
    bg = Color(0xFF0F1012),
    surface = Color(0xFF18191D),
    subtle = Color(0xFF22242A),
    border = Color(0xFF2A2C33),
    borderStrong = Color(0xFF3C3F49),
    ink = Color(0xFFF5F5F4),
    inkSecondary = Color(0xFFD1D5DB),
    inkMuted = Color(0xFF9CA3AF),
    accent = Color(0xFFF05A37),
    accentHover = Color(0xFFD94B2A),
    accentSoft = Color(0xFF2D1B16),
    onAccent = Color(0xFFFFFFFF),
    success = Color(0xFF4ADE80),
    successSoft = Color(0xFF122619),
    successBorder = Color(0xFF1F472D),
    danger = Color(0xFFF87171),
    dangerSoft = Color(0xFF2B1516),
    dangerBorder = Color(0xFF4D2326),
    amber = Color(0xFFFBBF24),
    amberSoft = Color(0xFF2B2112),
    amberBorder = Color(0xFF4F3B1D),
    info = Color(0xFF60A5FA),
    infoSoft = Color(0xFF132238),
    codeBg = Color(0xFF0B0C0E),
    codeInk = Color(0xFFE5E7EB),
    codeMuted = Color(0xFF9CA3AF)
)

// 3. Night (Eye-Care / Warm OLED) — Reduced blue light strain
val NightStudioPalette = StudioPalette(
    bg = Color(0xFF090807),
    surface = Color(0xFF141210),
    subtle = Color(0xFF1E1A16),
    border = Color(0xFF29241E),
    borderStrong = Color(0xFF3C342B),
    ink = Color(0xFFEAE3D9),
    inkSecondary = Color(0xFFCBBFAF),
    inkMuted = Color(0xFF9E9384),
    accent = Color(0xFFE87A3D),
    accentHover = Color(0xFFD2672E),
    accentSoft = Color(0xFF291910),
    onAccent = Color(0xFF141210),
    success = Color(0xFF86C88C),
    successSoft = Color(0xFF141E15),
    successBorder = Color(0xFF243826),
    danger = Color(0xFFE88B7A),
    dangerSoft = Color(0xFF261512),
    dangerBorder = Color(0xFF45241E),
    amber = Color(0xFFE4B56C),
    amberSoft = Color(0xFF241B10),
    amberBorder = Color(0xFF45331C),
    info = Color(0xFFB5A792),
    infoSoft = Color(0xFF1F1B16),
    codeBg = Color(0xFF050404),
    codeInk = Color(0xFFEAE3D9),
    codeMuted = Color(0xFF9E9384)
)

fun paletteForMode(mode: ThemeMode): StudioPalette = when (mode) {
    ThemeMode.LIGHT -> LightStudioPalette
    ThemeMode.DARK -> DarkStudioPalette
    ThemeMode.NIGHT -> NightStudioPalette
}

val LocalStudioPalette = staticCompositionLocalOf { LightStudioPalette }

// Reactive theme tokens — every existing screen updates automatically across Light / Dark / Night
val StudioBg: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.bg
val StudioSurface: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.surface
val StudioSubtle: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.subtle
val StudioBorder: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.border
val StudioBorderStrong: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.borderStrong

val StudioInk: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.ink
val StudioInkSecondary: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.inkSecondary
val StudioInkMuted: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.inkMuted

val StudioAccent: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.accent
val StudioAccentHover: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.accentHover
val StudioAccentSoft: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.accentSoft
val StudioOnAccent: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.onAccent

val StudioSuccess: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.success
val StudioSuccessSoft: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.successSoft
val StudioSuccessBorder: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.successBorder

val StudioDanger: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.danger
val StudioDangerSoft: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.dangerSoft
val StudioDangerBorder: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.dangerBorder

val StudioAmber: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.amber
val StudioAmberSoft: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.amberSoft
val StudioAmberBorder: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.amberBorder

val StudioInfo: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.info
val StudioInfoSoft: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.infoSoft

val StudioCodeBg: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.codeBg
val StudioCodeInk: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.codeInk
val StudioCodeMuted: Color @Composable @ReadOnlyComposable get() = LocalStudioPalette.current.codeMuted
