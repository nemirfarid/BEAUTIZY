package com.example.ui.factory

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * DZ PREMIUM UI FACTORY V2 — Phase 7 Ultra-Luxury Design Revolution.
 *
 * Official brand palette anchors:
 * - Ivory Pearl    : #FDFBF8
 * - Alabaster Sand : #FAF6F1
 * - Nude Satin     : #F2E6DC
 * - Soft Peach     : #EBC0AE
 * - Champagne Gold : #D6B779
 * - Rose Gold      : #C58F91
 * - Dusty Rose     : #B87B84
 * - Warm Taupe     : #8E7A6E
 * - Velvet Burgundy: #3B1B2E / #2A1525
 * - Deep Plum      : #3A1F31 / #1B0F1A
 * - Espresso Brown : #231917
 *
 * Three genuinely distinct visual universes, each supporting Light & Dark modes with WCAG 2.1 AA (>= 4.5:1):
 * - [DzThemePreset.BEAUTY_LUXURY]: "Maison Éditoriale" — Ivory Pearl (#FDFBF8), crisp #FFFFFF surfaces,
 *   Nude Satin pedestals (#F2E6DC), Deep Plum (#3A1F31) couture CTAs & Champagne Gold (#D6B779) jewelry trims;
 *   Dark = Deep Velvety Plum (#231521). Default showcase identity.
 * - [DzThemePreset.WARM_LUXE]: "Atelier Spa Couture" — Alabaster Sand (#FAF6F1), Travertine Satin (#EDE2D6),
 *   Architectural Espresso (#231917) CTAs & Warm Taupe (#8E7A6E) + Soft Peach (#EBC0AE);
 *   Dark = Espresso Nocturne (#1F1715).
 * - [DzThemePreset.VELVET_NIGHT]: "Nuit de Velours" — Atmospheric Deep Plum (#1B0F1A) & Velvet Burgundy
 *   (#2F1829 / #3B1B2E) with luminous Champagne Gold (#D6B779) CTAs & Dusty Rose; Light = Boudoir Rose Porcelain.
 */
enum class DzThemePreset(val key: String) {
    BEAUTY_LUXURY("BEAUTY_LUXURY"),
    WARM_LUXE("WARM_LUXE"),
    VELVET_NIGHT("VELVET_NIGHT");

    companion object {
        fun fromKey(key: String?): DzThemePreset {
            return entries.find { it.key.equals(key?.trim(), ignoreCase = true) } ?: BEAUTY_LUXURY
        }
    }
}

/**
 * Adaptive rendering tier distinguishing 2D low-RAM mode, 2.5D satin editorial effects,
 * and enriched specular highlight mode (all 100% native Jetpack Compose, 0 DA).
 */
enum class DzRenderTier(val key: String) {
    LITE("LITE"),
    BALANCED("BALANCED"),
    REALISTIC("REALISTIC");

    companion object {
        fun fromKey(key: String?): DzRenderTier {
            return entries.find { it.key.equals(key?.trim(), ignoreCase = true) } ?: BALANCED
        }
    }
}

@Immutable
data class DzColorTokens(
    val canvasBackground: Color,
    val surfaceBeige: Color,
    val surfaceCard: Color,
    val surfaceElevated: Color,
    val accentRoseContainer: Color,
    val accentRoseInk: Color,
    val accentPeachSilk: Color,
    val accentChampagne: Color,
    val accentLightGold: Color,
    val accentGoldInk: Color,
    val onGoldCta: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val glassFill: Color,
    val glassBorder: Color,
    val satinGradientStart: Color,
    val satinGradientEnd: Color,
    val borderSubtle: Color,
    val shadowAmbient: Color,
    val statusSuccess: Color,
    val statusWarning: Color,
    val statusError: Color,
    val isDark: Boolean,
    val accentRoseGold: Color = Color(0xFFC58F91),
    val accentTaupe: Color = Color(0xFF8E7A6E),
    val accentPlumLuxury: Color = Color(0xFF3A1F31),
    val accentGoldTrim: Color = Color(0xFFD6B779),
    val accentBurgundy: Color = Color(0xFF3B1B2E),
    val accentDustyRose: Color = Color(0xFFB87B84)
)

@Immutable
data class DzSpacingTokens(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 32.dp,
    val xxl: Dp = 48.dp,
    val minTouchTarget: Dp = 48.dp
)

@Immutable
data class DzRadiusTokens(
    val badge: Dp = 8.dp,
    val input: Dp = 14.dp,
    val button: Dp = 16.dp,
    val card: Dp = 20.dp,
    val sheet: Dp = 28.dp,
    val pill: Dp = 999.dp
)

@Immutable
data class DzElevationTokens(
    val flat: Dp = 0.dp,
    val subtle: Dp = 2.dp,
    val softCard: Dp = 4.dp,
    val floatingBar: Dp = 8.dp,
    val modalSheet: Dp = 12.dp
)

@Immutable
data class DzMotionTokens(
    val pressScaleFactor: Float = 0.97f,
    val pressDampingRatio: Float = 0.75f,
    val pressStiffness: Float = 400f,
    val transitionDurationMs: Int = 220,
    val shimmerDurationMs: Int = 1100
)

@Immutable
data class DzDesignTokens(
    val preset: DzThemePreset,
    val colors: DzColorTokens,
    val spacing: DzSpacingTokens = DzSpacingTokens(),
    val radius: DzRadiusTokens = DzRadiusTokens(),
    val elevation: DzElevationTokens = DzElevationTokens(),
    val motion: DzMotionTokens = DzMotionTokens()
)

object DzPaletteRegistry {

    /**
     * Universe 1 — BEAUTY_LUXURY ("Maison Éditoriale" — Light Showcase).
     * Luminous Ivory Pearl (#FDFBF8) canvas, crisp White editorial surfaces, Nude Satin (#F2E6DC)
     * cosmetic pedestals, Deep Plum (#3A1F31) signature CTAs, and Champagne Gold (#D6B779) jewelry trims.
     */
    val BeautyLuxuryLight = DzColorTokens(
        canvasBackground = Color(0xFFFDFBF8),   // Official Ivory Pearl
        surfaceBeige = Color(0xFFF2E6DC),       // Official Nude Satin pedestal
        surfaceCard = Color(0xFFFFFFFF),        // Crisp Editorial Pearl Card
        surfaceElevated = Color(0xFFFFFDF9),    // Luminous Ivory Highlight
        accentRoseContainer = Color(0xFFF4DCE0),// Soft Blush Rose silk
        accentRoseInk = Color(0xFF7D3E4C),      // Deep Dusty Rose ink (>= 6.2:1)
        accentPeachSilk = Color(0xFFEBC0AE),    // Official Soft Peach highlight
        accentChampagne = Color(0xFFEAD7B7),    // Champagne silk container
        accentLightGold = Color(0xFF3A1F31),    // Deep Plum couture primary CTA
        accentGoldInk = Color(0xFF6B4D16),      // Burnished Champagne Bronze ink (>= 6.1:1)
        onGoldCta = Color(0xFFFDFBF8),          // Ivory Pearl ink on Deep Plum CTA (>= 13.5:1)
        inkPrimary = Color(0xFF241620),         // Deep Plum-Charcoal ink
        inkSecondary = Color(0xFF5D4B4A),       // Refined Taupe-Cocoa ink
        glassFill = Color(0xEBFFFFFF),          // Translucent Pearl dock glass
        glassBorder = Color(0x66D6B779),        // Delicate Champagne Gold hairline
        satinGradientStart = Color(0xFFFFFFFF), // Pearl sheen
        satinGradientEnd = Color(0xFFF8F1EB),   // Whisper Ivory tail
        borderSubtle = Color(0xFFEADFD6),       // Whisper Nude hairline
        shadowAmbient = Color(0x143A1F31),      // Warm Plum-tinted ambient shadow
        statusSuccess = Color(0xFF1F6245),      // Accessible deep emerald
        statusWarning = Color(0xFF85490E),      // Accessible warm amber
        statusError = Color(0xFFA32F35),        // Accessible couture crimson
        isDark = false,
        accentRoseGold = Color(0xFFC58F91),     // Official Rose Gold
        accentTaupe = Color(0xFF8E7A6E),        // Official Warm Taupe
        accentPlumLuxury = Color(0xFF3A1F31),   // Deep Plum
        accentGoldTrim = Color(0xFFD6B779),     // Official Champagne Gold trim
        accentBurgundy = Color(0xFF5C233B),
        accentDustyRose = Color(0xFFB87B84)
    )

    /**
     * Universe 1 — BEAUTY_LUXURY ("Maison Éditoriale" — Dark).
     * Deep Velvety Plum (#231521), Luminous Champagne Gold (#D6B779) CTAs & Powder Rose (#EDAFC0).
     */
    val BeautyLuxuryDark = DzColorTokens(
        canvasBackground = Color(0xFF231521),   // Deep Velvety Plum (zero black)
        surfaceBeige = Color(0xFF311E2D),       // Smoked Plum Satin
        surfaceCard = Color(0xFF392334),        // Plum Velvet Card
        surfaceElevated = Color(0xFF472C41),    // Editorial Plum Elevated
        accentRoseContainer = Color(0xFF5A3346),// Velvet Rose Container
        accentRoseInk = Color(0xFFEDAFC0),      // Luminous Rose Silk ink (>= 7.2:1)
        accentPeachSilk = Color(0xFFEBC0AE),    // Official Soft Peach highlight
        accentChampagne = Color(0xFF6B5361),    // Smoked Champagne Plum
        accentLightGold = Color(0xFFD6B779),    // Official Champagne Gold CTA
        accentGoldInk = Color(0xFFE9CFA0),      // Luminous Champagne ink (>= 7.5:1)
        onGoldCta = Color(0xFF21131E),          // Deep Plum-Velvet on Gold CTA (>= 8.6:1)
        inkPrimary = Color(0xFFFDFBF8),         // Official Ivory Pearl ink
        inkSecondary = Color(0xFFDCC9C4),       // Soft Rose-Taupe ink
        glassFill = Color(0xE0392334),          // Translucent Plum Velvet dock
        glassBorder = Color(0x77D6B779),        // Specular Champagne border
        satinGradientStart = Color(0xFF442A3E), // Plum Luxury top sheen
        satinGradientEnd = Color(0xFF331F2F),   // Velvety Plum tail
        borderSubtle = Color(0xFF553A4E),       // Whisper Plum hairline
        shadowAmbient = Color(0x4A140B13),      // Deep Plum ambient shadow
        statusSuccess = Color(0xFF7AD9AC),
        statusWarning = Color(0xFFF5BC78),
        statusError = Color(0xFFF69999),
        isDark = true,
        accentRoseGold = Color(0xFFC58F91),
        accentTaupe = Color(0xFF8E7A6E),
        accentPlumLuxury = Color(0xFF472C41),
        accentGoldTrim = Color(0xFFD6B779),
        accentBurgundy = Color(0xFF3B1B2E),
        accentDustyRose = Color(0xFFE5A4B4)
    )

    /**
     * Universe 2 — WARM_LUXE ("Atelier Spa Couture" — Light).
     * Architectural Alabaster Sand (#FAF6F1), Travertine Satin (#EDE2D6), Espresso Brown (#231917) CTAs,
     * Warm Taupe (#8E7A6E), Soft Peach (#EBC0AE) & Champagne Gold (#D6B779).
     */
    val WarmLuxeLight = DzColorTokens(
        canvasBackground = Color(0xFFFAF6F1),   // Alabaster Sand
        surfaceBeige = Color(0xFFEDE2D6),       // Travertine Satin pedestal
        surfaceCard = Color(0xFFFFFDF9),        // Warm Silk Card
        surfaceElevated = Color(0xFFFFFFFF),    // Pure Marble Elevated
        accentRoseContainer = Color(0xFFF2DDD3),// Terracotta Peach Silk
        accentRoseInk = Color(0xFF7B4837),      // Spiced Terracotta Taupe ink (>= 5.6:1)
        accentPeachSilk = Color(0xFFEBC0AE),    // Official Soft Peach
        accentChampagne = Color(0xFFE6D4B5),    // Travertine Champagne silk
        accentLightGold = Color(0xFF231917),    // Architectural Espresso Brown CTA
        accentGoldInk = Color(0xFF694B14),      // Deep Antique Gold ink (>= 6.0:1)
        onGoldCta = Color(0xFFFAF6F1),          // Warm Alabaster ink on Espresso CTA (>= 14:1)
        inkPrimary = Color(0xFF231917),         // Official Espresso Brown ink
        inkSecondary = Color(0xFF5E4E46),       // Warm Taupe-Espresso ink
        glassFill = Color(0xEBFFFDF9),          // Translucent Marble glass
        glassBorder = Color(0x668E7A6E),        // Warm Taupe hairline
        satinGradientStart = Color(0xFFFFFFFF), // Silk top highlight
        satinGradientEnd = Color(0xFFF3EAE0),   // Travertine tail
        borderSubtle = Color(0xFFE3D5C9),       // Soft Travertine hairline
        shadowAmbient = Color(0x16231917),      // Espresso ambient shadow
        statusSuccess = Color(0xFF1F6144),
        statusWarning = Color(0xFF83480F),
        statusError = Color(0xFFA23135),
        isDark = false,
        accentRoseGold = Color(0xFFC58F91),
        accentTaupe = Color(0xFF8E7A6E),        // Official Warm Taupe
        accentPlumLuxury = Color(0xFF493342),
        accentGoldTrim = Color(0xFFD6B779),
        accentBurgundy = Color(0xFF6B3E2E),
        accentDustyRose = Color(0xFFC58F91)
    )

    /**
     * Universe 2 — WARM_LUXE ("Atelier Spa Couture" — Dark).
     * Espresso Nocturne (#1F1715), Roasted Umber surfaces (#332622 / #41312C),
     * Champagne Gold (#D6B779) CTAs & Soft Peach (#ECC1AE) accents. Zero pure black.
     */
    val WarmLuxeDark = DzColorTokens(
        canvasBackground = Color(0xFF1F1715),   // Espresso Nocturne (zero black)
        surfaceBeige = Color(0xFF2B201D),       // Smoked Walnut Satin
        surfaceCard = Color(0xFF332622),        // Roasted Espresso Card
        surfaceElevated = Color(0xFF41312C),    // Warm Umber Elevated
        accentRoseContainer = Color(0xFF543931),// Terracotta Velvet Container
        accentRoseInk = Color(0xFFECC1AE),      // Luminous Soft Peach ink (>= 9.0:1)
        accentPeachSilk = Color(0xFFEBC0AE),    // Official Soft Peach
        accentChampagne = Color(0xFF5B4A41),    // Smoked Bronze-Taupe
        accentLightGold = Color(0xFFD6B779),    // Official Champagne Gold CTA
        accentGoldInk = Color(0xFFE9CFA0),      // Luminous Champagne ink (>= 7.8:1)
        onGoldCta = Color(0xFF1F1715),          // Espresso Nocturne on Gold CTA (>= 9.0:1)
        inkPrimary = Color(0xFFFAF6F1),         // Warm Alabaster ink
        inkSecondary = Color(0xFFD8C6BA),       // Warm Sand-Taupe ink
        glassFill = Color(0xE0332622),          // Translucent Espresso glass
        glassBorder = Color(0x77D6B779),        // Champagne Gold specular hairline
        satinGradientStart = Color(0xFF3D2E29), // Warm Umber sheen
        satinGradientEnd = Color(0xFF2A1F1C),   // Walnut dark tail
        borderSubtle = Color(0xFF4E3D37),       // Smoked Umber hairline
        shadowAmbient = Color(0x4E120C0A),      // Deep Espresso shadow
        statusSuccess = Color(0xFF75D6A8),
        statusWarning = Color(0xFFF4BA74),
        statusError = Color(0xFFF49393),
        isDark = true,
        accentRoseGold = Color(0xFFC58F91),
        accentTaupe = Color(0xFF8E7A6E),
        accentPlumLuxury = Color(0xFF493342),
        accentGoldTrim = Color(0xFFD6B779),
        accentBurgundy = Color(0xFF543931),
        accentDustyRose = Color(0xFFEBC0AE)
    )

    /**
     * Universe 3 — VELVET_NIGHT ("Nuit de Velours" — Light Boudoir Edition).
     * Rose-Porcelain Silk (#F8EFF3), Blush Satin (#ECD9E2), Velvet Burgundy (#5C233B) primary CTAs,
     * Deep Plum (#1B0F1A) ink & Champagne Gold (#D6B779) trims.
     */
    val VelvetNightLight = DzColorTokens(
        canvasBackground = Color(0xFFF8EFF3),   // Rose Porcelain Boudoir canvas
        surfaceBeige = Color(0xFFECD9E2),       // Velvet Blush Satin pedestal
        surfaceCard = Color(0xFFFFFFFF),        // Crisp Ivory-Rose Card
        surfaceElevated = Color(0xFFFFFBFD),    // Luminous Boudoir White
        accentRoseContainer = Color(0xFFF0D0DC),// Dusty Rose Silk container
        accentRoseInk = Color(0xFF752E4B),      // Deep Burgundy-Rose ink (>= 6.5:1)
        accentPeachSilk = Color(0xFFEBC0AE),    // Official Soft Peach
        accentChampagne = Color(0xFFEAD2B5),    // Champagne Rose Silk
        accentLightGold = Color(0xFF5C233B),    // Velvet Burgundy Couture CTA
        accentGoldInk = Color(0xFF6A4B14),      // Burnished Gold ink (>= 5.7:1)
        onGoldCta = Color(0xFFFDFBF8),          // Ivory Pearl on Velvet Burgundy CTA (>= 10.8:1)
        inkPrimary = Color(0xFF1B0F1A),         // Official Deep Plum ink
        inkSecondary = Color(0xFF593E4D),       // Dusty Plum-Taupe ink (>= 6.5:1)
        glassFill = Color(0xEBFFFBFD),          // Translucent Rose Porcelain dock
        glassBorder = Color(0x66D6B779),        // Champagne Gold hairline
        satinGradientStart = Color(0xFFFFFFFF), // Luminous sheen
        satinGradientEnd = Color(0xFFF5E7EE),   // Blush Rose tail
        borderSubtle = Color(0xFFE6D0DA),       // Whisper Blush hairline
        shadowAmbient = Color(0x181B0F1A),      // Deep Plum shadow
        statusSuccess = Color(0xFF1E6144),
        statusWarning = Color(0xFF83480F),
        statusError = Color(0xFFA22E3C),
        isDark = false,
        accentRoseGold = Color(0xFFC58F91),
        accentTaupe = Color(0xFF8E7A6E),
        accentPlumLuxury = Color(0xFF3B1B2E),
        accentGoldTrim = Color(0xFFD6B779),
        accentBurgundy = Color(0xFF5C233B),
        accentDustyRose = Color(0xFFB87B84)
    )

    /**
     * Universe 3 — VELVET_NIGHT ("Nuit de Velours" — Atmospheric Nocturne).
     * Deep Plum (#1B0F1A), Velvet Burgundy (#2F1829 / #3B1B2E), luminous Champagne Gold (#D6B779) CTAs,
     * Ivory Pearl (#FDFBF8) typography & Dusty Rose Silk (#F0B6C6). Zero pure black.
     */
    val VelvetNightDark = DzColorTokens(
        canvasBackground = Color(0xFF1B0F1A),   // Official Deep Plum (zero pure black)
        surfaceBeige = Color(0xFF281423),       // Deep Burgundy Satin
        surfaceCard = Color(0xFF2F1829),        // Velvet Burgundy Card
        surfaceElevated = Color(0xFF3B1B2E),    // Official Velvet Burgundy Elevated
        accentRoseContainer = Color(0xFF52263F),// Burgundy Rose Container
        accentRoseInk = Color(0xFFF0B6C6),      // Luminous Dusty Rose ink (>= 8.8:1)
        accentPeachSilk = Color(0xFFEBC0AE),    // Official Soft Peach highlight
        accentChampagne = Color(0xFF6B4759),    // Smoked Champagne-Burgundy
        accentLightGold = Color(0xFFD6B779),    // Official Champagne Gold CTA
        accentGoldInk = Color(0xFFEAD09C),      // Luminous Champagne ink (>= 9.4:1)
        onGoldCta = Color(0xFF1B0F1A),          // Deep Plum ink on Champagne CTA (>= 9.0:1)
        inkPrimary = Color(0xFFFDFBF8),         // Official Ivory Pearl ink
        inkSecondary = Color(0xFFDFC5CE),       // Powder Blush-Taupe ink (>= 9.8:1)
        glassFill = Color(0xE62F1829),          // Translucent Velvet Burgundy dock
        glassBorder = Color(0x88D6B779),        // Champagne Gold specular border
        satinGradientStart = Color(0xFF3B1B2E), // Velvet Burgundy sheen
        satinGradientEnd = Color(0xFF251220),   // Deep Plum tail
        borderSubtle = Color(0xFF4F2B41),       // Velvet Plum hairline
        shadowAmbient = Color(0x5A0F070E),      // Deepest Plum ambient shadow
        statusSuccess = Color(0xFF79D8AA),
        statusWarning = Color(0xFFF5BC78),
        statusError = Color(0xFFF69999),
        isDark = true,
        accentRoseGold = Color(0xFFC58F91),
        accentTaupe = Color(0xFF8E7A6E),
        accentPlumLuxury = Color(0xFF3B1B2E),
        accentGoldTrim = Color(0xFFD6B779),
        accentBurgundy = Color(0xFF3B1B2E),
        accentDustyRose = Color(0xFFF0B6C6)
    )

    fun resolve(preset: DzThemePreset, darkTheme: Boolean): DzDesignTokens {
        val colors = when (preset) {
            DzThemePreset.BEAUTY_LUXURY -> if (darkTheme) BeautyLuxuryDark else BeautyLuxuryLight
            DzThemePreset.WARM_LUXE -> if (darkTheme) WarmLuxeDark else WarmLuxeLight
            DzThemePreset.VELVET_NIGHT -> if (darkTheme) VelvetNightDark else VelvetNightLight
        }
        return DzDesignTokens(preset = preset, colors = colors)
    }
}

data class ContrastCheckPair(
    val pairName: String,
    val contrastRatio: Double,
    val meetsWcagAaNormal: Boolean,
    val meetsWcagAaLarge: Boolean
)

/**
 * WCAG 2.1 mathematical relative luminance and contrast verification engine.
 */
object DzContrastAudit {
    const val WCAG_AA_NORMAL_TEXT = 4.5
    const val WCAG_AA_LARGE_TEXT = 3.0

    fun relativeLuminance(color: Color): Double {
        fun linearize(channel: Float): Double {
            val c = channel.toDouble()
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        val r = linearize(color.red)
        val g = linearize(color.green)
        val b = linearize(color.blue)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    fun contrastRatio(foreground: Color, background: Color): Double {
        val l1 = relativeLuminance(foreground)
        val l2 = relativeLuminance(background)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun auditPalette(colors: DzColorTokens): List<ContrastCheckPair> {
        val pairs = listOf(
            "inkPrimary_on_canvas" to (colors.inkPrimary to colors.canvasBackground),
            "inkPrimary_on_surfaceCard" to (colors.inkPrimary to colors.surfaceCard),
            "inkPrimary_on_surfaceBeige" to (colors.inkPrimary to colors.surfaceBeige),
            "inkSecondary_on_canvas" to (colors.inkSecondary to colors.canvasBackground),
            "inkSecondary_on_surfaceCard" to (colors.inkSecondary to colors.surfaceCard),
            "accentRoseInk_on_surfaceCard" to (colors.accentRoseInk to colors.surfaceCard),
            "accentRoseInk_on_surfaceBeige" to (colors.accentRoseInk to colors.surfaceBeige),
            "accentGoldInk_on_surfaceCard" to (colors.accentGoldInk to colors.surfaceCard),
            "accentGoldInk_on_surfaceBeige" to (colors.accentGoldInk to colors.surfaceBeige),
            "onGoldCta_on_accentLightGold" to (colors.onGoldCta to colors.accentLightGold),
            "statusSuccess_on_surfaceCard" to (colors.statusSuccess to colors.surfaceCard),
            "statusWarning_on_surfaceCard" to (colors.statusWarning to colors.surfaceCard),
            "statusError_on_surfaceCard" to (colors.statusError to colors.surfaceCard)
        )
        return pairs.map { (name, pair) ->
            val ratio = contrastRatio(pair.first, pair.second)
            ContrastCheckPair(
                pairName = name,
                contrastRatio = ratio,
                meetsWcagAaNormal = ratio >= WCAG_AA_NORMAL_TEXT,
                meetsWcagAaLarge = ratio >= WCAG_AA_LARGE_TEXT
            )
        }
    }
}

val LocalDzDesignTokens = staticCompositionLocalOf<DzDesignTokens> {
    DzPaletteRegistry.resolve(DzThemePreset.BEAUTY_LUXURY, darkTheme = false)
}

val LocalDzRenderTier = staticCompositionLocalOf<DzRenderTier> {
    DzRenderTier.BALANCED
}
