package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AdminAuditLogEntity
import com.example.data.AdminCategoryEntity
import com.example.data.AdminUserEntity
import com.example.data.BackupInspectionResult
import com.example.data.BackupRestoreManager
import com.example.data.BeautizyDatabase
import com.example.data.CartItemEntity
import com.example.data.CommerceOperations
import com.example.data.MerchantProductEntity
import com.example.data.NotificationEntity
import com.example.data.ProGalleryEntity
import com.example.data.ProProfileEntity
import com.example.data.ProTeamMemberEntity
import com.example.data.ReportExportManager
import com.example.data.RestoreExecutionResult
import com.example.data.RestoreStrategy
import com.example.data.SupplierEntity
import com.example.data.SyncArchitectureManager
import com.example.data.UserPreferencesState
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Production fixes: atomic orders with stock check, supplier payment cap,
 * per-account notifications and sync queue, safe CSV, and full 18-table backup.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProductionHardeningTest {

    private lateinit var context: Context
    private lateinit var dbFile: File
    private lateinit var db: BeautizyDatabase
    private lateinit var commerce: CommerceOperations

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        dbFile = File(context.cacheDir, "production_hardening_test.db")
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

    private fun product(id: String, price: Int, stock: Int, owner: String = "", shop: String = "") = MerchantProductEntity(
        productId = id,
        sku = "SKU-$id",
        categoryId = "pcat_serums",
        nameFr = "Produit $id",
        nameAr = "منتج",
        nameEn = "Product $id",
        brand = "DZ",
        supplierName = "Fournisseur",
        costPriceDzd = price / 2,
        salePriceDzd = price,
        stockQuantity = stock,
        minStockAlert = 1,
        drawableKey = "elixir",
        isDemoRecord = false,
        ownerUid = owner,
        shopId = shop
    )

    private fun orderRequest(owner: String = "uid_a") = CommerceOperations.MarketplaceOrderRequest(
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
    fun marketplaceOrderIsRefusedWhenStockIsShortAndNothingIsWritten() = runBlocking {
        val dao = db.dao()
        dao.upsertMerchantProduct(product("p1", 1000, 5))
        dao.upsertMerchantProduct(product("p2", 2000, 1))
        dao.upsertCartItem(CartItemEntity("p1", 2, ownerUid = "uid_a"))
        dao.upsertCartItem(CartItemEntity("p2", 3, ownerUid = "uid_a")) // only 1 in stock

        val result = commerce.placeMarketplaceOrder(orderRequest())

        assertTrue(result.exceptionOrNull() is CommerceOperations.CommerceError.InsufficientStock)
        assertEquals(5, dao.getMerchantProductById("p1")!!.stockQuantity)
        assertEquals(1, dao.getMerchantProductById("p2")!!.stockQuantity)
        assertTrue(dao.getAllOrders().first().isEmpty())
        assertTrue(dao.getAllMerchantTransactions().first().isEmpty())
        assertEquals(2, dao.getCartItemsNow().size)
        assertTrue(dao.getAllSyncOutboxItemsNow().isEmpty())
    }

    @Test
    fun marketplaceOrderUsesDatabasePricesAndWritesEverythingTogether() = runBlocking {
        val dao = db.dao()
        dao.upsertMerchantProduct(product("p1", 1000, 5))
        dao.upsertCartItem(CartItemEntity("p1", 2, ownerUid = "uid_a"))

        val outcome = commerce.placeMarketplaceOrder(orderRequest()).getOrThrow()

        assertEquals(2000, outcome.subtotalDzd)
        assertEquals(2400, outcome.totalDzd)
        assertEquals(3, dao.getMerchantProductById("p1")!!.stockQuantity)
        val order = dao.getAllOrders().first().single()
        assertEquals(outcome.orderCode, order.orderCode)
        assertEquals(2400, order.totalDzd)
        assertEquals("uid_a", order.ownerUid)
        // Cash on delivery: nothing is earned until the order is delivered.
        assertTrue(dao.getAllMerchantTransactions().first().isEmpty())
        assertTrue(dao.getCartItemsNow().isEmpty())
        assertEquals("uid_a", dao.getAllNotificationsNow().single().ownerUid)
        assertEquals("uid_a", dao.getAllSyncOutboxItemsNow().single().ownerUid)
    }

    @Test
    fun orderCodesAreUnique() = runBlocking {
        val dao = db.dao()
        dao.upsertMerchantProduct(product("p1", 500, 100))
        val codes = (1..30).map {
            dao.upsertCartItem(CartItemEntity("p1", 1, ownerUid = "uid_a"))
            commerce.placeMarketplaceOrder(orderRequest()).getOrThrow().orderCode
        }
        assertEquals(codes.size, codes.toSet().size)
    }

    @Test
    fun posSaleOverStockIsRefusedAndWithinStockIsRecordedOnce() = runBlocking {
        val dao = db.dao()
        dao.upsertMerchantProduct(product("p1", 1000, 2, owner = "uid_m", shop = "shop_1"))
        fun sell(qty: Int) = runBlocking {
            commerce.recordPosSale(
                basket = mapOf("p1" to qty),
                customerName = "",
                customerPhone = "",
                discountDzd = 0,
                wilayaCode = 31,
                communeName = "Oran",
                ownerUid = "uid_m",
                shopId = "shop_1"
            )
        }

        val refused = sell(5).exceptionOrNull()
        assertTrue(refused is CommerceOperations.CommerceError.InsufficientStock)
        assertEquals(2, (refused as CommerceOperations.CommerceError.InsufficientStock).available)
        assertEquals(5, refused.requested)
        assertEquals(2, dao.getMerchantProductById("p1")!!.stockQuantity)
        assertTrue(dao.getAllOrders().first().isEmpty())
        assertTrue(dao.getAllMerchantTransactions().first().isEmpty())

        val outcome = sell(2).getOrThrow()
        assertEquals(2000, outcome.totalDzd)
        assertEquals(0, dao.getMerchantProductById("p1")!!.stockQuantity)
        assertEquals(1, dao.getAllOrders().first().size)
        assertEquals(1, dao.getAllMerchantTransactions().first().size)
    }

    @Test
    fun supplierPaymentIsCappedAtBalanceAndHasNoMinimum() = runBlocking {
        val dao = db.dao()
        dao.insertSupplier(SupplierEntity(id = 7, name = "Fourn", phone = "", wilayaCode = 31, specialty = "", balanceDzd = 1200))

        val small = commerce.paySupplier(7, 200).getOrThrow()
        assertEquals(200, small.paidDzd)
        assertEquals(1000, small.newBalanceDzd)

        val tooMuch = commerce.paySupplier(7, 5000).getOrThrow()
        assertEquals(1000, tooMuch.paidDzd)
        assertEquals(0, dao.getSupplierById(7)!!.balanceDzd)

        assertTrue(commerce.paySupplier(7, 100).exceptionOrNull() is CommerceOperations.CommerceError.NothingDue)
        assertTrue(commerce.paySupplier(7, 0).exceptionOrNull() is CommerceOperations.CommerceError.InvalidAmount)
        assertEquals(listOf(200, 1000), dao.getAllMerchantTransactions().first().map { it.amountDzd }.sorted())
    }

    @Test
    fun notificationsAndSyncQueueAreSeparatedByAccount() = runBlocking {
        val dao = db.dao()
        fun notif(owner: String) = NotificationEntity(
            titleFr = "t", titleAr = "t", messageFr = "m", messageAr = "m",
            timeLabelFr = "", timeLabelAr = "", type = "ORDER", ownerUid = owner
        )
        dao.insertNotification(notif("uid_a"))
        dao.insertNotification(notif("uid_b"))
        SyncArchitectureManager.enqueueLocalOperation(dao = dao, entityTable = "orders", recordUuid = "O1", operationType = "CREATE", actorRole = "CUSTOMER", payloadSummary = "x", ownerUid = "uid_a")
        SyncArchitectureManager.enqueueLocalOperation(dao = dao, entityTable = "orders", recordUuid = "O2", operationType = "CREATE", actorRole = "CUSTOMER", payloadSummary = "y", ownerUid = "uid_b")

        assertEquals(1, dao.getNotificationsForOwner("uid_a").first().size)
        assertEquals(1, dao.getSyncOutboxItemsForOwner("uid_b").first().size)
        assertTrue(dao.getNotificationsForOwner("").first().isEmpty())

        dao.markNotificationsReadForOwner("uid_a")
        assertTrue(dao.getNotificationsForOwner("uid_a").first().single().isRead)
        assertFalse(dao.getNotificationsForOwner("uid_b").first().single().isRead)
    }

    @Test
    fun csvFieldsAreQuotedAndFormulasNeutralised() {
        assertEquals("simple", ReportExportManager.csvField("simple"))
        assertEquals("\"a,b\"", ReportExportManager.csvField("a,b"))
        assertEquals("\"il dit \"\"oui\"\"\"", ReportExportManager.csvField("il dit \"oui\""))
        assertEquals("\"ligne1\nligne2\"", ReportExportManager.csvField("ligne1\nligne2"))
        assertEquals("'=HYPERLINK(1)", ReportExportManager.csvField("=HYPERLINK(1)"))
        assertEquals("'+33", ReportExportManager.csvField("+33"))
        assertEquals("'@SUM(A1)", ReportExportManager.csvField("@SUM(A1)"))
        assertEquals("\"'-2+3,4\"", ReportExportManager.csvField("-2+3,4"))
        assertEquals("-150", ReportExportManager.csvField(-150))
        assertEquals("a,\"b,c\",3", ReportExportManager.csvRow("a", "b,c", 3))
    }

    @Test
    fun backupCoversAllTablesAndReplaceRestoresThem() = runBlocking {
        val dao = db.dao()
        dao.upsertCartItem(CartItemEntity("p1", 2, ownerUid = "uid_a"))
        dao.insertNotification(
            NotificationEntity(
                titleFr = "Notif", titleAr = "", messageFr = "", messageAr = "",
                timeLabelFr = "", timeLabelAr = "", type = "ADMIN", ownerUid = "uid_a"
            )
        )
        dao.upsertProProfile(
            ProProfileEntity("pro1", "Salon", "صالون", "Salon", "Owner", "0550", "Rue", 31, "Oran", "9-18", "1,2,3")
        )
        dao.insertProTeamMember(ProTeamMemberEntity(name = "Meriem", roleTitle = "Coiffeuse", phone = "", specialties = ""))
        dao.insertProGalleryPhoto(ProGalleryEntity(captionFr = "c", captionAr = "c", captionEn = "c", tag = "t", drawableKey = "d"))
        dao.insertAdminUser(
            AdminUserEntity(fullName = "A", phone = "", email = "a@example.com", role = "CUSTOMER", wilayaCode = 31, status = "ACTIVE", isVerified = false)
        )
        dao.upsertAdminCategory(AdminCategoryEntity("cat_x", "X", "X", "X"))
        dao.insertAdminAuditLog(AdminAuditLogEntity(actionType = "A", targetLabel = "T", wilayaCode = 31, actorRole = "ADMIN", notes = ""))
        SyncArchitectureManager.enqueueLocalOperation(dao = dao, entityTable = "orders", recordUuid = "O1", operationType = "CREATE", actorRole = "CUSTOMER", payloadSummary = "x", ownerUid = "uid_a")

        val backup = BackupRestoreManager.createFullJsonBackup(context, dao, UserPreferencesState())
        assertTrue(BackupRestoreManager.inspectAndValidateBackup(backup.rawJsonContent) is BackupInspectionResult.Valid)
        assertEquals(9, backup.totalRecordsCount)

        // Wipe the 9 tables, then restore everything from the file.
        dao.clearCartItemsTable(); dao.clearNotificationsTable(); dao.clearProProfileTable()
        dao.clearProTeamTable(); dao.clearProGalleryTable(); dao.clearAdminUsersTable()
        dao.clearAdminCategoriesTable(); dao.clearAdminAuditLogsTable(); dao.clearSyncOutboxTable()

        val res = BackupRestoreManager.restoreFromBackup(
            dao = dao,
            rawJson = backup.rawJsonContent,
            strategy = RestoreStrategy.REPLACE_ALL_CONFIRMED,
            userConfirmedDestructiveReplace = true,
            database = db
        )
        assertTrue(res is RestoreExecutionResult.Success)
        assertEquals("uid_a", dao.getCartItemsNow().single().ownerUid)
        assertEquals("uid_a", dao.getAllNotificationsNow().single().ownerUid)
        assertEquals(1, dao.getAllProProfilesNow().size)
        assertEquals(1, dao.getAllProTeamMembers().first().size)
        assertEquals(1, dao.getAllProGallery().first().size)
        assertEquals(1, dao.getAllAdminUsers().first().size)
        assertEquals(1, dao.getAllAdminCategories().first().size)
        assertEquals(1, dao.getAllAdminAuditLogs().first().size)
        assertEquals("uid_a", dao.getAllSyncOutboxItemsNow().single().ownerUid)

        // A merge of the same file adds no duplicates.
        BackupRestoreManager.restoreFromBackup(
            dao = dao,
            rawJson = backup.rawJsonContent,
            strategy = RestoreStrategy.MERGE_PRESERVE_EXISTING,
            userConfirmedDestructiveReplace = false,
            database = db
        )
        assertEquals(1, dao.getAllNotificationsNow().size)
        assertEquals(1, dao.getAllProTeamMembers().first().size)
        assertEquals(1, dao.getAllSyncOutboxItemsNow().size)
    }

    @Test
    fun schema3BackupsStillPassTheIntegrityCheck() = runBlocking {
        val dao = db.dao()
        dao.upsertAdminCategory(AdminCategoryEntity("cat_x", "X", "X", "X"))
        val backup = BackupRestoreManager.createFullJsonBackup(context, dao, UserPreferencesState())

        // Rebuild the file the way the previous version wrote it: no new sections,
        // checksum over the 12 original keys only.
        val root = org.json.JSONObject(backup.rawJsonContent)
        val data = root.getJSONObject("data")
        listOf("cartItems", "notifications", "proProfile", "proTeam", "proGallery", "adminUsers", "syncOutbox")
            .forEach { data.remove(it) }
        val legacyKeys = listOf(
            "userProfileSafe", "appointments", "favorites", "customProServices", "establishments", "orders",
            "merchantProducts", "suppliers", "transactions", "proClients", "adminCategories", "auditLogs"
        )
        val signed = legacyKeys.joinToString("") { "$it=${data.opt(it)?.toString() ?: ""};" }
        val sha = java.security.MessageDigest.getInstance("SHA-256")
            .digest(signed.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
        root.put("schemaVersion", 3)
        root.put("payloadSha256", sha)

        assertTrue(BackupRestoreManager.inspectAndValidateBackup(root.toString()) is BackupInspectionResult.Valid)

        // Tampering with a new section of a schema-4 file is caught.
        val tampered = backup.rawJsonContent.replace("\"cartItems\": []", "\"cartItems\": [{\"productId\":\"x\",\"quantity\":9}]")
        assertTrue(tampered != backup.rawJsonContent)
        assertTrue(BackupRestoreManager.inspectAndValidateBackup(tampered) is BackupInspectionResult.Invalid)
    }
}
