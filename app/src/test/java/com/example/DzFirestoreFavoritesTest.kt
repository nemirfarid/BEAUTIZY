package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.BeautizyCatalog
import com.example.data.FirestoreFavoriteSalon
import com.example.data.FirestoreFavoritesUiState
import com.example.data.UserPreferencesState
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.DzThemePreset
import com.example.ui.screens.FirestoreSalonsScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BeautizyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DzFirestoreFavoritesTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun test01_drawableKeyRoundTripAndFavoriteSalonToEstablishmentMapping() {
        val sample = BeautizyCatalog.establishments.first()
        val key = BeautizyCatalog.resolveDrawableKey(sample.heroImageRes)
        assertEquals(sample.heroImageRes, BeautizyCatalog.resolveDrawable(key))

        val saved = FirestoreFavoriteSalon(
            id = "est_alger_hydra_luxe",
            userId = "uid_user_1",
            establishmentId = "est_alger_hydra_luxe",
            establishmentNameFr = "Vero Signature — Hydra Alger",
            establishmentNameAr = "فيرو سيغنتشر — حيدرة الجزائر",
            establishmentNameEn = "Vero Signature — Hydra Algiers",
            communeNameFr = "Hydra",
            communeNameAr = "حيدرة",
            communeNameEn = "Hydra",
            wilayaCode = 16L,
            rating = 4.9,
            reviewCount = 205L,
            startingPriceDzd = 3000L,
            heroDrawableKey = "studio_serum"
        )
        val est = saved.toEstablishment()
        assertEquals("est_alger_hydra_luxe", est.id)
        assertEquals(16, est.wilayaCode)
        assertEquals(3000, est.startingPriceDzd)
        assertEquals(R.drawable.img_studio_serum_travertine_1796508670402, est.heroImageRes)
    }

    @Test
    fun test02_firestoreSalonCard_heartToggleUpdatesStateWithoutOpeningDetail() {
        val sampleSalons = BeautizyCatalog.establishments.take(2)
        val firstSalon = sampleSalons.first()
        var favoriteIds by mutableStateOf(emptySet<String>())
        var openedSalonId: String? = null

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = false,
                isArabic = false,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.BALANCED
            ) {
                FirestoreSalonsScreen(
                    strings = AppStrings.forLang("en"),
                    onOpenEstablishment = { openedSalonId = it },
                    establishmentsOverride = sampleSalons,
                    favoriteSalonIds = favoriteIds,
                    onToggleFavorite = { est ->
                        favoriteIds = if (est.id in favoriteIds) {
                            favoriteIds - est.id
                        } else {
                            favoriteIds + est.id
                        }
                    }
                )
            }
        }

        val favBtnTag = "firestore_salon_fav_btn_${firstSalon.id}"
        composeTestRule.onNodeWithTag(favBtnTag)
            .assertIsDisplayed()
            .assertContentDescriptionEquals("Save to favorites")
            .performClick()
        composeTestRule.waitForIdle()

        assertTrue(firstSalon.id in favoriteIds)
        assertEquals(null, openedSalonId)
        composeTestRule.onNodeWithTag(favBtnTag)
            .assertContentDescriptionEquals("Remove from favorites")

        // Toggle off again
        composeTestRule.onNodeWithTag(favBtnTag).performClick()
        composeTestRule.waitForIdle()
        assertTrue(firstSalon.id !in favoriteIds)

        // Card click still opens salon detail
        composeTestRule.onNodeWithTag("firestore_salon_card_${firstSalon.id}").performClick()
        composeTestRule.waitForIdle()
        assertEquals(firstSalon.id, openedSalonId)
    }

    @Test
    fun test03_profileSettings_displaysSavedFirestoreFavoritesAndSupportsOpenAndRemove() {
        val fav1 = FirestoreFavoriteSalon(
            id = "est_oran_vero_akid",
            userId = "uid_123",
            establishmentId = "est_oran_vero_akid",
            establishmentNameFr = "Maison Vero Luxe — Akid Lotfi",
            establishmentNameAr = "ميزون فيرو لوكس — العقيد لطفي",
            establishmentNameEn = "Maison Vero Luxe — Akid Lotfi",
            communeNameFr = "Bir El Djir",
            wilayaCode = 31L,
            rating = 4.9,
            reviewCount = 148L,
            startingPriceDzd = 2500L,
            heroDrawableKey = "hero_oran"
        )
        var favoritesList by mutableStateOf(listOf(fav1))
        var openedSalonId: String? = null
        var removedSalonId: String? = null

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = false,
                isArabic = false,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.BALANCED
            ) {
                ProfileSettingsScreen(
                    userPrefs = UserPreferencesState(languageCode = "fr", isDarkTheme = false),
                    strings = AppStrings.forLang("fr"),
                    favoritesCount = favoritesList.size,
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
                    firestoreFavoritesState = FirestoreFavoritesUiState.Success(favorites = favoritesList),
                    firebaseUserEmail = "amira@beautizy.dz",
                    onOpenFirestoreFavoriteSalon = { openedSalonId = it },
                    onRemoveFirestoreFavorite = { id ->
                        removedSalonId = id
                        favoritesList = favoritesList.filterNot { it.establishmentId == id }
                    }
                )
            }
        }

        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasTestTag("profile_firebase_favorites_section"))
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("profile_firebase_fav_card_est_oran_vero_akid")
            .assertIsDisplayed()
            .performClick()
        assertEquals("est_oran_vero_akid", openedSalonId)

        composeTestRule.onNodeWithTag("profile_remove_fav_est_oran_vero_akid")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals("est_oran_vero_akid", removedSalonId)
        composeTestRule.onNodeWithTag("profile_favorites_empty_state").assertIsDisplayed()
    }

    @Test
    fun test04_profileSettings_unauthenticatedAndArabicRtlFavoritesSection() {
        var signInClicked = false

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = true,
                isArabic = true,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.BALANCED
            ) {
                ProfileSettingsScreen(
                    userPrefs = UserPreferencesState(languageCode = "ar", isDarkTheme = true),
                    strings = AppStrings.forLang("ar"),
                    favoritesCount = 0,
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
                    firestoreFavoritesState = FirestoreFavoritesUiState.Unauthenticated,
                    onFirebaseGoogleSignIn = { signInClicked = true }
                )
            }
        }

        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasTestTag("profile_favorites_signin_btn"))
        composeTestRule.onNodeWithText("صالوناتي المفضلة").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_favorites_signin_btn")
            .assertIsDisplayed()
            .performClick()
        assertTrue(signInClicked)
    }
}
