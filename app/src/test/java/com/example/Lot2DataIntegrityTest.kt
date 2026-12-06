package com.example

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppointmentEntity
import com.example.data.AppointmentStatus
import com.example.data.BackupRestoreManager
import com.example.data.BeautizyDatabase
import com.example.data.BeautizyIds
import com.example.data.CartItemEntity
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.RestoreExecutionResult
import com.example.data.RestoreStrategy
import com.example.data.UserPreferencesState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * LOT 2 — Room v4 migrations, identifiers, lifecycle, anti-overwrite and backup merge.
 * All databases here are temporary files filled with fictitious data and deleted afterwards.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Lot2DataIntegrityTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    /** Exported (CI-generated, committed) Room schema v3: the exact SQL Room used for v3. */
    private fun schemaV3CreateStatements(excludeTables: Set<String> = emptySet()): List<String> {
        val candidates = listOf(
            File("schemas/com.example.data.BeautizyDatabase/3.json"),
            File("app/schemas/com.example.data.BeautizyDatabase/3.json")
        )
        val file = candidates.firstOrNull { it.exists() } ?: error("schema 3.json not found")
        val entities = JSONObject(file.readText()).getJSONObject("database").getJSONArray("entities")
        return (0 until entities.length()).map { entities.getJSONObject(it) }
            .filter { it.getString("tableName") !in excludeTables }
            .map { it.getString("createSql").replace("\${TABLE_NAME}", it.getString("tableName")) }
    }

    private fun createLegacyDb(name: String, version: Int, excludeTables: Set<String>): File {
        context.deleteDatabase(name)
        val file = context.getDatabasePath(name)
        file.parentFile?.mkdirs()
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        schemaV3CreateStatements(excludeTables).forEach(db::execSQL)
        // Fictitious legacy rows, including two DUPLICATE legacy ticket codes (old random generator).
        repeat(2) { i ->
            db.execSQL(
                """INSERT INTO appointments (ticketCode, establishmentId, establishmentNameFr, establishmentNameAr,
                   serviceId, serviceNameFr, serviceNameAr, stylistNameFr, stylistNameAr, dateLabel, timeSlot,
                   priceDzd, status, customerPhone, notes, createdAt)
                   VALUES ('VRO-1234', 'est_test', 'Salon Test', 'صالون', 'srv_1', 'Coupe', 'قص', 'A', 'أ',
                   'Lun', '10:00', ${1000 + i}, 'UPCOMING', '+213000000000', 'legacy $i', ${1700000000000L + i})"""
            )
        }
        db.execSQL("INSERT INTO cart_items (productId, quantity, addedAt) VALUES ('prod_a', 3, 1700000000000)")
        db.execSQL("INSERT INTO notifications (titleFr, titleAr, messageFr, messageAr, timeLabelFr, timeLabelAr, isRead, type) VALUES ('t','t','m','m','x','x',0,'BOOKING')")
        db.version = version
        db.close()
        return file
    }

    private fun assertMigratesToV4(version: Int, excludeTables: Set<String>) = runBlocking {
        val name = "lot2_migration_from_v$version.db"
        createLegacyDb(name, version, excludeTables)
        val migrated = Room.databaseBuilder(context, BeautizyDatabase::class.java, name)
            .addMigrations(*BeautizyDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            // Room validates the full v4 schema (tables, columns AND indexes) when opening.
            val appts = migrated.dao().getAllAppointments().first()
            assertEquals(2, appts.size)
            assertEquals(2, appts.count { it.ticketCode == "VRO-1234" }) // duplicates preserved, no crash
            assertEquals(3, migrated.dao().getAllCartItems().first().single().quantity)
            assertEquals(1, migrated.dao().getAllNotifications().first().size)
            assertEquals(4, migrated.openHelper.readableDatabase.version)

            val cursor = migrated.openHelper.readableDatabase.query(
                "SELECT name FROM sqlite_master WHERE type='index' AND name LIKE 'index_%'"
            )
            val indexes = mutableSetOf<String>()
            while (cursor.moveToNext()) indexes += cursor.getString(0)
            cursor.close()
            assertTrue(indexes.containsAll(listOf(
                "index_appointments_ticketCode", "index_appointments_status",
                "index_orders_orderCode", "index_sync_outbox_syncStatus"
            )))
        } finally {
            migrated.close()
            context.deleteDatabase(name)
        }
    }

    @Test
    fun migration3To4_isNonDestructive_andKeepsDuplicateLegacyTickets() = assertMigratesToV4(3, emptySet())

    @Test
    fun migration2To4_createsOutboxAndIndexes() = assertMigratesToV4(2, setOf("sync_outbox"))

    @Test
    fun noDestructiveFallback_missingMigrationFailsInsteadOfWipingData() {
        val name = "lot2_no_fallback.db"
        val file = createLegacyDb(name, 3, emptySet())
        val db = Room.databaseBuilder(context, BeautizyDatabase::class.java, name)
            .addMigrations(BeautizyDatabase.MIGRATION_1_2, BeautizyDatabase.MIGRATION_2_3) // 3->4 missing
            .allowMainThreadQueries()
            .build()
        try {
            db.openHelper.writableDatabase
            fail("Room must refuse to open without a migration path")
        } catch (expected: IllegalStateException) {
            // expected
        } finally {
            db.close()
        }
        val raw = SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
        val c = raw.rawQuery("SELECT COUNT(*) FROM appointments", null)
        c.moveToFirst()
        assertEquals(2, c.getInt(0)) // data untouched
        c.close()
        raw.close()
        context.deleteDatabase(name)
    }

    @Test
    fun ids_haveExpectedFormat_andDoNotCollide() = runBlocking {
        val regex = Regex("^BZY-\\d{6}-[23456789ABCDEFGHJKMNPQRSTUVWXYZ]{6}$")
        val codes = HashSet<String>()
        repeat(50_000) {
            val code = BeautizyIds.newCode(BeautizyIds.APPOINTMENT_PREFIX)
            assertTrue(code, regex.matches(code))
            codes += code
        }
        assertEquals(50_000, codes.size)

        val taken = mutableSetOf<String>()
        var calls = 0
        val unique = BeautizyIds.generateUnique("ORD") { candidate -> calls++; calls < 3 || candidate in taken }
        assertTrue(unique.startsWith("ORD-"))
        assertEquals(3, calls)
        try {
            BeautizyIds.generateUnique("ORD", maxAttempts = 3) { true }
            fail("must not reuse a taken code")
        } catch (expected: IllegalStateException) {
        }
    }

    @Test
    fun lifecycle_transitionsAreEnforced() {
        assertTrue(AppointmentStatus.UPCOMING.canTransitionTo(AppointmentStatus.COMPLETED))
        assertTrue(AppointmentStatus.UPCOMING.canTransitionTo(AppointmentStatus.CANCELLED))
        assertFalse(AppointmentStatus.CANCELLED.canTransitionTo(AppointmentStatus.UPCOMING))
        assertFalse(AppointmentStatus.COMPLETED.canTransitionTo(AppointmentStatus.CANCELLED))
        assertFalse(AppointmentStatus.CANCELLED.canBeRescheduled)
        assertEquals(AppointmentStatus.UNKNOWN, AppointmentStatus.fromCode("WHATEVER"))
        assertFalse(AppointmentStatus.UNKNOWN.canTransitionTo(AppointmentStatus.COMPLETED))

        assertTrue(OrderStatus.PENDING.canTransitionTo(OrderStatus.CONFIRMED))
        assertTrue(OrderStatus.SHIPPED.canTransitionTo(OrderStatus.DELIVERED))
        assertFalse(OrderStatus.PENDING.canTransitionTo(OrderStatus.DELIVERED))
        assertFalse(OrderStatus.DELIVERED.canTransitionTo(OrderStatus.CANCELLED))
        assertFalse(OrderStatus.CANCELLED.canTransitionTo(OrderStatus.PENDING))
    }

    private fun appt(id: Int = 0, ticket: String, status: String = "UPCOMING") = AppointmentEntity(
        id = id, ticketCode = ticket, establishmentId = "est_t", establishmentNameFr = "S", establishmentNameAr = "S",
        serviceId = "srv", serviceNameFr = "C", serviceNameAr = "C", stylistNameFr = "A", stylistNameAr = "A",
        dateLabel = "Lun", timeSlot = "10:00", priceDzd = 1000, status = status, customerPhone = "", notes = ""
    )

    @Test
    fun dao_neverSilentlyOverwrites_andStatusChangesAreCompareAndSet() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, BeautizyDatabase::class.java).allowMainThreadQueries().build()
        try {
            val dao = db.dao()
            dao.insertAppointment(appt(ticket = "BZY-1"))
            val stored = dao.getAllAppointments().first().single()
            try {
                dao.insertAppointment(appt(id = stored.id, ticket = "BZY-OVERWRITE"))
                fail("insert with an existing id must fail instead of overwriting")
            } catch (expected: SQLiteConstraintException) {
            }
            assertEquals("BZY-1", dao.getAppointmentById(stored.id)?.ticketCode)
            assertEquals(1, dao.countAppointmentsWithTicket("BZY-1"))

            // Compare-and-set: second concurrent transition loses, final status cannot be reopened.
            assertEquals(1, dao.transitionAppointmentStatus(stored.id, "UPCOMING", "CANCELLED"))
            assertEquals(0, dao.transitionAppointmentStatus(stored.id, "UPCOMING", "COMPLETED"))
            assertEquals(0, dao.rescheduleAppointmentIfStatus(stored.id, "UPCOMING", "Mar", "11:00", ""))
            assertEquals("CANCELLED", dao.getAppointmentById(stored.id)?.status)

            // Upsert of natural keys updates in place (no delete + re-insert).
            dao.upsertCartItem(CartItemEntity(productId = "p1", quantity = 1, addedAt = 5L))
            dao.upsertCartItem(CartItemEntity(productId = "p1", quantity = 4, addedAt = 5L))
            assertEquals(4, dao.getAllCartItems().first().single().quantity)
        } finally {
            db.close()
        }
    }

    @Test
    fun backupMerge_neverOverwritesAnUnrelatedLocalRowSharingTheSameId() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, BeautizyDatabase::class.java).allowMainThreadQueries().build()
        try {
            val dao = db.dao()
            dao.insertAppointment(appt(ticket = "BZY-BACKED-UP"))
            dao.insertOrder(
                OrderEntity(
                    orderCode = "ORD-BACKED-UP", source = "MARKETPLACE", customerName = "X", customerPhone = "",
                    wilayaCode = 31, communeName = "Oran", itemsSummary = "1x", subtotalDzd = 100, discountDzd = 0,
                    deliveryFeeDzd = 0, totalDzd = 100, paymentMethod = "COD", status = "PENDING", loyaltyPointsEarned = 1
                )
            )
            val backup = BackupRestoreManager.createFullJsonBackup(context, dao, UserPreferencesState())
            val backedUpId = dao.getAllAppointments().first().single().id

            // Simulate another device state: the same numeric id now holds a DIFFERENT local appointment.
            dao.clearAppointmentsTable()
            dao.insertAppointment(appt(id = backedUpId, ticket = "BZY-LOCAL-ONLY"))

            val result = BackupRestoreManager.restoreFromBackup(
                dao = dao,
                rawJson = backup.rawJsonContent,
                strategy = RestoreStrategy.MERGE_PRESERVE_EXISTING,
                userConfirmedDestructiveReplace = false,
                database = db
            )
            assertTrue(result is RestoreExecutionResult.Success)
            val tickets = dao.getAllAppointments().first().map { it.ticketCode }.toSet()
            assertEquals(setOf("BZY-LOCAL-ONLY", "BZY-BACKED-UP"), tickets) // nothing lost

            // A second merge of the same backup does not duplicate anything.
            BackupRestoreManager.restoreFromBackup(
                dao, backup.rawJsonContent, RestoreStrategy.MERGE_PRESERVE_EXISTING, false, db
            )
            assertEquals(2, dao.getAllAppointments().first().size)
            assertEquals(1, dao.getAllOrders().first().size)

            // Full confirmed replace restores exactly the backup.
            BackupRestoreManager.restoreFromBackup(
                dao, backup.rawJsonContent, RestoreStrategy.REPLACE_ALL_CONFIRMED, true, db
            )
            val afterReplace = dao.getAllAppointments().first()
            assertEquals(listOf("BZY-BACKED-UP"), afterReplace.map { it.ticketCode })
            assertNotEquals(0, afterReplace.single().id)
            File(backup.filePath).delete()
        } finally {
            db.close()
        }
    }
}
