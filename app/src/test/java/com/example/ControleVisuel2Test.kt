package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.example.data.AppointmentEntity
import com.example.data.BookingDates
import com.example.data.SalonRequestsUiState
import com.example.ui.components.ReceiptAppointmentCard
import com.example.ui.screens.SalonRequestsScreen
import com.example.ui.screens.ServerSalonsScreen
import com.example.ui.screens.roleLabel
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BeautizyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Defects of the second visual check and of its independent review (27 Dec 2026), kept from coming back. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class ControleVisuel2Test {

    @get:Rule
    val rule = createComposeRule()

    private fun upcoming() = AppointmentEntity(
        id = 1, ticketCode = "VRO-2901", establishmentId = "e", establishmentNameFr = "Maison Vero Luxe",
        establishmentNameAr = "ميزون فيرو", serviceId = "s", serviceNameFr = "Manucure gel", serviceNameAr = "مانيكير جل",
        stylistNameFr = "Yasmine", stylistNameAr = "ياسمين", dateLabel = "Sam 30 Nov", timeSlot = "09:30",
        priceDzd = 18500, status = "UPCOMING", customerPhone = "+213 551 00 11 22", notes = ""
    )

    /** V1: in every language the QR pass is there, on its own line under Annuler / Modifier. */
    private fun qrPassShown(lang: String) {
        rule.setContent {
            BeautizyTheme(isArabic = lang == "ar") {
                Column(Modifier.padding(16.dp)) {
                    ReceiptAppointmentCard(appointment = upcoming(), strings = AppStrings.forLang(lang),
                        onCancelClick = {}, onRebookClick = {}, onModifyClick = {})
                }
            }
        }
        val qr = rule.onNodeWithTag("qr_pass_btn_1").fetchSemanticsNode().boundsInRoot
        val cancel = rule.onNodeWithTag("cancel_booking_btn_1").fetchSemanticsNode().boundsInRoot
        val modify = rule.onNodeWithTag("modify_booking_btn_1").fetchSemanticsNode().boundsInRoot
        assertTrue("$lang: QR pass under the text buttons ($qr / $cancel)", qr.top >= cancel.bottom && qr.top >= modify.bottom)
        assertTrue("$lang: QR pass has a size", qr.width > 0f && qr.height > 0f)
    }

    @Test fun qrPass_fr() = qrPassShown("fr")
    @Test fun qrPass_ar() = qrPassShown("ar")
    @Test fun qrPass_en() = qrPassShown("en")

    /** V2: server days are written for people. */
    @Test fun isoDays() {
        assertEquals("Sam 09 Jan", BookingDates.isoDisplay("2027-01-09", "fr"))
        assertEquals("Sat 09 Jan", BookingDates.isoDisplay("2027-01-09", "en"))
        assertEquals("السبت 09 جانفي", BookingDates.isoDisplay("2027-01-09", "ar"))
        assertEquals("demain", BookingDates.isoDisplay("demain", "fr"))
        assertEquals("2027-13-40", BookingDates.isoDisplay("2027-13-40", "fr"))
    }

    /** V3: the salons list says "server problem" like the other lists, with one retry button. */
    @Test fun salonsError_oneNotice() {
        rule.setContent {
            BeautizyTheme {
                ServerSalonsScreen(strings = AppStrings.forLang("fr"), signedIn = true, loading = false, failed = true,
                    salons = emptyList(), onRefresh = {}, onOpenSalon = {}, onOpenAccount = {})
            }
        }
        rule.onNodeWithTag("server_problem_notice").assertExists()
        assertEquals(0, rule.onAllNodesWithTag("server_salons_refresh_btn").fetchSemanticsNodes().size)
    }

    /** V7: the role is written in the language on screen. */
    @Test fun roleInWords() {
        listOf("fr", "ar", "en").forEach { lang ->
            val strings = AppStrings.forLang(lang)
            assertEquals(strings.roleCustomer, roleLabel("CUSTOMER", strings))
            assertEquals(strings.rolePro, roleLabel("PROFESSIONAL", strings))
        }
    }

    /** V8 and V9: empty list offers the map; loading shows a ring, not a greyed button. */
    @Test fun requests_emptyOffersMap_loadingShowsRing() {
        val state = androidx.compose.runtime.mutableStateOf(SalonRequestsUiState())
        rule.setContent {
            BeautizyTheme {
                SalonRequestsScreen(strings = AppStrings.forLang("fr"), asOwner = false, state = state.value,
                    onRefresh = {}, onOpenAccount = {}, onBookingStatus = { _, _ -> }, onOrderStatus = { _, _ -> },
                    onOpenMap = {})
            }
        }
        rule.onNodeWithTag("requests_open_map_btn").assertExists()
        state.value = SalonRequestsUiState(loading = true)
        rule.waitForIdle()
        rule.onNodeWithTag("list_loading").assertExists()
        assertEquals(0, rule.onAllNodesWithTag("requests_refresh_btn").fetchSemanticsNodes().size)
    }

    /** R8: counts are written like prices. */
    @Test fun countWithSpace() {
        assertEquals("1\u202F541", com.example.ui.components.formatCount(1541).replace('\u00A0', '\u202F'))
    }

    /** R3: a ready reward is not followed by « il en manque 2 ». */
    @Test fun loyalty_readyRewardSaysNext() {
        val card = com.example.data.LoyaltyCard(
            id = "l1", salonId = "s1", salonName = "Salon Yasmine", customerId = "c1", ownerId = "p1",
            customerName = "Nadia", stamps = 4, goal = 6, reward = "Un brushing offert", rewardsReady = 1,
            rewardsUsed = 0, totalStamps = 10, lastStampMillis = 0L
        )
        rule.setContent {
            BeautizyTheme {
                com.example.ui.screens.MyLoyaltyCardsScreen(strings = AppStrings.forLang("fr"),
                    state = com.example.data.LoyaltyCardsUiState(cards = listOf(card)), onRefresh = {}, onOpenAccount = {})
            }
        }
        rule.onNode(androidx.compose.ui.test.hasText("Prochaine récompense : 4/6")).assertExists()
        assertEquals(0, rule.onAllNodes(androidx.compose.ui.test.hasText("encore", substring = true)).fetchSemanticsNodes().size)
    }

    /** R7: without Firebase, the profile shows no Google section. */
    @Test fun profile_noGoogleWithoutFirebase() {
        rule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(com.example.ui.components.LocalGoogleSignInAvailable provides false) {
                BeautizyTheme {
                    com.example.ui.screens.ProfileSettingsScreen(
                        userPrefs = com.example.data.UserPreferencesState(languageCode = "fr"),
                        strings = AppStrings.forLang("fr"), favoritesCount = 0,
                        onLanguageChange = {}, onThemeChange = {}, onOfflineModeChange = {}, onRoleChange = {},
                        onOpenAuthAccount = {}, onOpenFavorites = {}, onOpenWilayaPicker = {}, onOpenProDashboard = {},
                        onOpenMerchantDashboard = {}, onOpenAdminModeration = {}, onOpenOnboarding = {}
                    )
                }
            }
        }
        assertEquals(0, rule.onAllNodesWithTag("profile_firebase_appointments_section", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals(0, rule.onAllNodes(androidx.compose.ui.test.hasText("Google", substring = true)).fetchSemanticsNodes().size)
    }
}
