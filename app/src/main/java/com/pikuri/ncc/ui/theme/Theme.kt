package com.pikuri.ncc.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

data class NccPalette(
    val bgPage: Color,
    val bgCard: Color,
    val bgRaised: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentSoft: Color,
    val violet: Color,
    val ok: Color,
    val okSoft: Color,
    val warn: Color,
    val warnSoft: Color,
    val crit: Color,
    val critSoft: Color,
    val btnPrimaryBg: Color,
    val btnPrimaryText: Color,
)

val DarkNccPalette = NccPalette(
    bgPage = Color(0xFF141415),
    bgCard = Color(0xFF19191B),
    bgRaised = Color(0xFF222225),
    border = Color(0x18EDEDED),
    textPrimary = Color(0xFFEDEDED),
    textSecondary = Color(0xFFA1A1A6),
    textMuted = Color(0xFF787880),
    accent = Color(0xFF38BDF8),
    accentSoft = Color(0x1F38BDF8),
    violet = Color(0xFFA78BFA),
    ok = Color(0xFF4CC38A),
    okSoft = Color(0x1F4CC38A),
    warn = Color(0xFFE5A93C),
    warnSoft = Color(0x1FE5A93C),
    crit = Color(0xFFE5484D),
    critSoft = Color(0x21E5484D),
    btnPrimaryBg = Color(0xFFEDEDED),
    btnPrimaryText = Color(0xFF0F0F10),
)

val LightNccPalette = NccPalette(
    bgPage = Color(0xFFFAFAFA),
    bgCard = Color(0xFFFFFFFF),
    bgRaised = Color(0xFFF1F1F3),
    border = Color(0x17171717),
    textPrimary = Color(0xFF171717),
    textSecondary = Color(0xFF525252),
    textMuted = Color(0xFF737373),
    accent = Color(0xFF0284C7),
    accentSoft = Color(0x1A0284C7),
    violet = Color(0xFF7C3AED),
    ok = Color(0xFF16A34A),
    okSoft = Color(0x1A16A34A),
    warn = Color(0xFFB45309),
    warnSoft = Color(0x1CD97706),
    crit = Color(0xFFDC2626),
    critSoft = Color(0x1ADC2626),
    btnPrimaryBg = Color(0xFF171717),
    btnPrimaryText = Color(0xFFFFFFFF),
)

val LocalNccPalette = staticCompositionLocalOf { DarkNccPalette }

@Composable
fun NccTheme(
    themeMode: String,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val ctrl = WindowCompat.getInsetsController(window, view)
            ctrl.isAppearanceLightStatusBars = !isDark
            ctrl.isAppearanceLightNavigationBars = !isDark
        }
    }
    val palette = if (isDark) DarkNccPalette else LightNccPalette
    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = palette.btnPrimaryBg,
            onPrimary = palette.btnPrimaryText,
            secondary = palette.accent,
            background = palette.bgPage,
            onBackground = palette.textPrimary,
            surface = palette.bgCard,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.bgRaised,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            error = palette.crit,
        )
    } else {
        lightColorScheme(
            primary = palette.btnPrimaryBg,
            onPrimary = palette.btnPrimaryText,
            secondary = palette.accent,
            background = palette.bgPage,
            onBackground = palette.textPrimary,
            surface = palette.bgCard,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.bgRaised,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            error = palette.crit,
        )
    }

    CompositionLocalProvider(LocalNccPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}
