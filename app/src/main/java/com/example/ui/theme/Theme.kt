package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.ui.factory.DzPaletteRegistry
import com.example.ui.factory.DzRadiusTokens
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.DzThemePreset
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.LocalDzRenderTier
import com.example.ui.factory.toMaterial3ColorScheme
import com.example.ui.factory.toMaterial3Shapes

/**
 * Unified Phase 6 shapes derived from [DzRadiusTokens].
 */
val WarmLuxeShapes: Shapes = DzRadiusTokens().toMaterial3Shapes()

/**
 * Centralized BEAUTIZY DZ Theme (Phase 7 — Ultra-Luxury Design System).
 *
 * Eliminates all legacy hardcoded schemes and border clutter:
 * [DzThemePreset.BEAUTY_LUXURY], [DzThemePreset.WARM_LUXE], and [DzThemePreset.VELVET_NIGHT]
 * flow strictly through [DzPaletteRegistry] -> [toMaterial3ColorScheme] in both Light and Dark modes.
 * Defaults to the editorial showcase identity: [DzThemePreset.BEAUTY_LUXURY] Light.
 */
@Composable
fun BeautizyTheme(
    darkTheme: Boolean = false,
    isArabic: Boolean = false,
    themePreset: DzThemePreset = DzThemePreset.BEAUTY_LUXURY,
    renderTier: DzRenderTier = DzRenderTier.BALANCED,
    content: @Composable () -> Unit
) {
    val dzTokens = DzPaletteRegistry.resolve(preset = themePreset, darkTheme = darkTheme)
    val colorScheme = dzTokens.colors.toMaterial3ColorScheme()
    val shapes = dzTokens.radius.toMaterial3Shapes()
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    val typography = buildBeautizyTypography(isArabic)

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalDzDesignTokens provides dzTokens,
        LocalDzRenderTier provides renderTier
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
