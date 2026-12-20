package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.AppointmentEntity
import com.example.data.BookingDates
import com.example.data.UserPreferencesState
import com.example.ui.components.ReceiptAppointmentCard
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.DzThemePreset
import com.example.ui.screens.AuthAccountScreen
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BeautizyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

/**
 * Screen comfort fixes (20 Dec 2026): real booking dates, a confirmation before
 * cancelling, and "Se connecter" opening the sign-in form.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UxConfortEcransTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun day(year: Int, month: Int, dayOfMonth: Int): Calendar =
        Calendar.getInstance().apply {
            clear()
            set(year, month, dayOfMonth, 12, 0)
        }

    @Test
    fun bookingDatesStartTomorrowWithTheRightWeekDay() {
        // Sunday 20 December 2026: the first offered day is Monday 21.
        val today = day(2026, Calendar.DECEMBER, 20)
        val fr = BookingDates.upcoming("fr", today = today)
        assertEquals(BookingDates.DEFAULT_DAYS, fr.size)
        assertEquals("Lun 21 Déc", fr.first())
        assertEquals("Dim 27 Déc", fr.last())
        assertEquals("Mon 21 Dec", BookingDates.upcoming("en", today = today).first())
        assertEquals("الإثنين 21 ديسمبر", BookingDates.upcoming("ar", today = today).first())
        // The caller's calendar is not changed.
        assertEquals(20, today.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun bookingDatesCrossTheYear() {
        val today = day(2026, Calendar.DECEMBER, 30)
        val dates = BookingDates.upcoming("fr", count = 3, today = today)
        assertEquals(listOf("Jeu 31 Déc", "Ven 01 Jan", "Sam 02 Jan"), dates)
    }

    @Test
    fun cancellingAnAppointmentAsksFirst() {
        var cancelledId: Int? = null
        val appt = AppointmentEntity(
            id = 7,
            ticketCode = "VRO-0007",
            establishmentId = "est_atelier_oran",
            establishmentNameFr = "Maison Vero Luxe Oran",
            establishmentNameAr = "دار فيرو لوكس وهران",
            serviceId = "srv_1",
            serviceNameFr = "Brushing",
            serviceNameAr = "تمليس",
            stylistNameFr = "Kenza M.",
            stylistNameAr = "كنزة م.",
            dateLabel = "Lun 21 Déc",
            timeSlot = "14:00",
            priceDzd = 2500,
            status = "UPCOMING",
            customerPhone = "+213 551 00 11 22",
            notes = ""
        )
        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = false,
                isArabic = false,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.LITE
            ) {
                ReceiptAppointmentCard(
                    appointment = appt,
                    strings = AppStrings.forLang("fr"),
                    onCancelClick = { cancelledId = it },
                    onRebookClick = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("cancel_booking_btn_7").performClick()
        assertNull(cancelledId)
        composeTestRule.onNodeWithTag("cancel_booking_7_dialog").assertIsDisplayed()

        // "Garder" keeps the appointment.
        composeTestRule.onNodeWithTag("cancel_booking_7_keep_btn").performClick()
        assertNull(cancelledId)

        composeTestRule.onNodeWithTag("cancel_booking_btn_7").performClick()
        composeTestRule.onNodeWithTag("cancel_booking_7_confirm_btn").performClick()
        assertEquals(7, cancelledId)
    }

    @Test
    fun signInFromTheWelcomeScreenOpensTheSignInForm() {
        composeTestRule.setContent {
            BeautizyTheme(
                darkTheme = false,
                isArabic = false,
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.LITE
            ) {
                AuthAccountScreen(
                    userPrefs = UserPreferencesState(languageCode = "fr", isLoggedIn = false),
                    strings = AppStrings.forLang("fr"),
                    onSaveAccount = { _, _, _ -> },
                    onLogout = {},
                    testServerActive = true,
                    startInSignInMode = true
                )
            }
        }
        // Sign-in form: the "Se connecter" button is there and the sign-up name field is not.
        // The form card is near the top, so it is composed: no sign-up name field there.
        composeTestRule.onNodeWithTag("auth_email_input").assertExists()
        composeTestRule.onNodeWithTag("auth_fullname_input").assertDoesNotExist()
        // The list is lazy: scroll down to the "Se connecter" button before checking it.
        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasTestTag("auth_sign_in_submit_btn"))
        composeTestRule.onNodeWithTag("auth_sign_in_submit_btn").assertIsDisplayed()
    }
}
