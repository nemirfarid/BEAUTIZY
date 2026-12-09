package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppointmentEntity
import com.example.data.AppointmentStatus
import com.example.data.BeautizyDao
import com.example.data.BeautizyDatabase
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * LOT 2d: lifecycle of appointments and orders (BookingLifecycle.kt), legacy / unknown statuses,
 * the transactional DAO operations (read + lifecycle check + compare-and-set), their behaviour
 * under concurrency and the preservation of untouched data. Temporary databases, fictitious data only.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Lot2dLifecycleTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    // ------------------------------------------------------------------ pure lifecycle

    @Test
    fun appointmentTransitionMatrix_isExhaustive() {
        val allowed = setOf(
            AppointmentStatus.UPCOMING to AppointmentStatus.COMPLETED,
            AppointmentStatus.UPCOMING to AppointmentStatus.CANCELLED
        )
        for (from in AppointmentStatus.entries) {
            for (to in AppointmentStatus.entries) {
                assertEquals("$from -> $to", (from to to) in allowed, from.canTransitionTo(to))
            }
            assertEquals("reschedule from $from", from == AppointmentStatus.UPCOMING, from.canBeRescheduled)
            assertEquals(
                "isFinal $from",
                from == AppointmentStatus.COMPLETED || from == AppointmentStatus.CANCELLED,
                from.isFinal
            )
        }
    }

    @Test
    fun orderTransitionMatrix_isExhaustive() {
        // Current rule, unchanged by LOT 2d (SHIPPED -> CANCELLED is a pending business decision).
        val allowed = setOf(
            OrderStatus.PENDING to OrderStatus.CONFIRMED,
            OrderStatus.PENDING to OrderStatus.CANCELLED,
            OrderStatus.CONFIRMED to OrderStatus.SHIPPED,
            OrderStatus.CONFIRMED to OrderStatus.CANCELLED,
            OrderStatus.SHIPPED to OrderStatus.DELIVERED,
            OrderStatus.SHIPPED to OrderStatus.CANCELLED
        )
        for (from in OrderStatus.entries) {
            for (to in OrderStatus.entries) {
                assertEquals("$from -> $to", (from to to) in allowed, from.canTransitionTo(to))
            }
        }
    }

    @Test
    fun legacyAndUnknownStatuses_areNormalisedOrLocked() {
        assertEquals(AppointmentStatus.CANCELLED, AppointmentStatus.fromCode("cancelled"))
        assertEquals(AppointmentStatus.UPCOMING, AppointmentStatus.fromCode(" Upcoming "))
        assertEquals(AppointmentStatus.COMPLETED, AppointmentStatus.fromCode("completed"))
        for (raw in listOf(null, "", "   ", "UNKNOWN", "VRO-1234", "DONE", "CONFIRMED", "Confirmé", "ANNULÉ")) {
            val status = AppointmentStatus.fromCode(raw)
            assertEquals("appointment '$raw'", AppointmentStatus.UNKNOWN, status)
            assertFalse(status.canBeRescheduled)
            assertTrue(AppointmentStatus.entries.none { status.canTransitionTo(it) })
        }

        assertEquals(OrderStatus.SHIPPED, OrderStatus.fromCode("shipped"))
        assertEquals(OrderStatus.PENDING, OrderStatus.fromCode(" Pending"))
        for (raw in listOf(null, "", "UNKNOWN", "RETURNED", "UPCOMING", "LIVRÉ", "paid")) {
            val status = OrderStatus.fromCode(raw)
            assertEquals("order '$raw'", OrderStatus.UNKNOWN, status)
            assertTrue(OrderStatus.entries.none { status.canTransitionTo(it) })
        }
    }

    // ------------------------------------------------------------------ Room transactional operations
    // LOT 2d step 2: the tests call the DAO operations themselves (read + lifecycle check +
    // compare-and-set in one Room transaction); the raw compare-and-set queries are protected.

    @Test
    fun b2RoomProjection_isIdempotentForRepeatedAndConcurrentCallbacks() = withFileDb("lot10_b2_projection") { dao ->
        val booking = appt("BZY-LOT10-ONE")

        // A normal callback inserts once; retrying the same confirmed server booking is a no-op.
        assertTrue(dao.insertAppointmentIfAbsent(booking))
        assertFalse(dao.insertAppointmentIfAbsent(booking))
        assertEquals(1, dao.countAppointmentsWithTicket("BZY-LOT10-ONE"))

        // Concurrent callbacks for the same ticket are serialized by Room's transaction.
        val results = race(N) { dao.insertAppointmentIfAbsent(appt("BZY-LOT10-RACE")) }
        assertEquals(1, results.count { it })
        assertEquals(1, dao.countAppointmentsWithTicket("BZY-LOT10-RACE"))

        // Existing legacy duplicates are preserved and do not cause another B2 projection.
        dao.insertAppointment(appt("BZY-LEGACY-DUP"))
        dao.insertAppointment(appt("BZY-LEGACY-DUP"))
        assertFalse(dao.insertAppointmentIfAbsent(appt("BZY-LEGACY-DUP")))
        assertEquals(2, dao.countAppointmentsWithTicket("BZY-LEGACY-DUP"))
    }

    @Test
    fun appointmentOperations_followTheLifecycle() = withDb { dao ->
        dao.insertAppointment(appt("BZY-CAS-1"))
        val id = dao.getAllAppointments().first().single().id

        // Reschedule keeps UPCOMING, then the appointment is closed, then everything is refused.
        assertTrue(dao.rescheduleAppointment(id, "Mar", "11:00", "moved"))
        assertFalse(dao.transitionAppointment(id, AppointmentStatus.UPCOMING))
        assertFalse(dao.transitionAppointment(id, AppointmentStatus.UNKNOWN))
        assertTrue(dao.transitionAppointment(id, AppointmentStatus.COMPLETED))
        assertFalse(dao.transitionAppointment(id, AppointmentStatus.COMPLETED)) // double validation
        assertFalse(dao.transitionAppointment(id, AppointmentStatus.CANCELLED))
        assertFalse(dao.rescheduleAppointment(id, "Mer", "12:00", ""))
        val final = dao.getAppointmentById(id)
        assertEquals("COMPLETED", final?.status)
        assertEquals("Mar", final?.dateLabel)
        assertEquals("11:00", final?.timeSlot)
        assertEquals("moved", final?.notes)

        dao.insertAppointment(appt("BZY-CAS-2"))
        val id2 = dao.getAllAppointments().first().first { it.ticketCode == "BZY-CAS-2" }.id
        assertTrue(dao.transitionAppointment(id2, AppointmentStatus.CANCELLED))
        for (target in AppointmentStatus.entries) assertFalse("CANCELLED -> $target", dao.transitionAppointment(id2, target))
        assertFalse(dao.rescheduleAppointment(id2, "Mer", "12:00", ""))
        assertEquals("CANCELLED", dao.getAppointmentById(id2)?.status)

        // Missing rows are refused, nothing is created.
        assertFalse(dao.transitionAppointment(999_999, AppointmentStatus.CANCELLED))
        assertFalse(dao.rescheduleAppointment(999_999, "Mar", "11:00", ""))
        assertEquals(2, dao.getAllAppointments().first().size)
    }

    @Test
    fun orderOperations_followTheLifecycleAndRefuseFinalStatuses() = withDb { dao ->
        dao.insertOrder(order("ORD-CAS-1", "PENDING"))
        val id = dao.getAllOrders().first().single().id

        assertFalse(dao.transitionOrder(id, OrderStatus.SHIPPED)) // skipping steps
        assertFalse(dao.transitionOrder(id, OrderStatus.DELIVERED))
        assertTrue(dao.transitionOrder(id, OrderStatus.CONFIRMED))
        assertFalse(dao.transitionOrder(id, OrderStatus.CONFIRMED)) // double validation
        assertFalse(dao.transitionOrder(id, OrderStatus.PENDING)) // going back
        assertTrue(dao.transitionOrder(id, OrderStatus.SHIPPED))
        assertTrue(dao.transitionOrder(id, OrderStatus.DELIVERED))
        for (target in OrderStatus.entries) assertFalse("DELIVERED -> $target", dao.transitionOrder(id, target))
        assertEquals("DELIVERED", dao.getOrderById(id)?.status)

        dao.insertOrder(order("ORD-CAS-2", "PENDING"))
        val id2 = dao.getAllOrders().first().first { it.orderCode == "ORD-CAS-2" }.id
        assertTrue(dao.transitionOrder(id2, OrderStatus.CANCELLED))
        for (target in OrderStatus.entries) assertFalse("CANCELLED -> $target", dao.transitionOrder(id2, target))
        assertEquals("CANCELLED", dao.getOrderById(id2)?.status)

        assertFalse(dao.transitionOrder(999_999, OrderStatus.CONFIRMED))
        assertEquals(2, dao.getAllOrders().first().size)
    }

    @Test
    fun everyStoredStatus_crossEveryTarget_matchesTheLifecycle() = withDb { dao ->
        // Each (stored value, target) pair on a fresh row: the DAO result equals the lifecycle answer,
        // and a refused call leaves the row byte-for-byte identical.
        val storedAppointmentValues = AppointmentStatus.entries.map { it.code } + listOf("cancelled", " Upcoming", "WEIRD", "")
        var n = 0
        for (stored in storedAppointmentValues) for (target in AppointmentStatus.entries) {
            dao.insertAppointment(appt("BZY-X-${n++}", status = stored))
            val row = dao.getAllAppointments().first().first { it.ticketCode == "BZY-X-${n - 1}" }
            val expected = AppointmentStatus.fromCode(stored).canTransitionTo(target)
            assertEquals("'$stored' -> $target", expected, dao.transitionAppointment(row.id, target))
            val after = dao.getAppointmentById(row.id)
            assertEquals(if (expected) row.copy(status = target.code) else row, after)
        }
        val storedOrderValues = OrderStatus.entries.map { it.code } + listOf("shipped", "Pending ", "RETURNED", "")
        for (stored in storedOrderValues) for (target in OrderStatus.entries) {
            dao.insertOrder(order("ORD-X-${n++}", stored))
            val row = dao.getAllOrders().first().first { it.orderCode == "ORD-X-${n - 1}" }
            val expected = OrderStatus.fromCode(stored).canTransitionTo(target)
            assertEquals("'$stored' -> $target", expected, dao.transitionOrder(row.id, target))
            assertEquals(if (expected) row.copy(status = target.code) else row, dao.getOrderById(row.id))
        }
    }

    @Test
    fun legacyRows_areNeverRewritten_andMixedCaseRowsTransitionFromTheirStoredValue() = withDb { dao ->
        val legacyAppointments = listOf("WEIRD", "", "VRO-OLD", "UNKNOWN", "cancelled", "Upcoming")
        legacyAppointments.forEachIndexed { i, s -> dao.insertAppointment(appt("BZY-LEG-$i", status = s)) }
        val legacyOrders = listOf("RETURNED", "", "paid", "delivered", "Pending")
        legacyOrders.forEachIndexed { i, s -> dao.insertOrder(order("ORD-LEG-$i", s)) }

        val apptRows = dao.getAllAppointments().first().associateBy { it.ticketCode }
        val orderRows = dao.getAllOrders().first().associateBy { it.orderCode }

        // Unknown and final legacy values: every transition and reschedule is refused, the row is untouched.
        for (i in 0..4) {
            val row = apptRows.getValue("BZY-LEG-$i")
            for (target in AppointmentStatus.entries) assertFalse(dao.transitionAppointment(row.id, target))
            assertFalse(dao.rescheduleAppointment(row.id, "X", "Y", "Z"))
            assertEquals(row, dao.getAppointmentById(row.id))
        }
        for (i in 0..3) {
            val row = orderRows.getValue("ORD-LEG-$i")
            for (target in OrderStatus.entries) assertFalse(dao.transitionOrder(row.id, target))
            assertEquals(row, dao.getOrderById(row.id))
        }

        // Mixed case: the stored value is used as the expected status, so the legacy row still moves.
        val upcoming = apptRows.getValue("BZY-LEG-5")
        assertTrue(dao.rescheduleAppointment(upcoming.id, "Mar", "11:00", ""))
        assertEquals("Upcoming", dao.getAppointmentById(upcoming.id)?.status) // reschedule never rewrites status
        assertTrue(dao.transitionAppointment(upcoming.id, AppointmentStatus.CANCELLED))
        assertEquals("CANCELLED", dao.getAppointmentById(upcoming.id)?.status)

        val pending = orderRows.getValue("ORD-LEG-4")
        assertTrue(dao.transitionOrder(pending.id, OrderStatus.CONFIRMED))
        assertEquals("CONFIRMED", dao.getOrderById(pending.id)?.status)
    }

    @Test
    fun aTransition_changesOnlyTheStatusOfTheTargetedRow() = withDb { dao ->
        (1..3).forEach { dao.insertAppointment(appt("BZY-KEEP-$it")) }
        (1..3).forEach { dao.insertOrder(order("ORD-KEEP-$it", "PENDING")) }
        val apptsBefore = dao.getAllAppointments().first().associateBy { it.id }
        val ordersBefore = dao.getAllOrders().first().associateBy { it.id }
        val targetAppt = apptsBefore.values.first { it.ticketCode == "BZY-KEEP-2" }
        val targetOrder = ordersBefore.values.first { it.orderCode == "ORD-KEEP-2" }

        assertTrue(dao.transitionAppointment(targetAppt.id, AppointmentStatus.CANCELLED))
        assertTrue(dao.transitionOrder(targetOrder.id, OrderStatus.CONFIRMED))

        val apptsAfter = dao.getAllAppointments().first().associateBy { it.id }
        val ordersAfter = dao.getAllOrders().first().associateBy { it.id }
        assertEquals(apptsBefore.keys, apptsAfter.keys)
        assertEquals(ordersBefore.keys, ordersAfter.keys)
        for ((id, before) in apptsBefore) {
            val expected = if (id == targetAppt.id) before.copy(status = "CANCELLED") else before
            assertEquals(expected, apptsAfter[id])
        }
        for ((id, before) in ordersBefore) {
            val expected = if (id == targetOrder.id) before.copy(status = "CONFIRMED") else before
            assertEquals(expected, ordersAfter[id])
        }
    }

    // ------------------------------------------------------------------ concurrency

    @Test
    fun concurrentAppointmentTransitions_exactlyOneWins() = withFileDb("lot2d_conc_appt") { dao ->
        repeat(ROUNDS) { round ->
            dao.insertAppointment(appt("BZY-CONC-$round"))
            val id = dao.getAllAppointments().first().first { it.ticketCode == "BZY-CONC-$round" }.id
            val results = race(N) { i ->
                val target = if (i % 2 == 0) AppointmentStatus.CANCELLED else AppointmentStatus.COMPLETED
                target to dao.transitionAppointment(id, target)
            }
            val winners = results.filter { it.second }
            assertEquals("round $round", 1, winners.size)
            assertEquals(winners.single().first.code, dao.getAppointmentById(id)?.status)
        }
    }

    @Test
    fun concurrentCancelAndReschedule_neverMoveAClosedAppointment() = withFileDb("lot2d_conc_resched") { dao ->
        repeat(ROUNDS) { round ->
            dao.insertAppointment(appt("BZY-RS-$round"))
            val id = dao.getAllAppointments().first().first { it.ticketCode == "BZY-RS-$round" }.id
            val results = race(N) { i ->
                if (i == 0) "cancel" to dao.transitionAppointment(id, AppointmentStatus.CANCELLED)
                else "move$i" to dao.rescheduleAppointment(id, "J$i", "H$i", "N$i")
            }
            assertTrue(results.single { it.first == "cancel" }.second)
            val row = dao.getAppointmentById(id)!!
            assertEquals("CANCELLED", row.status)
            // Once cancelled nothing can move it: the stored slot is the original one or one written before the cancel.
            assertFalse(dao.rescheduleAppointment(id, "Z", "Z", "Z"))
            assertEquals(row, dao.getAppointmentById(id))
        }
    }

    @Test
    fun concurrentOrderTransitions_exactlyOneWins() = withFileDb("lot2d_conc_order") { dao ->
        repeat(ROUNDS) { round ->
            dao.insertOrder(order("ORD-CONC-$round", "SHIPPED"))
            val id = dao.getAllOrders().first().first { it.orderCode == "ORD-CONC-$round" }.id
            val results = race(N) { i ->
                val target = if (i % 2 == 0) OrderStatus.DELIVERED else OrderStatus.CANCELLED
                target to dao.transitionOrder(id, target)
            }
            val winners = results.filter { it.second }
            assertEquals("round $round", 1, winners.size)
            assertEquals(winners.single().first.code, dao.getOrderById(id)?.status)
        }
    }

    @Test
    fun concurrentDoubleValidation_onlyOneConfirmation() = withFileDb("lot2d_conc_guarded") { dao ->
        repeat(ROUNDS) { round ->
            dao.insertOrder(order("ORD-DBL-$round", "PENDING"))
            val id = dao.getAllOrders().first().first { it.orderCode == "ORD-DBL-$round" }.id
            val results = race(N) { dao.transitionOrder(id, OrderStatus.CONFIRMED) }
            assertEquals("round $round", 1, results.count { it })
            assertEquals("CONFIRMED", dao.getOrderById(id)?.status)
        }
    }

    /** Starts [n] coroutines on the IO pool, released together by one gate, and returns their results. */
    private suspend fun <T> race(n: Int, op: suspend (Int) -> T): List<T> = coroutineScope {
        val gate = CompletableDeferred<Unit>()
        val jobs = (0 until n).map { i -> async(Dispatchers.IO) { gate.await(); op(i) } }
        gate.complete(Unit)
        jobs.awaitAll()
    }

    // ------------------------------------------------------------------ helpers

    private fun withDb(block: suspend (BeautizyDao) -> Unit) = runBlocking<Unit> {
        val db = Room.inMemoryDatabaseBuilder(context, BeautizyDatabase::class.java).build()
        try {
            block(db.dao())
        } finally {
            db.close()
        }
    }

    /** File database (temporary, deleted afterwards) so that concurrent writers use real connections. */
    private fun withFileDb(name: String, block: suspend (BeautizyDao) -> Unit) = runBlocking<Unit> {
        context.deleteDatabase(name)
        val db = Room.databaseBuilder(context, BeautizyDatabase::class.java, name).build()
        try {
            block(db.dao())
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    private fun appt(ticket: String, status: String = "UPCOMING") = AppointmentEntity(
        ticketCode = ticket, establishmentId = "est_t", establishmentNameFr = "S", establishmentNameAr = "S",
        serviceId = "srv", serviceNameFr = "C", serviceNameAr = "C", stylistNameFr = "A", stylistNameAr = "A",
        dateLabel = "Lun", timeSlot = "10:00", priceDzd = 1000, status = status, customerPhone = "", notes = ""
    )

    private fun order(code: String, status: String) = OrderEntity(
        orderCode = code, source = "MARKETPLACE", customerName = "Client Fictif", customerPhone = "",
        wilayaCode = 31, communeName = "Oran", itemsSummary = "1x Produit", subtotalDzd = 1000, discountDzd = 0,
        deliveryFeeDzd = 0, totalDzd = 1000, paymentMethod = "COD", status = status, loyaltyPointsEarned = 10
    )

    private companion object {
        const val N = 16
        const val ROUNDS = 20
    }
}
