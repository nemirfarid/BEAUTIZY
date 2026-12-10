package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.Upsert
import androidx.room.Index
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

val Context.beautizyDataStore by preferencesDataStore(name = "beautizy_dz_prefs")

// =====================================================================
// V1 ENTITIES (Preserved intact — ZERO destructive changes)
// =====================================================================

@Entity(
    tableName = "appointments",
    indices = [Index(value = ["ticketCode"]), Index(value = ["status"]), Index(value = ["establishmentId"]), Index(value = ["createdAt"])]
)
data class AppointmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val ticketCode: String,
    val establishmentId: String,
    val establishmentNameFr: String,
    val establishmentNameAr: String,
    val serviceId: String,
    val serviceNameFr: String,
    val serviceNameAr: String,
    val stylistNameFr: String,
    val stylistNameAr: String,
    val dateLabel: String,
    val timeSlot: String,
    val priceDzd: Int,
    val status: String, // "UPCOMING", "COMPLETED", "CANCELLED"
    val customerPhone: String,
    val notes: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val itemId: String, // e.g. "est_oran_1" or "prod_1"
    val itemType: String, // "ESTABLISHMENT" or "PRODUCT"
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey val productId: String,
    val quantity: Int,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_pro_services")
data class CustomServiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val establishmentId: String,
    val nameFr: String,
    val nameAr: String,
    val categoryId: String,
    val durationMinutes: Int,
    val priceDzd: Int,
    val isAvailable: Boolean = true
)

@Entity(tableName = "establishment_moderation")
data class EstablishmentModerationEntity(
    @PrimaryKey val establishmentId: String,
    val nameFr: String,
    val nameAr: String,
    val ownerName: String,
    val phone: String,
    val wilayaCode: Int,
    val communeNameFr: String,
    val communeNameAr: String,
    val status: String, // "PENDING", "VERIFIED", "SUSPENDED"
    val submittedAt: String
)

@Entity(
    tableName = "notifications",
    indices = [Index(value = ["isRead"])]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val titleFr: String,
    val titleAr: String,
    val messageFr: String,
    val messageAr: String,
    val timeLabelFr: String,
    val timeLabelAr: String,
    val isRead: Boolean = false,
    val type: String // "BOOKING", "ORDER", "PROMO", "ADMIN", "POS"
)

// =====================================================================
// V2 ENTITIES (Added cleanly via non-destructive MIGRATION_1_2)
// =====================================================================

@Entity(
    tableName = "orders",
    indices = [Index(value = ["orderCode"]), Index(value = ["status"]), Index(value = ["createdAt"])]
)
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val orderCode: String,
    val source: String, // "MARKETPLACE" or "POS"
    val customerName: String,
    val customerPhone: String,
    val wilayaCode: Int,
    val communeName: String,
    val itemsSummary: String,
    val subtotalDzd: Int,
    val discountDzd: Int,
    val deliveryFeeDzd: Int,
    val totalDzd: Int,
    val paymentMethod: String, // "COD", "CASH_POS", "CIB_DEMO"
    val status: String, // "PENDING", "CONFIRMED", "SHIPPED", "DELIVERED", "CANCELLED"
    val loyaltyPointsEarned: Int,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "merchant_products",
    indices = [Index(value = ["sku"])]
)
data class MerchantProductEntity(
    @PrimaryKey val productId: String,
    val sku: String,
    val categoryId: String,
    val nameFr: String,
    val nameAr: String,
    val nameEn: String,
    val brand: String,
    val supplierName: String,
    val costPriceDzd: Int,
    val salePriceDzd: Int,
    val stockQuantity: Int,
    val minStockAlert: Int,
    val drawableKey: String,
    val isActive: Boolean = true,
    val isDemoRecord: Boolean = true
)

@Entity(tableName = "suppliers")
data class SupplierEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val phone: String,
    val wilayaCode: Int,
    val specialty: String,
    val balanceDzd: Int,
    val isDemoRecord: Boolean = true
)

@Entity(
    tableName = "merchant_transactions",
    indices = [Index(value = ["timestamp"])]
)
data class MerchantTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: String, // "REVENUE" or "EXPENSE"
    val category: String,
    val description: String,
    val amountDzd: Int,
    val referenceCode: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "pro_profile")
data class ProProfileEntity(
    @PrimaryKey val id: String,
    val nameFr: String,
    val nameAr: String,
    val nameEn: String,
    val ownerName: String,
    val phone: String,
    val address: String,
    val wilayaCode: Int,
    val communeName: String,
    val openingHours: String,
    val workingDaysCsv: String,
    val isBookingOpen: Boolean = true
)

@Entity(tableName = "pro_team")
data class ProTeamMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val roleTitle: String,
    val phone: String,
    val specialties: String,
    val isAvailable: Boolean = true
)

@Entity(tableName = "pro_gallery")
data class ProGalleryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val captionFr: String,
    val captionAr: String,
    val captionEn: String,
    val tag: String,
    val drawableKey: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "pro_clients")
data class ProClientEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val fullName: String,
    val phone: String,
    val notes: String,
    val visitsCount: Int,
    val totalSpentDzd: Int,
    val loyaltyPoints: Int,
    val lastVisitLabel: String
)

@Entity(tableName = "admin_users")
data class AdminUserEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val fullName: String,
    val phone: String,
    val email: String,
    val role: String, // "CUSTOMER", "PROFESSIONAL", "MERCHANT", "ADMIN"
    val wilayaCode: Int,
    val status: String, // "ACTIVE", "SUSPENDED"
    val isVerified: Boolean
)

@Entity(tableName = "admin_categories")
data class AdminCategoryEntity(
    @PrimaryKey val id: String,
    val nameFr: String,
    val nameAr: String,
    val nameEn: String,
    val isActive: Boolean = true,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "admin_audit_logs",
    indices = [Index(value = ["timestamp"])]
)
data class AdminAuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val actionType: String, // "VERIFY_ESTABLISHMENT", "SUSPEND_ESTABLISHMENT", "USER_STATUS", "CATEGORY_UPDATE"
    val targetLabel: String,
    val wilayaCode: Int,
    val actorRole: String,
    val notes: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
abstract class BeautizyDao {
    // --- Appointments ---
    @Query("SELECT * FROM appointments ORDER BY createdAt DESC")
    abstract fun getAllAppointments(): Flow<List<AppointmentEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertAppointment(appointment: AppointmentEntity)

    /**
     * Idempotent local projection of a server-confirmed B2 booking.
     * The read and insert are serialized in one Room transaction, so a repeated callback or
     * concurrent retry for the same ticket creates at most one local appointment row.
     * Legacy duplicate ticket codes remain untouched; this only prevents new B2 duplicates.
     */
    @Transaction
    open suspend fun insertAppointmentIfAbsent(appointment: AppointmentEntity): Boolean {
        if (countAppointmentsWithTicket(appointment.ticketCode) > 0) return false
        insertAppointment(appointment)
        return true
    }

    // --- LOT 2: integrity helpers ---
    @Query("SELECT * FROM appointments WHERE id = :id LIMIT 1")
    abstract suspend fun getAppointmentById(id: Int): AppointmentEntity?

    @Query("SELECT COUNT(*) FROM appointments WHERE ticketCode = :ticketCode")
    abstract suspend fun countAppointmentsWithTicket(ticketCode: String): Int

    @Query("SELECT COUNT(*) FROM orders WHERE orderCode = :orderCode")
    abstract suspend fun countOrdersWithCode(orderCode: String): Int

    @Query("SELECT COUNT(*) FROM merchant_products WHERE sku = :sku")
    abstract suspend fun countProductsWithSku(sku: String): Int

    @Query("SELECT * FROM orders WHERE id = :id LIMIT 1")
    abstract suspend fun getOrderById(id: Int): OrderEntity?

    // --- LOT 2d: the ONLY way to change the status (or the slot) of an appointment or an order. ---
    // The raw compare-and-set queries are protected: callers must go through the transactional
    // operations below, which read the row, check BookingLifecycle, then compare-and-set, all inside
    // one Room transaction. An unknown stored status is never rewritten (UNKNOWN allows nothing).

    /** Compare-and-set: only changes the status if it still equals [expectedStatus]. Returns rows changed. */
    @Query("UPDATE appointments SET status = :newStatus WHERE id = :id AND status = :expectedStatus")
    protected abstract suspend fun casAppointmentStatus(id: Int, expectedStatus: String, newStatus: String): Int

    /** Compare-and-set reschedule: only an appointment still in [expectedStatus] is moved. */
    @Query("UPDATE appointments SET dateLabel = :dateLabel, timeSlot = :timeSlot, notes = :notes WHERE id = :id AND status = :expectedStatus")
    protected abstract suspend fun casRescheduleAppointment(id: Int, expectedStatus: String, dateLabel: String, timeSlot: String, notes: String): Int

    /** Compare-and-set: only changes the status if it still equals [expectedStatus]. Returns rows changed. */
    @Query("UPDATE orders SET status = :newStatus WHERE id = :id AND status = :expectedStatus")
    protected abstract suspend fun casOrderStatus(id: Int, expectedStatus: String, newStatus: String): Int

    /**
     * Moves an appointment to [target] if, and only if, BookingLifecycle allows it from the stored status.
     * Returns false for a missing row, a forbidden or stale transition, or a concurrent change.
     */
    @Transaction
    open suspend fun transitionAppointment(id: Int, target: AppointmentStatus): Boolean {
        val current = getAppointmentById(id) ?: return false
        if (!AppointmentStatus.fromCode(current.status).canTransitionTo(target)) return false
        // The stored value is the expected one, so a legacy mixed-case value still matches.
        return casAppointmentStatus(id, current.status, target.code) == 1
    }

    /** Reschedules an appointment only while it is still UPCOMING. Returns false otherwise. */
    @Transaction
    open suspend fun rescheduleAppointment(id: Int, dateLabel: String, timeSlot: String, notes: String): Boolean {
        val current = getAppointmentById(id) ?: return false
        if (!AppointmentStatus.fromCode(current.status).canBeRescheduled) return false
        return casRescheduleAppointment(id, current.status, dateLabel, timeSlot, notes) == 1
    }

    /** Moves an order to [target] if, and only if, BookingLifecycle allows it from the stored status. */
    @Transaction
    open suspend fun transitionOrder(id: Int, target: OrderStatus): Boolean {
        val current = getOrderById(id) ?: return false
        if (!OrderStatus.fromCode(current.status).canTransitionTo(target)) return false
        return casOrderStatus(id, current.status, target.code) == 1
    }

    // Restore-only upserts (backup merge by business key keeps the existing row id).
    // Only BackupRestoreManager may call the appointment / order upserts (checked by Lot2dDaoGuardTest).
    @Upsert abstract suspend fun upsertAppointmentRecord(appointment: AppointmentEntity)
    @Upsert abstract suspend fun upsertCustomProServiceRecord(service: CustomServiceEntity)
    @Upsert abstract suspend fun upsertOrderRecord(order: OrderEntity)
    @Upsert abstract suspend fun upsertSupplierRecord(supplier: SupplierEntity)
    @Upsert abstract suspend fun upsertMerchantTransactionRecord(tx: MerchantTransactionEntity)
    @Upsert abstract suspend fun upsertProClientRecord(client: ProClientEntity)

    // --- Favorites ---
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    abstract fun getAllFavorites(): Flow<List<FavoriteEntity>>

    @Upsert
    abstract suspend fun insertFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE itemId = :itemId")
    abstract suspend fun deleteFavorite(itemId: String)

    // --- Cart ---
    @Query("SELECT * FROM cart_items ORDER BY addedAt ASC")
    abstract fun getAllCartItems(): Flow<List<CartItemEntity>>

    @Upsert
    abstract suspend fun upsertCartItem(cartItem: CartItemEntity)

    @Query("DELETE FROM cart_items WHERE productId = :productId")
    abstract suspend fun deleteCartItem(productId: String)

    @Query("DELETE FROM cart_items")
    abstract suspend fun clearCart()

    // --- Pro Custom Services ---
    @Query("SELECT * FROM custom_pro_services ORDER BY id DESC")
    abstract fun getCustomProServices(): Flow<List<CustomServiceEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertCustomProService(service: CustomServiceEntity)

    @Query("UPDATE custom_pro_services SET isAvailable = :isAvailable, priceDzd = :priceDzd WHERE id = :id")
    abstract suspend fun updateCustomProService(id: Int, isAvailable: Boolean, priceDzd: Int)

    @Query("DELETE FROM custom_pro_services WHERE id = :id")
    abstract suspend fun deleteCustomProService(id: Int)

    // --- Establishment Moderation ---
    @Query("SELECT * FROM establishment_moderation ORDER BY establishmentId ASC")
    abstract fun getAllModerationEstablishments(): Flow<List<EstablishmentModerationEntity>>

    @Upsert
    abstract suspend fun upsertModerationEstablishment(item: EstablishmentModerationEntity)

    @Query("UPDATE establishment_moderation SET status = :newStatus WHERE establishmentId = :id")
    abstract suspend fun updateModerationStatus(id: String, newStatus: String)

    // --- Notifications ---
    @Query("SELECT * FROM notifications ORDER BY id DESC")
    abstract fun getAllNotifications(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1")
    abstract suspend fun markAllNotificationsRead()

    // --- Orders (Marketplace + POS) ---
    @Query("SELECT * FROM orders ORDER BY createdAt DESC")
    abstract fun getAllOrders(): Flow<List<OrderEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertOrder(order: OrderEntity)


    // --- Merchant Products & Stock ---
    @Query("SELECT * FROM merchant_products ORDER BY nameFr ASC")
    abstract fun getAllMerchantProducts(): Flow<List<MerchantProductEntity>>

    @Upsert
    abstract suspend fun upsertMerchantProduct(product: MerchantProductEntity)

    @Query("UPDATE merchant_products SET stockQuantity = :newStock WHERE productId = :productId")
    abstract suspend fun updateProductStock(productId: String, newStock: Int)

    @Query("UPDATE merchant_products SET salePriceDzd = :newPrice WHERE productId = :productId")
    abstract suspend fun updateProductPrice(productId: String, newPrice: Int)

    @Query("DELETE FROM merchant_products WHERE productId = :productId")
    abstract suspend fun deleteMerchantProduct(productId: String)

    // --- Suppliers ---
    @Query("SELECT * FROM suppliers ORDER BY id DESC")
    abstract fun getAllSuppliers(): Flow<List<SupplierEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertSupplier(supplier: SupplierEntity)

    @Query("UPDATE suppliers SET balanceDzd = :newBalance WHERE id = :id")
    abstract suspend fun updateSupplierBalance(id: Int, newBalance: Int)

    @Query("DELETE FROM suppliers WHERE id = :id")
    abstract suspend fun deleteSupplier(id: Int)

    // --- Merchant Financial Ledger ---
    @Query("SELECT * FROM merchant_transactions ORDER BY timestamp DESC")
    abstract fun getAllMerchantTransactions(): Flow<List<MerchantTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertMerchantTransaction(tx: MerchantTransactionEntity)

    // --- Pro Profile, Team, Gallery, Clients ---
    @Query("SELECT * FROM pro_profile LIMIT 1")
    abstract fun getProProfile(): Flow<ProProfileEntity?>

    @Upsert
    abstract suspend fun upsertProProfile(profile: ProProfileEntity)

    @Query("SELECT * FROM pro_team ORDER BY id DESC")
    abstract fun getAllProTeamMembers(): Flow<List<ProTeamMemberEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertProTeamMember(member: ProTeamMemberEntity)

    @Query("UPDATE pro_team SET isAvailable = :isAvailable WHERE id = :id")
    abstract suspend fun updateProTeamAvailability(id: Int, isAvailable: Boolean)

    @Query("DELETE FROM pro_team WHERE id = :id")
    abstract suspend fun deleteProTeamMember(id: Int)

    @Query("SELECT * FROM pro_gallery ORDER BY addedAt DESC")
    abstract fun getAllProGallery(): Flow<List<ProGalleryEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertProGalleryPhoto(photo: ProGalleryEntity)

    @Query("DELETE FROM pro_gallery WHERE id = :id")
    abstract suspend fun deleteProGalleryPhoto(id: Int)

    @Query("SELECT * FROM pro_clients ORDER BY totalSpentDzd DESC")
    abstract fun getAllProClients(): Flow<List<ProClientEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertProClient(client: ProClientEntity)

    @Query("UPDATE pro_clients SET visitsCount = visitsCount + 1, totalSpentDzd = totalSpentDzd + :amountDzd, loyaltyPoints = loyaltyPoints + :points, lastVisitLabel = :visitLabel WHERE id = :id")
    abstract suspend fun logClientVisit(id: Int, amountDzd: Int, points: Int, visitLabel: String)

    // --- Admin Users, Categories & Audit Logs ---
    @Query("SELECT * FROM admin_users ORDER BY id DESC")
    abstract fun getAllAdminUsers(): Flow<List<AdminUserEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertAdminUser(user: AdminUserEntity)

    @Query("UPDATE admin_users SET status = :status, isVerified = :isVerified WHERE id = :id")
    abstract suspend fun updateAdminUserStatus(id: Int, status: String, isVerified: Boolean)

    @Query("SELECT * FROM admin_categories ORDER BY sortOrder ASC")
    abstract fun getAllAdminCategories(): Flow<List<AdminCategoryEntity>>

    @Upsert
    abstract suspend fun upsertAdminCategory(cat: AdminCategoryEntity)

    @Query("UPDATE admin_categories SET isActive = :isActive WHERE id = :id")
    abstract suspend fun updateAdminCategoryActive(id: String, isActive: Boolean)

    @Query("SELECT * FROM admin_audit_logs ORDER BY timestamp DESC")
    abstract fun getAllAdminAuditLogs(): Flow<List<AdminAuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertAdminAuditLog(log: AdminAuditLogEntity)

    // --- V3 Scalable Sync Outbox Queue ---
    @Query("SELECT * FROM sync_outbox ORDER BY updatedAt DESC")
    abstract fun getAllSyncOutboxItems(): Flow<List<SyncOutboxEntity>>

    @Upsert
    abstract suspend fun upsertSyncOutboxItem(item: SyncOutboxEntity)

    @Query("UPDATE sync_outbox SET syncStatus = :newStatus, updatedAt = :updatedAt, conflictNote = :note WHERE uuid = :uuid")
    abstract suspend fun updateSyncOutboxStatus(uuid: String, newStatus: String, updatedAt: Long, note: String)

    @Query("DELETE FROM sync_outbox WHERE syncStatus = 'SYNCED'")
    abstract suspend fun purgeSyncedOutboxItems()

    // --- Explicit Confirmed-Restore Helpers (Only invoked after user confirmation) ---
    @Query("DELETE FROM appointments")
    abstract suspend fun clearAppointmentsTable()

    @Query("DELETE FROM favorites")
    abstract suspend fun clearFavoritesTable()

    @Query("DELETE FROM custom_pro_services")
    abstract suspend fun clearCustomProServicesTable()

    @Query("DELETE FROM establishment_moderation")
    abstract suspend fun clearEstablishmentModerationTable()

    @Query("DELETE FROM orders")
    abstract suspend fun clearOrdersTable()

    @Query("DELETE FROM merchant_products")
    abstract suspend fun clearMerchantProductsTable()

    @Query("DELETE FROM suppliers")
    abstract suspend fun clearSuppliersTable()

    @Query("DELETE FROM merchant_transactions")
    abstract suspend fun clearMerchantTransactionsTable()

    @Query("DELETE FROM pro_clients")
    abstract suspend fun clearProClientsTable()
}

// =====================================================================
// V3 ENTITY (Added cleanly via non-destructive MIGRATION_2_3)
// =====================================================================

@Entity(
    tableName = "sync_outbox",
    indices = [Index(value = ["syncStatus"])]
)
data class SyncOutboxEntity(
    @PrimaryKey val uuid: String,
    val entityType: String, // "APPOINTMENT", "ORDER", "PRODUCT", "ESTABLISHMENT", "PRO_SERVICE", "TRANSACTION"
    val entityStableId: String,
    val operation: String, // "UPSERT", "STATUS_CHANGE", "STOCK_UPDATE", "DELETE"
    val payloadJson: String,
    val syncStatus: String, // "LOCAL_ONLY", "PENDING_SYNC", "SYNCED", "CONFLICT"
    val actorRole: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val conflictNote: String = ""
)

@Database(
    entities = [
        AppointmentEntity::class,
        FavoriteEntity::class,
        CartItemEntity::class,
        CustomServiceEntity::class,
        EstablishmentModerationEntity::class,
        NotificationEntity::class,
        OrderEntity::class,
        MerchantProductEntity::class,
        SupplierEntity::class,
        MerchantTransactionEntity::class,
        ProProfileEntity::class,
        ProTeamMemberEntity::class,
        ProGalleryEntity::class,
        ProClientEntity::class,
        AdminUserEntity::class,
        AdminCategoryEntity::class,
        AdminAuditLogEntity::class,
        SyncOutboxEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class BeautizyDatabase : RoomDatabase() {
    abstract fun dao(): BeautizyDao

    companion object {
        @Volatile
        private var INSTANCE: BeautizyDatabase? = null

        // Non-destructive Migration from v1 to v2 — preserves all existing user appointments, favorites, cart, services, notifications
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `orders` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `orderCode` TEXT NOT NULL,
                        `source` TEXT NOT NULL,
                        `customerName` TEXT NOT NULL,
                        `customerPhone` TEXT NOT NULL,
                        `wilayaCode` INTEGER NOT NULL,
                        `communeName` TEXT NOT NULL,
                        `itemsSummary` TEXT NOT NULL,
                        `subtotalDzd` INTEGER NOT NULL,
                        `discountDzd` INTEGER NOT NULL,
                        `deliveryFeeDzd` INTEGER NOT NULL,
                        `totalDzd` INTEGER NOT NULL,
                        `paymentMethod` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `loyaltyPointsEarned` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `merchant_products` (
                        `productId` TEXT NOT NULL PRIMARY KEY,
                        `sku` TEXT NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `nameFr` TEXT NOT NULL,
                        `nameAr` TEXT NOT NULL,
                        `nameEn` TEXT NOT NULL,
                        `brand` TEXT NOT NULL,
                        `supplierName` TEXT NOT NULL,
                        `costPriceDzd` INTEGER NOT NULL,
                        `salePriceDzd` INTEGER NOT NULL,
                        `stockQuantity` INTEGER NOT NULL,
                        `minStockAlert` INTEGER NOT NULL,
                        `drawableKey` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `isDemoRecord` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `suppliers` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `wilayaCode` INTEGER NOT NULL,
                        `specialty` TEXT NOT NULL,
                        `balanceDzd` INTEGER NOT NULL,
                        `isDemoRecord` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `merchant_transactions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `type` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `amountDzd` INTEGER NOT NULL,
                        `referenceCode` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pro_profile` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `nameFr` TEXT NOT NULL,
                        `nameAr` TEXT NOT NULL,
                        `nameEn` TEXT NOT NULL,
                        `ownerName` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `address` TEXT NOT NULL,
                        `wilayaCode` INTEGER NOT NULL,
                        `communeName` TEXT NOT NULL,
                        `openingHours` TEXT NOT NULL,
                        `workingDaysCsv` TEXT NOT NULL,
                        `isBookingOpen` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pro_team` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `roleTitle` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `specialties` TEXT NOT NULL,
                        `isAvailable` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pro_gallery` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `captionFr` TEXT NOT NULL,
                        `captionAr` TEXT NOT NULL,
                        `captionEn` TEXT NOT NULL,
                        `tag` TEXT NOT NULL,
                        `drawableKey` TEXT NOT NULL,
                        `addedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pro_clients` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `fullName` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `visitsCount` INTEGER NOT NULL,
                        `totalSpentDzd` INTEGER NOT NULL,
                        `loyaltyPoints` INTEGER NOT NULL,
                        `lastVisitLabel` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `admin_users` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `fullName` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `email` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `wilayaCode` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `isVerified` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `admin_categories` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `nameFr` TEXT NOT NULL,
                        `nameAr` TEXT NOT NULL,
                        `nameEn` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `admin_audit_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `actionType` TEXT NOT NULL,
                        `targetLabel` TEXT NOT NULL,
                        `wilayaCode` INTEGER NOT NULL,
                        `actorRole` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        // Non-destructive Migration from v2 to v3 — preserves all 17 existing tables & adds sync_outbox
        /**
         * LOT 2 — v3 -> v4: performance indexes ONLY. Strictly non-destructive: no DROP, ALTER,
         * UPDATE or DELETE; existing rows are untouched. Indexes are NON-unique on purpose, so
         * a device that already holds duplicate legacy ticket codes can still migrate safely.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_appointments_ticketCode` ON `appointments` (`ticketCode`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_appointments_status` ON `appointments` (`status`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_appointments_establishmentId` ON `appointments` (`establishmentId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_appointments_createdAt` ON `appointments` (`createdAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_orders_orderCode` ON `orders` (`orderCode`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_orders_status` ON `orders` (`status`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_orders_createdAt` ON `orders` (`createdAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notifications_isRead` ON `notifications` (`isRead`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_merchant_products_sku` ON `merchant_products` (`sku`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_merchant_transactions_timestamp` ON `merchant_transactions` (`timestamp`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_admin_audit_logs_timestamp` ON `admin_audit_logs` (`timestamp`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sync_outbox_syncStatus` ON `sync_outbox` (`syncStatus`)")
            }
        }

        /** Every migration, in order. Used by the app and by migration tests. */
        val ALL_MIGRATIONS: Array<Migration> get() = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sync_outbox` (
                        `uuid` TEXT NOT NULL PRIMARY KEY,
                        `entityType` TEXT NOT NULL,
                        `entityStableId` TEXT NOT NULL,
                        `operation` TEXT NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        `syncStatus` TEXT NOT NULL,
                        `actorRole` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `conflictNote` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): BeautizyDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    BeautizyDatabase::class.java,
                    "beautizy_dz_room.db"
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

data class UserPreferencesState(
    val languageCode: String = "fr", // "fr" LTR, "ar" RTL, "en" LTR
    val isDarkTheme: Boolean = true, // Warm Luxe Dark default
    val hasCompletedOnboarding: Boolean = false,
    val selectedWilayaCode: Int = 31, // Oran default launch market
    val selectedCommuneCode: String = "3101", // Oran Centre
    val activeRole: String = "CUSTOMER", // "CUSTOMER", "PROFESSIONAL", "MERCHANT", "ADMIN"
    // LOT 1: a fresh install is a signed-out guest (no fictitious profile).
    val isLoggedIn: Boolean = false,
    val userFullName: String = "",
    val userPhone: String = "",
    val userEmail: String = "",
    val isOfflineDemoMode: Boolean = false,
    val loyaltyPoints: Int = 240,
    val lastBackupLabel: String = "",
    val ownedEstablishmentId: String = "est_oran_vero_akid",
    val ownedMerchantShopId: String = "shop_vero_botanica_dz",
    // LOT 1: CUSTOMER only by default. Other roles come exclusively from the server
    // document roles/{uid} (see RemoteRoleRepository); ADMIN is never granted by default.
    val authorizedRolesCsv: String = DEFAULT_AUTHORIZED_ROLES_CSV
) {
    companion object {
        const val DEFAULT_AUTHORIZED_ROLES_CSV = "CUSTOMER"
    }
}

class BeautizyPreferencesRepository(private val context: Context) {
    private val KEY_LANG = stringPreferencesKey("language_code")
    private val KEY_DARK = booleanPreferencesKey("is_dark_theme")
    private val KEY_ONBOARDED = booleanPreferencesKey("has_completed_onboarding")
    private val KEY_WILAYA = intPreferencesKey("selected_wilaya_code")
    private val KEY_COMMUNE = stringPreferencesKey("selected_commune_code")
    private val KEY_ROLE = stringPreferencesKey("active_role")
    private val KEY_LOGGED_IN = booleanPreferencesKey("is_logged_in")
    private val KEY_USER_NAME = stringPreferencesKey("user_full_name")
    private val KEY_USER_PHONE = stringPreferencesKey("user_phone")
    private val KEY_USER_EMAIL = stringPreferencesKey("user_email")
    private val KEY_OFFLINE_MODE = booleanPreferencesKey("is_offline_demo_mode")
    private val KEY_LOYALTY = intPreferencesKey("user_loyalty_points")
    private val KEY_LAST_BACKUP = stringPreferencesKey("last_backup_label")
    private val KEY_OWNED_EST = stringPreferencesKey("owned_establishment_id")
    private val KEY_OWNED_SHOP = stringPreferencesKey("owned_merchant_shop_id")
    private val KEY_AUTHORIZED_ROLES = stringPreferencesKey("authorized_roles_csv")

    val preferencesFlow: Flow<UserPreferencesState> = context.beautizyDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
        UserPreferencesState(
            languageCode = prefs[KEY_LANG] ?: "fr",
            isDarkTheme = prefs[KEY_DARK] ?: true,
            hasCompletedOnboarding = prefs[KEY_ONBOARDED] ?: false,
            selectedWilayaCode = prefs[KEY_WILAYA] ?: 31,
            selectedCommuneCode = prefs[KEY_COMMUNE] ?: "3101",
            activeRole = prefs[KEY_ROLE] ?: "CUSTOMER",
            isLoggedIn = prefs[KEY_LOGGED_IN] ?: false,
            userFullName = prefs[KEY_USER_NAME] ?: "",
            userPhone = prefs[KEY_USER_PHONE] ?: "",
            userEmail = prefs[KEY_USER_EMAIL] ?: "",
            isOfflineDemoMode = prefs[KEY_OFFLINE_MODE] ?: false,
            loyaltyPoints = prefs[KEY_LOYALTY] ?: 240,
            lastBackupLabel = prefs[KEY_LAST_BACKUP] ?: "",
            ownedEstablishmentId = prefs[KEY_OWNED_EST] ?: "est_oran_vero_akid",
            ownedMerchantShopId = prefs[KEY_OWNED_SHOP] ?: "shop_vero_botanica_dz",
            authorizedRolesCsv = prefs[KEY_AUTHORIZED_ROLES] ?: UserPreferencesState.DEFAULT_AUTHORIZED_ROLES_CSV
        )
    }

    suspend fun setLanguage(code: String) {
        context.beautizyDataStore.edit { it[KEY_LANG] = code }
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.beautizyDataStore.edit { it[KEY_DARK] = isDark }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.beautizyDataStore.edit { it[KEY_ONBOARDED] = completed }
    }

    suspend fun setLocation(wilayaCode: Int, communeCode: String) {
        context.beautizyDataStore.edit {
            it[KEY_WILAYA] = wilayaCode
            it[KEY_COMMUNE] = communeCode
        }
    }

    suspend fun setActiveRole(role: String) {
        context.beautizyDataStore.edit { it[KEY_ROLE] = role }
    }

    suspend fun updateAccount(isLoggedIn: Boolean, fullName: String, phone: String, email: String) {
        context.beautizyDataStore.edit {
            it[KEY_LOGGED_IN] = isLoggedIn
            it[KEY_USER_NAME] = fullName
            it[KEY_USER_PHONE] = phone
            it[KEY_USER_EMAIL] = email
        }
    }

    suspend fun setOfflineDemoMode(offline: Boolean) {
        context.beautizyDataStore.edit { it[KEY_OFFLINE_MODE] = offline }
    }

    suspend fun addLoyaltyPoints(points: Int) {
        context.beautizyDataStore.edit { prefs ->
            val current = prefs[KEY_LOYALTY] ?: 240
            prefs[KEY_LOYALTY] = (current + points).coerceAtLeast(0)
        }
    }

    suspend fun setLastBackupLabel(label: String) {
        context.beautizyDataStore.edit { it[KEY_LAST_BACKUP] = label }
    }

    suspend fun setAuthorizedRolesCsv(rolesCsv: String) {
        context.beautizyDataStore.edit { it[KEY_AUTHORIZED_ROLES] = rolesCsv }
    }

    /**
     * LOT 1 — Applies the server role grant (roles/{uid}) to the local session.
     * If the active role is no longer authorized it falls back to CUSTOMER.
     */
    suspend fun applyRoleGrant(grant: RemoteRoleGrant) {
        context.beautizyDataStore.edit { prefs ->
            prefs[KEY_AUTHORIZED_ROLES] = grant.authorizedRolesCsv
            grant.establishmentIds.firstOrNull()?.let { prefs[KEY_OWNED_EST] = it }
            grant.merchantShopIds.firstOrNull()?.let { prefs[KEY_OWNED_SHOP] = it }
            val active = BusinessRole.fromCode(prefs[KEY_ROLE] ?: BusinessRole.CUSTOMER.code)
            if (active !in grant.roles) prefs[KEY_ROLE] = BusinessRole.CUSTOMER.code
        }
    }
}
