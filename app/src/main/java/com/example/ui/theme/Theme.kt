package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.example.domain.ThemeMode

val LocalWaversColors = staticCompositionLocalOf { PaperColorTokens }

private val PaperMaterialScheme = lightColorScheme(
    primary = PaperColorTokens.ink,
    onPrimary = PaperColorTokens.inkInverse,
    secondary = PaperColorTokens.gilt,
    onSecondary = PaperColorTokens.inkInverse,
    tertiary = PaperColorTokens.sage,
    onTertiary = PaperColorTokens.inkInverse,
    background = PaperColorTokens.paper,
    onBackground = PaperColorTokens.ink,
    surface = PaperColorTokens.surfaceElevated,
    onSurface = PaperColorTokens.ink,
    surfaceVariant = PaperColorTokens.surface,
    onSurfaceVariant = PaperColorTokens.inkMuted,
    outline = PaperColorTokens.ringStrong,
    outlineVariant = PaperColorTokens.ring,
    error = PaperColorTokens.accent,
    onError = PaperColorTokens.inkInverse,
)

private val ObsidianMaterialScheme = darkColorScheme(
    primary = ObsidianColorTokens.ink,
    onPrimary = ObsidianColorTokens.inkInverse,
    secondary = ObsidianColorTokens.gilt,
    onSecondary = ObsidianColorTokens.inkInverse,
    tertiary = ObsidianColorTokens.sage,
    onTertiary = ObsidianColorTokens.inkInverse,
    background = ObsidianColorTokens.paper,
    onBackground = ObsidianColorTokens.ink,
    surface = ObsidianColorTokens.surfaceElevated,
    onSurface = ObsidianColorTokens.ink,
    surfaceVariant = ObsidianColorTokens.surface,
    onSurfaceVariant = ObsidianColorTokens.inkMuted,
    outline = ObsidianColorTokens.ringStrong,
    outlineVariant = ObsidianColorTokens.ring,
    error = ObsidianColorTokens.accent,
    onError = ObsidianColorTokens.inkInverse,
)

private val WaversShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

object WaversTheme {
    val colors: WaversColorTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalWaversColors.current
}

@Composable
fun WaversTheme(
    themeMode: ThemeMode = ThemeMode.PAPER,
    content: @Composable () -> Unit,
) {
    val tokens = if (themeMode == ThemeMode.OBSIDIAN) ObsidianColorTokens else PaperColorTokens
    val colorScheme = if (themeMode == ThemeMode.OBSIDIAN) ObsidianMaterialScheme else PaperMaterialScheme

    CompositionLocalProvider(LocalWaversColors provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WaversTypography,
            shapes = WaversShapes,
            content = content,
        )
    }
}
