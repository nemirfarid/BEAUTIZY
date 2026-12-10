package com.example

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AdminCategoryEntity
import com.example.data.AdminUserEntity
import com.example.data.AlgeriaGeoData
import com.example.data.BeautizyCatalog
import com.example.data.BeautizyDatabase
import com.example.data.BeautizyPreferencesRepository
import com.example.data.CartItemEntity
import com.example.data.CustomServiceEntity
import com.example.data.DzUiPreferencesRepository
import com.example.data.FavoriteEntity
import com.example.data.MerchantProductEntity
import com.example.data.ProProfileEntity
import com.example.data.ProTeamMemberEntity
import com.example.data.SupplierEntity
import com.example.ui.factory.DzRenderTier
import com.example.ui.factory.DzThemePreset
import com.example.ui.screens.CartCheckoutScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.strings.AppStrings
import com.example.ui.theme.BeautizyTheme
import com.example.ui.viewmodel.BeautizyScreen
import com.example.ui.viewmodel.BeautizyViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DzPhase5QualityAndReleaseTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun drainMainAndIo(rounds: Int = 15, sleepMs: Long = 35L) {
        repeat(rounds) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(sleepMs)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    private suspend fun waitForSeedComplete(dao: com.example.data.BeautizyDao) {
        var attempts = 0
        while (attempts < 40 && dao.getAllAdminCategories().first().isEmpty()) {
            drainMainAndIo(rounds = 3, sleepMs = 35L)
            attempts++
        }
        drainMainAndIo(rounds = 6, sleepMs = 30L)
    }

    @Test
    fun test01_roomMigrations1To2And2To3PreserveExistingUserDataAndAll18Tables() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val dbName = "beautizy_phase5_migration_v1_to_v3.db"
        context.deleteDatabase(dbName)
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // 1. Create a genuine SQLite Room v1 database with all 6 original v1 tables and seed user rows
        val v1Db = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        v1Db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `appointments` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `ticketCode` TEXT NOT NULL,
                `establishmentId` TEXT NOT NULL,
                `establishmentNameFr` TEXT NOT NULL,
                `establishmentNameAr` TEXT NOT NULL,
                `serviceId` TEXT NOT NULL,
                `serviceNameFr` TEXT NOT NULL,
                `serviceNameAr` TEXT NOT NULL,
                `stylistNameFr` TEXT NOT NULL,
                `stylistNameAr` TEXT NOT NULL,
                `dateLabel` TEXT NOT NULL,
                `timeSlot` TEXT NOT NULL,
                `priceDzd` INTEGER NOT NULL,
                `status` TEXT NOT NULL,
                `customerPhone` TEXT NOT NULL,
                `notes` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        v1Db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `favorites` (
                `itemId` TEXT NOT NULL,
                `itemType` TEXT NOT NULL,
                `addedAt` INTEGER NOT NULL,
                PRIMARY KEY(`itemId`)
            )
            """.trimIndent()
        )
        v1Db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `cart_items` (
                `productId` TEXT NOT NULL,
                `quantity` INTEGER NOT NULL,
                `addedAt` INTEGER NOT NULL,
                PRIMARY KEY(`productId`)
            )
            """.trimIndent()
        )
        v1Db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `custom_pro_services` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `establishmentId` TEXT NOT NULL,
                `nameFr` TEXT NOT NULL,
                `nameAr` TEXT NOT NULL,
                `categoryId` TEXT NOT NULL,
                `durationMinutes` INTEGER NOT NULL,
                `priceDzd` INTEGER NOT NULL,
                `isAvailable` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        v1Db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `establishment_moderation` (
                `establishmentId` TEXT NOT NULL,
                `nameFr` TEXT NOT NULL,
                `nameAr` TEXT NOT NULL,
                `ownerName` TEXT NOT NULL,
                `phone` TEXT NOT NULL,
                `wilayaCode` INTEGER NOT NULL,
                `communeNameFr` TEXT NOT NULL,
                `communeNameAr` TEXT NOT NULL,
                `status` TEXT NOT NULL,
                `submittedAt` TEXT NOT NULL,
                PRIMARY KEY(`establishmentId`)
            )
            """.trimIndent()
        )
        v1Db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `notifications` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `titleFr` TEXT NOT NULL,
                `titleAr` TEXT NOT NULL,
                `messageFr` TEXT NOT NULL,
                `messageAr` TEXT NOT NULL,
                `timeLabelFr` TEXT NOT NULL,
                `timeLabelAr` TEXT NOT NULL,
                `isRead` INTEGER NOT NULL,
                `type` TEXT NOT NULL
            )
            """.trimIndent()
        )

        // Seed real v1 user records
        v1Db.execSQL(
            """
            INSERT INTO `appointments` (`ticketCode`, `establishmentId`, `establishmentNameFr`, `establishmentNameAr`,
                `serviceId`, `serviceNameFr`, `serviceNameAr`, `stylistNameFr`, `stylistNameAr`,
                `dateLabel`, `timeSlot`, `priceDzd`, `status`, `customerPhone`, `notes`, `createdAt`)
            VALUES ('VRO-MIG1', 'est_oran_vero_akid', 'Maison Vero Luxe [DÉMO]', 'ميزون فيرو [تجريبي]',
                'srv_1', 'Balayage Or', 'بالياج ذهبي', 'Yasmine', 'ياسمين',
                'Lun 10 Déc', '15:00', 8500, 'UPCOMING', '+213 558 42 19 80', 'Migration V1->V3', 1700000000)
            """.trimIndent()
        )
        v1Db.execSQL("INSERT INTO `favorites` (`itemId`, `itemType`, `addedAt`) VALUES ('prod_elixir_barbarie', 'PRODUCT', 1700000001)")
        v1Db.execSQL("INSERT INTO `cart_items` (`productId`, `quantity`, `addedAt`) VALUES ('prod_brume_jasmin_blida', 2, 1700000002)")
        v1Db.version = 1
        v1Db.close()

        // 2. Open with Room v3 applying MIGRATION_1_2 and MIGRATION_2_3 (NO destructive fallback!)
        val migratedDb = Room.databaseBuilder(context, BeautizyDatabase::class.java, dbName)
            .addMigrations(*BeautizyDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()

        runBlocking {
            val appts = migratedDb.dao().getAllAppointments().first()
            val favs = migratedDb.dao().getAllFavorites().first()
            val cart = migratedDb.dao().getAllCartItems().first()
            val outbox = migratedDb.dao().getAllSyncOutboxItems().first()

            assertEquals(1, appts.size)
            assertEquals("VRO-MIG1", appts.first().ticketCode)
            assertEquals(1, favs.size)
            assertEquals("prod_elixir_barbarie", favs.first().itemId)
            assertEquals(1, cart.size)
            assertEquals("prod_brume_jasmin_blida", cart.first().productId)
            assertEquals(2, cart.first().quantity)
            assertTrue(outbox.isEmpty()) // v3 sync_outbox table created cleanly

            val cursor = migratedDb.openHelper.readableDatabase.query(
                "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'android_%' AND name NOT LIKE 'room_%'"
            )
            val tables = mutableSetOf<String>()
            while (cursor.moveToNext()) {
                tables.add(cursor.getString(0))
            }
            cursor.close()
            assertEquals(18, tables.size)
            assertTrue(tables.contains("sync_outbox"))
            assertTrue(tables.contains("merchant_products"))
            assertTrue(tables.contains("admin_audit_logs"))
        }

        migratedDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun test02_favoritesCartQuantitiesDeletionAndPreferencesPersistAcrossRestart() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val dbName = "beautizy_phase5_restart_persistence.db"
        context.deleteDatabase(dbName)

        runBlocking {
            // Session 1: Add favorites, cart items, modify qty, delete one item, change language/theme/tier
            val db1 = Room.databaseBuilder(context, BeautizyDatabase::class.java, dbName)
                .allowMainThreadQueries()
                .build()
            db1.dao().insertFavorite(FavoriteEntity(itemId = "prod_edp_ambre_satin", itemType = "PRODUCT"))
            db1.dao().insertFavorite(FavoriteEntity(itemId = "prod_trio_vernis_nude", itemType = "PRODUCT"))
            db1.dao().deleteFavorite("prod_trio_vernis_nude")

            db1.dao().upsertCartItem(CartItemEntity(productId = "prod_edp_ambre_satin", quantity = 1))
            db1.dao().upsertCartItem(CartItemEntity(productId = "prod_rouge_velours_nude", quantity = 2))
            // Modify quantity 1 -> 4
            db1.dao().upsertCartItem(CartItemEntity(productId = "prod_edp_ambre_satin", quantity = 4))
            // Delete item
            db1.dao().deleteCartItem("prod_rouge_velours_nude")
            db1.close()

            val prefsRepo1 = BeautizyPreferencesRepository(context)
            prefsRepo1.setLanguage("ar")
            prefsRepo1.setDarkTheme(false)

            val uiRepo1 = DzUiPreferencesRepository(context)
            uiRepo1.setThemePreset(DzThemePreset.WARM_LUXE)
            uiRepo1.setRenderTier(DzRenderTier.LITE)

            // Session 2 (simulated app restart): reopen Room DB & fresh repository instances
            val db2 = Room.databaseBuilder(context, BeautizyDatabase::class.java, dbName)
                .allowMainThreadQueries()
                .build()
            val reloadedFavs = db2.dao().getAllFavorites().first()
            val reloadedCart = db2.dao().getAllCartItems().first()
            assertEquals(1, reloadedFavs.size)
            assertEquals("prod_edp_ambre_satin", reloadedFavs.first().itemId)
            assertEquals(1, reloadedCart.size)
            assertEquals("prod_edp_ambre_satin", reloadedCart.first().productId)
            assertEquals(4, reloadedCart.first().quantity)
            db2.close()

            val prefsRepo2 = BeautizyPreferencesRepository(context)
            val reloadedPrefs = prefsRepo2.preferencesFlow.first()
            assertEquals("ar", reloadedPrefs.languageCode)
            assertFalse(reloadedPrefs.isDarkTheme)

            val uiRepo2 = DzUiPreferencesRepository(context)
            val reloadedUi = uiRepo2.uiPreferencesFlow.first()
            assertEquals(DzThemePreset.WARM_LUXE, reloadedUi.themePreset)
            assertEquals(DzRenderTier.LITE, reloadedUi.renderTier)
            assertFalse(reloadedUi.isAutoDetectedTier)

            // Restore defaults cleanly for subsequent tests
            prefsRepo2.setLanguage("fr")
            prefsRepo2.setDarkTheme(true)
            uiRepo2.setThemePreset(DzThemePreset.BEAUTY_LUXURY)
            uiRepo2.resetRenderTierToAuto()
        }
        context.deleteDatabase(dbName)
    }

    @Test
    fun test03_customerRoleCannotNavigateOrExecuteAllPrivilegedMutations() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefsRepo = BeautizyPreferencesRepository(app)
        val db = BeautizyDatabase.getInstance(app)
        val dao = db.dao()

        // Lock local profile strictly to CUSTOMER role (no Pro/Merchant/Admin authorization)
        prefsRepo.setAuthorizedRolesCsv("CUSTOMER")
        prefsRepo.setActiveRole("CUSTOMER")
        prefsRepo.setOfflineDemoMode(true) // Demo fixtures are now explicitly opt-in.

        val vm = BeautizyViewModel(app)
        waitForSeedComplete(dao) // Let init seed (up to adminCategories) + preferencesFlow collect settle

        // 1. Navigation guard: CUSTOMER cannot enter any privileged screen via navigateTo or setActiveRole
        vm.navigateTo(BeautizyScreen.PRO_DASHBOARD)
        assertEquals(BeautizyScreen.HOME, vm.currentScreen.value)
        assertNotNull(vm.snackbarMessage.value)

        vm.clearFeedback()
        vm.navigateTo(BeautizyScreen.MERCHANT_DASHBOARD)
        assertEquals(BeautizyScreen.HOME, vm.currentScreen.value)
        assertNotNull(vm.snackbarMessage.value)

        vm.clearFeedback()
        vm.navigateTo(BeautizyScreen.ADMIN_MODERATION)
        assertEquals(BeautizyScreen.HOME, vm.currentScreen.value)
        assertNotNull(vm.snackbarMessage.value)

        vm.setActiveRole("PROFESSIONAL")
        drainMainAndIo(rounds = 8, sleepMs = 25L)
        assertEquals(BeautizyScreen.HOME, vm.currentScreen.value)
        vm.setActiveRole("MERCHANT")
        drainMainAndIo(rounds = 8, sleepMs = 25L)
        assertEquals(BeautizyScreen.HOME, vm.currentScreen.value)
        vm.setActiveRole("ADMIN")
        drainMainAndIo(rounds = 8, sleepMs = 25L)
        assertEquals(BeautizyScreen.HOME, vm.currentScreen.value)
        vm.setActiveRole("SUPER_ROOT_HACK")
        drainMainAndIo(rounds = 8, sleepMs = 25L)
        assertEquals(BeautizyScreen.HOME, vm.currentScreen.value)

        // Capture exact Room baselines BEFORE attempting all privileged mutations as CUSTOMER
        val baseServices = dao.getCustomProServices().first()
        val baseTeam = dao.getAllProTeamMembers().first()
        val baseGallery = dao.getAllProGallery().first()
        val baseClients = dao.getAllProClients().first()
        val baseModeration = dao.getAllModerationEstablishments().first()
        val baseProProfile = dao.getProProfile().first()
        val baseAppointments = dao.getAllAppointments().first()
        val baseProducts = dao.getAllMerchantProducts().first()
        val baseOrders = dao.getAllOrders().first()
        val baseSuppliers = dao.getAllSuppliers().first()
        val baseTransactions = dao.getAllMerchantTransactions().first()
        val baseAdminUsers = dao.getAllAdminUsers().first()
        val baseAdminCats = dao.getAllAdminCategories().first()
        val baseAuditLogs = dao.getAllAdminAuditLogs().first()

        val sampleService = CustomServiceEntity(
            id = 999,
            establishmentId = "est_oran_vero_akid",
            nameFr = "Test",
            nameAr = "تجربة",
            categoryId = "cat_coiffure",
            durationMinutes = 30,
            priceDzd = 2000
        )
        val sampleTeam = baseTeam.firstOrNull() ?: ProTeamMemberEntity(id = 1, name = "X", roleTitle = "Y", phone = "+213 5", specialties = "Z")
        val sampleProd = baseProducts.first()
        val sampleSupplier = baseSuppliers.first()
        val sampleAdminUser = baseAdminUsers.first()
        val sampleAdminCat = baseAdminCats.first()
        val sampleAppt = baseAppointments.first()
        val sampleMod = baseModeration.first()
        val wilaya = AlgeriaGeoData.getWilayaByCode(31)
        val commune = AlgeriaGeoData.getCommunesForWilaya(31).first()

        // 2. Attempt ALL 26 privileged Pro / Merchant / Admin mutations as CUSTOMER
        // Pro mutations (13)
        vm.addCustomProService("Pirate Service", "خدمة", 5000, 45)
        vm.toggleCustomProServiceAvailability(sampleService)
        vm.updateCustomProServicePrice(sampleService, 9999)
        vm.deleteCustomProService(sampleService.id)
        vm.saveProProfile(
            (baseProProfile ?: ProProfileEntity(
                id = "est_oran_vero_akid", nameFr = "A", nameAr = "A", nameEn = "A",
                ownerName = "A", phone = "+213 5", address = "A", wilayaCode = 31,
                communeName = "Oran", openingHours = "09:00", workingDaysCsv = "Sam"
            )).copy(nameFr = "HACKED_SALON")
        )
        vm.addProTeamMember("Intruder", "Hacker", "+213 500 00 00 00", "None")
        vm.toggleProTeamAvailability(sampleTeam)
        vm.deleteProTeamMember(sampleTeam.id)
        vm.addProGalleryPhoto("Intruder Photo", "صورة", "Tag", "elixir")
        if (baseGallery.isNotEmpty()) vm.deleteProGalleryPhoto(baseGallery.first().id)
        vm.addProClient("Intruder Client", "+213 500 00 00 01", "Notes")
        if (baseClients.isNotEmpty()) vm.logProClientVisit(baseClients.first().id, 5000)
        vm.registerNewProEstablishment("Fake Salon", "صالون", "Owner", "+213 5", wilaya, commune)
        vm.completeAppointment(sampleAppt.id)

        // Merchant mutations (8)
        vm.recordPosSale(mapOf(sampleProd.productId to 1), "Hacker", "+213 5", 0)
        vm.addMerchantProduct("Fake Prod", "منتج", "Brand", "Sup", 100, 500, 10)
        vm.adjustProductStock(sampleProd, -5)
        vm.updateMerchantProductPrice(sampleProd.productId, 100)
        vm.updateOrderStatus(1, "CANCELLED")
        vm.addSupplier("Fake Sup", "+213 5", 31, "None", 1000)
        vm.paySupplier(sampleSupplier, 1000)
        vm.addMerchantFinancialTransaction("REVENUE", "Fake", "Fake", 99999)
        vm.exportMerchantReport("CSV")

        // Admin mutations (5)
        vm.updateEstablishmentModeration(sampleMod.establishmentId, sampleMod.nameFr, 31, "SUSPENDED", "Motif non autorisé")
        vm.adminToggleUserStatus(sampleAdminUser, "Test de refus de sécurité")
        vm.adminToggleUserVerified(sampleAdminUser, "Test de refus de sécurité")
        vm.adminAddCategory("Catégorie Pirate", "فئة", "Pirate Cat")
        vm.adminToggleCategory(sampleAdminCat)

        drainMainAndIo(rounds = 18, sleepMs = 35L) // Let all launched coroutines finish their denial path

        // Assert ZERO state mutations occurred in Room and ZERO report exported
        assertEquals(baseServices.size, dao.getCustomProServices().first().size)
        assertEquals(baseTeam.size, dao.getAllProTeamMembers().first().size)
        assertEquals(baseTeam.firstOrNull()?.isAvailable, dao.getAllProTeamMembers().first().firstOrNull()?.isAvailable)
        assertEquals(baseGallery.size, dao.getAllProGallery().first().size)
        assertEquals(baseClients.size, dao.getAllProClients().first().size)
        assertEquals(baseClients.firstOrNull()?.visitsCount, dao.getAllProClients().first().firstOrNull()?.visitsCount)
        assertEquals(baseModeration.size, dao.getAllModerationEstablishments().first().size)
        assertEquals(sampleMod.status, dao.getAllModerationEstablishments().first().first { it.establishmentId == sampleMod.establishmentId }.status)
        assertEquals(baseProProfile?.nameFr, dao.getProProfile().first()?.nameFr)
        assertEquals(sampleAppt.status, dao.getAllAppointments().first().first { it.id == sampleAppt.id }.status)
        assertEquals(baseProducts.size, dao.getAllMerchantProducts().first().size)
        assertEquals(sampleProd.stockQuantity, dao.getAllMerchantProducts().first().first { it.productId == sampleProd.productId }.stockQuantity)
        assertEquals(sampleProd.salePriceDzd, dao.getAllMerchantProducts().first().first { it.productId == sampleProd.productId }.salePriceDzd)
        assertEquals(baseOrders.size, dao.getAllOrders().first().size)
        assertEquals(baseSuppliers.size, dao.getAllSuppliers().first().size)
        assertEquals(sampleSupplier.balanceDzd, dao.getAllSuppliers().first().first { it.id == sampleSupplier.id }.balanceDzd)
        assertEquals(baseTransactions.size, dao.getAllMerchantTransactions().first().size)
        assertNull(vm.lastExportedReport.value)
        assertEquals(sampleAdminUser.status, dao.getAllAdminUsers().first().first { it.id == sampleAdminUser.id }.status)
        assertEquals(sampleAdminUser.isVerified, dao.getAllAdminUsers().first().first { it.id == sampleAdminUser.id }.isVerified)
        assertEquals(baseAdminCats.size, dao.getAllAdminCategories().first().size)
        assertEquals(sampleAdminCat.isActive, dao.getAllAdminCategories().first().first { it.id == sampleAdminCat.id }.isActive)
        assertEquals(baseAuditLogs.size, dao.getAllAdminAuditLogs().first().size)

        // Restore full demo roles cleanly
        prefsRepo.setAuthorizedRolesCsv("CUSTOMER,PROFESSIONAL,MERCHANT,ADMIN")
        prefsRepo.setActiveRole("CUSTOMER")
    }

    @Test
    fun test04_authorizedRolesSucceedInOwnWorkspaceAndBlockCrossRoleActions() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefsRepo = BeautizyPreferencesRepository(app)
        val dao = BeautizyDatabase.getInstance(app).dao()

        prefsRepo.setAuthorizedRolesCsv("CUSTOMER,PROFESSIONAL,MERCHANT,ADMIN")
        prefsRepo.setActiveRole("CUSTOMER")
        prefsRepo.setOfflineDemoMode(true) // This test exercises seeded demo workspaces.

        val vm = BeautizyViewModel(app)
        waitForSeedComplete(dao)

        // Even with authorizedRolesCsv containing ADMIN, direct navigateTo(ADMIN_MODERATION) while activeRole=CUSTOMER is DENIED
        vm.navigateTo(BeautizyScreen.ADMIN_MODERATION)
        assertEquals(BeautizyScreen.HOME, vm.currentScreen.value)

        // 1. Authorized PROFESSIONAL switches via setActiveRole -> succeeds for Pro action, DENIED for Merchant & Admin
        vm.setActiveRole("PROFESSIONAL")
        drainMainAndIo(rounds = 12, sleepMs = 30L)
        assertEquals(BeautizyScreen.PRO_DASHBOARD, vm.currentScreen.value)

        val servicesBefore = dao.getCustomProServices().first().size
        val productsBefore = dao.getAllMerchantProducts().first().size
        val catsBefore = dao.getAllAdminCategories().first().size

        vm.addCustomProService("Soin Or Phase 5 [DÉMO]", "عناية ذهبية", 4200, 45)
        vm.addMerchantProduct("Blocked From Pro", "ممنوع", "X", "Y", 100, 300, 5)
        vm.adminAddCategory("Blocked From Pro", "ممنوع", "Blocked")
        drainMainAndIo(rounds = 15, sleepMs = 30L)

        assertEquals(servicesBefore + 1, dao.getCustomProServices().first().size)
        assertEquals(productsBefore, dao.getAllMerchantProducts().first().size)
        assertEquals(catsBefore, dao.getAllAdminCategories().first().size)

        // 2. Authorized MERCHANT switches via setActiveRole -> succeeds for Merchant action, DENIED for Admin
        vm.setActiveRole("MERCHANT")
        drainMainAndIo(rounds = 12, sleepMs = 30L)
        assertEquals(BeautizyScreen.MERCHANT_DASHBOARD, vm.currentScreen.value)

        vm.addMerchantProduct("Huile Satin Phase 5 [DÉMO]", "زيت ساتان", "Beautizy", "Oran", 1200, 2400, 8)
        vm.adminAddCategory("Blocked From Merchant", "ممنوع", "Blocked")
        drainMainAndIo(rounds = 15, sleepMs = 30L)

        assertEquals(productsBefore + 1, dao.getAllMerchantProducts().first().size)
        assertEquals(catsBefore, dao.getAllAdminCategories().first().size)

        // 3. Authorized ADMIN switches via setActiveRole -> succeeds for Admin action, rejects <4 char moderation reason
        vm.setActiveRole("ADMIN")
        drainMainAndIo(rounds = 12, sleepMs = 30L)
        assertEquals(BeautizyScreen.ADMIN_MODERATION, vm.currentScreen.value)

        val modTarget = dao.getAllModerationEstablishments().first().first()
        val auditBefore = dao.getAllAdminAuditLogs().first().size
        // Too-short reason (< 4 chars) MUST be denied
        vm.updateEstablishmentModeration(modTarget.establishmentId, modTarget.nameFr, 31, "SUSPENDED", "OK")
        drainMainAndIo(rounds = 12, sleepMs = 30L)
        assertEquals(auditBefore, dao.getAllAdminAuditLogs().first().size)

        // Valid admin category addition MUST succeed and log audit trail
        vm.adminAddCategory("Rituel Luxe Phase 5", "طقوس فاخرة", "Luxury Ritual P5")
        drainMainAndIo(rounds = 15, sleepMs = 30L)
        assertEquals(catsBefore + 1, dao.getAllAdminCategories().first().size)
        assertEquals(auditBefore + 1, dao.getAllAdminAuditLogs().first().size)

        // Restore CUSTOMER role cleanly
        vm.setActiveRole("CUSTOMER")
        drainMainAndIo(rounds = 10, sleepMs = 25L)
    }

    @Test
    fun test05_trilingualFrArEnRtlLtrTalkBackDescriptionsAndIndicativeDeliveryNotice() {
        var activeLang by mutableStateOf("fr")
        var observedDir: LayoutDirection? = null
        val sampleProd = BeautizyCatalog.marketplaceProducts.first { it.id == "prod_elixir_barbarie" }

        composeTestRule.setContent {
            val strings = AppStrings.forLang(activeLang)
            BeautizyTheme(
                darkTheme = false,
                isArabic = activeLang == "ar",
                themePreset = DzThemePreset.BEAUTY_LUXURY,
                renderTier = DzRenderTier.BALANCED
            ) {
                observedDir = LocalLayoutDirection.current
                CartCheckoutScreen(
                    cartItems = listOf(CartItemEntity(productId = sampleProd.id, quantity = 2)),
                    merchantProducts = emptyList(),
                    orders = emptyList(),
                    selectedWilayaCode = 31,
                    selectedCommuneName = "Oran",
                    strings = strings,
                    onUpdateQuantity = { _, _ -> },
                    onPlaceOrder = { _, _, _, _, _, _, _ -> }
                )
            }
        }

        // French (LTR): TalkBack quantity descriptions + indicative [DÉMO] delivery notice
        assertEquals(LayoutDirection.Ltr, observedDir)
        composeTestRule.onNodeWithContentDescription("Diminuer la quantité").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Augmenter la quantité").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cart_checkout_list")
            .performScrollToNode(hasTestTag("cart_delivery_estimate_notice"))
        composeTestRule.onNodeWithTag("cart_delivery_estimate_notice")
            .assertTextContains("Estimation indicative [DÉMO] — tarif non confirmé")

        // Arabic (RTL): TalkBack quantity descriptions + indicative [تجريبي] delivery notice
        activeLang = "ar"
        composeTestRule.waitForIdle()
        assertEquals(LayoutDirection.Rtl, observedDir)
        composeTestRule.onNodeWithTag("cart_checkout_list")
            .performScrollToNode(hasTestTag("cart_plus_${sampleProd.id}"))
        composeTestRule.onNodeWithContentDescription("تقليل الكمية").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("زيادة الكمية").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cart_checkout_list")
            .performScrollToNode(hasTestTag("cart_delivery_estimate_notice"))
        composeTestRule.onNodeWithTag("cart_delivery_estimate_notice")
            .assertTextContains("تقدير استرشادي [تجريبي] — تعريفة غير مؤكدة")

        // English (LTR): TalkBack quantity descriptions + indicative [DEMO] delivery notice
        activeLang = "en"
        composeTestRule.waitForIdle()
        assertEquals(LayoutDirection.Ltr, observedDir)
        composeTestRule.onNodeWithTag("cart_checkout_list")
            .performScrollToNode(hasTestTag("cart_plus_${sampleProd.id}"))
        composeTestRule.onNodeWithContentDescription("Decrease quantity").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Increase quantity").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cart_checkout_list")
            .performScrollToNode(hasTestTag("cart_delivery_estimate_notice"))
        composeTestRule.onNodeWithTag("cart_delivery_estimate_notice")
            .assertTextContains("Indicative estimate [DEMO] — unconfirmed rate")
    }
}
