package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.B2FakeServer.Companion.CLOSED_DAY
import com.example.B2FakeServer.Companion.EST_A
import com.example.B2FakeServer.Companion.EST_B
import com.example.B2FakeServer.Companion.EST_EMPTY
import com.example.B2FakeServer.Companion.SUNDAY
import com.example.B2FakeServer.Companion.TODAY
import com.example.B2FakeServer.Companion.TOMORROW
import com.example.data.B2BookingOutcome
import com.example.data.B2BookingSelection
import com.example.data.B2CancelOutcome
import com.example.data.B2CompleteOutcome
import com.example.data.B2CatalogueParser
import com.example.data.B2Cells
import com.example.data.B2ConfirmedBooking
import com.example.data.B2Date
import com.example.data.B2Keys
import com.example.data.B2LocalNow
import com.example.data.BeautizyCatalog
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.DzThemePreset
import com.example.ui.screens.BookingWizardScreen
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BeautizyTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * LOT 2d B2 (2/2) — Android booking flow on the Firestore professional catalogue and agendas.
 * Fictitious data only, in-memory server ([B2FakeServer]); no Firebase project is touched.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Lot2dB2BookingTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sel(server: B2FakeServer, est: String, service: String, date: B2Date, time: String, ritual: String? = null) =
        B2BookingSelection(server.catalogues.getValue(est), service, ritual, date, B2Cells.timeToMinutes(time)!!)

    // ------------------------------------------------------------------ dates and cells

    @Test
    fun dates_realCalendarAndAlgiersTime() {
        assertEquals(B2Date(1970, 1, 1), B2Date.ofEpochDay(0))
        assertEquals(4, B2Date(1970, 1, 1).isoDayOfWeek) // Thursday
        assertEquals(1, TODAY.isoDayOfWeek)
        assertEquals(7, SUNDAY.isoDayOfWeek)
        assertEquals(B2Date(2027, 1, 6), TODAY.plusDays(30))
        assertEquals(B2Date(2028, 2, 29), B2Date(2028, 2, 28).plusDays(1))
        assertEquals("2026-12-08", TOMORROW.iso)
        assertEquals(TOMORROW, B2Date.parse("2026-12-08"))
        assertNull(B2Date.parse("2026-02-30"))
        assertNull(B2Date.parse("Sam 30 Nov"))
        // 08:00 UTC is 09:00 in Algiers (UTC+1, no DST); 23:30 UTC is already the next day there.
        assertEquals(B2LocalNow(TODAY, 9 * 60), B2LocalNow.at(B2FakeServer().nowMillis))
        assertEquals(TOMORROW, B2LocalNow.at(B2FakeServer().nowMillis + 15 * 3_600_000L + 30 * 60_000L).date)
        assertTrue(B2Keys.isB2DateLabel("2026-12-08"))
        assertFalse(B2Keys.isB2DateLabel("Sam 30 Nov"))
        assertEquals("pro_a1_2026-12-08_14-05", B2Keys.slotId("pro_a1", TOMORROW, 14 * 60 + 5))
    }

    @Test
    fun availability_usesRealHoursExceptionsAgendaAndDuration() {
        val server = B2FakeServer.standard()
        val engine = server.engine()
        val a1 = server.catalogues.getValue(EST_A).professionals.first { it.id == "pro_a1" }
        val starts = engine.freeStarts(a1, TOMORROW, 45, null)
        assertEquals(9 * 60, starts.first())
        assertEquals(17 * 60 + 15, starts.last()) // a 45-min service starting at 17:15 ends exactly at 18:00
        assertTrue(engine.freeStarts(a1, SUNDAY, 45, null).isEmpty()) // weekly day off
        assertTrue(engine.freeStarts(a1, CLOSED_DAY, 45, null).isEmpty()) // dated exception
        assertTrue(engine.freeStarts(a1, TODAY.plusDays(31), 45, null).isEmpty()) // > 30 days
        assertTrue(engine.freeStarts(a1, TODAY.plusDays(-1), 45, null).isEmpty()) // past
        assertTrue(engine.freeStarts(a1, TODAY, 45, null).all { it > 9 * 60 }) // never in the past today
        // Colour 120 min + gold ritual 25 min = 145 min: last start 15:30 (ends 17:55).
        assertEquals(15 * 60 + 30, engine.freeStarts(a1, TOMORROW, 145, null).last())
        // 10:00-11:00 busy: a 45-minute service cannot start between 09:30 and 10:45.
        val busy = B2Cells.mark(B2Cells.ZEROS, 120, 12, '1')
        val withBusy = engine.freeStarts(a1, TOMORROW, 45, busy)
        assertTrue(9 * 60 + 15 in withBusy)
        assertFalse((9 * 60 + 30) in withBusy)
        assertFalse((10 * 60 + 45) in withBusy)
        assertTrue(11 * 60 in withBusy)
        assertEquals(31, engine.bookableDates().size)
        assertEquals(TODAY, engine.bookableDates().first())
    }

    // ------------------------------------------------------------------ catalogue and payload

    @Test
    fun catalogue_onlyThisEstablishment_activeAndAssigned() {
        val server = B2FakeServer.standard()
        val a = server.catalogues.getValue(EST_A)
        assertEquals(listOf("pro_a1", "pro_a2"), a.activeProfessionals.map { it.id })
        assertEquals(listOf("pro_a1"), a.eligibleProfessionals("srv_color").map { it.id })
        assertEquals(listOf("pro_a1", "pro_a2"), a.eligibleProfessionals("srv_cut").map { it.id })
        assertTrue(server.catalogues.getValue(EST_EMPTY).activeProfessionals.isEmpty())
        assertTrue(server.catalogues.getValue(EST_EMPTY).bookableServices.isEmpty())
        // A professional of another establishment is never bookable here (Mode A).
        val outcome = runBlocking { server.engine().bookWithProfessional(sel(server, EST_A, "srv_cut", TOMORROW, "10:00"), "pro_b1") }
        assertTrue(outcome is B2BookingOutcome.Invalid)
        assertEquals(0, server.commits.get())
        // The parser drops malformed documents instead of inventing values.
        assertNull(B2CatalogueParser.professional("p", mapOf("active" to true)))
        assertNull(B2CatalogueParser.service("s", mapOf("nameFr" to "X", "durationMinutes" to 42L, "priceDzd" to 10L)))
        val parsed = B2CatalogueParser.service(
            "s", mapOf("nameFr" to "X", "durationMinutes" to 60L, "priceDzd" to 10L, "rituals" to mapOf("r" to mapOf("bonusMinutes" to 15L, "netAddDzd" to 5L)))
        )!!
        assertEquals(75, parsed.totalDuration(parsed.ritual("r")))
        assertEquals(15, parsed.totalPrice(parsed.ritual("r")))
        val pro = B2CatalogueParser.professional("p", mapOf("nameFr" to "P", "active" to true, "serviceIds" to listOf("s"), "weeklyCells" to mapOf("1" to "bad")))!!
        assertEquals(B2Cells.ZEROS, pro.workingCells(TODAY))
    }

    @Test
    fun bookingPayload_matchesTheFirestoreRulesContract() = runBlocking<Unit> {
        val server = B2FakeServer.standard()
        val outcome = server.engine().bookWithProfessional(sel(server, EST_A, "srv_color", TOMORROW, "10:00", ritual = "rit_gold"), "pro_a1")
        val booking = (outcome as B2BookingOutcome.Confirmed).booking
        val fields = server.bookings.getValue("$EST_A/${booking.bookingId}")
        assertEquals(145L, fields["durationMinutes"])
        assertEquals(7200L, fields["priceDzd"])
        assertEquals("pro_a1_2026-12-08_10-00", fields["slotId"])
        assertEquals("2026-12-08", fields["slotDate"])
        assertEquals("10:00", fields["startTime"])
        assertEquals("10:00", fields["timeSlot"])
        assertEquals("rit_gold", fields["ritualId"])
        assertEquals("UPCOMING", fields["status"])
        assertEquals(booking.ticketCode, booking.bookingId)

        // Every key must be allowed by isValidBooking in firestore.rules; createdAt/updatedAt are
        // added by the gateway as server timestamps.
        val rules = listOf(File("firestore.rules"), File("../firestore.rules")).first { it.exists() }.readText()
        val fn = rules.substringAfter("function isValidBooking(data)").substringBefore("isNonEmptyString(data.ticketCode")
        fun keysOf(part: String) = Regex("'([A-Za-z]+)'").findAll(part).map { it.groupValues[1] }.toSet()
        val hasAll = keysOf(fn.substringAfter("hasAll([").substringBefore("])"))
        val hasOnly = keysOf(fn.substringAfter("hasOnly([").substringBefore("])"))
        val sent = fields.keys + setOf("createdAt", "updatedAt")
        assertTrue("missing ${hasAll - sent}", sent.containsAll(hasAll))
        assertTrue("not allowed ${sent - hasOnly}", hasOnly.containsAll(sent))
        assertTrue(B2Cells.allAre(server.agenda(EST_A, "pro_a1", TOMORROW), 120, 29, '1'))
        assertTrue(B2Cells.allAre(server.agenda(EST_A, "pro_a1", TOMORROW), 149, 139, '0'))
    }

    // ------------------------------------------------------------------ Mode A and Mode B

    @Test
    fun modeA_manualChoice_bookAndRefuseTakenSlotsAndOverlaps() = runBlocking<Unit> {
        val server = B2FakeServer.standard()
        val alice = server.engine("uid_alice")
        val bob = server.engine("uid_bob")
        val ok = alice.bookWithProfessional(sel(server, EST_A, "srv_cut", TOMORROW, "10:00"), "pro_a1")
        assertTrue(ok is B2BookingOutcome.Confirmed)
        assertEquals("pro_a1", (ok as B2BookingOutcome.Confirmed).booking.professional.id)
        // Same professional, same time: refused.
        assertEquals(B2BookingOutcome.SlotTaken, bob.bookWithProfessional(sel(server, EST_A, "srv_cut", TOMORROW, "10:00"), "pro_a1"))
        // Overlap (10:30 while 10:00-10:45 is taken): refused.
        assertEquals(B2BookingOutcome.SlotTaken, bob.bookWithProfessional(sel(server, EST_A, "srv_cut", TOMORROW, "10:30"), "pro_a1"))
        // Another professional at the same time: accepted.
        assertTrue(bob.bookWithProfessional(sel(server, EST_A, "srv_cut", TOMORROW, "10:00"), "pro_a2") is B2BookingOutcome.Confirmed)
        // Right after the real end (10:45): accepted.
        assertTrue(bob.bookWithProfessional(sel(server, EST_A, "srv_cut", TOMORROW, "10:45"), "pro_a1") is B2BookingOutcome.Confirmed)
        // A service the professional does not perform, an inactive professional, outside hours: never sent.
        assertTrue(bob.bookWithProfessional(sel(server, EST_A, "srv_color", TOMORROW, "14:00"), "pro_a2") is B2BookingOutcome.Invalid)
        assertTrue(bob.bookWithProfessional(sel(server, EST_A, "srv_cut", TOMORROW, "14:00"), "pro_off") is B2BookingOutcome.Invalid)
        assertTrue(bob.bookWithProfessional(sel(server, EST_A, "srv_cut", TOMORROW, "17:30"), "pro_a1") is B2BookingOutcome.Invalid)
        assertTrue(bob.bookWithProfessional(sel(server, EST_A, "srv_cut", SUNDAY, "10:00"), "pro_a1") is B2BookingOutcome.Invalid)
        assertEquals(3, server.commits.get())
    }

    @Test
    fun modeB_firstAvailable_assignsOnlyAFreeProfessional_orFailsCleanly() = runBlocking<Unit> {
        val server = B2FakeServer.standard()
        server.occupy(EST_A, "pro_a1", TOMORROW, 10 * 60, 60)
        val first = server.engine("uid_c1").bookFirstAvailable(sel(server, EST_A, "srv_cut", TOMORROW, "10:00"))
        assertEquals("pro_a2", (first as B2BookingOutcome.Confirmed).booking.professional.id)
        // Both busy now: clean failure, nothing written.
        val before = server.commits.get()
        assertEquals(B2BookingOutcome.NoProfessionalAvailable, server.engine("uid_c2").bookFirstAvailable(sel(server, EST_A, "srv_cut", TOMORROW, "10:00")))
        assertEquals(before, server.commits.get())
        // Colour is only performed by pro_a1, who is busy at 10:00: no other professional is used.
        assertEquals(B2BookingOutcome.NoProfessionalAvailable, server.engine("uid_c3").bookFirstAvailable(sel(server, EST_A, "srv_color", TOMORROW, "10:00")))
        // Establishment without professional: no booking at all.
        assertEquals(B2BookingOutcome.NoProfessionalAvailable, server.engine("uid_c4").bookFirstAvailable(sel(server, EST_EMPTY, "srv_cut", TOMORROW, "10:00")))
    }

    @Test
    fun concurrency_sameProfessional_exactlyOneWinner_andModeBSpreads() = runBlocking<Unit> {
        val server = B2FakeServer.standard()
        val racers = (1..8).map { i ->
            async(Dispatchers.Default) {
                server.engine("uid_r$i").bookWithProfessional(sel(server, EST_A, "srv_cut", TOMORROW, "15:00"), "pro_a1")
            }
        }.awaitAll()
        assertEquals(1, racers.count { it is B2BookingOutcome.Confirmed })
        assertEquals(7, racers.count { it == B2BookingOutcome.SlotTaken })

        // Mode B: 5 clients, 2 professionals free at 12:00 -> exactly 2 bookings, on 2 different professionals.
        val auto = (1..5).map { i ->
            async(Dispatchers.Default) { server.engine("uid_b$i").bookFirstAvailable(sel(server, EST_A, "srv_cut", TOMORROW, "12:00")) }
        }.awaitAll()
        val won = auto.filterIsInstance<B2BookingOutcome.Confirmed>()
        assertEquals(2, won.size)
        assertEquals(setOf("pro_a1", "pro_a2"), won.map { it.booking.professional.id }.toSet())
        assertEquals(3, auto.count { it == B2BookingOutcome.NoProfessionalAvailable })

        // A booking that lands between our read and our write makes ours fail (never a double booking).
        server.beforeWrite = { plan -> if (plan.agendaId == B2Keys.agendaId("pro_a2", TOMORROW)) server.occupy(EST_A, "pro_a2", TOMORROW, 16 * 60, 45) }
        assertEquals(B2BookingOutcome.SlotTaken, server.engine("uid_late").bookWithProfessional(sel(server, EST_A, "srv_cut", TOMORROW, "16:00"), "pro_a2"))
    }

    @Test
    fun signInRequired_andNetworkErrorsNeverConfirm() = runBlocking<Unit> {
        val server = B2FakeServer.standard()
        assertEquals(B2BookingOutcome.NotSignedIn, server.engine(uid = null).bookWithProfessional(sel(server, EST_A, "srv_cut", TOMORROW, "10:00"), "pro_a1"))
        assertEquals(B2BookingOutcome.NotSignedIn, server.engine(uid = null).bookFirstAvailable(sel(server, EST_A, "srv_cut", TOMORROW, "10:00")))
        assertEquals(B2CancelOutcome.NotSignedIn, server.engine(uid = null).cancel(EST_A, "x"))

        server.networkDown = true
        assertEquals(B2BookingOutcome.Network, server.engine().bookWithProfessional(sel(server, EST_A, "srv_cut", TOMORROW, "10:00"), "pro_a1"))
        assertEquals(B2BookingOutcome.Network, server.engine().bookFirstAvailable(sel(server, EST_A, "srv_cut", TOMORROW, "10:00")))
        assertEquals(0, server.commits.get())
        server.networkDown = false

        // The commit reached the server but the answer was lost: verified, then confirmed once.
        server.commitReachesServerThenNetworkFails = true
        val lost = server.engine().bookWithProfessional(sel(server, EST_A, "srv_cut", TOMORROW, "11:00"), "pro_a1")
        assertTrue(lost is B2BookingOutcome.Confirmed)
        assertEquals(1, server.commits.get())
    }

    @Test
    fun cancellation_releasesExactlyItsCells_once() = runBlocking<Unit> {
        val server = B2FakeServer.standard()
        val alice = server.engine("uid_alice")
        val b = (alice.bookWithProfessional(sel(server, EST_A, "srv_color", TOMORROW, "09:00", "rit_gold"), "pro_a1") as B2BookingOutcome.Confirmed).booking
        server.occupy(EST_A, "pro_a1", TOMORROW, 12 * 60, 30) // someone else's booking right after
        assertEquals(B2CancelOutcome.Denied, server.engine("uid_bob").cancel(EST_A, b.bookingId))
        server.networkDown = true
        assertEquals(B2CancelOutcome.Network, alice.cancel(EST_A, b.bookingId))
        server.networkDown = false
        assertTrue(B2Cells.allAre(server.agenda(EST_A, "pro_a1", TOMORROW), 108, 29, '1'))
        assertEquals(B2CancelOutcome.Cancelled, alice.cancel(EST_A, b.bookingId))
        val cells = server.agenda(EST_A, "pro_a1", TOMORROW)
        assertTrue(B2Cells.allAre(cells, 108, 29, '0'))
        assertTrue(B2Cells.allAre(cells, 144, 6, '1')) // the other booking is untouched
        assertEquals(B2CancelOutcome.NotCancellable, alice.cancel(EST_A, b.bookingId))
        // The freed cells can be booked again.
        assertTrue(server.engine("uid_bob").bookWithProfessional(sel(server, EST_A, "srv_cut", TOMORROW, "09:00"), "pro_a1") is B2BookingOutcome.Confirmed)
    }

    @Test
    fun professionalCancellation_requiresLinkedEstablishment_andReleasesOnlyOwnCells() = runBlocking<Unit> {
        val server = B2FakeServer.standard()
        val booking = (server.engine("uid_alice").bookWithProfessional(
            sel(server, EST_A, "srv_cut", TOMORROW, "10:00"), "pro_a1"
        ) as B2BookingOutcome.Confirmed).booking
        val before = server.agenda(EST_A, "pro_a1", TOMORROW)

        val unlinked = server.engine(
            "uid_pro_b1",
            B2FakeServer.ActorRole.PROFESSIONAL,
            setOf(EST_B)
        )
        assertEquals(B2CancelOutcome.Denied, unlinked.cancel(EST_A, booking.bookingId))
        assertEquals(before, server.agenda(EST_A, "pro_a1", TOMORROW))

        val establishmentOnly = server.engine(
            "uid_establishment",
            B2FakeServer.ActorRole.ESTABLISHMENT,
            setOf(EST_A)
        )
        assertEquals(B2CancelOutcome.Denied, establishmentOnly.cancel(EST_A, booking.bookingId))
        assertEquals(before, server.agenda(EST_A, "pro_a1", TOMORROW))

        val linked = server.engine(
            "uid_pro_a1",
            B2FakeServer.ActorRole.PROFESSIONAL,
            setOf(EST_A)
        )
        assertEquals(B2CancelOutcome.Cancelled, linked.cancel(EST_A, booking.bookingId))
        assertTrue(B2Cells.allAre(server.agenda(EST_A, "pro_a1", TOMORROW), 120, 9, '0'))
        assertEquals("CANCELLED", server.bookings.getValue("$EST_A/${booking.bookingId}")["status"])
    }

    @Test
    fun professionalCompletion_keepsAgendaOccupied_andCustomerCannotComplete() = runBlocking<Unit> {
        val server = B2FakeServer.standard()
        val booking = (server.engine("uid_alice").bookWithProfessional(
            sel(server, EST_A, "srv_cut", TOMORROW, "11:00"), "pro_a1"
        ) as B2BookingOutcome.Confirmed).booking
        val before = server.agenda(EST_A, "pro_a1", TOMORROW)

        assertEquals(
            B2CompleteOutcome.Denied,
            server.engine("uid_alice").complete(EST_A, booking.bookingId)
        )
        assertEquals(before, server.agenda(EST_A, "pro_a1", TOMORROW))

        val linked = server.engine(
            "uid_pro_a1",
            B2FakeServer.ActorRole.PROFESSIONAL,
            setOf(EST_A)
        )
        assertEquals(B2CompleteOutcome.Completed, linked.complete(EST_A, booking.bookingId))
        assertEquals("COMPLETED", server.bookings.getValue("$EST_A/${booking.bookingId}")["status"])
        assertEquals(before, server.agenda(EST_A, "pro_a1", TOMORROW))
        assertEquals(B2CompleteOutcome.NotCompletable, linked.complete(EST_A, booking.bookingId))
        assertEquals(B2CancelOutcome.NotCancellable, linked.cancel(EST_A, booking.bookingId))
        assertEquals(before, server.agenda(EST_A, "pro_a1", TOMORROW))
    }


    @Test
    fun cancellationAndCompletion_confirmServerCommitWhenResponseIsLost() = runBlocking<Unit> {
        val server = B2FakeServer.standard()
        val cancelled = (server.engine("uid_alice").bookWithProfessional(
            sel(server, EST_A, "srv_cut", TOMORROW, "13:00"), "pro_a1"
        ) as B2BookingOutcome.Confirmed).booking
        server.commitReachesServerThenNetworkFails = true
        assertEquals(
            B2CancelOutcome.Cancelled,
            server.engine("uid_pro_a1", B2FakeServer.ActorRole.PROFESSIONAL, setOf(EST_A))
                .cancel(EST_A, cancelled.bookingId)
        )
        assertEquals("CANCELLED", server.bookings.getValue("${EST_A}/${cancelled.bookingId}")["status"])
        assertTrue(B2Cells.allAre(server.agenda(EST_A, "pro_a1", TOMORROW), 156, 9, '0'))

        server.commitReachesServerThenNetworkFails = false
        val completed = (server.engine("uid_alice").bookWithProfessional(
            sel(server, EST_A, "srv_cut", TOMORROW, "14:00"), "pro_a1"
        ) as B2BookingOutcome.Confirmed).booking
        val agendaBeforeCompletion = server.agenda(EST_A, "pro_a1", TOMORROW)
        server.commitReachesServerThenNetworkFails = true
        assertEquals(
            B2CompleteOutcome.Completed,
            server.engine("uid_pro_a1", B2FakeServer.ActorRole.PROFESSIONAL, setOf(EST_A))
                .complete(EST_A, completed.bookingId)
        )
        assertEquals("COMPLETED", server.bookings.getValue("${EST_A}/${completed.bookingId}")["status"])
        assertEquals(agendaBeforeCompletion, server.agenda(EST_A, "pro_a1", TOMORROW))
    }

    @Test
    fun professionalCompletion_unlinkedAndEstablishmentRoleAreDenied() = runBlocking<Unit> {
        val server = B2FakeServer.standard()
        val booking = (server.engine("uid_alice").bookWithProfessional(
            sel(server, EST_A, "srv_cut", TOMORROW, "12:00"), "pro_a1"
        ) as B2BookingOutcome.Confirmed).booking
        val before = server.agenda(EST_A, "pro_a1", TOMORROW)

        assertEquals(
            B2CompleteOutcome.Denied,
            server.engine("uid_pro_b1", B2FakeServer.ActorRole.PROFESSIONAL, setOf(EST_B))
                .complete(EST_A, booking.bookingId)
        )
        assertEquals(
            B2CompleteOutcome.Denied,
            server.engine("uid_establishment", B2FakeServer.ActorRole.ESTABLISHMENT, setOf(EST_A))
                .complete(EST_A, booking.bookingId)
        )
        assertEquals(before, server.agenda(EST_A, "pro_a1", TOMORROW))
        assertEquals("UPCOMING", server.bookings.getValue("$EST_A/${booking.bookingId}")["status"])
    }

    @Test
    fun sourceGuard_noForeignProfessionalFallback_noHardcodedSlots() {
        val src = listOf(File("src/main/java/com/example/ui/screens/BookingAndMarketplaceScreens.kt"), File("app/src/main/java/com/example/ui/screens/BookingAndMarketplaceScreens.kt"))
            .first { it.exists() }.readText()
        assertFalse(src.contains(".ifEmpty { BeautizyCatalog.professionals }"))
        val wizard = src.substringAfter("fun BookingWizardScreen(").substringBefore("fun AppointmentsHistoryScreen(")
        assertFalse(wizard.contains("BeautizyCatalog"))
        assertFalse(wizard.contains("availableSlots"))
        val vm = listOf(File("src/main/java/com/example/ui/viewmodel/BeautizyViewModel.kt"), File("app/src/main/java/com/example/ui/viewmodel/BeautizyViewModel.kt"))
            .first { it.exists() }.readText()
        assertFalse("the local-only booking path must stay removed", vm.contains("fun confirmBooking("))
    }

    // ------------------------------------------------------------------ booking screen

    private fun setWizard(
        server: B2FakeServer,
        establishmentId: String = EST_A,
        signedIn: Boolean = true,
        onConfirmed: (B2ConfirmedBooking) -> Unit = {},
        onSignIn: () -> Unit = {}
    ) {
        val est = BeautizyCatalog.establishments.first { it.id == establishmentId }
        composeTestRule.setContent {
            BeautizyTheme(darkTheme = false, isArabic = false, themePreset = DzThemePreset.BEAUTY_LUXURY, renderTier = DzRenderTier.BALANCED) {
                BookingWizardScreen(
                    establishment = est,
                    initialServiceId = "srv_cut",
                    initialProId = "",
                    strings = AppStrings.forLang("fr"),
                    isSignedIn = signedIn,
                    bookingEngine = server.engine(if (signedIn) "uid_alice" else null),
                    onRequestSignIn = onSignIn,
                    onBookingConfirmed = onConfirmed,
                    onNavigateToAppointments = {}
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun pickTomorrowAt(time: String) {
        composeTestRule.onNodeWithTag("booking_wizard_list").performScrollToNode(hasTestTag("b2_dates_row"))
        composeTestRule.onNodeWithTag("b2_dates_row").performScrollToNode(hasTestTag("b2_date_${TOMORROW.iso}"))
        composeTestRule.onNodeWithTag("b2_date_${TOMORROW.iso}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("booking_wizard_list").performScrollToNode(hasTestTag("b2_times_row"))
        composeTestRule.onNodeWithTag("b2_times_row").performScrollToNode(hasTestTag("b2_time_${time.replace(':', '-')}"))
        composeTestRule.onNodeWithTag("b2_time_${time.replace(':', '-')}").performClick()
        composeTestRule.waitForIdle()
    }

    private fun confirm() {
        composeTestRule.onNodeWithTag("booking_wizard_list").performScrollToNode(hasTestTag("confirm_booking_submit_btn"))
        composeTestRule.onNodeWithTag("confirm_booking_submit_btn").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun screen_signInRequired() {
        var asked = false
        setWizard(B2FakeServer.standard(), signedIn = false, onSignIn = { asked = true })
        composeTestRule.onNodeWithTag("b2_sign_in_required").assertIsDisplayed()
        composeTestRule.onNodeWithTag("b2_sign_in_btn").performClick()
        assertTrue(asked)
    }

    @Test
    fun screen_establishmentWithoutProfessional_showsExplicitMessage() {
        setWizard(B2FakeServer.standard(), establishmentId = "est_oran_dar_elhanna")
        composeTestRule.onNodeWithTag("b2_no_professional").assertIsDisplayed()
    }

    @Test
    fun screen_catalogueNetworkError_thenRetry() {
        val server = B2FakeServer.standard().apply { catalogueFails = true }
        setWizard(server)
        composeTestRule.onNodeWithTag("b2_load_error").assertIsDisplayed()
        server.catalogueFails = false
        composeTestRule.onNodeWithTag("b2_retry_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("booking_wizard_list").assertIsDisplayed()
    }

    @Test
    fun screen_modeA_onlyThisEstablishmentsProfessionals_thenBooks() {
        val server = B2FakeServer.standard()
        var confirmed: B2ConfirmedBooking? = null
        setWizard(server, onConfirmed = { confirmed = it })
        composeTestRule.onNodeWithTag("booking_wizard_list").performScrollToNode(hasTestTag("b2_mode_manual"))
        composeTestRule.onNodeWithTag("b2_pro_pro_a1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("b2_pro_pro_a2").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithTagCount("b2_pro_pro_b1") == 0) // other establishment
        assertTrue(composeTestRule.onAllNodesWithTagCount("b2_pro_pro_off") == 0) // inactive
        composeTestRule.onNodeWithTag("b2_pro_pro_a2").performClick()
        // Nothing can be confirmed before a time is chosen.
        composeTestRule.onNodeWithTag("booking_wizard_list").performScrollToNode(hasTestTag("confirm_booking_submit_btn"))
        composeTestRule.onNodeWithTag("confirm_booking_submit_btn").assertIsNotEnabled()
        pickTomorrowAt("10:00")
        confirm()
        composeTestRule.onNodeWithTag("b2_confirmed_card").assertIsDisplayed()
        assertEquals("pro_a2", confirmed!!.professional.id)
        assertEquals(TOMORROW, confirmed!!.date)
        assertEquals("10:00", confirmed!!.startTime)
        assertEquals(45, confirmed!!.durationMinutes)
        assertTrue(B2Cells.allAre(server.agenda(EST_A, "pro_a2", TOMORROW), 120, 9, '1'))
    }

    @Test
    fun screen_modeB_firstAvailable_withRitualDuration() {
        val server = B2FakeServer.standard()
        var confirmed: B2ConfirmedBooking? = null
        setWizard(server, onConfirmed = { confirmed = it })
        composeTestRule.onNodeWithTag("booking_wizard_list").performScrollToNode(hasTestTag("b2_service_srv_color"))
        composeTestRule.onNodeWithTag("b2_service_srv_color").performClick()
        composeTestRule.onNodeWithTag("booking_wizard_list").performScrollToNode(hasTestTag("b2_ritual_rit_gold"))
        composeTestRule.onNodeWithTag("b2_ritual_rit_gold").performClick()
        composeTestRule.onNodeWithTag("booking_wizard_list").performScrollToNode(hasTestTag("b2_mode_auto"))
        composeTestRule.onNodeWithTag("b2_mode_auto").performClick()
        pickTomorrowAt("14:00")
        composeTestRule.onNodeWithTag("booking_wizard_list").performScrollToNode(hasTestTag("b2_total_duration"))
        composeTestRule.onNodeWithTag("b2_total_duration").assertIsDisplayed()
        confirm()
        composeTestRule.onNodeWithTag("b2_confirmed_card").assertIsDisplayed()
        assertEquals("pro_a1", confirmed!!.professional.id) // the only one performing colour
        assertEquals(145, confirmed!!.durationMinutes)
        assertEquals(7200, confirmed!!.priceDzd)
    }

    @Test
    fun screen_noAvailability_andConflictAndNetworkErrorsNeverShowConfirmation() {
        val server = B2FakeServer.standard()
        var confirmations = 0
        setWizard(server, onConfirmed = { confirmations++ })
        // Closed day: explicit "no slot" message.
        composeTestRule.onNodeWithTag("booking_wizard_list").performScrollToNode(hasTestTag("b2_dates_row"))
        composeTestRule.onNodeWithTag("b2_dates_row").performScrollToNode(hasTestTag("b2_date_${CLOSED_DAY.iso}"))
        composeTestRule.onNodeWithTag("b2_date_${CLOSED_DAY.iso}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("booking_wizard_list").performScrollToNode(hasTestTag("b2_no_times"))
        composeTestRule.onNodeWithTag("b2_no_times").assertIsDisplayed()

        // Someone takes the slot after it was displayed: conflict message, no confirmation.
        pickTomorrowAt("10:00")
        server.occupy(EST_A, "pro_a1", TOMORROW, 10 * 60, 45)
        confirm()
        composeTestRule.onNodeWithTag("b2_message").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithTagCount("b2_confirmed_card"))

        // Network down: error message, no confirmation, nothing written.
        pickTomorrowAt("11:00")
        server.networkDown = true
        confirm()
        composeTestRule.onNodeWithTag("b2_message").assertIsDisplayed()
        assertEquals(0, confirmations)
        assertEquals(0, server.commits.get())
        assertEquals(0, composeTestRule.onAllNodesWithTagCount("b2_confirmed_card"))
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTagCount(tag: String): Int =
        onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().size
}
