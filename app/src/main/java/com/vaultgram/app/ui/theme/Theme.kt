package com.vaultgram.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Immutable
data class VaultPalette(
    val isWarm: Boolean,
    val bgDeep: Color,
    val bgSurface: Color,
    val bgInput: Color,
    val bgBubbleOut: Color,
    val bgFileCard: Color,
    val accent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val timeText: Color,
    val offlineGreen: Color,
    val dangerRed: Color,
    val highlightBg: Color,
    val highlightFg: Color,
    val divider: Color
)

val WarmVaultPalette = VaultPalette(
    isWarm = true,
    bgDeep = Color(0xFFF6EFE6),
    bgSurface = Color(0xFFFFFBF5),
    bgInput = Color(0xFFEDE2D3),
    bgBubbleOut = Color(0xFFF2DBC0),
    bgFileCard = Color(0xFFE7CAA8),
    accent = Color(0xFFC86B3C),
    textPrimary = Color(0xFF2D2118),
    textSecondary = Color(0xFF7A685A),
    timeText = Color(0xFF8C725A),
    offlineGreen = Color(0xFF2E7D32),
    dangerRed = Color(0xFFC62828),
    highlightBg = Color(0xFFFFD54F),
    highlightFg = Color(0xFF2D2118),
    divider = Color(0xFFE5D7C6)
)

val DarkVaultPalette = VaultPalette(
    isWarm = false,
    bgDeep = Color(0xFF0E1621),
    bgSurface = Color(0xFF17212B),
    bgInput = Color(0xFF0E1621),
    bgBubbleOut = Color(0xFF2B5278),
    bgFileCard = Color(0xFF182533),
    accent = Color(0xFF2AABEE),
    textPrimary = Color(0xFFF5F5F5),
    textSecondary = Color(0xFF8A9AA9),
    timeText = Color(0xFFA6C4DE),
    offlineGreen = Color(0xFF4ADE80),
    dangerRed = Color(0xFFEF4444),
    highlightBg = Color(0xFFFFD54F),
    highlightFg = Color(0xFF1A1A1A),
    divider = Color(0xFF22303F)
)

val LocalVaultPalette = staticCompositionLocalOf { WarmVaultPalette }

private val WarmColorScheme = lightColorScheme(
    primary = WarmVaultPalette.accent,
    onPrimary = Color.White,
    background = WarmVaultPalette.bgDeep,
    onBackground = WarmVaultPalette.textPrimary,
    surface = WarmVaultPalette.bgSurface,
    onSurface = WarmVaultPalette.textPrimary,
    surfaceVariant = WarmVaultPalette.bgInput,
    onSurfaceVariant = WarmVaultPalette.textSecondary,
    outline = WarmVaultPalette.divider,
    error = WarmVaultPalette.dangerRed
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkVaultPalette.accent,
    onPrimary = Color.White,
    background = DarkVaultPalette.bgDeep,
    onBackground = DarkVaultPalette.textPrimary,
    surface = DarkVaultPalette.bgSurface,
    onSurface = DarkVaultPalette.textPrimary,
    surfaceVariant = Color(0xFF202E3C),
    onSurfaceVariant = DarkVaultPalette.textSecondary,
    outline = DarkVaultPalette.divider,
    error = DarkVaultPalette.dangerRed
)

@Composable
fun VaultGramTheme(
    isWarmTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (isWarmTheme) WarmVaultPalette else DarkVaultPalette
    val colorScheme = if (isWarmTheme) WarmColorScheme else DarkColorScheme
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = isWarmTheme
                controller.isAppearanceLightNavigationBars = isWarmTheme
            }
        }
    }

    CompositionLocalProvider(LocalVaultPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
