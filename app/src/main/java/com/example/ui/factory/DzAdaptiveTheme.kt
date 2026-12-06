package com.example.ui.factory

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.ui.theme.buildBeautizyTypography

/**
 * DZ PREMIUM UI FACTORY V1 — Phase 2B (Adaptive Material 3 Theme Bridge).
 *
 * Derives Material 3 [ColorScheme] and [Shapes] strictly from the verified Phase 2A
 * [DzColorTokens] and [DzRadiusTokens] without inventing hardcoded colors.
 */
fun DzColorTokens.toMaterial3ColorScheme(): ColorScheme {
    return if (isDark) {
        darkColorScheme(
            primary = accentLightGold,
            onPrimary = onGoldCta,
            primaryContainer = surfaceElevated,
            onPrimaryContainer = accentGoldInk,
            secondary = accentRoseInk,
            onSecondary = onGoldCta,
            secondaryContainer = accentRoseContainer,
            onSecondaryContainer = inkPrimary,
            tertiary = statusSuccess,
            onTertiary = onGoldCta,
            tertiaryContainer = surfaceElevated,
            onTertiaryContainer = accentPeachSilk,
            background = canvasBackground,
            onBackground = inkPrimary,
            surface = surfaceCard,
            onSurface = inkPrimary,
            surfaceVariant = surfaceBeige,
            onSurfaceVariant = inkSecondary,
            outline = borderSubtle,
            outlineVariant = accentChampagne,
            error = statusError,
            onError = onGoldCta
        )
    } else {
        lightColorScheme(
            primary = accentLightGold,
            onPrimary = onGoldCta,
            primaryContainer = accentChampagne,
            onPrimaryContainer = inkPrimary,
            secondary = accentRoseInk,
            onSecondary = surfaceElevated,
            secondaryContainer = accentRoseContainer,
            onSecondaryContainer = inkPrimary,
            tertiary = statusSuccess,
            onTertiary = surfaceElevated,
            tertiaryContainer = accentPeachSilk,
            onTertiaryContainer = inkPrimary,
            background = canvasBackground,
            onBackground = inkPrimary,
            surface = surfaceCard,
            onSurface = inkPrimary,
            surfaceVariant = surfaceBeige,
            onSurfaceVariant = inkSecondary,
            outline = borderSubtle,
            outlineVariant = accentChampagne,
            error = statusError,
            onError = surfaceElevated
        )
    }
}

fun DzRadiusTokens.toMaterial3Shapes(): Shapes {
    return Shapes(
        extraSmall = RoundedCornerShape(badge),
        small = RoundedCornerShape(input),
        medium = RoundedCornerShape(button),
        large = RoundedCornerShape(card),
        extraLarge = RoundedCornerShape(sheet)
    )
}

/**
 * Adaptive theme composable providing Material 3 theming, RTL/LTR directionality,
 * [LocalDzDesignTokens], and [LocalDzRenderTier] for any [DzThemePreset].
 */
@Composable
fun DzAdaptiveTheme(
    preset: DzThemePreset = DzThemePreset.BEAUTY_LUXURY,
    darkTheme: Boolean = false,
    isArabic: Boolean = false,
    renderTier: DzRenderTier = DzRenderTier.BALANCED,
    content: @Composable () -> Unit
) {
    val tokens = DzPaletteRegistry.resolve(preset = preset, darkTheme = darkTheme)
    val colorScheme = tokens.colors.toMaterial3ColorScheme()
    val shapes = tokens.radius.toMaterial3Shapes()
    val typography = buildBeautizyTypography(isArabic)
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalDzDesignTokens provides tokens,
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
