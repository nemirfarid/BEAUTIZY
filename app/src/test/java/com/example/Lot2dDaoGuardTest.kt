package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppointmentEntity
import com.example.data.AppointmentStatus
import com.example.data.BackupRestoreManager
import com.example.data.BeautizyDao
import com.example.data.BeautizyDatabase
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.RestoreExecutionResult
import com.example.data.RestoreStrategy
import com.example.data.UserPreferencesState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.lang.reflect.Modifier

/**
 * LOT 2d step 2: guards against any return of an unconditional status change in the Room DAO, and
 * checks rule A of the MERGE backup restore: an existing local status is always kept as is.
 * Temporary databases with fictitious data only.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Lot2dDaoGuardTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun mainSource(relative: String): File =
        listOf(File("src/main/java/$relative"), File("app/src/main/java/$relative")).firstOrNull { it.exists() }
            ?: error("source $relative not found")

    // ------------------------------------------------------------------ guard

    @Test
    fun dao_exposesNoUnconditionalStatusOrScheduleUpdate() {
        val publicNames = BeautizyDao::class.java.methods.map { it.name }.toSet()
        for (removed in listOf(
            "updateAppointmentStatus", "updateAppointmentSchedule", "updateOrderStatus",
            "transitionAppointmentStatus", "rescheduleAppointmentIfStatus", "transitionOrderStatus"
        )) {
            assertFalse("$removed must not be public on BeautizyDao", removed in publicNames)
        }
        for (raw in listOf("casAppointmentStatus", "casRescheduleAppointment", "casOrderStatus")) {
            val method = BeautizyDao::class.java.declaredMethods.single { it.name == raw }
            assertTrue("$raw must stay protected", Modifier.isProtected(method.modifiers))
        }
        for (op in listOf("transitionAppointment", "rescheduleAppointment", "transitionOrder")) {
            assertTrue("$op must be public", op in publicNames)
        }

        // Source check: every UPDATE of appointments / orders is a protected compare-and-set on the status,
        // and the DAO declares no @Update (whole-row update) at all.
        val source = mainSource("com/example/data/BeautizyDatabase.kt").readText()
        val daoBody = source.substringAfter("abstract class BeautizyDao {").substringBefore("\n}\n")
        assertFalse("no @Update in the DAO", Regex("@Update\\b").containsMatchIn(daoBody))
        val queryThenFun = Regex("@Query\\(\"([^\"]*)\"\\)\\s*\\n\\s*([^\\n]*fun\\s+\\w+)")
        val guarded = queryThenFun.findAll(daoBody)
            .filter { Regex("^\\s*UPDATE\\s+(appointments|orders)\\b", RegexOption.IGNORE_CASE).containsMatchIn(it.groupValues[1]) }
            .toList()
        assertEquals("expected exactly the 3 compare-and-set updates", 3, guarded.size)
        for (m in guarded) {
            val (sql, decl) = m.destructured
            assertTrue("unconditional update: $sql", sql.contains("AND status = :expectedStatus"))
            assertTrue("must be protected: $decl", decl.trim().startsWith("protected abstract"))
        }
    }

    @Test
    fun restoreUpserts_areOnlyCalledByTheBackupRestore() {
        val root = mainSource("com/example/data/BeautizyDatabase.kt").parentFile!!.parentFile!!
        val offenders = root.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filter { it.name != "BackupRestoreManager.kt" && it.name != "BeautizyDatabase.kt" }
            .filter { f -> f.readText().let { it.contains("upsertAppointmentRecord(") || it.contains("upsertOrderRecord(") } }
            .map { it.name }
            .toList()
        assertEquals(emptyList<String>(), offenders)
    }

    // ------------------------------------------------------------------ restore merge

    @Test
    fun mergeStatusRule_A_existingLocalStatusIsAlwaysKept() {
        val m = BackupRestoreManager
        val apptValues = AppointmentStatus.entries.map { it.code } + listOf("cancelled", "Upcoming", "WEIRD", "")
        val orderValues = OrderStatus.entries.map { it.code } + listOf("delivered", "Pending", "RETURNED", "paid", "")
        // Existing row: the local value is returned exactly, whatever the backup says (no forward, no backward).
        for (local in apptValues) for (backup in apptValues) {
            assertEquals("appointment '$local' <- '$backup'", local, m.mergedAppointmentStatus(local, backup))
        }
        for (local in orderValues) for (backup in orderValues) {
            assertEquals("order '$local' <- '$backup'", local, m.mergedOrderStatus(local, backup))
        }
        // New row (absent locally): the backup value is restored as before, unknown values included.
        for (backup in apptValues) assertEquals(backup, m.mergedAppointmentStatus(null, backup))
        for (backup in orderValues) assertEquals(backup, m.mergedOrderStatus(null, backup))
    }

    @Test
    fun mergeRestore_keepsEveryExistingLocalStatus_andRestoresNewRowsAndOtherFields() = runBlocking<Unit> {
        val db = Room.inMemoryDatabaseBuilder(context, BeautizyDatabase::class.java).allowMainThreadQueries().build()
        try {
            val dao = db.dao()
            // Backup B1: the more advanced state (forward-move candidates) plus rows that will be new locally.
            dao.insertAppointment(appt("BZY-A-DONE", "COMPLETED", notes = "backup"))
            dao.insertAppointment(appt("BZY-A-CANC", "CANCELLED", notes = "backup"))
            dao.insertAppointment(appt("BZY-A-NEW", "COMPLETED", notes = "backup"))
            dao.insertAppointment(appt("BZY-A-NEWX", "WEIRD", notes = "backup"))
            dao.insertOrder(order("ORD-A-DELIV", "DELIVERED"))
            dao.insertOrder(order("ORD-A-NEW", "SHIPPED"))
            val advanced = BackupRestoreManager.createFullJsonBackup(context, dao, UserPreferencesState())

            // Local state is OLDER: UPCOMING / PENDING. B1 must not move them forward.
            dao.clearAppointmentsTable()
            dao.clearOrdersTable()
            dao.insertAppointment(appt("BZY-A-DONE", "UPCOMING", notes = "local"))
            dao.insertAppointment(appt("BZY-A-CANC", "UPCOMING", notes = "local"))
            dao.insertOrder(order("ORD-A-DELIV", "PENDING"))
            assertTrue(
                BackupRestoreManager.restoreFromBackup(
                    dao, advanced.rawJsonContent, RestoreStrategy.MERGE_PRESERVE_EXISTING, false, db
                ) is RestoreExecutionResult.Success
            )
            var appts = dao.getAllAppointments().first().associateBy { it.ticketCode }
            var orders = dao.getAllOrders().first().associateBy { it.orderCode }
            assertEquals("UPCOMING", appts.getValue("BZY-A-DONE").status) // UPCOMING -> COMPLETED refused
            assertEquals("UPCOMING", appts.getValue("BZY-A-CANC").status) // UPCOMING -> CANCELLED refused
            assertEquals("PENDING", orders.getValue("ORD-A-DELIV").status) // PENDING -> DELIVERED refused
            // New rows are restored with the backup status, unknown value included.
            assertEquals("COMPLETED", appts.getValue("BZY-A-NEW").status)
            assertEquals("WEIRD", appts.getValue("BZY-A-NEWX").status)
            assertEquals("SHIPPED", orders.getValue("ORD-A-NEW").status)
            // Other fields of existing rows keep the previous restore behaviour (backup values applied).
            assertEquals("backup", appts.getValue("BZY-A-DONE").notes)
            assertEquals(4, appts.size)
            assertEquals(2, orders.size)

            // Backup B2: open state. Local rows become terminal or unknown: never reactivated nor rewritten.
            dao.clearAppointmentsTable()
            dao.clearOrdersTable()
            dao.insertAppointment(appt("BZY-A-DONE", "UPCOMING"))
            dao.insertAppointment(appt("BZY-A-CANC", "UPCOMING"))
            dao.insertAppointment(appt("BZY-A-NEWX", "UPCOMING"))
            dao.insertOrder(order("ORD-A-DELIV", "PENDING"))
            dao.insertOrder(order("ORD-A-NEW", "PENDING"))
            val open = BackupRestoreManager.createFullJsonBackup(context, dao, UserPreferencesState())
            val ids = dao.getAllAppointments().first().associate { it.ticketCode to it.id }
            val orderIds = dao.getAllOrders().first().associate { it.orderCode to it.id }
            assertTrue(dao.transitionAppointment(ids.getValue("BZY-A-DONE"), AppointmentStatus.COMPLETED))
            assertTrue(dao.transitionAppointment(ids.getValue("BZY-A-CANC"), AppointmentStatus.CANCELLED))
            dao.clearAppointmentsTable()
            dao.insertAppointment(appt("BZY-A-DONE", "COMPLETED"))
            dao.insertAppointment(appt("BZY-A-CANC", "cancelled"))
            dao.insertAppointment(appt("BZY-A-NEWX", "WEIRD"))
            for (step in listOf(OrderStatus.CONFIRMED, OrderStatus.SHIPPED, OrderStatus.DELIVERED)) {
                assertTrue(dao.transitionOrder(orderIds.getValue("ORD-A-DELIV"), step))
            }
            assertTrue(dao.transitionOrder(orderIds.getValue("ORD-A-NEW"), OrderStatus.CANCELLED))
            BackupRestoreManager.restoreFromBackup(dao, open.rawJsonContent, RestoreStrategy.MERGE_PRESERVE_EXISTING, false, db)
            appts = dao.getAllAppointments().first().associateBy { it.ticketCode }
            orders = dao.getAllOrders().first().associateBy { it.orderCode }
            assertEquals("COMPLETED", appts.getValue("BZY-A-DONE").status)
            assertEquals("cancelled", appts.getValue("BZY-A-CANC").status) // never reactivated, raw value kept
            assertEquals("WEIRD", appts.getValue("BZY-A-NEWX").status) // unknown kept as is
            assertEquals("DELIVERED", orders.getValue("ORD-A-DELIV").status)
            assertEquals("CANCELLED", orders.getValue("ORD-A-NEW").status)

            // Explicitly confirmed full replace keeps restoring the backup exactly (unchanged behaviour).
            BackupRestoreManager.restoreFromBackup(dao, open.rawJsonContent, RestoreStrategy.REPLACE_ALL_CONFIRMED, true, db)
            assertEquals(setOf("UPCOMING"), dao.getAllAppointments().first().map { it.status }.toSet())
            assertEquals(setOf("PENDING"), dao.getAllOrders().first().map { it.status }.toSet())
            assertEquals(3, dao.getAllAppointments().first().size)

            File(advanced.filePath).delete()
            File(open.filePath).delete()
        } finally {
            db.close()
        }
    }

    private fun appt(ticket: String, status: String, notes: String = "") = AppointmentEntity(
        ticketCode = ticket, establishmentId = "est_t", establishmentNameFr = "S", establishmentNameAr = "S",
        serviceId = "srv", serviceNameFr = "C", serviceNameAr = "C", stylistNameFr = "A", stylistNameAr = "A",
        dateLabel = "Lun", timeSlot = "10:00", priceDzd = 1000, status = status, customerPhone = "", notes = notes
    )

    private fun order(code: String, status: String) = OrderEntity(
        orderCode = code, source = "MARKETPLACE", customerName = "Client Fictif", customerPhone = "",
        wilayaCode = 31, communeName = "Oran", itemsSummary = "1x Produit", subtotalDzd = 1000, discountDzd = 0,
        deliveryFeeDzd = 0, totalDzd = 1000, paymentMethod = "COD", status = status, loyaltyPointsEarned = 10
    )
}
