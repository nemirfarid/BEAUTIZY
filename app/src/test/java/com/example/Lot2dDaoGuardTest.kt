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
 * checks that a MERGE backup restore never reactivates a cancelled appointment nor moves a final or
 * unknown status backwards. Temporary databases with fictitious data only.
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
    fun mergeStatusRules_matchTheLifecycle() {
        val m = BackupRestoreManager
        // New row: backup value restored as before.
        assertEquals("UPCOMING", m.mergedAppointmentStatus(null, "UPCOMING"))
        assertEquals("WEIRD", m.mergedAppointmentStatus(null, "WEIRD"))
        // Forward moves are restored.
        assertEquals("CANCELLED", m.mergedAppointmentStatus("UPCOMING", "CANCELLED"))
        assertEquals("COMPLETED", m.mergedAppointmentStatus("UPCOMING", "COMPLETED"))
        // A cancelled / completed appointment is never reactivated or changed.
        for (local in listOf("CANCELLED", "cancelled", "COMPLETED")) {
            for (backup in listOf("UPCOMING", "COMPLETED", "CANCELLED", "WEIRD")) {
                assertEquals("$local <- $backup", local, m.mergedAppointmentStatus(local, backup))
            }
        }
        // Unknown local value is never rewritten; unknown backup value never overwrites a known one.
        assertEquals("WEIRD", m.mergedAppointmentStatus("WEIRD", "CANCELLED"))
        assertEquals("UPCOMING", m.mergedAppointmentStatus("UPCOMING", "WEIRD"))
        assertEquals("Upcoming", m.mergedAppointmentStatus("Upcoming", "UPCOMING")) // same status: no rewrite

        assertEquals("CONFIRMED", m.mergedOrderStatus("PENDING", "CONFIRMED"))
        assertEquals("DELIVERED", m.mergedOrderStatus("PENDING", "DELIVERED")) // reachable through allowed steps
        assertEquals("CANCELLED", m.mergedOrderStatus("SHIPPED", "CANCELLED"))
        assertEquals("SHIPPED", m.mergedOrderStatus("SHIPPED", "PENDING")) // backwards: kept
        assertEquals("CONFIRMED", m.mergedOrderStatus("CONFIRMED", "PENDING"))
        for (local in listOf("DELIVERED", "CANCELLED", "delivered", "paid")) {
            for (backup in OrderStatus.entries.map { it.code } + "WEIRD") {
                assertEquals("$local <- $backup", local, m.mergedOrderStatus(local, backup))
            }
        }
        assertEquals("PENDING", m.mergedOrderStatus("PENDING", "RETURNED"))
    }

    @Test
    fun mergeRestore_neverReactivatesNorRegresses_butStillRestoresForwardMovesAndOtherFields() = runBlocking<Unit> {
        val db = Room.inMemoryDatabaseBuilder(context, BeautizyDatabase::class.java).allowMainThreadQueries().build()
        try {
            val dao = db.dao()
            // Backup taken while everything was still open.
            dao.insertAppointment(appt("BZY-M-CANCEL", "UPCOMING", notes = "backup"))
            dao.insertAppointment(appt("BZY-M-DONE", "UPCOMING", notes = "backup"))
            dao.insertAppointment(appt("BZY-M-LEGACY", "UPCOMING", notes = "backup"))
            dao.insertOrder(order("ORD-M-DELIV", "PENDING"))
            dao.insertOrder(order("ORD-M-SHIP", "PENDING"))
            val backup = BackupRestoreManager.createFullJsonBackup(context, dao, UserPreferencesState())

            // Local state moved on afterwards (and one legacy unknown value).
            val appts = dao.getAllAppointments().first().associateBy { it.ticketCode }
            val orders = dao.getAllOrders().first().associateBy { it.orderCode }
            assertTrue(dao.transitionAppointment(appts.getValue("BZY-M-CANCEL").id, AppointmentStatus.CANCELLED))
            assertTrue(dao.transitionAppointment(appts.getValue("BZY-M-DONE").id, AppointmentStatus.COMPLETED))
            dao.clearAppointmentsTable()
            dao.insertAppointment(appts.getValue("BZY-M-CANCEL").copy(status = "CANCELLED", notes = "local"))
            dao.insertAppointment(appts.getValue("BZY-M-DONE").copy(status = "COMPLETED", notes = "local"))
            dao.insertAppointment(appts.getValue("BZY-M-LEGACY").copy(status = "WEIRD", notes = "local"))
            val delivId = orders.getValue("ORD-M-DELIV").id
            assertTrue(dao.transitionOrder(delivId, OrderStatus.CONFIRMED))
            assertTrue(dao.transitionOrder(delivId, OrderStatus.SHIPPED))
            assertTrue(dao.transitionOrder(delivId, OrderStatus.DELIVERED))
            assertTrue(dao.transitionOrder(orders.getValue("ORD-M-SHIP").id, OrderStatus.CONFIRMED))
            assertTrue(dao.transitionOrder(orders.getValue("ORD-M-SHIP").id, OrderStatus.SHIPPED))

            val result = BackupRestoreManager.restoreFromBackup(
                dao, backup.rawJsonContent, RestoreStrategy.MERGE_PRESERVE_EXISTING, false, db
            )
            assertTrue(result is RestoreExecutionResult.Success)

            val after = dao.getAllAppointments().first().associateBy { it.ticketCode }
            assertEquals(3, after.size)
            assertEquals("CANCELLED", after.getValue("BZY-M-CANCEL").status) // never reactivated
            assertEquals("COMPLETED", after.getValue("BZY-M-DONE").status)
            assertEquals("WEIRD", after.getValue("BZY-M-LEGACY").status) // unknown kept as is
            // Other fields keep the previous restore behaviour (backup values applied).
            assertEquals("backup", after.getValue("BZY-M-CANCEL").notes)
            val afterOrders = dao.getAllOrders().first().associateBy { it.orderCode }
            assertEquals(2, afterOrders.size)
            assertEquals("DELIVERED", afterOrders.getValue("ORD-M-DELIV").status)
            assertEquals("SHIPPED", afterOrders.getValue("ORD-M-SHIP").status)

            // Forward move: local went back in time (older copy), the backup's more advanced status is restored.
            val newer = BackupRestoreManager.createFullJsonBackup(context, dao, UserPreferencesState())
            val shipId = afterOrders.getValue("ORD-M-SHIP").id
            dao.clearOrdersTable()
            dao.insertOrder(afterOrders.getValue("ORD-M-SHIP").copy(id = shipId, status = "CONFIRMED"))
            BackupRestoreManager.restoreFromBackup(dao, newer.rawJsonContent, RestoreStrategy.MERGE_PRESERVE_EXISTING, false, db)
            val forward = dao.getAllOrders().first().associateBy { it.orderCode }
            assertEquals("SHIPPED", forward.getValue("ORD-M-SHIP").status)
            assertEquals("DELIVERED", forward.getValue("ORD-M-DELIV").status) // new row restored as in backup

            // Explicitly confirmed full replace keeps restoring the backup exactly (unchanged behaviour).
            BackupRestoreManager.restoreFromBackup(dao, backup.rawJsonContent, RestoreStrategy.REPLACE_ALL_CONFIRMED, true, db)
            assertEquals(setOf("UPCOMING"), dao.getAllAppointments().first().map { it.status }.toSet())
            assertEquals(setOf("PENDING"), dao.getAllOrders().first().map { it.status }.toSet())

            File(backup.filePath).delete()
            File(newer.filePath).delete()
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
