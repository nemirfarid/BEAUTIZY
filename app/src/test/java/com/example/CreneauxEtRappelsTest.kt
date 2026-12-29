package com.example

import android.Manifest
import android.app.Application
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.BookingReminders
import com.example.data.BookingRequest
import com.example.data.BookingSettings
import com.example.data.BookingSettingsUiState
import com.example.data.CatalogService
import com.example.data.CustomerContact
import com.example.data.FreeSlots
import com.example.data.Remote
import com.example.data.RequestStatus
import com.example.data.SalonInfo
import com.example.data.SalonKind
import com.example.data.SalonRequests
import com.example.data.SalonRequestsUiState
import com.example.data.ServerBooking
import com.example.data.ServerCatalog
import com.example.data.ServerSalon
import com.example.ui.screens.SalonRequestsScreen
import com.example.ui.screens.ServerSalonOffer
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BeautizyTheme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Calendar

/**
 * Free times shown in the booking form, the salon's online booking settings and the appointment
 * reminders set on the phone. The server's own checks (hours, places, times already taken) are
 * tested by server/pocketbase/tests/creneaux_contract.mjs.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CreneauxEtRappelsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val salon = ServerSalon(
        id = "salon2",
        ownerId = "p2",
        info = SalonInfo(kind = SalonKind.PROFESSIONAL, name = "Salon Lina", wilayaCode = 27, bookingOpen = true)
    )
    private val catalog = ServerCatalog(
        ownerId = "p2",
        salon = salon,
        services = listOf(Remote("s1", CatalogService("svc_1", "Brushing", "تسريح", 45, 1500, true))),
        products = emptyList()
    )

    // ---------- What the server answers ----------

    @Test
    fun freeSlots_keepOnlyValidTimes_inOrder() {
        val free = SalonRequests.parseFreeSlots(
            JSONObject("""{"day":"2026-12-31","durationMinutes":45,"autoConfirm":true,"slots":["11:00","09:00","25:00","x","09:00"]}""")
        )
        assertEquals(listOf("09:00", "11:00"), free.slots)
        assertEquals(45, free.durationMinutes)
        assertTrue(free.autoConfirm)
    }

    @Test
    fun bookingSettings_aSalonThatNeverChose_receivesOneCustomer() {
        assertEquals(BookingSettings(autoConfirm = false, seats = 1), SalonRequests.parseBookingSettings(JSONObject("""{"seats":0}""")))
        assertEquals(20, SalonRequests.parseBookingSettings(JSONObject("""{"seats":35}""")).seats)
        val payload = SalonRequests.bookingSettingsPayload(BookingSettings(autoConfirm = true, seats = 99))
        assertEquals(20, payload.getInt("seats"))
        assertTrue(payload.getBoolean("autoConfirm"))
    }

    // ---------- Booking form ----------

    private fun offer(load: suspend (String, String, String) -> Result<FreeSlots>, onSend: (BookingRequest) -> Unit = {}) {
        composeTestRule.setContent {
            BeautizyTheme(darkTheme = false, isArabic = false) {
                ServerSalonOffer(
                    strings = AppStrings.forLang("fr"),
                    salon = salon,
                    catalog = catalog,
                    contact = CustomerContact("Amina", "0555123456", 27),
                    sending = false,
                    onSendBooking = { request, onSent -> onSend(request); onSent() },
                    onSendOrder = { _, _ -> },
                    onOpenMyRequests = {},
                    loadSlots = load
                )
            }
        }
        composeTestRule.onNodeWithTag("offer_book_svc_1").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun bookingForm_offersOnlyTheFreeTimes_andBooksOne() {
        // Notifications already allowed: the form sends at once, without asking.
        shadowOf(ApplicationProvider.getApplicationContext<Application>()).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        var asked: Triple<String, String, String>? = null
        var sent: BookingRequest? = null
        offer(
            load = { salonId, day, key -> asked = Triple(salonId, day, key); Result.success(FreeSlots(day, 45, false, listOf("09:00", "11:00"))) },
            onSend = { sent = it }
        )
        assertEquals("salon2", asked?.first)
        assertEquals("svc_1", asked?.third)
        composeTestRule.onNodeWithText("Créneaux libres").assertExists()
        composeTestRule.onNodeWithTag("booking_time_0900").assertExists()
        composeTestRule.onNodeWithTag("booking_time_1030").assertDoesNotExist()
        composeTestRule.onNodeWithTag("booking_time_1100").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("booking_send_btn").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()
        assertEquals("11:00", sent?.time)
    }

    @Test
    fun bookingForm_saysWhenTheSalonConfirmsByItself() {
        offer(load = { _, day, _ -> Result.success(FreeSlots(day, 45, true, listOf("10:00"))) })
        composeTestRule.onNodeWithText("Réserver ce créneau").assertExists()
        composeTestRule.onNodeWithTag("booking_confirm_note").assertExists()
    }

    @Test
    fun bookingForm_aFullDayAsksForAnotherDay() {
        offer(load = { _, day, _ -> Result.success(FreeSlots(day, 45, false, emptyList())) })
        composeTestRule.onNodeWithTag("booking_slots_empty").assertExists()
        composeTestRule.onNodeWithTag("booking_time_0900").assertDoesNotExist()
    }

    @Test
    fun bookingForm_withoutAnswer_offersAPreferredTimeAndRetry() {
        var calls = 0
        offer(load = { _, _, _ -> calls++; Result.failure(IllegalStateException("silence")) })
        composeTestRule.onNodeWithTag("booking_slots_failed").assertExists()
        composeTestRule.onNodeWithTag("booking_time_1030").assertExists()
        composeTestRule.onNodeWithTag("booking_slots_retry").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, calls)
    }

    // ---------- Salon settings ----------

    @Test
    fun salonSettings_autoConfirmAndPlaces_areSaved() {
        var saved: BookingSettings? = null
        composeTestRule.setContent {
            BeautizyTheme(darkTheme = false, isArabic = false) {
                SalonRequestsScreen(
                    strings = AppStrings.forLang("fr"),
                    asOwner = true,
                    state = SalonRequestsUiState(),
                    onRefresh = {},
                    onOpenAccount = {},
                    onBookingStatus = { _, _ -> },
                    onOrderStatus = { _, _ -> },
                    bookingSettings = BookingSettingsUiState(salonId = "salon2", settings = BookingSettings(false, 1)),
                    onSaveBookingSettings = { saved = it }
                )
            }
        }
        composeTestRule.onNodeWithTag("booking_settings_card").assertExists()
        composeTestRule.onNodeWithTag("booking_auto_confirm_switch").performClick()
        composeTestRule.onNodeWithTag("booking_seats_plus").performClick()
        composeTestRule.onNodeWithTag("booking_settings_save_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(BookingSettings(autoConfirm = true, seats = 2), saved)
    }

    @Test
    fun salonSettings_notShownToCustomers() {
        composeTestRule.setContent {
            BeautizyTheme(darkTheme = false, isArabic = false) {
                SalonRequestsScreen(
                    strings = AppStrings.forLang("fr"),
                    asOwner = false,
                    state = SalonRequestsUiState(),
                    onRefresh = {},
                    onOpenAccount = {},
                    onBookingStatus = { _, _ -> },
                    onOrderStatus = { _, _ -> },
                    bookingSettings = BookingSettingsUiState(salonId = "salon2")
                )
            }
        }
        composeTestRule.onNodeWithTag("booking_settings_card").assertDoesNotExist()
    }

    // ---------- Reminders ----------

    private fun algeria(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance(BookingReminders.ALGERIA).apply {
            clear()
            set(year, month - 1, day, hour, minute, 0)
        }.timeInMillis

    private fun booking(day: String, time: String, status: RequestStatus = RequestStatus.CONFIRMED) = ServerBooking(
        id = "b1", salonId = "salon2", salonName = "Salon Lina", customerId = "c1", ownerId = "p2",
        customerName = "Amina", customerPhone = "0555123456", serviceName = "Brushing", durationMinutes = 45,
        priceDzd = 1500, day = day, time = time, notes = "", status = status, createdAtMillis = 0L
    )

    @Test
    fun reminders_theEveningBeforeAndTwoHoursBefore() {
        val now = algeria(2026, 12, 29, 10, 0)
        val reminders = BookingReminders.remindersFor(booking("2026-12-31", "10:30"), "fr", now)
        assertEquals(listOf(BookingReminders.Kind.EVE, BookingReminders.Kind.SOON), reminders.map { it.kind })
        assertEquals(algeria(2026, 12, 30, 19, 0), reminders[0].atMillis)
        assertEquals(algeria(2026, 12, 31, 8, 30), reminders[1].atMillis)
        assertEquals("Rendez-vous demain à 10:30", BookingReminders.texts(reminders[0]).first)
    }

    @Test
    fun reminders_bookedTheSameEvening_onlyTwoHoursBefore() {
        val now = algeria(2026, 12, 30, 21, 0)
        val reminders = BookingReminders.remindersFor(booking("2026-12-31", "10:30"), "ar", now)
        assertEquals(listOf(BookingReminders.Kind.SOON), reminders.map { it.kind })
        assertEquals("موعدك بعد ساعتين، على الساعة 10:30", BookingReminders.texts(reminders[0]).first)
    }

    @Test
    fun reminders_onlyForConfirmedAppointmentsStillToCome() {
        val now = algeria(2026, 12, 29, 10, 0)
        assertTrue(BookingReminders.remindersFor(booking("2026-12-31", "10:30", RequestStatus.PENDING), "fr", now).isEmpty())
        assertTrue(BookingReminders.remindersFor(booking("2026-12-31", "10:30", RequestStatus.CANCELLED), "fr", now).isEmpty())
        assertTrue(BookingReminders.remindersFor(booking("2026-12-28", "10:30"), "fr", now).isEmpty())
        assertTrue(BookingReminders.remindersFor(booking("31/12/2026", "10:30"), "fr", now).isEmpty())
        assertNull(BookingReminders.startMillis("2026-12-31", "10h30"))
    }
}
