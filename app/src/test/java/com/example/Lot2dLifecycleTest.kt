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
 * LOT 2d, step 1: tests only, no behaviour change.
 * Pins the CURRENT lifecycle of appointments and orders (BookingLifecycle.kt), the handling of
 * legacy / unknown statuses, the SQL compare-and-set of the DAO, its behaviour under concurrency
 * and the preservation of untouched data. Temporary databases with fictitious data only.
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

    // ------------------------------------------------------------------ Room compare-and-set

    /** Same sequence as BeautizyViewModel.transitionAppointment: read, check lifecycle, compare-and-set. */
    private suspend fun guardedAppointmentTransition(dao: BeautizyDao, id: Int, target: AppointmentStatus): Boolean {
        val current = dao.getAppointmentById(id) ?: return false
        if (!AppointmentStatus.fromCode(current.status).canTransitionTo(target)) return false
        return dao.transitionAppointmentStatus(id, current.status, target.code) == 1
    }

    /** Same sequence as BeautizyViewModel.updateOrderStatus (after the permission check). */
    private suspend fun guardedOrderTransition(dao: BeautizyDao, id: Int, target: OrderStatus): Boolean {
        val current = dao.getOrderById(id) ?: return false
        return OrderStatus.fromCode(current.status).canTransitionTo(target) &&
            dao.transitionOrderStatus(id, current.status, target.code) == 1
    }

    @Test
    fun appointmentCompareAndSet_appliesOnlyFromTheExpectedStatus() = withDb { dao ->
        dao.insertAppointment(appt("BZY-CAS-1"))
        val id = dao.getAllAppointments().first().single().id

        // Stale expected status: nothing written.
        assertEquals(0, dao.transitionAppointmentStatus(id, "CANCELLED", "COMPLETED"))
        assertEquals(0, dao.rescheduleAppointmentIfStatus(id, "COMPLETED", "Mar", "11:00", "x"))
        assertEquals("UPCOMING", dao.getAppointmentById(id)?.status)
        assertEquals("10:00", dao.getAppointmentById(id)?.timeSlot)

        // Reschedule keeps UPCOMING, then a guarded transition closes it, then everything is refused.
        assertEquals(1, dao.rescheduleAppointmentIfStatus(id, "UPCOMING", "Mar", "11:00", "moved"))
        assertTrue(guardedAppointmentTransition(dao, id, AppointmentStatus.COMPLETED))
        assertFalse(guardedAppointmentTransition(dao, id, AppointmentStatus.CANCELLED))
        assertEquals(0, dao.rescheduleAppointmentIfStatus(id, "UPCOMING", "Mer", "12:00", ""))
        val final = dao.getAppointmentById(id)
        assertEquals("COMPLETED", final?.status)
        assertEquals("Mar", final?.dateLabel)
        assertEquals("11:00", final?.timeSlot)
        assertFalse(guardedAppointmentTransition(dao, 999_999, AppointmentStatus.CANCELLED))
    }

    @Test
    fun orderCompareAndSet_followsTheLifecycleAndRefusesStaleOrFinalStatuses() = withDb { dao ->
        dao.insertOrder(order("ORD-CAS-1", "PENDING"))
        val id = dao.getAllOrders().first().single().id

        assertEquals(0, dao.transitionOrderStatus(id, "CONFIRMED", "SHIPPED"))
        assertEquals("PENDING", dao.getOrderById(id)?.status)

        assertFalse(guardedOrderTransition(dao, id, OrderStatus.DELIVERED)) // skipping steps
        assertTrue(guardedOrderTransition(dao, id, OrderStatus.CONFIRMED))
        assertFalse(guardedOrderTransition(dao, id, OrderStatus.CONFIRMED)) // double validation
        assertTrue(guardedOrderTransition(dao, id, OrderStatus.SHIPPED))
        assertTrue(guardedOrderTransition(dao, id, OrderStatus.DELIVERED))
        for (target in OrderStatus.entries) assertFalse("DELIVERED -> $target", guardedOrderTransition(dao, id, target))
        assertEquals("DELIVERED", dao.getOrderById(id)?.status)

        dao.insertOrder(order("ORD-CAS-2", "PENDING"))
        val id2 = dao.getAllOrders().first().first { it.orderCode == "ORD-CAS-2" }.id
        assertTrue(guardedOrderTransition(dao, id2, OrderStatus.CANCELLED))
        for (target in OrderStatus.entries) assertFalse("CANCELLED -> $target", guardedOrderTransition(dao, id2, target))
        assertEquals("CANCELLED", dao.getOrderById(id2)?.status)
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
            for (target in AppointmentStatus.entries) assertFalse(guardedAppointmentTransition(dao, row.id, target))
            assertEquals(0, dao.rescheduleAppointmentIfStatus(row.id, "UPCOMING", "X", "Y", "Z"))
            assertEquals(row, dao.getAppointmentById(row.id))
        }
        for (i in 0..3) {
            val row = orderRows.getValue("ORD-LEG-$i")
            for (target in OrderStatus.entries) assertFalse(guardedOrderTransition(dao, row.id, target))
            assertEquals(row, dao.getOrderById(row.id))
        }

        // Mixed case: the SQL comparison is case-sensitive, so the normalised code alone would not match;
        // the stored value is used as the expected status, as the ViewModel does.
        val upcoming = apptRows.getValue("BZY-LEG-5")
        assertEquals(0, dao.transitionAppointmentStatus(upcoming.id, "UPCOMING", "CANCELLED"))
        assertTrue(guardedAppointmentTransition(dao, upcoming.id, AppointmentStatus.CANCELLED))
        assertEquals("CANCELLED", dao.getAppointmentById(upcoming.id)?.status)

        val pending = orderRows.getValue("ORD-LEG-4")
        assertTrue(guardedOrderTransition(dao, pending.id, OrderStatus.CONFIRMED))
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

        assertTrue(guardedAppointmentTransition(dao, targetAppt.id, AppointmentStatus.CANCELLED))
        assertTrue(guardedOrderTransition(dao, targetOrder.id, OrderStatus.CONFIRMED))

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
            val gate = CompletableDeferred<Unit>()
            val results = coroutineScope {
                val jobs = (0 until N).map { i ->
                    val target = if (i % 2 == 0) AppointmentStatus.CANCELLED else AppointmentStatus.COMPLETED
                    async(Dispatchers.IO) {
                        gate.await()
                        target to dao.transitionAppointmentStatus(id, "UPCOMING", target.code)
                    }
                }
                gate.complete(Unit)
                jobs.awaitAll()
            }
            val winners = results.filter { it.second == 1 }
            assertEquals("round $round", 1, winners.size)
            assertEquals(winners.single().first.code, dao.getAppointmentById(id)?.status)
        }
    }

    @Test
    fun concurrentOrderTransitions_exactlyOneWins() = withFileDb("lot2d_conc_order") { dao ->
        repeat(ROUNDS) { round ->
            dao.insertOrder(order("ORD-CONC-$round", "SHIPPED"))
            val id = dao.getAllOrders().first().first { it.orderCode == "ORD-CONC-$round" }.id
            val gate = CompletableDeferred<Unit>()
            val results = coroutineScope {
                val jobs = (0 until N).map { i ->
                    val target = if (i % 2 == 0) OrderStatus.DELIVERED else OrderStatus.CANCELLED
                    async(Dispatchers.IO) {
                        gate.await()
                        target to dao.transitionOrderStatus(id, "SHIPPED", target.code)
                    }
                }
                gate.complete(Unit)
                jobs.awaitAll()
            }
            val winners = results.filter { it.second == 1 }
            assertEquals("round $round", 1, winners.size)
            assertEquals(winners.single().first.code, dao.getOrderById(id)?.status)
        }
    }

    @Test
    fun concurrentGuardedDoubleValidation_onlyOneConfirmation() = withFileDb("lot2d_conc_guarded") { dao ->
        repeat(ROUNDS) { round ->
            dao.insertOrder(order("ORD-DBL-$round", "PENDING"))
            val id = dao.getAllOrders().first().first { it.orderCode == "ORD-DBL-$round" }.id
            val gate = CompletableDeferred<Unit>()
            val results = coroutineScope {
                val jobs = (0 until N).map {
                    async(Dispatchers.IO) {
                        gate.await()
                        guardedOrderTransition(dao, id, OrderStatus.CONFIRMED)
                    }
                }
                gate.complete(Unit)
                jobs.awaitAll()
            }
            assertEquals("round $round", 1, results.count { it })
            assertEquals("CONFIRMED", dao.getOrderById(id)?.status)
        }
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
