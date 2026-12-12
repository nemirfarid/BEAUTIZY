package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.BeautizyCatalog
import com.example.data.BeautizyDatabase
import com.example.data.CartItemEntity
import com.example.data.CommerceOperations
import com.example.data.CustomServiceEntity
import com.example.data.FavoriteEntity
import com.example.data.MerchantProductEntity
import com.example.data.ProClientEntity
import com.example.data.ProtectedPermission
import com.example.data.RoleSecurityManager
import com.example.data.SecurityCheckResult
import com.example.data.UserPreferencesState
import com.example.data.ProGalleryEntity
import com.example.data.ProTeamMemberEntity
import com.example.data.SalonOffer
import com.example.data.SupplierEntity
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Per-account and per-shop data, cash-on-delivery bookkeeping, POS refusal over stock,
 * salons that show only their own offer, stock put back on cancellation, the professional's
 * team, gallery and clients per account, and the 4 -> 5 and 5 -> 6 migrations.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DataIsolationAndLedgerTest {

    private lateinit var context: Context
    private lateinit var dbFile: File
    private lateinit var db: BeautizyDatabase
    private lateinit var commerce: CommerceOperations

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        dbFile = File(context.cacheDir, "data_isolation_test.db")
        if (dbFile.exists()) dbFile.delete()
        db = Room.databaseBuilder(context, BeautizyDatabase::class.java, dbFile.absolutePath)
            .allowMainThreadQueries()
            .build()
        commerce = CommerceOperations(db)
    }

    @After
    fun tearDown() {
        db.close()
        dbFile.delete()
    }

    private fun product(id: String, stock: Int, owner: String, shop: String) = MerchantProductEntity(
        productId = id,
        sku = "SKU-$id",
        categoryId = "pcat_serums",
        nameFr = "Produit $id",
        nameAr = "منتج",
        nameEn = "Product $id",
        brand = "DZ",
        supplierName = "Fournisseur",
        costPriceDzd = 500,
        salePriceDzd = 1000,
        stockQuantity = stock,
        minStockAlert = 1,
        drawableKey = "elixir",
        isDemoRecord = false,
        ownerUid = owner,
        shopId = shop
    )

    private fun orderRequest(owner: String) = CommerceOperations.MarketplaceOrderRequest(
        customerName = "Client",
        customerPhone = "+213 550 11 22 33",
        wilayaCode = 31,
        wilayaNameFr = "Oran",
        wilayaNameAr = "وهران",
        communeName = "Oran",
        deliveryFeeDzd = 400,
        discountDzd = 0,
        deliveryMode = "DOMICILE",
        ownerUid = owner
    )

    @Test
    fun cashOnDeliveryIsCountedOnlyWhenDeliveredAndRefundedOnceWhenCancelled() = runBlocking {
        val dao = db.dao()
        dao.upsertMerchantProduct(product("p1", 10, owner = "uid_m", shop = "shop_1"))
        dao.upsertCartItem(CartItemEntity("p1", 2, ownerUid = "uid_a"))
        val outcome = commerce.placeMarketplaceOrder(orderRequest("uid_a")).getOrThrow()
        val order = dao.getAllOrders().first().single()
        assertEquals("shop_1", order.shopId)
        assertTrue(dao.getAllMerchantTransactions().first().isEmpty())

        commerce.updateOrderStatus(order.id, "SHIPPED", "uid_m", "shop_1").getOrThrow()
        assertTrue(dao.getAllMerchantTransactions().first().isEmpty())

        commerce.updateOrderStatus(order.id, "DELIVERED", "uid_m", "shop_1").getOrThrow()
        commerce.updateOrderStatus(order.id, "DELIVERED", "uid_m", "shop_1").getOrThrow()
        val afterDelivery = dao.getAllMerchantTransactions().first()
        assertEquals(1, afterDelivery.size)
        assertEquals("REVENUE", afterDelivery.single().type)
        assertEquals(outcome.totalDzd, afterDelivery.single().amountDzd)

        commerce.updateOrderStatus(order.id, "CANCELLED", "uid_m", "shop_1").getOrThrow()
        val afterCancel = dao.getAllMerchantTransactions().first()
        assertEquals(1, afterCancel.count { it.type == "REVENUE" })
        assertEquals(1, afterCancel.count { it.type == "EXPENSE" })
    }

    @Test
    fun cancellingAnUndeliveredOrderWritesNothing() = runBlocking {
        val dao = db.dao()
        dao.upsertMerchantProduct(product("p1", 10, owner = "uid_m", shop = "shop_1"))
        dao.upsertCartItem(CartItemEntity("p1", 1, ownerUid = "uid_a"))
        commerce.placeMarketplaceOrder(orderRequest("uid_a")).getOrThrow()
        val order = dao.getAllOrders().first().single()
        commerce.updateOrderStatus(order.id, "CANCELLED", "uid_m", "shop_1").getOrThrow()
        assertTrue(dao.getAllMerchantTransactions().first().isEmpty())
    }

    @Test
    fun cancellingBeforeDeliveryPutsTheStockBackOnceAndTheOrderStaysCancelled() = runBlocking {
        val dao = db.dao()
        dao.upsertMerchantProduct(product("p1", 10, owner = "uid_m", shop = "shop_1"))
        dao.upsertMerchantProduct(product("p2", 5, owner = "uid_m", shop = "shop_1"))
        dao.upsertCartItem(CartItemEntity("p1", 3, ownerUid = "uid_a"))
        dao.upsertCartItem(CartItemEntity("p2", 2, ownerUid = "uid_a"))
        commerce.placeMarketplaceOrder(orderRequest("uid_a")).getOrThrow()
        assertEquals(7, dao.getMerchantProductById("p1")!!.stockQuantity)
        assertEquals(3, dao.getMerchantProductById("p2")!!.stockQuantity)

        val order = dao.getAllOrders().first().single()
        commerce.updateOrderStatus(order.id, "CANCELLED", "uid_m", "shop_1").getOrThrow()
        commerce.updateOrderStatus(order.id, "CANCELLED", "uid_m", "shop_1").getOrThrow()
        assertEquals(10, dao.getMerchantProductById("p1")!!.stockQuantity)
        assertEquals(5, dao.getMerchantProductById("p2")!!.stockQuantity)

        val reopened = commerce.updateOrderStatus(order.id, "PENDING", "uid_m", "shop_1").exceptionOrNull()
        assertTrue(reopened is CommerceOperations.CommerceError.OrderAlreadyCancelled)
        assertEquals("CANCELLED", dao.getAllOrders().first().single().status)
        assertEquals(10, dao.getMerchantProductById("p1")!!.stockQuantity)
    }

    @Test
    fun cancellingAfterDeliveryRefundsWithoutTouchingTheStock() = runBlocking {
        val dao = db.dao()
        dao.upsertMerchantProduct(product("p1", 10, owner = "uid_m", shop = "shop_1"))
        commerce.recordPosSale(mapOf("p1" to 4), "", "", 0, 31, "Oran", "uid_m", "shop_1").getOrThrow()
        val sale = dao.getAllOrders().first().single()
        commerce.updateOrderStatus(sale.id, "CANCELLED", "uid_m", "shop_1").getOrThrow()
        assertEquals(6, dao.getMerchantProductById("p1")!!.stockQuantity)
        assertEquals(1, dao.getAllMerchantTransactions().first().count { it.type == "EXPENSE" })
    }

    @Test
    fun eachProfessionalSeesAndChangesOnlyTheirOwnTeamGalleryAndClients() = runBlocking {
        val dao = db.dao()
        dao.insertProTeamMember(ProTeamMemberEntity(name = "A", roleTitle = "r", phone = "", specialties = "", ownerUid = "uid_p1", establishmentId = "est_1"))
        dao.insertProTeamMember(ProTeamMemberEntity(name = "B", roleTitle = "r", phone = "", specialties = "", ownerUid = "uid_p2", establishmentId = "est_2"))
        dao.insertProGalleryPhoto(ProGalleryEntity(captionFr = "A", captionAr = "", captionEn = "", tag = "", drawableKey = "d", ownerUid = "uid_p1", establishmentId = "est_1"))
        dao.insertProGalleryPhoto(ProGalleryEntity(captionFr = "B", captionAr = "", captionEn = "", tag = "", drawableKey = "d", ownerUid = "uid_p2", establishmentId = "est_2"))
        dao.insertProClient(ProClientEntity(fullName = "A", phone = "1", notes = "", visitsCount = 1, totalSpentDzd = 0, loyaltyPoints = 0, lastVisitLabel = "", ownerUid = "uid_p1", establishmentId = "est_1"))
        dao.insertProClient(ProClientEntity(fullName = "B", phone = "2", notes = "", visitsCount = 1, totalSpentDzd = 0, loyaltyPoints = 0, lastVisitLabel = "", ownerUid = "uid_p2", establishmentId = "est_2"))

        assertEquals(listOf("A"), dao.getProTeamForEstablishment("uid_p1", "est_1").first().map { it.name })
        assertEquals(listOf("A"), dao.getProGalleryForEstablishment("uid_p1", "est_1").first().map { it.captionFr })
        assertEquals(listOf("A"), dao.getProClientsForEstablishment("uid_p1", "est_1").first().map { it.fullName })
        assertTrue(dao.getProTeamForEstablishment("uid_p1", "est_2").first().isEmpty())

        val otherMember = dao.getProTeamForEstablishment("uid_p2", "est_2").first().single()
        val otherPhoto = dao.getProGalleryForEstablishment("uid_p2", "est_2").first().single()
        val otherClient = dao.getProClientsForEstablishment("uid_p2", "est_2").first().single()
        assertEquals(0, dao.deleteOwnProTeamMember(otherMember.id, "uid_p1", "est_1"))
        assertEquals(0, dao.updateOwnProTeamAvailability(otherMember.id, false, "uid_p1", "est_1"))
        assertEquals(0, dao.deleteOwnProGalleryPhoto(otherPhoto.id, "uid_p1", "est_1"))
        assertEquals(0, dao.logOwnClientVisit(otherClient.id, 1000, 10, "x", "uid_p1", "est_1"))
        assertEquals(2, dao.getAllProTeamMembers().first().size)
        assertTrue(dao.getAllProTeamMembers().first().all { it.isAvailable })
        assertEquals(2, dao.getAllProGallery().first().size)
        assertEquals(1, dao.getProClientsForEstablishment("uid_p2", "est_2").first().single().visitsCount)

        assertEquals(1, dao.deleteOwnProTeamMember(otherMember.id, "uid_p2", "est_2"))
    }

    @Test
    fun anotherShopCannotChangeAnOrder() = runBlocking {
        val dao = db.dao()
        dao.upsertMerchantProduct(product("p1", 10, owner = "uid_m", shop = "shop_1"))
        dao.upsertCartItem(CartItemEntity("p1", 1, ownerUid = "uid_a"))
        commerce.placeMarketplaceOrder(orderRequest("uid_a")).getOrThrow()
        val order = dao.getAllOrders().first().single()
        val refused = commerce.updateOrderStatus(order.id, "DELIVERED", "uid_x", "shop_2").exceptionOrNull()
        assertTrue(refused is CommerceOperations.CommerceError.OrderNotFound)
        assertEquals("PENDING", dao.getAllOrders().first().single().status)
        assertTrue(dao.getAllMerchantTransactions().first().isEmpty())
    }

    @Test
    fun aCartBelongsToOneAccount() = runBlocking {
        val dao = db.dao()
        dao.upsertMerchantProduct(product("p1", 10, owner = "uid_m", shop = "shop_1"))
        dao.upsertCartItem(CartItemEntity("p1", 2, ownerUid = "uid_a"))
        dao.upsertCartItem(CartItemEntity("p1", 5, ownerUid = "uid_b"))

        assertEquals(2, dao.getCartItemsForOwner("uid_a").first().single().quantity)
        assertEquals(5, dao.getCartItemsForOwner("uid_b").first().single().quantity)

        val stranger = commerce.placeMarketplaceOrder(orderRequest("uid_c")).exceptionOrNull()
        assertTrue(stranger is CommerceOperations.CommerceError.EmptyCart)

        commerce.placeMarketplaceOrder(orderRequest("uid_a")).getOrThrow()
        assertTrue(dao.getCartItemsForOwner("uid_a").first().isEmpty())
        assertEquals(5, dao.getCartItemsForOwner("uid_b").first().single().quantity)
        assertEquals(1, dao.getCustomerOrders("uid_a").first().size)
        assertTrue(dao.getCustomerOrders("uid_b").first().isEmpty())
    }

    @Test
    fun favoritesAreKeptPerAccount() = runBlocking {
        val dao = db.dao()
        dao.insertFavorite(FavoriteEntity(itemId = "est_1", itemType = "ESTABLISHMENT", ownerUid = "uid_a"))
        dao.insertFavorite(FavoriteEntity(itemId = "est_1", itemType = "ESTABLISHMENT", ownerUid = "uid_b"))
        dao.deleteFavoriteForOwner("uid_a", "est_1")
        assertTrue(dao.getFavoritesForOwner("uid_a").first().isEmpty())
        assertEquals(1, dao.getFavoritesForOwner("uid_b").first().size)
    }

    @Test
    fun eachShopSeesOnlyItsOwnStockSuppliersAndSales() = runBlocking {
        val dao = db.dao()
        dao.upsertMerchantProduct(product("p1", 3, owner = "uid_m", shop = "shop_1"))
        dao.upsertMerchantProduct(product("p2", 3, owner = "uid_n", shop = "shop_2"))
        dao.insertSupplier(SupplierEntity(id = 9, name = "F", phone = "", wilayaCode = 31, specialty = "", balanceDzd = 1000, ownerUid = "uid_n", shopId = "shop_2"))

        assertEquals(listOf("p1"), dao.getShopProducts("uid_m", "shop_1").first().map { it.productId })
        assertEquals(listOf("p2"), dao.getShopProducts("uid_n", "shop_2").first().map { it.productId })
        assertTrue(dao.getShopSuppliers("uid_m", "shop_1").first().isEmpty())

        val otherShopProduct = commerce.recordPosSale(
            basket = mapOf("p2" to 1),
            customerName = "",
            customerPhone = "",
            discountDzd = 0,
            wilayaCode = 31,
            communeName = "Oran",
            ownerUid = "uid_m",
            shopId = "shop_1"
        ).exceptionOrNull()
        assertTrue(otherShopProduct is CommerceOperations.CommerceError.ProductUnavailable)
        assertEquals(3, dao.getMerchantProductById("p2")!!.stockQuantity)

        val otherShopSupplier = commerce.paySupplier(9, 100, ownerUid = "uid_m", shopId = "shop_1").exceptionOrNull()
        assertTrue(otherShopSupplier is CommerceOperations.CommerceError.SupplierNotFound)
        assertEquals(1000, dao.getSupplierById(9)!!.balanceDzd)

        commerce.recordPosSale(
            basket = mapOf("p1" to 1),
            customerName = "",
            customerPhone = "",
            discountDzd = 0,
            wilayaCode = 31,
            communeName = "Oran",
            ownerUid = "uid_m",
            shopId = "shop_1"
        ).getOrThrow()
        assertEquals(1, dao.getShopOrders("uid_m", "shop_1").first().size)
        assertTrue(dao.getShopOrders("uid_n", "shop_2").first().isEmpty())
        assertEquals(1, dao.getShopTransactions("uid_m", "shop_1").first().size)
        assertTrue(dao.getShopTransactions("uid_n", "shop_2").first().isEmpty())
    }

    @Test
    fun salonsShowOnlyTheirOwnServicesAndTeam() {
        val withServices = BeautizyCatalog.establishments.first { est ->
            BeautizyCatalog.services.any { it.establishmentId == est.id }
        }
        val own = SalonOffer.services(withServices.id, emptyList())
        assertTrue(own.isNotEmpty())
        assertTrue(own.all { it.establishmentId == withServices.id })
        assertTrue(SalonOffer.professionals(withServices.id).all { it.establishmentId == withServices.id })

        val custom = listOf(
            CustomServiceEntity(id = 1, establishmentId = "salon_x", nameFr = "Soin X", nameAr = "X", categoryId = "cat", durationMinutes = 30, priceDzd = 1500),
            CustomServiceEntity(id = 2, establishmentId = "salon_y", nameFr = "Soin Y", nameAr = "Y", categoryId = "cat", durationMinutes = 30, priceDzd = 1500),
            CustomServiceEntity(id = 3, establishmentId = "salon_x", nameFr = "Pause", nameAr = "P", categoryId = "cat", durationMinutes = 30, priceDzd = 1500, isAvailable = false)
        )
        val salonX = SalonOffer.services("salon_x", custom)
        assertEquals(listOf("custom_1"), salonX.map { it.id })
        assertTrue(SalonOffer.services("salon_without_offer", custom).isEmpty())
        assertTrue(SalonOffer.professionals("salon_without_offer").isEmpty())
    }

    @Test
    fun migrationFrom4KeepsUserRowsAndDropsUnpaidCashOnDeliveryIncome() {
        val dbName = "migration_4_5_test.db"
        context.deleteDatabase(dbName)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                    override fun onCreate(db: SupportSQLiteDatabase) = createVersion4Tables(db)
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val raw = helper.writableDatabase
        raw.execSQL("INSERT INTO favorites (itemId, itemType, addedAt) VALUES ('est_1', 'ESTABLISHMENT', 1)")
        raw.execSQL("INSERT INTO cart_items (productId, quantity, addedAt) VALUES ('p1', 3, 1)")
        raw.execSQL(
            "INSERT INTO orders (orderCode, source, paymentMethod, status, totalDzd) VALUES " +
                "('MKT-PENDING', 'MARKETPLACE', 'COD', 'PENDING', 2400), " +
                "('MKT-DONE', 'MARKETPLACE', 'COD', 'DELIVERED', 1500), " +
                "('POS-1', 'POS', 'CASH_POS', 'DELIVERED', 900)"
        )
        raw.execSQL(
            "INSERT INTO merchant_transactions (type, referenceCode, amountDzd) VALUES " +
                "('REVENUE', 'MKT-PENDING', 2400), ('REVENUE', 'MKT-DONE', 1500), ('REVENUE', 'POS-1', 900)"
        )

        BeautizyDatabase.MIGRATION_4_5.migrate(raw)

        fun strings(sql: String): List<String> {
            val out = mutableListOf<String>()
            raw.query(sql).use { c -> while (c.moveToNext()) out.add(c.getString(0)) }
            return out
        }
        assertEquals(listOf("MKT-DONE", "POS-1"), strings("SELECT referenceCode FROM merchant_transactions ORDER BY referenceCode"))
        assertEquals(listOf("est_1|"), strings("SELECT itemId || '|' || ownerUid FROM favorites"))
        assertEquals(listOf("p1|3|"), strings("SELECT productId || '|' || quantity || '|' || ownerUid FROM cart_items"))
        assertEquals(listOf("VRO-1|"), strings("SELECT ticketCode || '|' || ownerUid FROM appointments"))
        assertEquals(3, strings("SELECT shopId FROM orders").size)
        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun onlyTheAdministratorMakesOrRestoresADeviceBackup() {
        val customer = UserPreferencesState(activeRole = "CUSTOMER", authorizedRolesCsv = "CUSTOMER")
        val pro = UserPreferencesState(activeRole = "PROFESSIONAL", authorizedRolesCsv = "CUSTOMER,PROFESSIONAL")
        val admin = UserPreferencesState(activeRole = "ADMIN", authorizedRolesCsv = "CUSTOMER,ADMIN")
        val permission = ProtectedPermission.ADMIN_MANAGE_DEVICE_BACKUPS
        assertTrue(RoleSecurityManager.checkPermission(customer, permission) is SecurityCheckResult.Denied)
        assertTrue(RoleSecurityManager.checkPermission(pro, permission) is SecurityCheckResult.Denied)
        assertTrue(RoleSecurityManager.checkPermission(admin, permission) is SecurityCheckResult.Allowed)
    }

    @Test
    fun migrationFrom5AddsStockLinesAndProfessionalScopeWithoutLosingRows() {
        val dbName = "migration_5_6_test.db"
        context.deleteDatabase(dbName)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE orders (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, orderCode TEXT NOT NULL)")
                        db.execSQL("CREATE TABLE pro_team (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL)")
                        db.execSQL("CREATE TABLE pro_gallery (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, captionFr TEXT NOT NULL)")
                        db.execSQL("CREATE TABLE pro_clients (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, fullName TEXT NOT NULL)")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val raw = helper.writableDatabase
        raw.execSQL("INSERT INTO orders (orderCode) VALUES ('ORD-OLD')")
        raw.execSQL("INSERT INTO pro_team (name) VALUES ('Yasmine')")
        raw.execSQL("INSERT INTO pro_gallery (captionFr) VALUES ('Salon')")
        raw.execSQL("INSERT INTO pro_clients (fullName) VALUES ('Amira')")

        BeautizyDatabase.MIGRATION_5_6.migrate(raw)

        fun strings(sql: String): List<String> {
            val out = mutableListOf<String>()
            raw.query(sql).use { c -> while (c.moveToNext()) out.add(c.getString(0)) }
            return out
        }
        assertEquals(listOf("ORD-OLD|"), strings("SELECT orderCode || '|' || stockLines FROM orders"))
        assertEquals(listOf("Yasmine||"), strings("SELECT name || '|' || ownerUid || '|' || establishmentId FROM pro_team"))
        assertEquals(listOf("Salon||"), strings("SELECT captionFr || '|' || ownerUid || '|' || establishmentId FROM pro_gallery"))
        assertEquals(listOf("Amira||"), strings("SELECT fullName || '|' || ownerUid || '|' || establishmentId FROM pro_clients"))
        helper.close()
        context.deleteDatabase(dbName)
    }

    /** Only the v4 columns the 4 -> 5 migration reads or changes; the full schema is checked by the v1 -> v5 test. */
    private fun createVersion4Tables(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE appointments (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, ticketCode TEXT NOT NULL)")
        db.execSQL("INSERT INTO appointments (ticketCode) VALUES ('VRO-1')")
        db.execSQL(
            "CREATE TABLE orders (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, orderCode TEXT NOT NULL, " +
                "source TEXT NOT NULL, paymentMethod TEXT NOT NULL, status TEXT NOT NULL, totalDzd INTEGER NOT NULL)"
        )
        db.execSQL("CREATE TABLE merchant_products (productId TEXT PRIMARY KEY NOT NULL)")
        db.execSQL("CREATE TABLE suppliers (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL)")
        db.execSQL(
            "CREATE TABLE merchant_transactions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, type TEXT NOT NULL, " +
                "referenceCode TEXT NOT NULL, amountDzd INTEGER NOT NULL)"
        )
        db.execSQL("CREATE TABLE favorites (itemId TEXT PRIMARY KEY NOT NULL, itemType TEXT NOT NULL, addedAt INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE cart_items (productId TEXT PRIMARY KEY NOT NULL, quantity INTEGER NOT NULL, addedAt INTEGER NOT NULL)")
    }
}
