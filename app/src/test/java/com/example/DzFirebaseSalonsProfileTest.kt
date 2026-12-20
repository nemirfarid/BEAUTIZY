package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.BeautizyCatalog
import com.example.data.FirestoreAppointment
import com.example.data.FirestoreAppointmentsUiState
import com.example.data.UserPreferencesState
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.DzThemePreset
import com.example.ui.screens.EstablishmentDetailScreen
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
class DzFirebaseSalonsProfileTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun test01_firestoreSalonsListClickAndDetailView_displaysGalleryWorkingHoursAndDirectBooking() {
        val sampleSalons = BeautizyCatalog.establishments.take(3)
        var openedSalonId by mutableStateOf<String?>(null)
        var directBookClicked = false

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = false,
                isArabic = false,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.BALANCED
            ) {
                if (openedSalonId == null) {
                    FirestoreSalonsScreen(
                        strings = AppStrings.forLang("fr"),
                        onOpenEstablishment = { openedSalonId = it },
                        establishmentsOverride = sampleSalons
                    )
                } else {
                    val est = sampleSalons.first { it.id == openedSalonId }
                    EstablishmentDetailScreen(
                        establishment = est,
                        customProServices = emptyList(),
                        proGallery = emptyList(),
                        strings = AppStrings.forLang("fr"),
                        isFavorite = false,
                        onToggleFavorite = {},
                        onSelectServiceForBooking = {},
                        onOpenProfessional = {},
                        onOpenFullGallery = {},
                        onDirectBook = { directBookClicked = true }
                    )
                }
            }
        }

        // Click first salon in LazyColumn
        val firstSalon = sampleSalons.first()
        composeTestRule.onNodeWithTag("firestore_salon_card_${firstSalon.id}")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(firstSalon.id, openedSalonId)

        // Verify detailed view displays working hours, direct booking button, and gallery of services
        composeTestRule.onNodeWithTag("est_detail_lazy_column")
            .performScrollToNode(hasTestTag("est_working_hours_card"))
        composeTestRule.onNodeWithTag("est_working_hours_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("est_detail_lazy_column")
            .performScrollToNode(hasTestTag("est_direct_book_btn"))
        composeTestRule.onNodeWithTag("est_direct_book_btn").assertIsDisplayed().performClick()
        assertTrue(directBookClicked)

        composeTestRule.onNodeWithTag("est_detail_lazy_column")
            .performScrollToNode(hasTestTag("est_services_gallery"))
        composeTestRule.onNodeWithTag("est_services_gallery").assertIsDisplayed()
    }

    @Test
    fun test02_profileSettings_firebaseAppointmentsUpcomingAndPastTabs() {
        val upcomingAppt = FirestoreAppointment(
            id = "appt_up_1",
            userId = "uid_123",
            ticketCode = "VRO-5501",
            establishmentId = "est_oran_vero_akid",
            establishmentNameFr = "Maison Vero Luxe Oran",
            serviceId = "srv_1",
            serviceNameFr = "Balayage Signature Or",
            dateLabel = "Sam 30 Nov",
            timeSlot = "14:00",
            priceDzd = 8500L,
            status = "UPCOMING"
        )
        val pastAppt = FirestoreAppointment(
            id = "appt_past_1",
            userId = "uid_123",
            ticketCode = "VRO-4402",
            establishmentId = "est_oran_dar_elhanna",
            establishmentNameFr = "Dar El Hanna Spa",
            serviceId = "srv_5",
            serviceNameFr = "Rituel Hammam Royal",
            dateLabel = "Jeu 21 Nov",
            timeSlot = "11:00",
            priceDzd = 5500L,
            status = "COMPLETED"
        )

        var cancelledId: String? = null
        var rebookedId: String? = null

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
                    favoritesCount = 2,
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
                    firestoreAppointmentsState = FirestoreAppointmentsUiState.Success(
                        upcoming = listOf(upcomingAppt),
                        past = listOf(pastAppt)
                    ),
                    firebaseUserEmail = "amira@beautizy.dz",
                    onCancelFirestoreAppointment = { cancelledId = it },
                    onRebookFirestoreAppointment = { rebookedId = it.id }
                )
            }
        }

        // Scroll to Firebase appointments section
        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasTestTag("profile_firebase_appointments_section"))
        composeTestRule.waitForIdle()

        // Upcoming tab shown by default
        composeTestRule.onNodeWithTag("profile_firebase_appt_card_appt_up_1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Maison Vero Luxe Oran").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_cancel_appt_appt_up_1").performClick()
        // A confirmation is asked first: nothing is cancelled yet.
        assertEquals(null, cancelledId)
        composeTestRule.onNodeWithTag("profile_cancel_appt_appt_up_1_confirm_btn").performClick()
        assertEquals("appt_up_1", cancelledId)

        // Switch to Past tab
        composeTestRule.onNodeWithTag("profile_appts_tab_past").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_firebase_appt_card_appt_past_1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Dar El Hanna Spa").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_rebook_appt_appt_past_1").performClick()
        assertEquals("appt_past_1", rebookedId)
    }

    @Test
    fun test03_profileSettings_unauthenticatedFirebaseShowsGoogleSignIn() {
        var signInClicked = false

        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = false,
                isArabic = false,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.BALANCED
            ) {
                ProfileSettingsScreen(
                    userPrefs = UserPreferencesState(languageCode = "en", isDarkTheme = false),
                    strings = AppStrings.forLang("en"),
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
                    firestoreAppointmentsState = FirestoreAppointmentsUiState.Unauthenticated,
                    onFirebaseGoogleSignIn = { signInClicked = true }
                )
            }
        }

        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasTestTag("profile_firebase_signin_btn"))
        composeTestRule.onNodeWithTag("profile_firebase_signin_btn").assertIsDisplayed().performClick()
        assertTrue(signInClicked)
    }
}
