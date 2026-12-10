package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.factory.DzContrastAudit
import com.example.ui.factory.DzPaletteRegistry
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.DzThemePreset
import com.example.ui.factory.toMaterial3ColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase 7 — Unit tests for DZ PREMIUM UI FACTORY V2 Design Tokens.
 * Verifies the 3 distinct luxury universes:
 * - BEAUTY_LUXURY ("Maison Éditoriale": Ivory Pearl #FDFBF8, Nude Satin #F2E6DC, Deep Plum #3A1F31, Champagne Gold #D6B779)
 * - WARM_LUXE ("Atelier Spa Couture": Alabaster #FAF6F1, Travertine #EDE2D6, Espresso #231917, Warm Taupe #8E7A6E)
 * - VELVET_NIGHT ("Nuit de Velours": Deep Plum #1B0F1A, Velvet Burgundy #3B1B2E, Champagne Gold #D6B779, Ivory Pearl #FDFBF8)
 * Validates Light & Dark distinction and mathematical WCAG 2.1 AA contrast (>= 4.5:1) across all 6 palettes.
 */
class DzPremiumDesignTokensTest {

    @Test
    fun verifyBeautyLuxuryLightPaletteAndWcagAaContrast() {
        val tokens = DzPaletteRegistry.resolve(DzThemePreset.BEAUTY_LUXURY, darkTheme = false)
        assertEquals(DzThemePreset.BEAUTY_LUXURY, tokens.preset)
        assertFalse(tokens.colors.isDark)

        // Verify Phase 7 Maison Éditoriale Light palette anchors
        assertEquals(Color(0xFFFDFBF8), tokens.colors.canvasBackground) // Ivory Pearl
        assertEquals(Color(0xFFF2E6DC), tokens.colors.surfaceBeige)     // Nude Satin
        assertEquals(Color(0xFFFFFFFF), tokens.colors.surfaceCard)      // Pure Editorial Pearl
        assertEquals(Color(0xFFEBC0AE), tokens.colors.accentPeachSilk)  // Soft Peach
        assertEquals(Color(0xFF3A1F31), tokens.colors.accentLightGold)  // Deep Plum CTA
        assertEquals(Color(0xFFD6B779), tokens.colors.accentGoldTrim)   // Champagne Gold trim
        assertEquals(Color(0xFFC58F91), tokens.colors.accentRoseGold)   // Rose Gold
        assertEquals(Color(0xFF8E7A6E), tokens.colors.accentTaupe)      // Warm Taupe

        val audit = DzContrastAudit.auditPalette(tokens.colors)
        assertEquals(13, audit.size)
        audit.forEach { check ->
            assertTrue(
                "BeautyLuxuryLight WCAG AA failed for ${check.pairName}: ratio=${"%.2f".format(check.contrastRatio)}",
                check.meetsWcagAaNormal
            )
        }
    }

    @Test
    fun verifyBeautyLuxuryDarkPaletteAndWcagAaContrast() {
        val tokens = DzPaletteRegistry.resolve(DzThemePreset.BEAUTY_LUXURY, darkTheme = true)
        assertEquals(DzThemePreset.BEAUTY_LUXURY, tokens.preset)
        assertTrue(tokens.colors.isDark)
        assertEquals(Color(0xFF231521), tokens.colors.canvasBackground) // Deep Velvety Plum (zero black)
        assertEquals(Color(0xFF472C41), tokens.colors.surfaceElevated)  // Editorial Plum
        assertEquals(Color(0xFFD6B779), tokens.colors.accentLightGold)  // Champagne Gold CTA
        assertEquals(Color(0xFFFDFBF8), tokens.colors.inkPrimary)       // Ivory Pearl ink

        val audit = DzContrastAudit.auditPalette(tokens.colors)
        assertEquals(13, audit.size)
        audit.forEach { check ->
            assertTrue(
                "BeautyLuxuryDark WCAG AA failed for ${check.pairName}: ratio=${"%.2f".format(check.contrastRatio)}",
                check.meetsWcagAaNormal
            )
        }
    }

    @Test
    fun verifyWarmLuxeDarkAndLightAndDistinctionAndWcagAaContrast() {
        val warmDark = DzPaletteRegistry.resolve(DzThemePreset.WARM_LUXE, darkTheme = true)
        assertEquals(Color(0xFF1F1715), warmDark.colors.canvasBackground) // Espresso Nocturne
        assertEquals(Color(0xFF41312C), warmDark.colors.surfaceElevated)  // Warm Umber
        assertEquals(Color(0xFFD6B779), warmDark.colors.accentLightGold)  // Champagne Gold
        assertEquals(Color(0xFFC58F91), warmDark.colors.accentRoseGold)   // Rose Gold
        assertEquals(Color(0xFFFAF6F1), warmDark.colors.inkPrimary)       // Alabaster ink

        val warmDarkAudit = DzContrastAudit.auditPalette(warmDark.colors)
        warmDarkAudit.forEach { check ->
            assertTrue(
                "WarmLuxeDark WCAG AA failed for ${check.pairName}: ratio=${"%.2f".format(check.contrastRatio)}",
                check.meetsWcagAaNormal
            )
        }

        val warmLight = DzPaletteRegistry.resolve(DzThemePreset.WARM_LUXE, darkTheme = false)
        assertEquals(Color(0xFFFAF6F1), warmLight.colors.canvasBackground) // Alabaster Sand
        assertEquals(Color(0xFF231917), warmLight.colors.accentLightGold)  // Espresso Brown CTA
        assertEquals(Color(0xFF231917), warmLight.colors.inkPrimary)       // Espresso ink

        // Verify BEAUTY_LUXURY and WARM_LUXE are visually distinct in Light & Dark modes
        val luxuryLight = DzPaletteRegistry.resolve(DzThemePreset.BEAUTY_LUXURY, darkTheme = false)
        val luxuryDark = DzPaletteRegistry.resolve(DzThemePreset.BEAUTY_LUXURY, darkTheme = true)
        assertNotEquals(luxuryLight.colors.canvasBackground, warmLight.colors.canvasBackground)
        assertNotEquals(luxuryLight.colors.accentLightGold, warmLight.colors.accentLightGold)
        assertNotEquals(luxuryDark.colors.canvasBackground, warmDark.colors.canvasBackground)
        assertNotEquals(luxuryDark.colors.surfaceCard, warmDark.colors.surfaceCard)

        val warmLightAudit = DzContrastAudit.auditPalette(warmLight.colors)
        warmLightAudit.forEach { check ->
            assertTrue(
                "WarmLuxeLight WCAG AA failed for ${check.pairName}: ratio=${"%.2f".format(check.contrastRatio)}",
                check.meetsWcagAaNormal
            )
        }
    }

    @Test
    fun verifyVelvetNightUniverseLightAndDarkAndWcagAaContrast() {
        val velvetDark = DzPaletteRegistry.resolve(DzThemePreset.VELVET_NIGHT, darkTheme = true)
        assertEquals(DzThemePreset.VELVET_NIGHT, velvetDark.preset)
        assertTrue(velvetDark.colors.isDark)
        assertEquals(Color(0xFF1B0F1A), velvetDark.colors.canvasBackground) // Deep Plum (zero black)
        assertEquals(Color(0xFF3B1B2E), velvetDark.colors.surfaceElevated)  // Velvet Burgundy
        assertEquals(Color(0xFFD6B779), velvetDark.colors.accentLightGold)  // Champagne Gold CTA
        assertEquals(Color(0xFFFDFBF8), velvetDark.colors.inkPrimary)       // Ivory Pearl ink

        val velvetLight = DzPaletteRegistry.resolve(DzThemePreset.VELVET_NIGHT, darkTheme = false)
        assertEquals(DzThemePreset.VELVET_NIGHT, velvetLight.preset)
        assertFalse(velvetLight.colors.isDark)
        assertEquals(Color(0xFFF8EFF3), velvetLight.colors.canvasBackground)
        assertEquals(Color(0xFF5C233B), velvetLight.colors.accentLightGold) // Velvet Burgundy CTA

        // Verify VELVET_NIGHT is distinct from both BEAUTY_LUXURY & WARM_LUXE
        val luxuryDark = DzPaletteRegistry.resolve(DzThemePreset.BEAUTY_LUXURY, darkTheme = true)
        val warmDark = DzPaletteRegistry.resolve(DzThemePreset.WARM_LUXE, darkTheme = true)
        assertNotEquals(luxuryDark.colors.canvasBackground, velvetDark.colors.canvasBackground)
        assertNotEquals(warmDark.colors.canvasBackground, velvetDark.colors.canvasBackground)
        assertNotEquals(luxuryDark.colors.surfaceElevated, velvetDark.colors.surfaceElevated)

        listOf("VelvetNightLight" to velvetLight.colors, "VelvetNightDark" to velvetDark.colors).forEach { (name, colors) ->
            DzContrastAudit.auditPalette(colors).forEach { check ->
                assertTrue(
                    "$name WCAG AA failed for ${check.pairName}: ratio=${"%.2f".format(check.contrastRatio)}",
                    check.meetsWcagAaNormal
                )
            }
            val scheme = colors.toMaterial3ColorScheme()
            val m3Pairs = listOf(
                "primary/onPrimary" to (scheme.onPrimary to scheme.primary),
                "primaryContainer/onPrimaryContainer" to (scheme.onPrimaryContainer to scheme.primaryContainer),
                "secondary/onSecondary" to (scheme.onSecondary to scheme.secondary),
                "secondaryContainer/onSecondaryContainer" to (scheme.onSecondaryContainer to scheme.secondaryContainer),
                "tertiary/onTertiary" to (scheme.onTertiary to scheme.tertiary),
                "background/onBackground" to (scheme.onBackground to scheme.background),
                "surface/onSurface" to (scheme.onSurface to scheme.surface),
                "surfaceVariant/onSurfaceVariant" to (scheme.onSurfaceVariant to scheme.surfaceVariant),
                "error/onError" to (scheme.onError to scheme.error)
            )
            m3Pairs.forEach { (pairName, pair) ->
                val ratio = DzContrastAudit.contrastRatio(pair.first, pair.second)
                assertTrue(
                    "$name M3 $pairName contrast $ratio must be >= 4.5",
                    ratio >= DzContrastAudit.WCAG_AA_NORMAL_TEXT
                )
            }
        }
    }

    @Test
    fun verifySpacingRadiusMotionAccessibilityAndEnumParsing() {
        val tokens = DzPaletteRegistry.resolve(DzThemePreset.BEAUTY_LUXURY, darkTheme = false)
        assertTrue(tokens.spacing.minTouchTarget >= 48.dp)
        assertEquals(4.dp, tokens.spacing.xxs)
        assertEquals(8.dp, tokens.spacing.xs)
        assertEquals(16.dp, tokens.spacing.md)
        assertEquals(20.dp, tokens.radius.card)
        assertEquals(0.97f, tokens.motion.pressScaleFactor, 0.0001f)

        assertEquals(DzThemePreset.BEAUTY_LUXURY, DzThemePreset.fromKey("BEAUTY_LUXURY"))
        assertEquals(DzThemePreset.WARM_LUXE, DzThemePreset.fromKey("warm_luxe"))
        assertEquals(DzThemePreset.VELVET_NIGHT, DzThemePreset.fromKey("velvet_night"))
        assertEquals(DzThemePreset.BEAUTY_LUXURY, DzThemePreset.fromKey("UNKNOWN_VALUE"))

        assertEquals(DzRenderTier.LITE, DzRenderTier.fromKey("LITE"))
        assertEquals(DzRenderTier.BALANCED, DzRenderTier.fromKey("BALANCED"))
        assertEquals(DzRenderTier.REALISTIC, DzRenderTier.fromKey("realistic"))
        assertEquals(DzRenderTier.BALANCED, DzRenderTier.fromKey(null))
    }

    @Test
    fun verifyWcagMathReferenceBlackWhiteContrastIs21To1() {
        val ratio = DzContrastAudit.contrastRatio(Color.Black, Color.White)
        assertEquals(21.0, ratio, 0.01)
    }
}
