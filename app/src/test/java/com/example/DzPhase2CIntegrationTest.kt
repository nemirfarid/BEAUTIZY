package com.example

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import com.example.data.BeautizyDatabase
import com.example.data.BeautizyPreferencesRepository
import com.example.data.DzUiPreferencesRepository
import com.example.data.DzUiPreferencesState
import com.example.data.UserPreferencesState
import com.example.data.beautizyDataStore
import com.example.ui.factory.DzPaletteRegistry
import com.example.ui.factory.DzPremiumSettingsSection
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.DzThemePreset
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.LocalDzRenderTier
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BeautizyTheme
import com.example.ui.theme.VeroWarmIvory
import com.example.ui.viewmodel.BeautizyViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DzPhase2CIntegrationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun awaitUiPrefs(
        context: Context,
        timeoutMs: Long = 5_000L,
        predicate: (DzUiPreferencesState) -> Boolean
    ): DzUiPreferencesState {
        val repo = DzUiPreferencesRepository(context)
        val deadline = System.currentTimeMillis() + timeoutMs
        var latest = runBlocking { repo.uiPreferencesFlow.first() }
        while (!predicate(latest) && System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(25L)
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            latest = runBlocking { repo.uiPreferencesFlow.first() }
        }
        return latest
    }

    @Test
    fun test01_persistenceAcrossSimulatedAppRestart_themeRenderTierAndAutoReset() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val context = application.applicationContext

        // Start cleanly on the 2 Phase 2B/2C keys only
        runBlocking {
            context.beautizyDataStore.edit { prefs ->
                prefs.remove(stringPreferencesKey(DzUiPreferencesRepository.KEY_NAME_THEME_PRESET))
                prefs.remove(stringPreferencesKey(DzUiPreferencesRepository.KEY_NAME_RENDER_TIER))
            }
        }

        // Session 1: user selects BEAUTY_LUXURY + REALISTIC via ViewModel
        val vmSession1 = BeautizyViewModel(application)
        assertNotEquals(DzRenderTier.REALISTIC, vmSession1.detectedAutoRenderTier)

        vmSession1.setDzThemePreset(DzThemePreset.BEAUTY_LUXURY)
        vmSession1.setDzRenderTier(DzRenderTier.REALISTIC)

        val persistedSession1 = awaitUiPrefs(context) { state ->
            state.themePreset == DzThemePreset.BEAUTY_LUXURY &&
                state.renderTier == DzRenderTier.REALISTIC &&
                !state.isAutoDetectedTier
        }
        assertEquals(DzThemePreset.BEAUTY_LUXURY, persistedSession1.themePreset)
        assertEquals(DzRenderTier.REALISTIC, persistedSession1.renderTier)
        assertFalse(persistedSession1.isAutoDetectedTier)
        assertEquals(DzRenderTier.REALISTIC, persistedSession1.manualRenderTierOverride)

        // Simulated App Close & Restart -> Session 2 (fresh ViewModel + fresh Repository instance)
        val vmSession2 = BeautizyViewModel(application)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        val restoredAfterRestart = runBlocking {
            DzUiPreferencesRepository(context).uiPreferencesFlow.first()
        }
        assertEquals(DzThemePreset.BEAUTY_LUXURY, restoredAfterRestart.themePreset)
        assertEquals(DzRenderTier.REALISTIC, restoredAfterRestart.renderTier)
        assertFalse(restoredAfterRestart.isAutoDetectedTier)
        assertEquals(DzRenderTier.REALISTIC, restoredAfterRestart.manualRenderTierOverride)

        // User resets render tier back to automatic detection
        vmSession2.resetDzRenderTierToAuto()
        val afterAutoReset = awaitUiPrefs(context) { state ->
            state.isAutoDetectedTier
        }
        assertTrue(afterAutoReset.isAutoDetectedTier)
        assertNull(afterAutoReset.manualRenderTierOverride)
        assertNotEquals(DzRenderTier.REALISTIC, afterAutoReset.renderTier)
        assertEquals(DzThemePreset.BEAUTY_LUXURY, afterAutoReset.themePreset)

        // Simulated App Close & Restart #2 -> Session 3 verifies auto mode persisted
        val persistedAfterSecondRestart = runBlocking {
            DzUiPreferencesRepository(context).uiPreferencesFlow.first()
        }
        assertTrue(persistedAfterSecondRestart.isAutoDetectedTier)
        assertNull(persistedAfterSecondRestart.manualRenderTierOverride)
        assertNotEquals(DzRenderTier.REALISTIC, persistedAfterSecondRestart.renderTier)
        assertEquals(DzThemePreset.BEAUTY_LUXURY, persistedAfterSecondRestart.themePreset)
    }

    @Test
    fun test02_existing16DataStoreKeysAndRoomDatabaseRemainIntactAfterPhase2COperations() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val context = application.applicationContext
        val existingPrefsRepo = BeautizyPreferencesRepository(context)

        val baselinePrefs = runBlocking {
            existingPrefsRepo.setLanguage("fr")
            existingPrefsRepo.setDarkTheme(true)
            existingPrefsRepo.setOnboardingCompleted(true)
            existingPrefsRepo.setLocation(31, "3101")
            existingPrefsRepo.setActiveRole("CUSTOMER")
            existingPrefsRepo.updateAccount(
                isLoggedIn = true,
                fullName = "Yasmine Benkhelil",
                phone = "+213 555 12 34 56",
                email = "yasmine@beautizy.dz"
            )
            existingPrefsRepo.setOfflineDemoMode(false)
            existingPrefsRepo.setLastBackupLabel("BACKUP_PHASE2C_GUARD")
            existingPrefsRepo.setAuthorizedRolesCsv("CUSTOMER,PROFESSIONAL,MERCHANT,ADMIN")
            existingPrefsRepo.preferencesFlow.first()
        }

        // Verify Room database opens cleanly at version 3 with all existing tables untouched
        val db = BeautizyDatabase.getInstance(context)
        val sqliteDb = db.openHelper.readableDatabase
        assertEquals(com.example.data.BeautizyDatabaseVersion.CURRENT, sqliteDb.version)

        // Perform Phase 2C operations through ViewModel
        val viewModel = BeautizyViewModel(application)
        viewModel.setDzThemePreset(DzThemePreset.BEAUTY_LUXURY)
        viewModel.setDzRenderTier(DzRenderTier.LITE)
        val updated = awaitUiPrefs(context) {
            it.themePreset == DzThemePreset.BEAUTY_LUXURY && it.renderTier == DzRenderTier.LITE
        }
        assertEquals(DzThemePreset.BEAUTY_LUXURY, updated.themePreset)
        assertEquals(DzRenderTier.LITE, updated.renderTier)

        viewModel.resetDzRenderTierToAuto()
        val reset = awaitUiPrefs(context) { it.isAutoDetectedTier }
        assertTrue(reset.isAutoDetectedTier)

        // Assert all 16 legacy DataStore keys are 100% preserved
        val afterPrefs = runBlocking { existingPrefsRepo.preferencesFlow.first() }
        assertEquals(baselinePrefs, afterPrefs)
        assertEquals(com.example.data.BeautizyDatabaseVersion.CURRENT, db.openHelper.readableDatabase.version)
    }

    @Test
    fun test03_premiumSettingsUi_interactiveThemeSwitchRenderTierAndResetAuto_frenchLtr() {
        var observedDirection: LayoutDirection? = null
        var observedPreset: DzThemePreset? = null
        var observedTier: DzRenderTier? = null
        var observedBackground: Color? = null

        composeTestRule.setContent {
            var uiState by remember {
                mutableStateOf(
                    DzUiPreferencesState(
                        themePreset = DzThemePreset.WARM_LUXE,
                        renderTier = DzRenderTier.BALANCED,
                        isAutoDetectedTier = true,
                        manualRenderTierOverride = null
                    )
                )
            }

            BeautizyTheme(
                darkTheme = false,
                isArabic = false,
                themePreset = uiState.themePreset,
                renderTier = uiState.renderTier
            ) {
                observedDirection = LocalLayoutDirection.current
                observedPreset = LocalDzDesignTokens.current.preset
                observedTier = LocalDzRenderTier.current
                observedBackground = MaterialTheme.colorScheme.background

                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    DzPremiumSettingsSection(
                        dzUiPrefs = uiState,
                        detectedAutoTier = DzRenderTier.BALANCED,
                        isDarkTheme = false,
                        strings = AppStrings.forLang("fr"),
                        onSelectThemePreset = { preset ->
                            uiState = uiState.copy(themePreset = preset)
                        },
                        onSelectRenderTier = { tier ->
                            uiState = uiState.copy(
                                renderTier = tier,
                                isAutoDetectedTier = false,
                                manualRenderTierOverride = tier
                            )
                        },
                        onResetRenderTierAuto = {
                            uiState = uiState.copy(
                                renderTier = DzRenderTier.BALANCED,
                                isAutoDetectedTier = true,
                                manualRenderTierOverride = null
                            )
                        }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(LayoutDirection.Ltr, observedDirection)
        assertEquals(DzThemePreset.WARM_LUXE, observedPreset)
        assertEquals(DzRenderTier.BALANCED, observedTier)
        assertEquals(DzPaletteRegistry.WarmLuxeLight.canvasBackground, observedBackground)
        composeTestRule.onNodeWithText("Niveau détecté automatiquement : BALANCED")
            .performScrollTo()
            .assertIsDisplayed()

        // 1. Switch theme to BEAUTY_LUXURY
        composeTestRule.onNodeWithTag("dz_theme_preset_beauty_luxury")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(DzThemePreset.BEAUTY_LUXURY, observedPreset)
        assertEquals(DzPaletteRegistry.BeautyLuxuryLight.canvasBackground, observedBackground)

        // 2. Switch render tier manually to REALISTIC
        composeTestRule.onNodeWithTag("dz_render_tier_realistic")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(DzRenderTier.REALISTIC, observedTier)
        composeTestRule.onNodeWithTag("dz_reset_render_tier_auto_btn")
            .performScrollTo()
            .assertIsDisplayed()

        // 3. Switch render tier manually to LITE
        composeTestRule.onNodeWithTag("dz_render_tier_lite")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(DzRenderTier.LITE, observedTier)

        // 4. Return to automatic detection
        composeTestRule.onNodeWithTag("dz_reset_render_tier_auto_btn")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(DzRenderTier.BALANCED, observedTier)

        // 5. Switch theme back to WARM_LUXE
        composeTestRule.onNodeWithTag("dz_theme_preset_warm_luxe")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(DzThemePreset.WARM_LUXE, observedPreset)
        assertEquals(DzPaletteRegistry.WarmLuxeLight.canvasBackground, observedBackground)
    }

    @Test
    fun test04_premiumSettingsUi_arabicRtlAndLowRamAutoTierDisplay() {
        var observedDirection: LayoutDirection? = null
        var observedPreset: DzThemePreset? = null
        var observedIsDark: Boolean? = null
        var observedTier: DzRenderTier? = null

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = true,
                isArabic = true,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.LITE
            ) {
                observedDirection = LocalLayoutDirection.current
                observedPreset = LocalDzDesignTokens.current.preset
                observedIsDark = LocalDzDesignTokens.current.colors.isDark
                observedTier = LocalDzRenderTier.current

                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    DzPremiumSettingsSection(
                        dzUiPrefs = DzUiPreferencesState(
                            themePreset = DzThemePreset.BEAUTY_LUXURY,
                            renderTier = DzRenderTier.LITE,
                            isAutoDetectedTier = true,
                            manualRenderTierOverride = null
                        ),
                        detectedAutoTier = DzRenderTier.LITE,
                        isDarkTheme = true,
                        strings = AppStrings.forLang("ar"),
                        onSelectThemePreset = {},
                        onSelectRenderTier = {},
                        onResetRenderTierAuto = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(LayoutDirection.Rtl, observedDirection)
        assertEquals(DzThemePreset.BEAUTY_LUXURY, observedPreset)
        assertEquals(true, observedIsDark)
        assertEquals(DzRenderTier.LITE, observedTier)
        composeTestRule.onNodeWithText("استوديو المظهر والأداء الفاخر")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("المستوى المكتشف تلقائياً: LITE")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun test05_profileSettingsScreen_coexistsCleanlyWithExistingControlsAndPremiumSection() {
        var clickedPreset: DzThemePreset? = null

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = true,
                isArabic = false,
                themePreset = DzThemePreset.WARM_LUXE,
                renderTier = DzRenderTier.BALANCED
            ) {
                ProfileSettingsScreen(
                    userPrefs = UserPreferencesState(languageCode = "fr", isDarkTheme = true),
                    strings = AppStrings.forLang("fr"),
                    favoritesCount = 3,
                    onLanguageChange = {},
                    onThemeChange = {},
                    onOfflineModeChange = {},
                    onRoleChange = {},
                    onOpenAuthAccount = {},
                    onOpenFavorites = {},
                    onOpenWilayaPicker = {},
                    onOpenProDashboard = {},
                    onOpenMerchantDashboard = {},
                    onOpenAdminModeration = {},
                    onOpenOnboarding = {},
                    dzUiPrefs = DzUiPreferencesState(
                        themePreset = DzThemePreset.WARM_LUXE,
                        renderTier = DzRenderTier.BALANCED,
                        isAutoDetectedTier = true
                    ),
                    detectedAutoRenderTier = DzRenderTier.BALANCED,
                    onDzThemePresetChange = { clickedPreset = it },
                    onDzRenderTierChange = {},
                    onResetDzRenderTierAuto = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        // Existing controls preserved at top of settings list
        composeTestRule.onNodeWithTag("profile_account_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_lang_fr_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_lang_ar_btn").assertIsDisplayed()

        // Scroll LazyColumn down to the Phase 2C PREMIUM section and click BEAUTY_LUXURY
        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasTestTag("dz_premium_settings_section"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dz_theme_preset_beauty_luxury").performClick()
        composeTestRule.waitForIdle()
        assertEquals(DzThemePreset.BEAUTY_LUXURY, clickedPreset)
    }
}
