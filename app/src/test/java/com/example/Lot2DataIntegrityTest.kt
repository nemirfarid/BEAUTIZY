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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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

    /** Exported (CI-generated, committed) Room schema v3: the exact SQL and columns Room used for v3. */
    private fun schemaV3Entities(): List<JSONObject> {
        val candidates = listOf(
            File("schemas/com.example.data.BeautizyDatabase/3.json"),
            File("app/schemas/com.example.data.BeautizyDatabase/3.json")
        )
        val file = candidates.firstOrNull { it.exists() } ?: error("schema 3.json not found")
        val entities = JSONObject(file.readText()).getJSONObject("database").getJSONArray("entities")
        return (0 until entities.length()).map { entities.getJSONObject(it) }
    }

    private val v1Tables = setOf(
        "appointments", "favorites", "cart_items", "custom_pro_services", "establishment_moderation", "notifications"
    )

    private fun tablesForVersion(version: Int): Set<String> {
        val all = schemaV3Entities().map { it.getString("tableName") }.toSet()
        return when (version) {
            1 -> v1Tables
            2 -> all - "sync_outbox"
            3 -> all
            else -> error("unsupported legacy version $version")
        }
    }

    private fun createLegacyDb(name: String, version: Int): File {
        context.deleteDatabase(name)
        val file = context.getDatabasePath(name)
        file.parentFile?.mkdirs()
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        val tables = tablesForVersion(version)
        schemaV3Entities().filter { it.getString("tableName") in tables }.forEach { entity ->
            val table = entity.getString("tableName")
            db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
            // Fill EVERY column of EVERY legacy table with fictitious, deterministic values.
            val fields = entity.getJSONArray("fields")
            for (row in 1..3) {
                val cols = mutableListOf<String>()
                val values = mutableListOf<Any>()
                for (f in 0 until fields.length()) {
                    val field = fields.getJSONObject(f)
                    val col = field.getString("columnName")
                    cols += "`$col`"
                    values += when {
                        table == "appointments" && col == "ticketCode" -> "VRO-1234" // duplicated legacy ticket
                        field.getString("affinity") == "INTEGER" -> row * 10 + f
                        field.getString("affinity") == "REAL" -> row + f / 10.0
                        else -> "fictif_${table}_${col}_$row"
                    }
                }
                db.execSQL(
                    "INSERT INTO `$table` (${cols.joinToString()}) VALUES (${cols.joinToString { "?" }})",
                    values.toTypedArray()
                )
            }
        }
        db.version = version
        db.close()
        return file
    }

    /** Full content of a table, every column as text, ordered by rowid. */
    private fun snapshot(query: (String) -> android.database.Cursor, table: String): List<List<String?>> {
        val c = query("SELECT * FROM `$table` ORDER BY rowid")
        val rows = mutableListOf<List<String?>>()
        val names = c.columnNames.sorted()
        while (c.moveToNext()) rows += names.map { c.getString(c.getColumnIndexOrThrow(it)) }
        c.close()
        return rows
    }

    private fun assertMigratesToV4(version: Int) {
        val name = "lot2_migration_from_v$version.db"
        val file = createLegacyDb(name, version)
        val legacyTables = tablesForVersion(version)

        val before = SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { raw ->
            legacyTables.associateWith { t -> snapshot({ sql -> raw.rawQuery(sql, null) }, t) }
        }
        before.forEach { (t, rows) -> assertEquals("$t seeded", 3, rows.size) }

        val migrated = Room.databaseBuilder(context, BeautizyDatabase::class.java, name)
            .addMigrations(*BeautizyDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            // Opening makes Room run the migrations, then validate the full v4 schema
            // (tables, columns AND indexes) against what the entities expect.
            val sqlite = migrated.openHelper.readableDatabase
            assertEquals(4, sqlite.version)

            // Table-by-table, row-by-row, column-by-column comparison: nothing lost or altered.
            legacyTables.forEach { t ->
                assertEquals("data of $t changed by migration v$version->4", before.getValue(t), snapshot({ sql -> sqlite.query(sql) }, t))
            }
            // Tables introduced after the legacy version exist and are empty.
            (tablesForVersion(3) - legacyTables).forEach { t ->
                assertTrue("$t must be empty", snapshot({ sql -> sqlite.query(sql) }, t).isEmpty())
            }
            // Duplicate legacy tickets are still readable through the DAO (no unique-index crash).
            assertEquals(3, runBlocking { migrated.dao().getAllAppointments().first() }.count { it.ticketCode == "VRO-1234" })

            val cursor = sqlite.query("SELECT name FROM sqlite_master WHERE type='index' AND name LIKE 'index_%'")
            val indexes = mutableSetOf<String>()
            while (cursor.moveToNext()) indexes += cursor.getString(0)
            cursor.close()
            assertEquals(
                setOf(
                    "index_appointments_ticketCode", "index_appointments_status", "index_appointments_establishmentId",
                    "index_appointments_createdAt", "index_orders_orderCode", "index_orders_status", "index_orders_createdAt",
                    "index_notifications_isRead", "index_merchant_products_sku", "index_merchant_transactions_timestamp",
                    "index_admin_audit_logs_timestamp", "index_sync_outbox_syncStatus"
                ),
                indexes
            )
        } finally {
            migrated.close()
            context.deleteDatabase(name)
        }
    }

    @Test
    fun migration1To4_preservesEveryRowOfEveryTable() = assertMigratesToV4(1)

    @Test
    fun migration2To4_preservesEveryRowOfEveryTable() = assertMigratesToV4(2)

    @Test
    fun migration3To4_preservesEveryRowOfEveryTable_andKeepsDuplicateLegacyTickets() = assertMigratesToV4(3)

    @Test
    fun noDestructiveFallback_missingMigrationFailsInsteadOfWipingData() {
        val name = "lot2_no_fallback.db"
        val file = createLegacyDb(name, 3)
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
        assertEquals(3, c.getInt(0)) // data untouched
        c.close()
        raw.close()
        context.deleteDatabase(name)
    }

    @Test
    fun ids_haveExpectedFormat_andDoNotCollide() = runBlocking<Unit> {
        val group = "[23456789ABCDEFGHJKMNPQRSTUVWXYZ]{4}"
        val regex = Regex("^BZY-\\d{6}-$group-$group-$group-$group$")
        val codes = HashSet<String>()
        // 200 000 codes generated within the same day: any collision would fail this test.
        repeat(200_000) {
            val code = BeautizyIds.newCode(BeautizyIds.APPOINTMENT_PREFIX)
            assertTrue(code, regex.matches(code))
            assertTrue(code.length <= 40) // Firestore rules limit
            codes += code
        }
        assertEquals(200_000, codes.size)

        var calls = 0
        val unique = BeautizyIds.generateUnique("ORD") { calls++; calls < 3 }
        assertTrue(unique.startsWith("ORD-"))
        assertEquals(3, calls)
        try {
            BeautizyIds.generateUnique("ORD", maxAttempts = 3) { true }
            fail("must not reuse a taken code")
        } catch (expected: IllegalStateException) {
        }
    }

    @Test
    fun concurrentBookings_insertedInParallel_allGetDistinctTickets() = runBlocking<Unit> {
        val db = Room.inMemoryDatabaseBuilder(context, BeautizyDatabase::class.java).build()
        try {
            val dao = db.dao()
            // 8 parallel writers x 250 bookings, each generating its ticket and checking Room first.
            coroutineScope {
                (1..8).map {
                    async(Dispatchers.IO) {
                        repeat(250) {
                            val ticket = BeautizyIds.generateUnique(BeautizyIds.APPOINTMENT_PREFIX) { code ->
                                dao.countAppointmentsWithTicket(code) > 0
                            }
                            dao.insertAppointment(appt(ticket = ticket))
                        }
                    }
                }.awaitAll()
            }
            val all = dao.getAllAppointments().first()
            assertEquals(2000, all.size)
            assertEquals(2000, all.map { it.ticketCode }.toSet().size)
            assertEquals(2000, all.map { it.id }.toSet().size)
        } finally {
            db.close()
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
    fun dao_neverSilentlyOverwrites_andStatusChangesAreCompareAndSet() = runBlocking<Unit> {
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
    fun backupMerge_neverOverwritesAnUnrelatedLocalRowSharingTheSameId() = runBlocking<Unit> {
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
