package com.example

import android.content.Context
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import com.example.data.BeautizyPreferencesRepository
import com.example.data.DzDeviceTierDetector
import com.example.data.DzUiPreferencesRepository
import com.example.data.beautizyDataStore
import com.example.ui.factory.DzAdaptiveTheme
import com.example.ui.factory.DzContrastAudit
import com.example.ui.factory.DzDesignTokens
import com.example.ui.factory.DzPaletteRegistry
import com.example.ui.factory.DzRadiusTokens
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.DzThemePreset
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.LocalDzRenderTier
import com.example.ui.factory.toMaterial3ColorScheme
import com.example.ui.factory.toMaterial3Shapes
import com.example.ui.theme.BeautizyTheme
import com.example.ui.theme.VeroCharcoal
import com.example.ui.theme.VeroEspresso
import com.example.ui.theme.VeroGold
import com.example.ui.theme.VeroGoldDark
import com.example.ui.theme.VeroWarmIvory
import com.example.ui.theme.WarmLuxeShapes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DzPhase2BIntegrationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun test01_deviceTierDetector_lowRamThreshold3072MbReceivesLite() {
        assertEquals(
            DzRenderTier.LITE,
            DzDeviceTierDetector.detectSafeDefaultTier(
                totalRamMb = 1024L,
                isLowRamDevice = false,
                sdkInt = 34
            )
        )
        assertEquals(
            DzRenderTier.LITE,
            DzDeviceTierDetector.detectSafeDefaultTier(
                totalRamMb = 2048L,
                isLowRamDevice = false,
                sdkInt = 34
            )
        )
        assertEquals(
            DzRenderTier.LITE,
            DzDeviceTierDetector.detectSafeDefaultTier(
                totalRamMb = 3072L,
                isLowRamDevice = false,
                sdkInt = 35
            )
        )
        assertEquals(
            DzRenderTier.LITE,
            DzDeviceTierDetector.detectSafeDefaultTier(
                totalRamMb = 0L,
                isLowRamDevice = false,
                sdkInt = 36
            )
        )
    }

    @Test
    fun test02_deviceTierDetector_isLowRamFlagOrLegacyApiReceivesLite() {
        assertEquals(
            DzRenderTier.LITE,
            DzDeviceTierDetector.detectSafeDefaultTier(
                totalRamMb = 8192L,
                isLowRamDevice = true,
                sdkInt = 36
            )
        )
        assertEquals(
            DzRenderTier.LITE,
            DzDeviceTierDetector.detectSafeDefaultTier(
                totalRamMb = 6144L,
                isLowRamDevice = false,
                sdkInt = 27
            )
        )
    }

    @Test
    fun test03_deviceTierDetector_neverAutoSelectsRealisticEvenOnFlagship() {
        val ramSamples = listOf(1024L, 2048L, 3072L, 4096L, 6144L, 8192L, 12288L, 16384L, 24576L)
        val sdkSamples = listOf(24, 26, 27, 28, 30, 33, 34, 35, 36)

        for (ram in ramSamples) {
            for (sdk in sdkSamples) {
                for (lowRam in listOf(false, true)) {
                    val detected = DzDeviceTierDetector.detectSafeDefaultTier(
                        totalRamMb = ram,
                        isLowRamDevice = lowRam,
                        sdkInt = sdk
                    )
                    assertNotEquals(
                        "REALISTIC must never be auto-selected (ram=$ram, sdk=$sdk, lowRam=$lowRam)",
                        DzRenderTier.REALISTIC,
                        detected
                    )
                }
            }
        }

        assertEquals(
            DzRenderTier.BALANCED,
            DzDeviceTierDetector.detectSafeDefaultTier(
                totalRamMb = 4096L,
                isLowRamDevice = false,
                sdkInt = 28
            )
        )
        assertEquals(
            DzRenderTier.BALANCED,
            DzDeviceTierDetector.detectSafeDefaultTier(
                totalRamMb = 16384L,
                isLowRamDevice = false,
                sdkInt = 36
            )
        )
    }

    @Test
    fun test04_dataStoreIsolation_preserves16ExistingKeys_andSupportsManualRealisticAutoResetAndCorruptedFallback() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val existingRepo = BeautizyPreferencesRepository(context)

            // 1. Populate existing preferences (testing preservation of all 16 existing keys)
            existingRepo.setLanguage("ar")
            existingRepo.setDarkTheme(false)
            existingRepo.setOnboardingCompleted(true)
            existingRepo.setLocation(wilayaCode = 16, communeCode = "1601")
            existingRepo.setActiveRole("PROFESSIONAL")
            existingRepo.updateAccount(
                isLoggedIn = true,
                fullName = "Ines Khelifi",
                phone = "+213 551 00 22 33",
                email = "ines.khelifi@beautizy.dz"
            )
            existingRepo.setOfflineDemoMode(true)
            existingRepo.addLoyaltyPoints(60)
            existingRepo.setLastBackupLabel("BACKUP_PRE_2B_TEST")
            existingRepo.setAuthorizedRolesCsv("CUSTOMER,PROFESSIONAL")

            val baselineExisting = existingRepo.preferencesFlow.first()

            // Clear only our 2 new keys to start from a clean Phase 2B state
            context.beautizyDataStore.edit { prefs ->
                prefs.remove(stringPreferencesKey(DzUiPreferencesRepository.KEY_NAME_THEME_PRESET))
                prefs.remove(stringPreferencesKey(DzUiPreferencesRepository.KEY_NAME_RENDER_TIER))
            }

            // 2. Default state for fresh install is showcase BEAUTY_LUXURY + auto-detected BALANCED
            val balancedRepo = DzUiPreferencesRepository(
                context = context,
                autoTierProvider = { DzRenderTier.BALANCED }
            )
            val initialState = balancedRepo.uiPreferencesFlow.first()
            assertEquals(DzThemePreset.BEAUTY_LUXURY, initialState.themePreset)
            assertEquals(DzRenderTier.BALANCED, initialState.renderTier)
            assertTrue(initialState.isAutoDetectedTier)
            assertNull(initialState.manualRenderTierOverride)

            // 3. Explicit manual selection of WARM_LUXE and BEAUTY_LUXURY + REALISTIC works
            balancedRepo.setThemePreset(DzThemePreset.WARM_LUXE)
            assertEquals(DzThemePreset.WARM_LUXE, balancedRepo.uiPreferencesFlow.first().themePreset)
            balancedRepo.setThemePreset(DzThemePreset.BEAUTY_LUXURY)
            balancedRepo.setRenderTier(DzRenderTier.REALISTIC)
            val manualRealistic = balancedRepo.uiPreferencesFlow.first()
            assertEquals(DzThemePreset.BEAUTY_LUXURY, manualRealistic.themePreset)
            assertEquals(DzRenderTier.REALISTIC, manualRealistic.renderTier)
            assertFalse(manualRealistic.isAutoDetectedTier)
            assertEquals(DzRenderTier.REALISTIC, manualRealistic.manualRenderTierOverride)

            // 4. Explicit manual BALANCED is distinguishable from auto-detected BALANCED
            balancedRepo.setRenderTier(DzRenderTier.BALANCED)
            val manualBalanced = balancedRepo.uiPreferencesFlow.first()
            assertEquals(DzRenderTier.BALANCED, manualBalanced.renderTier)
            assertFalse(manualBalanced.isAutoDetectedTier)
            assertEquals(DzRenderTier.BALANCED, manualBalanced.manualRenderTierOverride)

            // 5. resetRenderTierToAuto() removes dz_ui_render_tier and restores auto-detected tier
            balancedRepo.resetRenderTierToAuto()
            val rawAfterReset = context.beautizyDataStore.data.first()
            assertNull(rawAfterReset[stringPreferencesKey(DzUiPreferencesRepository.KEY_NAME_RENDER_TIER)])
            val afterResetBalanced = balancedRepo.uiPreferencesFlow.first()
            assertEquals(DzThemePreset.BEAUTY_LUXURY, afterResetBalanced.themePreset)
            assertEquals(DzRenderTier.BALANCED, afterResetBalanced.renderTier)
            assertTrue(afterResetBalanced.isAutoDetectedTier)
            assertNull(afterResetBalanced.manualRenderTierOverride)

            // Also verify auto-detection resolves to LITE on a low-RAM device profile
            val lowRamRepo = DzUiPreferencesRepository(
                context = context,
                autoTierProvider = { DzRenderTier.LITE }
            )
            val afterResetLite = lowRamRepo.uiPreferencesFlow.first()
            assertEquals(DzRenderTier.LITE, afterResetLite.renderTier)
            assertTrue(afterResetLite.isAutoDetectedTier)
            assertNull(afterResetLite.manualRenderTierOverride)

            // Also verify defense-in-depth: even if autoTierProvider returned REALISTIC, repository clamps to BALANCED
            val guardedRepo = DzUiPreferencesRepository(
                context = context,
                autoTierProvider = { DzRenderTier.REALISTIC }
            )
            val guardedState = guardedRepo.uiPreferencesFlow.first()
            assertEquals(DzRenderTier.BALANCED, guardedState.renderTier)
            assertTrue(guardedState.isAutoDetectedTier)

            // 6. Corrupted / unknown string values fall back safely without throwing
            context.beautizyDataStore.edit { prefs ->
                prefs[stringPreferencesKey(DzUiPreferencesRepository.KEY_NAME_THEME_PRESET)] = "UNKNOWN_PRESET_###"
                prefs[stringPreferencesKey(DzUiPreferencesRepository.KEY_NAME_RENDER_TIER)] = "CORRUPTED_TIER_999"
            }
            val fallbackState = lowRamRepo.uiPreferencesFlow.first()
            assertEquals(DzThemePreset.BEAUTY_LUXURY, fallbackState.themePreset)
            assertEquals(DzRenderTier.LITE, fallbackState.renderTier)
            assertTrue(fallbackState.isAutoDetectedTier)
            assertNull(fallbackState.manualRenderTierOverride)

            // 7. Verify ALL 16 existing keys in BeautizyPreferencesRepository remained 100% intact
            val afterExisting = existingRepo.preferencesFlow.first()
            assertEquals(baselineExisting, afterExisting)
            assertEquals("ar", afterExisting.languageCode)
            assertFalse(afterExisting.isDarkTheme)
            assertTrue(afterExisting.hasCompletedOnboarding)
            assertEquals(16, afterExisting.selectedWilayaCode)
            assertEquals("1601", afterExisting.selectedCommuneCode)
            assertEquals("PROFESSIONAL", afterExisting.activeRole)
            assertTrue(afterExisting.isLoggedIn)
            assertEquals("Ines Khelifi", afterExisting.userFullName)
            assertEquals("+213 551 00 22 33", afterExisting.userPhone)
            assertEquals("ines.khelifi@beautizy.dz", afterExisting.userEmail)
            assertTrue(afterExisting.isOfflineDemoMode)
            assertEquals(baselineExisting.loyaltyPoints, afterExisting.loyaltyPoints)
            assertEquals("BACKUP_PRE_2B_TEST", afterExisting.lastBackupLabel)
            assertEquals("est_oran_vero_akid", afterExisting.ownedEstablishmentId)
            assertEquals("shop_vero_botanica_dz", afterExisting.ownedMerchantShopId)
            assertEquals("CUSTOMER,PROFESSIONAL", afterExisting.authorizedRolesCsv)
        }
    }

    @Test
    fun test05_material3ColorSchemeAndShapesMapping_allFourPalettesAndWcagContrast() {
        val palettes = listOf(
            "BeautyLuxuryLight" to DzPaletteRegistry.BeautyLuxuryLight,
            "BeautyLuxuryDark" to DzPaletteRegistry.BeautyLuxuryDark,
            "WarmLuxeLight" to DzPaletteRegistry.WarmLuxeLight,
            "WarmLuxeDark" to DzPaletteRegistry.WarmLuxeDark
        )

        for ((name, tokens) in palettes) {
            val scheme: ColorScheme = tokens.toMaterial3ColorScheme()
            assertEquals("$name primary", tokens.accentLightGold, scheme.primary)
            assertEquals("$name onPrimary", tokens.onGoldCta, scheme.onPrimary)
            assertEquals("$name secondary", tokens.accentRoseInk, scheme.secondary)
            assertEquals("$name secondaryContainer", tokens.accentRoseContainer, scheme.secondaryContainer)
            assertEquals("$name onSecondaryContainer", tokens.inkPrimary, scheme.onSecondaryContainer)
            assertEquals("$name tertiary", tokens.statusSuccess, scheme.tertiary)
            assertEquals("$name background", tokens.canvasBackground, scheme.background)
            assertEquals("$name onBackground", tokens.inkPrimary, scheme.onBackground)
            assertEquals("$name surface", tokens.surfaceCard, scheme.surface)
            assertEquals("$name onSurface", tokens.inkPrimary, scheme.onSurface)
            assertEquals("$name surfaceVariant", tokens.surfaceBeige, scheme.surfaceVariant)
            assertEquals("$name onSurfaceVariant", tokens.inkSecondary, scheme.onSurfaceVariant)
            assertEquals("$name outline", tokens.borderSubtle, scheme.outline)
            assertEquals("$name error", tokens.statusError, scheme.error)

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
            for ((pairName, pair) in m3Pairs) {
                val ratio = DzContrastAudit.contrastRatio(pair.first, pair.second)
                assertTrue(
                    "$name M3 $pairName contrast $ratio must be >= 4.5",
                    ratio >= DzContrastAudit.WCAG_AA_NORMAL_TEXT
                )
            }
        }

        val radius = DzRadiusTokens()
        val shapes = radius.toMaterial3Shapes()
        assertEquals(RoundedCornerShape(radius.badge), shapes.extraSmall)
        assertEquals(RoundedCornerShape(radius.input), shapes.small)
        assertEquals(RoundedCornerShape(radius.button), shapes.medium)
        assertEquals(RoundedCornerShape(radius.card), shapes.large)
        assertEquals(RoundedCornerShape(radius.sheet), shapes.extraLarge)
    }

    @Test
    fun test06_dzAdaptiveTheme_rtlArabicAndLtrFrenchComposition() {
        var rtlDirection: LayoutDirection? = null
        var rtlTokens: DzDesignTokens? = null
        var rtlTier: DzRenderTier? = null
        var rtlBackground: Color? = null

        var ltrDirection: LayoutDirection? = null
        var ltrTokens: DzDesignTokens? = null
        var ltrTier: DzRenderTier? = null
        var ltrBackground: Color? = null

        composeTestRule.setContent {
            DzAdaptiveTheme(
                preset = DzThemePreset.BEAUTY_LUXURY,
                darkTheme = false,
                isArabic = true,
                renderTier = DzRenderTier.LITE
            ) {
                rtlDirection = LocalLayoutDirection.current
                rtlTokens = LocalDzDesignTokens.current
                rtlTier = LocalDzRenderTier.current
                rtlBackground = MaterialTheme.colorScheme.background
                Text("العربية")
            }

            DzAdaptiveTheme(
                preset = DzThemePreset.BEAUTY_LUXURY,
                darkTheme = true,
                isArabic = false,
                renderTier = DzRenderTier.REALISTIC
            ) {
                ltrDirection = LocalLayoutDirection.current
                ltrTokens = LocalDzDesignTokens.current
                ltrTier = LocalDzRenderTier.current
                ltrBackground = MaterialTheme.colorScheme.background
                Text("Français")
            }
        }

        composeTestRule.waitForIdle()

        assertEquals(LayoutDirection.Rtl, rtlDirection)
        assertNotNull(rtlTokens)
        assertEquals(DzThemePreset.BEAUTY_LUXURY, rtlTokens?.preset)
        assertFalse(rtlTokens!!.colors.isDark)
        assertEquals(DzRenderTier.LITE, rtlTier)
        assertEquals(DzPaletteRegistry.BeautyLuxuryLight.canvasBackground, rtlBackground)

        assertEquals(LayoutDirection.Ltr, ltrDirection)
        assertNotNull(ltrTokens)
        assertEquals(DzThemePreset.BEAUTY_LUXURY, ltrTokens?.preset)
        assertTrue(ltrTokens!!.colors.isDark)
        assertEquals(DzRenderTier.REALISTIC, ltrTier)
        assertEquals(DzPaletteRegistry.BeautyLuxuryDark.canvasBackground, ltrBackground)
    }

    @Test
    fun test07_beautizyTheme_backwardsCompatibilityDefaultAndBeautyLuxuryOptIn() {
        var defaultPrimary: Color? = null
        var defaultBackground: Color? = null
        var defaultSurface: Color? = null
        var defaultShapes: Shapes? = null
        var defaultDirection: LayoutDirection? = null
        var defaultTokens: DzDesignTokens? = null
        var defaultTier: DzRenderTier? = null

        var lightArabicPrimary: Color? = null
        var lightArabicBackground: Color? = null
        var lightArabicDirection: LayoutDirection? = null

        var luxuryBackground: Color? = null
        var luxuryShapes: Shapes? = null
        var luxuryPreset: DzThemePreset? = null
        var luxuryTier: DzRenderTier? = null

        composeTestRule.setContent {
            // Exact legacy call signature: BeautizyTheme()
            BeautizyTheme {
                defaultPrimary = MaterialTheme.colorScheme.primary
                defaultBackground = MaterialTheme.colorScheme.background
                defaultSurface = MaterialTheme.colorScheme.surface
                defaultShapes = MaterialTheme.shapes
                defaultDirection = LocalLayoutDirection.current
                defaultTokens = LocalDzDesignTokens.current
                defaultTier = LocalDzRenderTier.current
                Text("Default Warm Luxe Dark")
            }

            // Legacy call with darkTheme = false, isArabic = true
            BeautizyTheme(darkTheme = false, isArabic = true) {
                lightArabicPrimary = MaterialTheme.colorScheme.primary
                lightArabicBackground = MaterialTheme.colorScheme.background
                lightArabicDirection = LocalLayoutDirection.current
                Text("Warm Luxe Light RTL")
            }

            // Explicit Phase 2B opt-in to BEAUTY_LUXURY + LITE
            BeautizyTheme(
                darkTheme = false,
                isArabic = false,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.LITE
            ) {
                luxuryBackground = MaterialTheme.colorScheme.background
                luxuryShapes = MaterialTheme.shapes
                luxuryPreset = LocalDzDesignTokens.current.preset
                luxuryTier = LocalDzRenderTier.current
                Text("Beauty Luxury Light")
            }
        }

        composeTestRule.waitForIdle()

        // Default showcase BeautizyTheme() -> BEAUTY_LUXURY Light via unified DzPaletteRegistry
        assertEquals(DzPaletteRegistry.BeautyLuxuryLight.accentLightGold, defaultPrimary)
        assertEquals(DzPaletteRegistry.BeautyLuxuryLight.canvasBackground, defaultBackground)
        assertEquals(DzPaletteRegistry.BeautyLuxuryLight.surfaceCard, defaultSurface)
        assertEquals(WarmLuxeShapes, defaultShapes)
        assertEquals(LayoutDirection.Ltr, defaultDirection)
        assertEquals(DzThemePreset.BEAUTY_LUXURY, defaultTokens?.preset)
        assertEquals(DzRenderTier.BALANCED, defaultTier)

        // Arabic RTL + Light theme via unified DzPaletteRegistry
        assertEquals(DzPaletteRegistry.BeautyLuxuryLight.accentLightGold, lightArabicPrimary)
        assertEquals(DzPaletteRegistry.BeautyLuxuryLight.canvasBackground, lightArabicBackground)
        assertEquals(LayoutDirection.Rtl, lightArabicDirection)

        // Explicit BEAUTY_LUXURY + LITE active cleanly
        assertEquals(DzPaletteRegistry.BeautyLuxuryLight.canvasBackground, luxuryBackground)
        assertEquals(DzRadiusTokens().toMaterial3Shapes(), luxuryShapes)
        assertEquals(DzThemePreset.BEAUTY_LUXURY, luxuryPreset)
        assertEquals(DzRenderTier.LITE, luxuryTier)
    }
}
