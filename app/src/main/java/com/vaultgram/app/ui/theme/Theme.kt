package com.vaultgram.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDeep = Color(0xFF0E1621)
val BgSurface = Color(0xFF17212B)
val BgBubbleOut = Color(0xFF2B5278)
val BgBubbleIn = Color(0xFF182533)
val AccentBlue = Color(0xFF2AABEE)
val TextPrimary = Color(0xFFF5F5F5)
val TextSecondary = Color(0xFF8A9AA9)
val OfflineGreen = Color(0xFF4ADE80)
val DangerRed = Color(0xFFEF4444)

private val VaultColorScheme = darkColorScheme(
    primary = AccentBlue,
    onPrimary = Color.White,
    background = BgDeep,
    onBackground = TextPrimary,
    surface = BgSurface,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFF202E3C),
    onSurfaceVariant = TextSecondary,
    error = DangerRed
)

@Composable
fun VaultGramTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VaultColorScheme,
        content = content
    )
}
