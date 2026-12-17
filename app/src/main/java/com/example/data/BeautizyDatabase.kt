package com.example.data

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

val Context.beautizyDataStore by preferencesDataStore(
    name = "beautizy_dz_prefs",
    produceMigrations = { listOf(CommuneCodeOnsMigration) }
)

/**
 * Reads and writes of the shared preferences run on the IO dispatcher, never on the caller's
 * thread: a read or write started from the main thread can then never wait on the main thread.
 */
val Context.beautizyPrefsData: Flow<Preferences>
    get() = beautizyDataStore.data.flowOn(Dispatchers.IO)

suspend fun Context.editBeautizyPrefs(transform: suspend (MutablePreferences) -> Unit): Preferences =
    withContext(Dispatchers.IO) { beautizyDataStore.edit(transform) }

/**
 * One-time conversion of the saved commune selection to the ONS 2021 commune codes.
 * Before the ONS list was embedded, many communes had another code; a selection saved then is
 * mapped to its ONS code (and wilaya, when the commune now belongs to a new wilaya), so customers
 * keep the commune they chose. Runs once, then marks the data with [ONS_2021_SCHEME].
 */
object CommuneCodeOnsMigration : DataMigration<Preferences> {
    const val ONS_2021_SCHEME = 2
    val KEY_SCHEME = intPreferencesKey("commune_code_scheme")
    private val KEY_WILAYA = intPreferencesKey("selected_wilaya_code")
    private val KEY_COMMUNE = stringPreferencesKey("selected_commune_code")

    override suspend fun shouldMigrate(currentData: Preferences): Boolean =
        (currentData[KEY_SCHEME] ?: 1) < ONS_2021_SCHEME

    override suspend fun migrate(currentData: Preferences): Preferences = convert(currentData)

    override suspend fun cleanUp() = Unit

    fun convert(currentData: Preferences): Preferences {
        val updated = currentData.toMutablePreferences()
        val oldCode = updated[KEY_COMMUNE]
        if (oldCode != null) {
            val newCode = AlgeriaGeoData.onsCommuneCodeForLegacy(oldCode)
            if (newCode != oldCode) {
                updated[KEY_COMMUNE] = newCode
                newCode.take(2).toIntOrNull()?.let { updated[KEY_WILAYA] = it }
            }
        }
        updated[KEY_SCHEME] = ONS_2021_SCHEME
        return updated.toPreferences()
    }
}

// =====================================================================
// V1 ENTITIES (Preserved intact — ZERO destructive changes)
// =====================================================================

@Entity(tableName = "appointments")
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
    val createdAt: Long = System.currentTimeMillis(),
    // V5: account that booked it ("" = no signed-in account).
    @ColumnInfo(defaultValue = "") val ownerUid: String = ""
)

// V5: one favorite list per account, so the key is (account, item).
@Entity(tableName = "favorites", primaryKeys = ["ownerUid", "itemId"])
data class FavoriteEntity(
    val itemId: String, // e.g. "est_oran_1" or "prod_1"
    val itemType: String, // "ESTABLISHMENT" or "PRODUCT"
    val addedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "") val ownerUid: String = ""
)

// V5: one cart per account, so the key is (account, product).
@Entity(tableName = "cart_items", primaryKeys = ["ownerUid", "productId"])
data class CartItemEntity(
    val productId: String,
    val quantity: Int,
    val addedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "") val ownerUid: String = ""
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

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val titleFr: String,
    val titleAr: String,
    val messageFr: String,
    val messageAr: String,
    val timeLabelFr: String,
    val timeLabelAr: String,
    val isRead: Boolean = false,
    val type: String, // "BOOKING", "ORDER", "PROMO", "ADMIN", "POS"
    // V4: account the notification belongs to ("" = local session without a signed-in account).
    @ColumnInfo(defaultValue = "") val ownerUid: String = ""
)

// =====================================================================
// V2 ENTITIES (Added cleanly via non-destructive MIGRATION_1_2)
// =====================================================================

@Entity(tableName = "orders")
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
    val createdAt: Long = System.currentTimeMillis(),
    // V5: account that placed it (customer for the Marketplace, merchant for the till)
    // and the shop it was placed with.
    @ColumnInfo(defaultValue = "") val ownerUid: String = "",
    @ColumnInfo(defaultValue = "") val shopId: String = "",
    // V6: what left the stock, as "productId=qty;productId=qty", so a cancellation can put it back.
    // Orders placed before V6 have "" and are not restocked automatically.
    @ColumnInfo(defaultValue = "") val stockLines: String = ""
)

@Entity(tableName = "merchant_products")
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
    val isDemoRecord: Boolean = true,
    // V5: merchant account and shop that own this stock line.
    @ColumnInfo(defaultValue = "") val ownerUid: String = "",
    @ColumnInfo(defaultValue = "") val shopId: String = ""
)

@Entity(tableName = "suppliers")
data class SupplierEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val phone: String,
    val wilayaCode: Int,
    val specialty: String,
    val balanceDzd: Int,
    val isDemoRecord: Boolean = true,
    @ColumnInfo(defaultValue = "") val ownerUid: String = "",
    @ColumnInfo(defaultValue = "") val shopId: String = ""
)

@Entity(tableName = "merchant_transactions")
data class MerchantTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: String, // "REVENUE" or "EXPENSE"
    val category: String,
    val description: String,
    val amountDzd: Int,
    val referenceCode: String,
    val timestamp: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "") val ownerUid: String = "",
    @ColumnInfo(defaultValue = "") val shopId: String = ""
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
    val isAvailable: Boolean = true,
    // V6: professional account and establishment the row belongs to.
    @ColumnInfo(defaultValue = "") val ownerUid: String = "",
    @ColumnInfo(defaultValue = "") val establishmentId: String = ""
)

@Entity(tableName = "pro_gallery")
data class ProGalleryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val captionFr: String,
    val captionAr: String,
    val captionEn: String,
    val tag: String,
    val drawableKey: String,
    val addedAt: Long = System.currentTimeMillis(),
    // V6: professional account and establishment the row belongs to.
    @ColumnInfo(defaultValue = "") val ownerUid: String = "",
    @ColumnInfo(defaultValue = "") val establishmentId: String = ""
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
    val lastVisitLabel: String,
    // V6: professional account and establishment the row belongs to.
    @ColumnInfo(defaultValue = "") val ownerUid: String = "",
    @ColumnInfo(defaultValue = "") val establishmentId: String = ""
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

@Entity(tableName = "admin_audit_logs")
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
interface BeautizyDao {
    // --- Appointments ---
    @Query("SELECT * FROM appointments ORDER BY createdAt DESC")
    fun getAllAppointments(): Flow<List<AppointmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppointment(appointment: AppointmentEntity)

    @Query("UPDATE appointments SET status = :newStatus WHERE id = :id")
    suspend fun updateAppointmentStatus(id: Int, newStatus: String)

    @Query("UPDATE appointments SET dateLabel = :dateLabel, timeSlot = :timeSlot, notes = :notes WHERE id = :id")
    suspend fun updateAppointmentSchedule(id: Int, dateLabel: String, timeSlot: String, notes: String)

    // --- Favorites ---
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun getAllFavorites(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE itemId = :itemId")
    suspend fun deleteFavorite(itemId: String)

    // --- Cart ---
    @Query("SELECT * FROM cart_items ORDER BY addedAt ASC")
    fun getAllCartItems(): Flow<List<CartItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCartItem(cartItem: CartItemEntity)

    @Query("DELETE FROM cart_items WHERE productId = :productId")
    suspend fun deleteCartItem(productId: String)

    @Query("DELETE FROM cart_items")
    suspend fun clearCart()

    @Query("SELECT * FROM cart_items")
    suspend fun getCartItemsNow(): List<CartItemEntity>

    // --- V5: data of one account / one shop only ---
    // A shop row whose shopId is "" was written before V5, when the device had a single shop:
    // it stays with the account that owns it, in whichever shop that account manages.
    @Query("SELECT * FROM appointments WHERE ownerUid = :ownerUid ORDER BY createdAt DESC")
    fun getAppointmentsForOwner(ownerUid: String): Flow<List<AppointmentEntity>>

    @Query("SELECT * FROM appointments WHERE establishmentId = :establishmentId ORDER BY createdAt DESC")
    fun getAppointmentsForEstablishment(establishmentId: String): Flow<List<AppointmentEntity>>

    @Query("SELECT * FROM appointments WHERE id = :id LIMIT 1")
    suspend fun getAppointmentById(id: Int): AppointmentEntity?

    @Query("SELECT * FROM favorites WHERE ownerUid = :ownerUid ORDER BY addedAt DESC")
    fun getFavoritesForOwner(ownerUid: String): Flow<List<FavoriteEntity>>

    @Query("DELETE FROM favorites WHERE ownerUid = :ownerUid AND itemId = :itemId")
    suspend fun deleteFavoriteForOwner(ownerUid: String, itemId: String)

    @Query("SELECT * FROM cart_items WHERE ownerUid = :ownerUid ORDER BY addedAt ASC")
    fun getCartItemsForOwner(ownerUid: String): Flow<List<CartItemEntity>>

    @Query("SELECT * FROM cart_items WHERE ownerUid = :ownerUid")
    suspend fun getCartItemsForOwnerNow(ownerUid: String): List<CartItemEntity>

    @Query("DELETE FROM cart_items WHERE ownerUid = :ownerUid AND productId = :productId")
    suspend fun deleteCartItemForOwner(ownerUid: String, productId: String)

    @Query("DELETE FROM cart_items WHERE ownerUid = :ownerUid")
    suspend fun clearCartForOwner(ownerUid: String)

    @Query("SELECT * FROM orders WHERE ownerUid = :ownerUid AND source = 'MARKETPLACE' ORDER BY createdAt DESC")
    fun getCustomerOrders(ownerUid: String): Flow<List<OrderEntity>>

    // The shop sees its own till sales and every Marketplace order placed with it.
    @Query(
        "SELECT * FROM orders WHERE (shopId = :shopId OR shopId = '') " +
            "AND (source = 'MARKETPLACE' OR ownerUid = :ownerUid) ORDER BY createdAt DESC"
    )
    fun getShopOrders(ownerUid: String, shopId: String): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE id = :id LIMIT 1")
    suspend fun getOrderById(id: Int): OrderEntity?

    @Query(
        "SELECT * FROM merchant_products WHERE ownerUid = :ownerUid AND (shopId = :shopId OR shopId = '') " +
            "ORDER BY nameFr ASC"
    )
    fun getShopProducts(ownerUid: String, shopId: String): Flow<List<MerchantProductEntity>>

    @Query("SELECT * FROM suppliers WHERE ownerUid = :ownerUid AND (shopId = :shopId OR shopId = '') ORDER BY id DESC")
    fun getShopSuppliers(ownerUid: String, shopId: String): Flow<List<SupplierEntity>>

    @Query(
        "SELECT * FROM merchant_transactions WHERE ownerUid = :ownerUid AND (shopId = :shopId OR shopId = '') " +
            "ORDER BY timestamp DESC"
    )
    fun getShopTransactions(ownerUid: String, shopId: String): Flow<List<MerchantTransactionEntity>>

    @Query("SELECT COUNT(*) FROM merchant_transactions WHERE referenceCode = :referenceCode AND type = :type")
    suspend fun countTransactions(referenceCode: String, type: String): Int

    // Rows written before V5 have no account. The first account signed in after the update
    // takes them once (see BeautizyViewModel.claimRowsWrittenBeforeAccounts).
    @Query("UPDATE appointments SET ownerUid = :ownerUid WHERE ownerUid = ''")
    suspend fun claimUnownedAppointments(ownerUid: String)

    @Query("UPDATE OR IGNORE favorites SET ownerUid = :ownerUid WHERE ownerUid = ''")
    suspend fun claimUnownedFavorites(ownerUid: String)

    @Query("UPDATE OR IGNORE cart_items SET ownerUid = :ownerUid WHERE ownerUid = ''")
    suspend fun claimUnownedCartItems(ownerUid: String)

    @Query("UPDATE orders SET ownerUid = :ownerUid WHERE ownerUid = ''")
    suspend fun claimUnownedOrders(ownerUid: String)

    @Query("UPDATE merchant_products SET ownerUid = :ownerUid WHERE ownerUid = ''")
    suspend fun claimUnownedProducts(ownerUid: String)

    @Query("UPDATE suppliers SET ownerUid = :ownerUid WHERE ownerUid = ''")
    suspend fun claimUnownedSuppliers(ownerUid: String)

    @Query("UPDATE merchant_transactions SET ownerUid = :ownerUid WHERE ownerUid = ''")
    suspend fun claimUnownedTransactions(ownerUid: String)

    @Query("SELECT * FROM merchant_products WHERE productId = :productId LIMIT 1")
    suspend fun getMerchantProductById(productId: String): MerchantProductEntity?

    @Query("SELECT * FROM suppliers WHERE id = :id LIMIT 1")
    suspend fun getSupplierById(id: Int): SupplierEntity?

    @Query("SELECT COUNT(*) FROM orders WHERE orderCode = :orderCode")
    suspend fun countOrdersWithCode(orderCode: String): Int

    // --- Pro Custom Services ---
    @Query("SELECT * FROM custom_pro_services ORDER BY id DESC")
    fun getCustomProServices(): Flow<List<CustomServiceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomProService(service: CustomServiceEntity)

    @Query("UPDATE custom_pro_services SET isAvailable = :isAvailable, priceDzd = :priceDzd WHERE id = :id")
    suspend fun updateCustomProService(id: Int, isAvailable: Boolean, priceDzd: Int)

    @Query("DELETE FROM custom_pro_services WHERE id = :id")
    suspend fun deleteCustomProService(id: Int)

    // --- Establishment Moderation ---
    @Query("SELECT * FROM establishment_moderation ORDER BY establishmentId ASC")
    fun getAllModerationEstablishments(): Flow<List<EstablishmentModerationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModerationEstablishment(item: EstablishmentModerationEntity)

    @Query("UPDATE establishment_moderation SET status = :newStatus WHERE establishmentId = :id")
    suspend fun updateModerationStatus(id: String, newStatus: String)

    // --- Notifications ---
    @Query("SELECT * FROM notifications ORDER BY id DESC")
    fun getAllNotifications(): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications WHERE ownerUid = :ownerUid ORDER BY id DESC")
    fun getNotificationsForOwner(ownerUid: String): Flow<List<NotificationEntity>>

    @Query("UPDATE notifications SET isRead = 1 WHERE ownerUid = :ownerUid")
    suspend fun markNotificationsReadForOwner(ownerUid: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllNotificationsRead()

    // --- Orders (Marketplace + POS) ---
    @Query("SELECT * FROM orders ORDER BY createdAt DESC")
    fun getAllOrders(): Flow<List<OrderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: OrderEntity)

    @Query("UPDATE orders SET status = :newStatus WHERE id = :id")
    suspend fun updateOrderStatus(id: Int, newStatus: String)

    // --- Merchant Products & Stock ---
    @Query("SELECT * FROM merchant_products ORDER BY nameFr ASC")
    fun getAllMerchantProducts(): Flow<List<MerchantProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMerchantProduct(product: MerchantProductEntity)

    @Query("UPDATE merchant_products SET stockQuantity = :newStock WHERE productId = :productId")
    suspend fun updateProductStock(productId: String, newStock: Int)

    @Query("UPDATE merchant_products SET salePriceDzd = :newPrice WHERE productId = :productId")
    suspend fun updateProductPrice(productId: String, newPrice: Int)

    @Query("DELETE FROM merchant_products WHERE productId = :productId")
    suspend fun deleteMerchantProduct(productId: String)

    // --- Suppliers ---
    @Query("SELECT * FROM suppliers ORDER BY id DESC")
    fun getAllSuppliers(): Flow<List<SupplierEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupplier(supplier: SupplierEntity)

    @Query("UPDATE suppliers SET balanceDzd = :newBalance WHERE id = :id")
    suspend fun updateSupplierBalance(id: Int, newBalance: Int)

    @Query("DELETE FROM suppliers WHERE id = :id")
    suspend fun deleteSupplier(id: Int)

    // --- Merchant Financial Ledger ---
    @Query("SELECT * FROM merchant_transactions ORDER BY timestamp DESC")
    fun getAllMerchantTransactions(): Flow<List<MerchantTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMerchantTransaction(tx: MerchantTransactionEntity)

    // --- Pro Profile, Team, Gallery, Clients ---
    @Query("SELECT * FROM pro_profile LIMIT 1")
    fun getProProfile(): Flow<ProProfileEntity?>

    /** The salon card of one establishment (the professional's own, or the demonstration one). */
    @Query("SELECT * FROM pro_profile WHERE id = :id LIMIT 1")
    fun getProProfileById(id: String): Flow<ProProfileEntity?>

    @Query("SELECT * FROM pro_profile WHERE id = :id LIMIT 1")
    suspend fun getProProfileByIdNow(id: String): ProProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProProfile(profile: ProProfileEntity)

    @Query("SELECT * FROM pro_team ORDER BY id DESC")
    fun getAllProTeamMembers(): Flow<List<ProTeamMemberEntity>>

    @Query("SELECT * FROM pro_team WHERE ownerUid = :ownerUid AND (establishmentId = :establishmentId OR establishmentId = '') ORDER BY id DESC")
    fun getProTeamForEstablishment(ownerUid: String, establishmentId: String): Flow<List<ProTeamMemberEntity>>

    @Query("UPDATE pro_team SET isAvailable = :isAvailable WHERE id = :id AND ownerUid = :ownerUid AND (establishmentId = :establishmentId OR establishmentId = '')")
    suspend fun updateOwnProTeamAvailability(id: Int, isAvailable: Boolean, ownerUid: String, establishmentId: String): Int

    @Query("DELETE FROM pro_team WHERE id = :id AND ownerUid = :ownerUid AND (establishmentId = :establishmentId OR establishmentId = '')")
    suspend fun deleteOwnProTeamMember(id: Int, ownerUid: String, establishmentId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProTeamMember(member: ProTeamMemberEntity)

    @Query("UPDATE pro_team SET isAvailable = :isAvailable WHERE id = :id")
    suspend fun updateProTeamAvailability(id: Int, isAvailable: Boolean)

    @Query("DELETE FROM pro_team WHERE id = :id")
    suspend fun deleteProTeamMember(id: Int)

    @Query("SELECT * FROM pro_gallery ORDER BY addedAt DESC")
    fun getAllProGallery(): Flow<List<ProGalleryEntity>>

    @Query("SELECT * FROM pro_gallery WHERE ownerUid = :ownerUid AND (establishmentId = :establishmentId OR establishmentId = '') ORDER BY addedAt DESC")
    fun getProGalleryForEstablishment(ownerUid: String, establishmentId: String): Flow<List<ProGalleryEntity>>

    @Query("DELETE FROM pro_gallery WHERE id = :id AND ownerUid = :ownerUid AND (establishmentId = :establishmentId OR establishmentId = '')")
    suspend fun deleteOwnProGalleryPhoto(id: Int, ownerUid: String, establishmentId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProGalleryPhoto(photo: ProGalleryEntity)

    @Query("DELETE FROM pro_gallery WHERE id = :id")
    suspend fun deleteProGalleryPhoto(id: Int)

    @Query("SELECT * FROM pro_clients ORDER BY totalSpentDzd DESC")
    fun getAllProClients(): Flow<List<ProClientEntity>>

    @Query("SELECT * FROM pro_clients WHERE ownerUid = :ownerUid AND (establishmentId = :establishmentId OR establishmentId = '') ORDER BY totalSpentDzd DESC")
    fun getProClientsForEstablishment(ownerUid: String, establishmentId: String): Flow<List<ProClientEntity>>

    @Query("UPDATE pro_clients SET visitsCount = visitsCount + 1, totalSpentDzd = totalSpentDzd + :amountDzd, loyaltyPoints = loyaltyPoints + :points, lastVisitLabel = :visitLabel WHERE id = :id AND ownerUid = :ownerUid AND (establishmentId = :establishmentId OR establishmentId = '')")
    suspend fun logOwnClientVisit(id: Int, amountDzd: Int, points: Int, visitLabel: String, ownerUid: String, establishmentId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProClient(client: ProClientEntity)

    @Query("UPDATE pro_clients SET visitsCount = visitsCount + 1, totalSpentDzd = totalSpentDzd + :amountDzd, loyaltyPoints = loyaltyPoints + :points, lastVisitLabel = :visitLabel WHERE id = :id")
    suspend fun logClientVisit(id: Int, amountDzd: Int, points: Int, visitLabel: String)

    // --- Admin Users, Categories & Audit Logs ---
    @Query("SELECT * FROM admin_users ORDER BY id DESC")
    fun getAllAdminUsers(): Flow<List<AdminUserEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdminUser(user: AdminUserEntity)

    @Query("UPDATE admin_users SET status = :status, isVerified = :isVerified WHERE id = :id")
    suspend fun updateAdminUserStatus(id: Int, status: String, isVerified: Boolean)

    @Query("SELECT * FROM admin_categories ORDER BY sortOrder ASC")
    fun getAllAdminCategories(): Flow<List<AdminCategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdminCategory(cat: AdminCategoryEntity)

    @Query("UPDATE admin_categories SET isActive = :isActive WHERE id = :id")
    suspend fun updateAdminCategoryActive(id: String, isActive: Boolean)

    @Query("SELECT * FROM admin_audit_logs ORDER BY timestamp DESC")
    fun getAllAdminAuditLogs(): Flow<List<AdminAuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdminAuditLog(log: AdminAuditLogEntity)

    // --- V3 Scalable Sync Outbox Queue ---
    @Query("SELECT * FROM sync_outbox ORDER BY updatedAt DESC")
    fun getAllSyncOutboxItems(): Flow<List<SyncOutboxEntity>>

    @Query("SELECT * FROM sync_outbox WHERE ownerUid = :ownerUid ORDER BY updatedAt DESC")
    fun getSyncOutboxItemsForOwner(ownerUid: String): Flow<List<SyncOutboxEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncOutboxItem(item: SyncOutboxEntity)

    @Query("UPDATE sync_outbox SET syncStatus = :newStatus, updatedAt = :updatedAt, conflictNote = :note WHERE uuid = :uuid")
    suspend fun updateSyncOutboxStatus(uuid: String, newStatus: String, updatedAt: Long, note: String)

    @Query("DELETE FROM sync_outbox WHERE syncStatus = 'SYNCED'")
    suspend fun purgeSyncedOutboxItems()

    // --- Explicit Confirmed-Restore Helpers (Only invoked after user confirmation) ---
    @Query("DELETE FROM appointments")
    suspend fun clearAppointmentsTable()

    @Query("DELETE FROM favorites")
    suspend fun clearFavoritesTable()

    @Query("DELETE FROM custom_pro_services")
    suspend fun clearCustomProServicesTable()

    @Query("DELETE FROM establishment_moderation")
    suspend fun clearEstablishmentModerationTable()

    @Query("DELETE FROM orders")
    suspend fun clearOrdersTable()

    @Query("DELETE FROM merchant_products")
    suspend fun clearMerchantProductsTable()

    @Query("DELETE FROM suppliers")
    suspend fun clearSuppliersTable()

    @Query("DELETE FROM merchant_transactions")
    suspend fun clearMerchantTransactionsTable()

    @Query("DELETE FROM pro_clients")
    suspend fun clearProClientsTable()

    @Query("DELETE FROM cart_items")
    suspend fun clearCartItemsTable()

    @Query("DELETE FROM notifications")
    suspend fun clearNotificationsTable()

    @Query("DELETE FROM pro_profile")
    suspend fun clearProProfileTable()

    @Query("DELETE FROM pro_team")
    suspend fun clearProTeamTable()

    @Query("DELETE FROM pro_gallery")
    suspend fun clearProGalleryTable()

    @Query("DELETE FROM admin_users")
    suspend fun clearAdminUsersTable()

    @Query("DELETE FROM admin_categories")
    suspend fun clearAdminCategoriesTable()

    @Query("DELETE FROM admin_audit_logs")
    suspend fun clearAdminAuditLogsTable()

    @Query("DELETE FROM sync_outbox")
    suspend fun clearSyncOutboxTable()

    // Plain reads for backup (all rows, whoever owns them).
    @Query("SELECT * FROM notifications ORDER BY id")
    suspend fun getAllNotificationsNow(): List<NotificationEntity>

    @Query("SELECT * FROM pro_profile")
    suspend fun getAllProProfilesNow(): List<ProProfileEntity>

    @Query("SELECT * FROM sync_outbox ORDER BY createdAt")
    suspend fun getAllSyncOutboxItemsNow(): List<SyncOutboxEntity>
}

// =====================================================================
// V3 ENTITY (Added cleanly via non-destructive MIGRATION_2_3)
// =====================================================================

@Entity(tableName = "sync_outbox")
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
    val conflictNote: String = "",
    // V4: account that created the operation ("" = local session without a signed-in account).
    @ColumnInfo(defaultValue = "") val ownerUid: String = ""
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
    version = BeautizyDatabaseVersion.CURRENT,
    // The schema of each version is written to app/schemas and kept in git (see app/build.gradle.kts).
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

        /** V3 -> V4: notifications and sync operations are tied to the account that owns them. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `notifications` ADD COLUMN `ownerUid` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `sync_outbox` ADD COLUMN `ownerUid` TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * V4 -> V5: data is tied to the account that owns it, and merchant data to its shop.
         * Favorites and cart get (account, item) keys, so two accounts on one phone keep separate lists.
         * Cash-on-delivery orders that were not delivered lose the income line that was written
         * when they were placed: it is written again when the order is marked delivered.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `appointments` ADD COLUMN `ownerUid` TEXT NOT NULL DEFAULT ''")
                for (table in listOf("orders", "merchant_products", "suppliers", "merchant_transactions")) {
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN `ownerUid` TEXT NOT NULL DEFAULT ''")
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN `shopId` TEXT NOT NULL DEFAULT ''")
                }

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `favorites_v5` (`itemId` TEXT NOT NULL, `itemType` TEXT NOT NULL, " +
                        "`addedAt` INTEGER NOT NULL, `ownerUid` TEXT NOT NULL DEFAULT '', PRIMARY KEY(`ownerUid`, `itemId`))"
                )
                db.execSQL(
                    "INSERT INTO `favorites_v5` (`itemId`, `itemType`, `addedAt`, `ownerUid`) " +
                        "SELECT `itemId`, `itemType`, `addedAt`, '' FROM `favorites`"
                )
                db.execSQL("DROP TABLE `favorites`")
                db.execSQL("ALTER TABLE `favorites_v5` RENAME TO `favorites`")

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `cart_items_v5` (`productId` TEXT NOT NULL, `quantity` INTEGER NOT NULL, " +
                        "`addedAt` INTEGER NOT NULL, `ownerUid` TEXT NOT NULL DEFAULT '', PRIMARY KEY(`ownerUid`, `productId`))"
                )
                db.execSQL(
                    "INSERT INTO `cart_items_v5` (`productId`, `quantity`, `addedAt`, `ownerUid`) " +
                        "SELECT `productId`, `quantity`, `addedAt`, '' FROM `cart_items`"
                )
                db.execSQL("DROP TABLE `cart_items`")
                db.execSQL("ALTER TABLE `cart_items_v5` RENAME TO `cart_items`")

                db.execSQL(
                    "DELETE FROM `merchant_transactions` WHERE `type` = 'REVENUE' AND `referenceCode` IN " +
                        "(SELECT `orderCode` FROM `orders` WHERE `paymentMethod` = 'COD' AND `status` != 'DELIVERED')"
                )
            }
        }

        /**
         * V6: orders remember what left the stock, and the professional's team, gallery and
         * clients belong to one account and establishment. Existing rows keep "" (unchanged).
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `stockLines` TEXT NOT NULL DEFAULT ''")
                for (table in listOf("pro_team", "pro_gallery", "pro_clients")) {
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN `ownerUid` TEXT NOT NULL DEFAULT ''")
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN `establishmentId` TEXT NOT NULL DEFAULT ''")
                }
            }
        }

        fun getInstance(context: Context): BeautizyDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    BeautizyDatabase::class.java,
                    "beautizy_dz_room.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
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
    // Security: "logged in" only reflects a real Firebase (Google) session.
    val isLoggedIn: Boolean = false,
    val userFullName: String = "Amira Benali",
    val userPhone: String = "+213 558 42 19 80",
    val userEmail: String = "amira.benali@beautizy.dz",
    val isOfflineDemoMode: Boolean = false,
    val loyaltyPoints: Int = 240,
    val lastBackupLabel: String = "",
    val ownedEstablishmentId: String = "est_oran_vero_akid",
    val ownedMerchantShopId: String = "shop_vero_botanica_dz",
    // Security: a new or unconfigured account is a customer only. Professional,
    // merchant and admin workspaces must be granted explicitly (setAuthorizedRolesCsv).
    val authorizedRolesCsv: String = DEFAULT_AUTHORIZED_ROLES_CSV,
    // True once the person has saved their own account details or signed in; a visitor browsing
    // without an account keeps the default demo profile and stays false.
    val hasRegisteredProfile: Boolean = false
)

const val DEFAULT_AUTHORIZED_ROLES_CSV = "CUSTOMER"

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
    private val KEY_LEGACY_ROWS_CLAIMED = booleanPreferencesKey("legacy_rows_claimed_v5")
    private val KEY_PROFILE_REGISTERED = booleanPreferencesKey("has_registered_profile")

    val preferencesFlow: Flow<UserPreferencesState> = context.beautizyPrefsData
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
            userFullName = prefs[KEY_USER_NAME] ?: "Amira Benali",
            userPhone = prefs[KEY_USER_PHONE] ?: "+213 558 42 19 80",
            userEmail = prefs[KEY_USER_EMAIL] ?: "amira.benali@beautizy.dz",
            isOfflineDemoMode = prefs[KEY_OFFLINE_MODE] ?: false,
            loyaltyPoints = prefs[KEY_LOYALTY] ?: 240,
            lastBackupLabel = prefs[KEY_LAST_BACKUP] ?: "",
            ownedEstablishmentId = prefs[KEY_OWNED_EST] ?: "est_oran_vero_akid",
            ownedMerchantShopId = prefs[KEY_OWNED_SHOP] ?: "shop_vero_botanica_dz",
            authorizedRolesCsv = prefs[KEY_AUTHORIZED_ROLES] ?: DEFAULT_AUTHORIZED_ROLES_CSV,
            hasRegisteredProfile = prefs[KEY_PROFILE_REGISTERED] ?: false
        )
    }

    suspend fun setLanguage(code: String) {
        context.editBeautizyPrefs { it[KEY_LANG] = code }
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.editBeautizyPrefs { it[KEY_DARK] = isDark }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.editBeautizyPrefs { it[KEY_ONBOARDED] = completed }
    }

    suspend fun setLocation(wilayaCode: Int, communeCode: String) {
        context.editBeautizyPrefs {
            it[KEY_WILAYA] = wilayaCode
            it[KEY_COMMUNE] = communeCode
        }
    }

    suspend fun setActiveRole(role: String) {
        context.editBeautizyPrefs { it[KEY_ROLE] = role }
    }

    suspend fun updateAccount(isLoggedIn: Boolean, fullName: String, phone: String, email: String) {
        context.editBeautizyPrefs {
            it[KEY_LOGGED_IN] = isLoggedIn
            // Signing in registers the person; signing out returns the device to visitor mode.
            it[KEY_PROFILE_REGISTERED] = isLoggedIn
            it[KEY_USER_NAME] = fullName
            it[KEY_USER_PHONE] = phone
            it[KEY_USER_EMAIL] = email
        }
    }

    /** Saves profile details without signing the user in (no password-less email login). */
    suspend fun updateProfile(fullName: String, phone: String, email: String) {
        context.editBeautizyPrefs {
            it[KEY_USER_NAME] = fullName
            it[KEY_USER_PHONE] = phone
            it[KEY_USER_EMAIL] = email
            it[KEY_PROFILE_REGISTERED] = true
        }
    }

    /**
     * Returns true exactly once per device: the first time an account asks after the V5 update.
     * That account then takes the rows written before data was tied to accounts.
     */
    suspend fun claimLegacyRowsOnce(): Boolean {
        var claimedNow = false
        context.editBeautizyPrefs { prefs ->
            if (prefs[KEY_LEGACY_ROWS_CLAIMED] != true) {
                prefs[KEY_LEGACY_ROWS_CLAIMED] = true
                claimedNow = true
            }
        }
        return claimedNow
    }

    suspend fun setLoggedIn(loggedIn: Boolean) {
        context.editBeautizyPrefs { it[KEY_LOGGED_IN] = loggedIn }
    }

    suspend fun setOfflineDemoMode(offline: Boolean) {
        context.editBeautizyPrefs { it[KEY_OFFLINE_MODE] = offline }
    }

    suspend fun addLoyaltyPoints(points: Int) {
        context.editBeautizyPrefs { prefs ->
            val current = prefs[KEY_LOYALTY] ?: 240
            prefs[KEY_LOYALTY] = (current + points).coerceAtLeast(0)
        }
    }

    suspend fun setLastBackupLabel(label: String) {
        context.editBeautizyPrefs { it[KEY_LAST_BACKUP] = label }
    }

    suspend fun setAuthorizedRolesCsv(rolesCsv: String) {
        context.editBeautizyPrefs { it[KEY_AUTHORIZED_ROLES] = rolesCsv }
    }

    /** Salon and shop shown in the professional and merchant spaces (see ProWorkspaceBinding). */
    suspend fun setOwnedWorkspaces(establishmentId: String, shopId: String) {
        context.editBeautizyPrefs {
            it[KEY_OWNED_EST] = establishmentId
            it[KEY_OWNED_SHOP] = shopId
        }
    }
}
