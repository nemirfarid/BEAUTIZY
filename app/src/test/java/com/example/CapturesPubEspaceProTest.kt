package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import com.example.data.AppointmentEntity
import com.example.data.BookingSettings
import com.example.data.BookingSettingsUiState
import com.example.data.LoyaltyCard
import com.example.data.LoyaltySettings
import com.example.data.RequestStatus
import com.example.data.SalonKind
import com.example.data.SalonLoyaltyUiState
import com.example.data.SalonRequestsList
import com.example.data.SalonRequestsUiState
import com.example.data.ServerBooking
import com.example.ui.screens.ProDashboardScreen
import com.example.ui.screens.SalonLoyaltyScreen
import com.example.ui.screens.SalonRequestsScreen
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BeautizyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Renders the real salon-side screens (requests received, online booking settings, loyalty card,
 * pro dashboard) with sample data, at phone resolution, for the BEAUTIZY Pro ad. Saved next to the
 * other captures so CI prints them. It checks nothing else: a render that fails makes the test fail.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
class CapturesPubEspaceProTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val outDir = File("build/reports/captures-direction-artistique").apply { mkdirs() }

    private fun save(name: String) {
        composeTestRule.waitForIdle()
        val view = composeTestRule.activity.findViewById<android.view.View>(android.R.id.content)
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        composeTestRule.runOnUiThread { view.draw(Canvas(bitmap)) }
        FileOutputStream(File(outDir, "pubpro-$name.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Composable
    private fun Themed(lang: String, content: @Composable () -> Unit) {
        BeautizyTheme(darkTheme = false, isArabic = lang == "ar") { content() }
    }

    private fun booking(id: String, name: String, service: String, minutes: Int, price: Int, day: String, time: String, status: RequestStatus) =
        ServerBooking(
            id = id, salonId = "s1", salonName = "Salon Lina", customerId = "c$id", ownerId = "p1",
            customerName = name, customerPhone = "0550 00 00 00", serviceName = service, durationMinutes = minutes,
            priceDzd = price, day = day, time = time, notes = "", status = status, createdAtMillis = 0L
        )

    private fun requestsState(lang: String) = SalonRequestsUiState(list = SalonRequestsList(
        bookings = if (lang == "ar") listOf(
            booking("1", "سارة", "براشينغ", 45, 1500, "2027-01-09", "10:00", RequestStatus.PENDING),
            booking("2", "أمينة", "صبغة + براشينغ", 120, 6500, "2027-01-09", "14:30", RequestStatus.CONFIRMED),
            booking("3", "ليندة", "مانيكير جل", 60, 2500, "2027-01-10", "11:00", RequestStatus.CONFIRMED)
        ) else listOf(
            booking("1", "Sara", "Brushing", 45, 1500, "2027-01-09", "10:00", RequestStatus.PENDING),
            booking("2", "Amina", "Couleur + brushing", 120, 6500, "2027-01-09", "14:30", RequestStatus.CONFIRMED),
            booking("3", "Lynda", "Manucure gel", 60, 2500, "2027-01-10", "11:00", RequestStatus.CONFIRMED)
        )
    ))

    private fun requests(lang: String, withSettings: Boolean) {
        composeTestRule.setContent {
            Themed(lang) {
                SalonRequestsScreen(
                    strings = AppStrings.forLang(lang), asOwner = true, state = requestsState(lang),
                    onRefresh = {}, onOpenAccount = {}, onBookingStatus = { _, _ -> }, onOrderStatus = { _, _ -> },
                    bookingSettings = if (withSettings) BookingSettingsUiState(salonId = "s1", kind = SalonKind.PROFESSIONAL,
                        settings = BookingSettings(autoConfirm = true, seats = 2)) else null
                )
            }
        }
        save("demandes-${if (withSettings) "reglages" else "liste"}-$lang")
    }

    private fun card(id: String, name: String, stamps: Int, ready: Int, reward: String) = LoyaltyCard(
        id = id, salonId = "s1", salonName = "Salon Lina", customerId = "c$id", ownerId = "p1", customerName = name,
        stamps = stamps, goal = 6, reward = reward, rewardsReady = ready, rewardsUsed = 0, totalStamps = stamps + 6 * ready,
        lastStampMillis = 0L
    )

    private fun loyalty(lang: String) {
        val reward = if (lang == "ar") "براشينغ مجاني" else "Brushing offert"
        val names = if (lang == "ar") listOf("سارة", "أمينة", "ليندة") else listOf("Sara", "Amina", "Lynda")
        composeTestRule.setContent {
            Themed(lang) {
                SalonLoyaltyScreen(
                    strings = AppStrings.forLang(lang), kind = SalonKind.PROFESSIONAL,
                    state = SalonLoyaltyUiState(settings = LoyaltySettings(true, 6, reward), cards = listOf(
                        card("1", names[0], 0, 1, reward), card("2", names[1], 4, 0, reward), card("3", names[2], 2, 0, reward)
                    )),
                    onRefresh = {}, onOpenAccount = {}, onSave = {}, onRedeem = {}
                )
            }
        }
        save("fidelite-$lang")
    }

    private fun appt(id: Int, fr: String, ar: String, stylistFr: String, stylistAr: String, time: String, price: Int, status: String) = AppointmentEntity(
        id = id, ticketCode = "LIN-${100 + id}", establishmentId = "est_lina",
        establishmentNameFr = "Salon Lina", establishmentNameAr = "صالون لينا",
        serviceId = "srv_$id", serviceNameFr = fr, serviceNameAr = ar,
        stylistNameFr = stylistFr, stylistNameAr = stylistAr,
        dateLabel = "Sam 9 Jan", timeSlot = time, priceDzd = price, status = status,
        customerPhone = "0550 00 00 00", notes = ""
    )

    private fun dashboard(lang: String, tab: Boolean) {
        val strings = AppStrings.forLang(lang)
        composeTestRule.setContent {
            Themed(lang) {
                ProDashboardScreen(
                    strings = strings,
                    appointments = listOf(
                        appt(1, "Brushing", "براشينغ", "Nadia", "نادية", "10:00", 1500, "UPCOMING"),
                        appt(2, "Couleur + brushing", "صبغة + براشينغ", "Meriem", "مريم", "14:30", 6500, "UPCOMING"),
                        appt(3, "Manucure gel", "مانيكير جل", "Nadia", "نادية", "11:00", 2500, "COMPLETED"),
                        appt(4, "Soin kératine", "علاج بالكيراتين", "Meriem", "مريم", "16:00", 8500, "COMPLETED")
                    ),
                    customServices = emptyList(), proProfile = null, proTeam = emptyList(), proGallery = emptyList(),
                    proClients = emptyList(), selectedWilayaCode = 27,
                    onSaveProProfile = {}, onAddService = { _, _, _, _ -> }, onToggleServiceAvailability = {},
                    onUpdateServicePrice = { _, _ -> }, onDeleteService = {}, onCompleteAppointment = {},
                    onCancelAppointment = {}, onRescheduleAppointment = { _, _, _, _ -> }, onRebookAppointment = {},
                    onAddClient = { _, _, _ -> }, onLogClientVisit = { _, _ -> }, onAddTeamMember = { _, _, _, _ -> },
                    onToggleTeamAvailability = {}, onDeleteTeamMember = {}, onAddGalleryPhoto = { _, _, _, _ -> },
                    onDeleteGalleryPhoto = {}, onRegisterEstablishment = { _, _, _, _ -> }
                )
            }
        }
        if (tab) {
            composeTestRule.onAllNodesWithText(strings.proTabBookings).onFirst().performClick()
            save("tableau-agenda-$lang")
        } else {
            save("tableau-$lang")
        }
    }

    @Test fun demandesReglagesAr() = requests("ar", true)
    @Test fun demandesListeAr() = requests("ar", false)
    @Test fun demandesReglagesFr() = requests("fr", true)
    @Test fun fideliteAr() = loyalty("ar")
    @Test fun fideliteFr() = loyalty("fr")
    @Test fun tableauAr() = dashboard("ar", false)
    @Test fun tableauAgendaAr() = dashboard("ar", true)
    @Test fun tableauFr() = dashboard("fr", false)
}
