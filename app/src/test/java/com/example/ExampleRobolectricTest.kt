package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.data.AdminAuditLogEntity
import com.example.data.AdminUserEntity
import com.example.data.AlgeriaGeoData
import com.example.data.AlgerianValidation
import com.example.data.AppointmentEntity
import com.example.data.BackupInspectionResult
import com.example.data.BackupRestoreManager
import com.example.data.BeautizyDatabase
import com.example.data.BeautizyPreferencesRepository
import com.example.data.CommuneVerificationState
import com.example.data.CommuneInfo
import com.example.data.CommuneCodeOnsMigration
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.data.ConflictResolutionOutcome
import com.example.data.CustomServiceEntity
import com.example.data.EstablishmentModerationEntity
import com.example.data.FavoriteEntity
import com.example.data.MerchantProductEntity
import com.example.data.MerchantTransactionEntity
import com.example.data.OfflineLocalSyncGateway
import com.example.data.OranLaunchManager
import com.example.data.OrderEntity
import com.example.data.ProClientEntity
import com.example.data.ProProfileEntity
import com.example.data.ProtectedPermission
import com.example.data.ReportExportManager
import com.example.data.RestoreExecutionResult
import com.example.data.RestoreStrategy
import com.example.data.RoleSecurityManager
import com.example.data.RoomTechnicalAuditor
import com.example.data.SecurityCheckResult
import com.example.data.SyncArchitectureManager
import com.example.data.SyncRecordStatus
import com.example.data.TerritorialImportIssueType
import com.example.data.TerritorialRegistryImporter
import com.example.data.UserPreferencesState
import com.example.ui.strings.AppStrings
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @After
    fun tearDown() {
        AlgeriaGeoData.clearImportedOverlay()
    }

    @Test
    fun verifyPhaseP1Algeria58Wilayas584VerifiedCommunesAndControlledImportSystem() {
        AlgeriaGeoData.clearImportedOverlay()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        // Release: "BEAUTIZY DZ"; debug test build: "BEAUTIZY Test DZ".
        assertEquals(true, appName in setOf("BEAUTIZY DZ", "BEAUTIZY Test DZ"))

        // 1. Verify all 58 Algerian Wilayas and 1,541 official APC communes
        assertEquals(58, AlgeriaGeoData.allWilayas.size)
        assertEquals(1541, AlgeriaGeoData.totalOfficialCommunesCount)

        // 2. Run territorial integrity audit: all 1,541 communes embedded from the ONS
        // Code géographique national (juin 2021), 58/58 wilayas complete, none missing
        val audit = AlgeriaGeoData.auditTerritorialIntegrity()
        assertEquals(58, audit.totalWilayas)
        assertEquals(58, audit.verifiedWilayas)
        assertEquals(58, audit.completeWilayasCount)
        assertEquals(0, audit.incompleteWilayasCount)
        assertEquals(1541, audit.totalOfficialApcSlots)
        assertEquals(1541, audit.verifiedOfficialCommunesCount)
        assertEquals(0, audit.missingOfficialNamesCount)
        assertEquals(26, audit.oranVerifiedCommunes)
        assertEquals(0, audit.duplicateCodesDetected)
        assertEquals(0, audit.invalidAttachmentsDetected)

        // Every wilaya lists exactly its official number of communes, with no placeholder
        val completeWilayas = AlgeriaGeoData.getCompleteWilayas()
        val incompleteWilayas = AlgeriaGeoData.getIncompleteWilayasSummary()
        assertEquals(58, completeWilayas.size)
        assertEquals(0, incompleteWilayas.size)
        for (w in AlgeriaGeoData.allWilayas) {
            val all = AlgeriaGeoData.getCommunesForWilaya(w.code, verifiedOnly = false)
            assertEquals(w.totalOfficialCommunes, all.size)
            assertTrue(all.all { it.verificationState == CommuneVerificationState.VERIFIED_OFFICIAL })
            assertTrue(all.all { it.code.take(2).toInt() == w.code })
            assertTrue(all.all { it.nameFr.isNotBlank() && it.nameAr.isNotBlank() })
        }
        assertEquals(1541, AlgeriaGeoData.allWilayas.sumOf { AlgeriaGeoData.getCommunesForWilaya(it.code).size })
        assertEquals(1541, AlgeriaGeoData.allWilayas.flatMap { it.featuredCommunes }.map { it.code }.toSet().size)

        // Verify Wilaya 31 (Oran) is launch priority with all 26/26 official verified communes
        val oranWilaya = AlgeriaGeoData.getWilayaByCode(31)
        assertTrue(oranWilaya.isLaunchPriority)
        val oranVerified = AlgeriaGeoData.getCommunesForWilaya(31, verifiedOnly = true)
        assertEquals(26, oranVerified.size)
        assertTrue(oranVerified.all { it.isVerifiedOfficial })

        // Spot checks against the ONS list (counts and codes with historical gaps)
        assertEquals(57, AlgeriaGeoData.getCommunesForWilaya(16, verifiedOnly = true).size)
        assertEquals(25, AlgeriaGeoData.getCommunesForWilaya(9, verifiedOnly = true).size)
        assertEquals(61, AlgeriaGeoData.getCommunesForWilaya(5, verifiedOnly = true).size)
        assertEquals(67, AlgeriaGeoData.getCommunesForWilaya(15, verifiedOnly = true).size)
        assertEquals(8, AlgeriaGeoData.getCommunesForWilaya(30, verifiedOnly = true).size)
        assertEquals(13, AlgeriaGeoData.getCommunesForWilaya(55, verifiedOnly = true).size)
        assertEquals(3, AlgeriaGeoData.getCommunesForWilaya(58, verifiedOnly = true).size)
        assertEquals("Hydra", AlgeriaGeoData.getCommunesForWilaya(16).first { it.code == "1628" }.nameFr)
        assertTrue(AlgeriaGeoData.isValidOfficialApcSlot("3021", 30))
        assertFalse(AlgeriaGeoData.isValidOfficialApcSlot("3006", 30))
        assertFalse(AlgeriaGeoData.isValidOfficialApcSlot("0299", 2))

        // 3. Controlled import (TerritorialRegistryImporter): with the full list embedded,
        // an import can never overwrite or add a commune; invalid rows are still rejected.
        val baselineName0203 = AlgeriaGeoData.getCommunesForWilaya(2).first { it.code == "0203" }.nameFr
        val invalidCsv = """
            code,wilayaCode,nameFr,nameAr,postalCode
            0203,02,Nom Ecrasement,اسم,02220
            0203,02,Doublon,اسم,02220
            0299,02,Code Hors Plafond,بلدية غير موجودة,02990
            0399,02,Mauvaise Wilaya,ولاية خاطئة,03990
            3101,31,Oran Ecrasement Tentative,وهران,31000
        """.trimIndent()
        val invalidPreview = TerritorialRegistryImporter.previewCsvImport(invalidCsv)
        assertFalse(invalidPreview.canCommit)
        assertEquals(0, invalidPreview.validNewCommunes.size)
        assertEquals(2, invalidPreview.preservedExistingCount) // 0203 and 3101 preserved
        assertEquals(1, invalidPreview.duplicateInBatchCount) // 2nd 0203
        assertEquals(1, invalidPreview.invalidApcCodeCount) // 0299 not in the ONS list
        assertEquals(1, invalidPreview.wilayaMismatchCount) // 0399 attached to wilaya 02 (and absent from the list)
        assertTrue(invalidPreview.fatalErrorsCount >= 3)

        val rejectedCommit = TerritorialRegistryImporter.commitApprovedImport(invalidPreview, rejectOnAnyError = true)
        assertFalse(rejectedCommit.success)
        assertEquals(0, rejectedCommit.importedCount)
        assertEquals(1541, AlgeriaGeoData.auditTerritorialIntegrity().verifiedOfficialCommunesCount)
        assertEquals(baselineName0203, AlgeriaGeoData.getCommunesForWilaya(2).first { it.code == "0203" }.nameFr)

        val validJson = """
            {
              "communes": [
                {"code": "0205", "wilayaCode": 2, "nameFr": "Tadjena", "nameAr": "تاجنة", "postalCode": "02215"},
                {"code": "3101", "wilayaCode": 31, "nameFr": "Oran", "nameAr": "وهران", "postalCode": "31000"}
              ]
            }
        """.trimIndent()
        val jsonPreview = TerritorialRegistryImporter.previewJsonImport(validJson)
        assertFalse(jsonPreview.canCommit)
        assertEquals(0, jsonPreview.validNewCommunes.size)
        assertEquals(2, jsonPreview.preservedExistingCount)
        assertEquals(0, AlgeriaGeoData.applyControlledImportedCommunes(
            listOf(CommuneInfo("0205", 2, "Ecrasement", "اسم", postalCode = ""))
        ))

        AlgeriaGeoData.clearImportedOverlay()
        assertEquals(1541, AlgeriaGeoData.auditTerritorialIntegrity().verifiedOfficialCommunesCount)
    }

    @Test
    fun savedCommuneCodesFromBeforeOnsListAreConvertedOnce() {
        runBlocking {
            val wilayaKey = intPreferencesKey("selected_wilaya_code")
            val communeKey = stringPreferencesKey("selected_commune_code")

            // Old Boukadir code 0211 is 0212 in the ONS list (0211 is now another commune)
            val chlef = CommuneCodeOnsMigration.convert(mutablePreferencesOf(wilayaKey to 2, communeKey to "0211"))
            assertEquals("0212", chlef[communeKey])
            assertEquals(2, chlef[wilayaKey])
            assertEquals("Boukadir", AlgeriaGeoData.getCommunesForWilaya(2).first { it.code == "0212" }.nameFr)
            assertEquals(CommuneCodeOnsMigration.ONS_2021_SCHEME, chlef[CommuneCodeOnsMigration.KEY_SCHEME])
            assertFalse(CommuneCodeOnsMigration.shouldMigrate(chlef))

            // Old Ouargla code 3009 (Taibet) now belongs to Touggourt (55): commune and wilaya both move
            val taibet = CommuneCodeOnsMigration.convert(mutablePreferencesOf(wilayaKey to 30, communeKey to "3009"))
            assertEquals("5508", taibet[communeKey])
            assertEquals(55, taibet[wilayaKey])

            // Codes that did not change are kept as they are
            val oran = CommuneCodeOnsMigration.convert(mutablePreferencesOf(wilayaKey to 31, communeKey to "3101"))
            assertEquals("3101", oran[communeKey])
            assertEquals(31, oran[wilayaKey])

            // Data never migrated needs the conversion; empty data only gets the marker
            assertTrue(CommuneCodeOnsMigration.shouldMigrate(mutablePreferencesOf(communeKey to "0211")))
            val fresh = CommuneCodeOnsMigration.convert(mutablePreferencesOf())
            assertNull(fresh[communeKey])
            assertEquals(CommuneCodeOnsMigration.ONS_2021_SCHEME, fresh[CommuneCodeOnsMigration.KEY_SCHEME])

            // Every old code points to a commune that exists in the ONS list, with its wilaya prefix
            val allCodes = AlgeriaGeoData.allWilayas.flatMap { it.featuredCommunes }.map { it.code }.toSet()
            assertTrue(AlgeriaGeoData.legacyCommuneCodeToOns.values.all { it in allCodes })
        }
    }

    @Test
    fun verifyPhaseP2Room18TablesAuditAndRealSqliteMigrationV1ToV2ToV3() {
        runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val migDbFile = File(context.cacheDir, "beautizy_migration_v1_v2_v3_test.db")
        if (migDbFile.exists()) migDbFile.delete()

        // 1. Create a real physical v1 SQLite database with the 6 original v1 tables and populate real user data
        val rawSqlite = SQLiteDatabase.openOrCreateDatabase(migDbFile, null)
        rawSqlite.version = 1
        rawSqlite.execSQL(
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
        rawSqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `favorites` (
                `itemId` TEXT NOT NULL PRIMARY KEY,
                `itemType` TEXT NOT NULL,
                `addedAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawSqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `cart_items` (
                `productId` TEXT NOT NULL PRIMARY KEY,
                `quantity` INTEGER NOT NULL,
                `addedAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawSqlite.execSQL(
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
        rawSqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `establishment_moderation` (
                `establishmentId` TEXT NOT NULL PRIMARY KEY,
                `nameFr` TEXT NOT NULL,
                `nameAr` TEXT NOT NULL,
                `ownerName` TEXT NOT NULL,
                `phone` TEXT NOT NULL,
                `wilayaCode` INTEGER NOT NULL,
                `communeNameFr` TEXT NOT NULL,
                `communeNameAr` TEXT NOT NULL,
                `status` TEXT NOT NULL,
                `submittedAt` TEXT NOT NULL
            )
            """.trimIndent()
        )
        rawSqlite.execSQL(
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

        // Insert v1 user records that MUST survive MIGRATION_1_2 and MIGRATION_2_3
        rawSqlite.execSQL(
            """
            INSERT INTO `appointments` (`ticketCode`, `establishmentId`, `establishmentNameFr`, `establishmentNameAr`,
                `serviceId`, `serviceNameFr`, `serviceNameAr`, `stylistNameFr`, `stylistNameAr`, `dateLabel`, `timeSlot`,
                `priceDzd`, `status`, `customerPhone`, `notes`, `createdAt`)
            VALUES ('VRO-V1-SURVIVE', 'est_oran_vero_akid', 'Maison Vero Oran', 'دار فيرو وهران',
                'srv_1', 'Coupe & Brushing', 'قص وتصفيف', 'Kenza', 'كنزة', '2026-12-05', '14:00',
                4500, 'UPCOMING', '+213 558 42 19 80', 'Créé en v1', 1700000000000)
            """.trimIndent()
        )
        rawSqlite.execSQL(
            "INSERT INTO `favorites` (`itemId`, `itemType`, `addedAt`) VALUES ('est_oran_vero_akid', 'ESTABLISHMENT', 1700000000000)"
        )
        rawSqlite.close()

        // 2. Open with Room v3 applying MIGRATION_1_2 and MIGRATION_2_3
        val migratedRoomDb = Room.databaseBuilder(
            context,
            BeautizyDatabase::class.java,
            migDbFile.absolutePath
        )
            .addMigrations(BeautizyDatabase.MIGRATION_1_2, BeautizyDatabase.MIGRATION_2_3, BeautizyDatabase.MIGRATION_3_4)
            .allowMainThreadQueries()
            .build()

        val migratedDao = migratedRoomDb.dao()
        val survivedAppointments = migratedDao.getAllAppointments().first()
        val survivedFavorites = migratedDao.getAllFavorites().first()
        assertEquals(1, survivedAppointments.size)
        assertEquals("VRO-V1-SURVIVE", survivedAppointments.first().ticketCode)
        assertEquals(1, survivedFavorites.size)
        assertEquals("est_oran_vero_akid", survivedFavorites.first().itemId)

        // 3. Run full 18-table technical audit via RoomTechnicalAuditor
        val auditReport = RoomTechnicalAuditor.runFullTechnicalAudit(
            sqliteDb = migratedRoomDb.openHelper.writableDatabase,
            dao = migratedDao
        )
        assertEquals(4, auditReport.schemaVersion)
        assertEquals(18, auditReport.expectedTablesCount)
        assertEquals(18, auditReport.verifiedSqliteTablesCount)
        assertTrue(auditReport.all18TablesPresent)
        assertTrue(auditReport.consistency.isConsistent)

        migratedRoomDb.close()
        migDbFile.delete()
        }
    }

    @Test
    fun verifyPhaseP3FourRolesSecurityAndCustomerProMerchantAdminIsolation() {
        runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = BeautizyDatabase.getInstance(context)
        val dao = db.dao()

        // 1. Espace Client: cannot escalate to ADMIN/PRO/MERCHANT and cannot view/modify another customer's orders or appointments
        val customerA = UserPreferencesState(
            activeRole = "CUSTOMER",
            userPhone = "+213 558 42 19 80",
            authorizedRolesCsv = "CUSTOMER"
        )
        assertTrue(RoleSecurityManager.canTransitionToRole(customerA, "ADMIN") is SecurityCheckResult.Denied)
        assertTrue(RoleSecurityManager.canTransitionToRole(customerA, "PROFESSIONAL") is SecurityCheckResult.Denied)
        assertTrue(RoleSecurityManager.canTransitionToRole(customerA, "MERCHANT") is SecurityCheckResult.Denied)

        assertTrue(
            RoleSecurityManager.checkCustomerAppointmentOwnership(customerA, "+213 558 42 19 80")
                is SecurityCheckResult.Allowed
        )
        assertTrue(
            RoleSecurityManager.checkCustomerAppointmentOwnership(customerA, "+213 661 99 88 77")
                is SecurityCheckResult.Denied
        )
        assertTrue(
            RoleSecurityManager.checkCustomerOrderOwnership(customerA, "+213 558 42 19 80")
                is SecurityCheckResult.Allowed
        )
        assertTrue(
            RoleSecurityManager.checkCustomerOrderOwnership(customerA, "+213 770 11 22 33")
                is SecurityCheckResult.Denied
        )

        // 2. Espace Professionnel: can modify own establishment & private CRM, blocked from another Pro's establishment & private data
        val proPrefs = UserPreferencesState(
            activeRole = "PROFESSIONAL",
            ownedEstablishmentId = "est_oran_vero_akid",
            authorizedRolesCsv = "CUSTOMER,PROFESSIONAL"
        )
        assertTrue(
            RoleSecurityManager.checkProEstablishmentOwnership(
                proPrefs,
                "est_oran_vero_akid",
                ProtectedPermission.PRO_EDIT_OWN_ESTABLISHMENT
            ) is SecurityCheckResult.Allowed
        )
        assertTrue(
            RoleSecurityManager.checkProEstablishmentOwnership(
                proPrefs,
                "est_other_pro_salon",
                ProtectedPermission.PRO_EDIT_OWN_ESTABLISHMENT
            ) is SecurityCheckResult.Denied
        )
        assertTrue(
            RoleSecurityManager.checkProPrivateDataAccess(proPrefs, "est_other_pro_salon")
                is SecurityCheckResult.Denied
        )

        // 3. Espace Commerçant: can modify own stock/sales/finances, blocked from another shop's stock/sales/finances
        val merchantPrefs = UserPreferencesState(
            activeRole = "MERCHANT",
            ownedMerchantShopId = "shop_vero_botanica_dz",
            authorizedRolesCsv = "CUSTOMER,MERCHANT"
        )
        assertTrue(
            RoleSecurityManager.checkMerchantShopOwnership(
                merchantPrefs,
                "shop_vero_botanica_dz",
                ProtectedPermission.MERCHANT_MANAGE_OWN_STOCK_AND_PRICES
            ) is SecurityCheckResult.Allowed
        )
        assertTrue(
            RoleSecurityManager.checkMerchantShopOwnership(
                merchantPrefs,
                "shop_other_competitor",
                ProtectedPermission.MERCHANT_MANAGE_OWN_STOCK_AND_PRICES
            ) is SecurityCheckResult.Denied
        )
        assertTrue(
            RoleSecurityManager.checkMerchantFinanceAccess(merchantPrefs, "shop_other_competitor")
                is SecurityCheckResult.Denied
        )

        // 4. Espace Administration: mandatory decision reason (>= 4 chars) & immutable audit log in Room
        val adminPrefs = UserPreferencesState(
            activeRole = "ADMIN",
            authorizedRolesCsv = "CUSTOMER,ADMIN"
        )
        assertTrue(
            RoleSecurityManager.checkAdminModerationAction(
                adminPrefs,
                ProtectedPermission.ADMIN_MODERATE_ESTABLISHMENT,
                "  "
            ) is SecurityCheckResult.Denied
        )
        val validAdminDecision = RoleSecurityManager.checkAdminModerationAction(
            adminPrefs,
            ProtectedPermission.ADMIN_MODERATE_ESTABLISHMENT,
            "Suspension : RC expiré vérifié à Oran"
        )
        assertTrue(validAdminDecision is SecurityCheckResult.Allowed)

        val logsBefore = dao.getAllAdminAuditLogs().first().size
        dao.insertAdminAuditLog(
            AdminAuditLogEntity(
                actionType = "SUSPEND_ESTABLISHMENT",
                targetLabel = "Salon Test Oran",
                wilayaCode = 31,
                actorRole = "ADMIN",
                notes = "Suspension : RC expiré vérifié à Oran"
            )
        )
        val logsAfter = dao.getAllAdminAuditLogs().first()
        assertEquals(logsBefore + 1, logsAfter.size)
        assertTrue(RoleSecurityManager.LOCAL_SECURITY_PROTECTIONS_SUMMARY.isNotEmpty())
        assertTrue(RoleSecurityManager.CENTRALIZED_SERVER_FUTURE_REQUIREMENTS.isNotEmpty())
        }
    }

    @Test
    fun verifyPhaseP4ComprehensiveBackupAndRestore10ScenariosWithAtomicRollback() {
        runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val testDbFile = File(context.cacheDir, "beautizy_p4_backup_restore_test.db")
        if (testDbFile.exists()) testDbFile.delete()

        val testDb = Room.databaseBuilder(context, BeautizyDatabase::class.java, testDbFile.absolutePath)
            .allowMainThreadQueries()
            .build()
        val dao = testDb.dao()
        val prefs = UserPreferencesState()

        // Seed initial data
        dao.insertAppointment(
            AppointmentEntity(
                ticketCode = "VRO-P4-001",
                establishmentId = "est_oran_vero_akid",
                establishmentNameFr = "Maison Vero Oran",
                establishmentNameAr = "دار فيرو وهران",
                serviceId = "srv_1",
                serviceNameFr = "Soin Keratine",
                serviceNameAr = "علاج كيراتين",
                stylistNameFr = "Kenza",
                stylistNameAr = "كنزة",
                dateLabel = "2026-12-10",
                timeSlot = "10:00",
                priceDzd = 6500,
                status = "UPCOMING",
                customerPhone = "+213 558 42 19 80",
                notes = "Test P4"
            )
        )
        dao.upsertMerchantProduct(
            MerchantProductEntity(
                productId = "prod_p4_1",
                sku = "SKU-P4-ORAN-01",
                categoryId = "pcat_serums",
                nameFr = "Sérum Oran",
                nameAr = "سيروم وهران",
                nameEn = "Oran Serum",
                brand = "Vero Botanica",
                supplierName = "Oran Lab",
                costPriceDzd = 1800,
                salePriceDzd = 3500,
                stockQuantity = 15,
                minStockAlert = 3,
                drawableKey = "elixir"
            )
        )

        // Scenario 1 & 2: Full JSON export & SHA-256 verification
        val backup = BackupRestoreManager.createFullJsonBackup(context, dao, prefs)
        assertTrue(File(backup.filePath).exists())
        val validCheck = BackupRestoreManager.inspectAndValidateBackup(backup.rawJsonContent)
        assertTrue(validCheck is BackupInspectionResult.Valid)

        // Scenario 3: Corrupted JSON file (invalid syntax / altered payload failing SHA-256)
        val corruptedSyntax = "{corrupted_json: [123"
        assertTrue(BackupRestoreManager.inspectAndValidateBackup(corruptedSyntax) is BackupInspectionResult.Invalid)
        val alteredPayload = backup.rawJsonContent.replace("VRO-P4-001", "VRO-P4-TAMPERED")
        assertTrue(BackupRestoreManager.inspectAndValidateBackup(alteredPayload) is BackupInspectionResult.Invalid)

        // Scenario 4: Incomplete file (missing "data" section)
        val incompleteJson = """{"formatVersion":"BEAUTIZY_BACKUP_V1","schemaVersion":3,"payloadSha256":"abc"}"""
        assertTrue(BackupRestoreManager.inspectAndValidateBackup(incompleteJson) is BackupInspectionResult.Invalid)

        // Scenario 5: Wrong backup version / incompatible schema version
        val wrongFormatJson = backup.rawJsonContent.replace("BEAUTIZY_BACKUP_V1", "BEAUTIZY_BACKUP_V99")
        assertTrue(BackupRestoreManager.inspectAndValidateBackup(wrongFormatJson) is BackupInspectionResult.Invalid)
        val wrongSchemaJson = backup.rawJsonContent.replace("\"schemaVersion\": 4", "\"schemaVersion\": 99")
        assertTrue(BackupRestoreManager.inspectAndValidateBackup(wrongSchemaJson) is BackupInspectionResult.Invalid)

        // Scenario 6 & 7: Restore with existing data present + duplicate prevention during MERGE_PRESERVE_EXISTING
        dao.insertAppointment(
            AppointmentEntity(
                ticketCode = "VRO-P4-LOCAL-EXTRA",
                establishmentId = "est_oran_vero_akid",
                establishmentNameFr = "Maison Vero Oran",
                establishmentNameAr = "دار فيرو وهران",
                serviceId = "srv_2",
                serviceNameFr = "Manucure",
                serviceNameAr = "مانيكير",
                stylistNameFr = "Meriem",
                stylistNameAr = "مريم",
                dateLabel = "2026-12-11",
                timeSlot = "15:00",
                priceDzd = 2500,
                status = "UPCOMING",
                customerPhone = "+213 558 42 19 80",
                notes = "Ajouté après sauvegarde"
            )
        )
        val mergeRes = BackupRestoreManager.restoreFromBackup(
            dao = dao,
            rawJson = backup.rawJsonContent,
            strategy = RestoreStrategy.MERGE_PRESERVE_EXISTING,
            userConfirmedDestructiveReplace = false,
            database = testDb
        )
        assertTrue(mergeRes is RestoreExecutionResult.Success)
        // Both VRO-P4-001 (not duplicated!) and VRO-P4-LOCAL-EXTRA must exist -> total 2 appointments
        val apptsAfterMerge = dao.getAllAppointments().first()
        assertEquals(2, apptsAfterMerge.size)
        assertEquals(1, apptsAfterMerge.count { it.ticketCode == "VRO-P4-001" })
        assertEquals(1, apptsAfterMerge.count { it.ticketCode == "VRO-P4-LOCAL-EXTRA" })

        // Scenario 8: Restore after schema update (v2 backup restored into v3 database)
        val v2CompatJson = backup.rawJsonContent.replace("\"schemaVersion\": 4", "\"schemaVersion\": 2")
        val v2RestoreRes = BackupRestoreManager.restoreFromBackup(
            dao = dao,
            rawJson = v2CompatJson,
            strategy = RestoreStrategy.MERGE_PRESERVE_EXISTING,
            userConfirmedDestructiveReplace = false,
            database = testDb
        )
        assertTrue(v2RestoreRes is RestoreExecutionResult.Success)

        // Scenario 9: Interruption mid-restore -> atomic transaction rollback leaves existing data 100% intact
        val countBeforeInterruption = dao.getAllAppointments().first().size
        val interruptedRes = BackupRestoreManager.restoreFromBackup(
            dao = dao,
            rawJson = backup.rawJsonContent,
            strategy = RestoreStrategy.REPLACE_ALL_CONFIRMED,
            userConfirmedDestructiveReplace = true,
            database = testDb,
            simulateInterruptionAfterRecords = 1
        )
        assertTrue(interruptedRes is RestoreExecutionResult.Failure)
        val countAfterInterruption = dao.getAllAppointments().first().size
        assertEquals(countBeforeInterruption, countAfterInterruption)
        assertTrue(dao.getAllAppointments().first().any { it.ticketCode == "VRO-P4-LOCAL-EXTRA" })

        // Scenario 10: Failed import (empty or unconfirmed replace) rejected cleanly without modifying DB
        val failedEmptyImport = BackupRestoreManager.restoreFromBackup(
            dao = dao,
            rawJson = "",
            strategy = RestoreStrategy.MERGE_PRESERVE_EXISTING,
            userConfirmedDestructiveReplace = false,
            database = testDb
        )
        assertTrue(failedEmptyImport is RestoreExecutionResult.Failure)
        assertEquals(countBeforeInterruption, dao.getAllAppointments().first().size)

        testDb.close()
        testDbFile.delete()
        }
    }

    @Test
    fun verifyPhaseP5P6P7P8EndToEndFlowsOranLaunchDashboardAndSyncPersistenceAcrossRestart() {
        runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val e2eDbFile = File(context.cacheDir, "beautizy_p5_p6_p7_p8_e2e.db")
        if (e2eDbFile.exists()) e2eDbFile.delete()

        // 1. Open persistent Room database (Session 1)
        val db1 = Room.databaseBuilder(context, BeautizyDatabase::class.java, e2eDbFile.absolutePath)
            .allowMainThreadQueries()
            .build()
        val dao1 = db1.dao()

        // Phase P5: Customer Journey (Favorite + Appointment booking + Reschedule + Cancel + Order tracking)
        dao1.insertFavorite(FavoriteEntity(itemId = "est_oran_vero_akid", itemType = "ESTABLISHMENT"))
        dao1.insertAppointment(
            AppointmentEntity(
                id = 101,
                ticketCode = "VRO-ORAN-101",
                establishmentId = "est_oran_vero_akid",
                establishmentNameFr = "Maison Vero Oran",
                establishmentNameAr = "دار فيرو وهران",
                serviceId = "srv_balayage",
                serviceNameFr = "Balayage Signature Oran",
                serviceNameAr = "باليهاج وهران",
                stylistNameFr = "Kenza",
                stylistNameAr = "كنزة",
                dateLabel = "2026-12-15",
                timeSlot = "11:00",
                priceDzd = 8500,
                status = "UPCOMING",
                customerPhone = "+213 558 42 19 80",
                notes = "Réservation cliente Oran"
            )
        )
        // Reschedule appointment
        dao1.updateAppointmentSchedule(101, "2026-12-16", "14:30", "Reporté au lendemain")
        assertEquals("14:30", dao1.getAllAppointments().first().first().timeSlot)

        // Phase P6: Professional Journey (Establishment creation + custom service + client CRM + appointment confirmation)
        dao1.upsertProProfile(
            ProProfileEntity(
                id = "est_oran_vero_akid",
                nameFr = "Maison Vero Oran",
                nameAr = "دار فيرو وهران",
                nameEn = "Maison Vero Oran",
                ownerName = "Kenza Mansouri",
                phone = "+213 558 42 19 80",
                address = "Boulevard Akid Lotfi, Oran",
                wilayaCode = 31,
                communeName = "Bir El Djir",
                openingHours = "09:00 - 20:00",
                workingDaysCsv = "Sam,Dim,Lun,Mar,Mer,Jeu"
            )
        )
        dao1.upsertModerationEstablishment(
            EstablishmentModerationEntity(
                establishmentId = "est_oran_vero_akid",
                nameFr = "Maison Vero Oran",
                nameAr = "دار فيرو وهران",
                ownerName = "Kenza Mansouri",
                phone = "+213 558 42 19 80",
                wilayaCode = 31,
                communeNameFr = "Bir El Djir",
                communeNameAr = "بئر الجير",
                status = "VERIFIED",
                submittedAt = "2026-11-29"
            )
        )
        dao1.upsertModerationEstablishment(
            EstablishmentModerationEntity(
                establishmentId = "est_oran_pending_new",
                nameFr = "Atelier Sénia Beauté",
                nameAr = "ورشة السانية للتجميل",
                ownerName = "Nadia B.",
                phone = "0550112233",
                wilayaCode = 31,
                communeNameFr = "Es Senia",
                communeNameAr = "السانية",
                status = "PENDING",
                submittedAt = "2026-11-29"
            )
        )
        dao1.insertCustomProService(
            CustomServiceEntity(
                establishmentId = "est_oran_vero_akid",
                nameFr = "Soin Hydra-Luxe Oran",
                nameAr = "علاج هيدرا لوكس",
                categoryId = "cat_soins",
                durationMinutes = 45,
                priceDzd = 5500
            )
        )
        dao1.insertProClient(
            ProClientEntity(
                fullName = "Amira Benali",
                phone = "+213 558 42 19 80",
                notes = "Cliente VIP Oran",
                visitsCount = 3,
                totalSpentDzd = 18500,
                loyaltyPoints = 185,
                lastVisitLabel = "2026-11-29"
            )
        )

        // Phase P6: Merchant Journey (Product with stock -> POS sale with automatic stock deduction -> Order status update -> Expense -> Financial balance)
        dao1.upsertMerchantProduct(
            MerchantProductEntity(
                productId = "prod_oran_pos_1",
                sku = "ORAN-ARGAN-01",
                categoryId = "pcat_serums",
                nameFr = "Huile d'Argan Pure Oran",
                nameAr = "زيت أركان خالص وهران",
                nameEn = "Pure Argan Oil Oran",
                brand = "Vero Botanica DZ",
                supplierName = "Coop Tlemcen",
                costPriceDzd = 1500,
                salePriceDzd = 3200,
                stockQuantity = 20,
                minStockAlert = 5,
                drawableKey = "elixir",
                isDemoRecord = false
            )
        )
        // Execute POS Sale of 2 units (stock 20 -> 18, revenue +6400 DA)
        dao1.updateProductStock("prod_oran_pos_1", 18)
        dao1.insertOrder(
            OrderEntity(
                id = 201,
                orderCode = "ORD-ORAN-201",
                source = "MARKETPLACE",
                customerName = "Amira Benali",
                customerPhone = "+213 558 42 19 80",
                wilayaCode = 31,
                communeName = "Bir El Djir",
                itemsSummary = "2x Huile d'Argan Pure Oran",
                subtotalDzd = 6400,
                discountDzd = 0,
                deliveryFeeDzd = 400,
                totalDzd = 6800,
                paymentMethod = "COD",
                status = "CONFIRMED",
                loyaltyPointsEarned = 68
            )
        )
        dao1.insertMerchantTransaction(
            MerchantTransactionEntity(
                type = "REVENUE",
                category = "POS",
                description = "Vente 2x Huile d'Argan Pure Oran",
                amountDzd = 6400,
                referenceCode = "POS-ORAN-201"
            )
        )
        dao1.insertMerchantTransaction(
            MerchantTransactionEntity(
                type = "EXPENSE",
                category = "LOGISTIQUE",
                description = "Livraison Oran Bir El Djir",
                amountDzd = 1400,
                referenceCode = "EXP-ORAN-01"
            )
        )
        dao1.updateOrderStatus(201, "DELIVERED")

        // Phase P8: Enqueue SyncOutbox record
        SyncArchitectureManager.enqueueLocalOperation(
            dao = dao1,
            entityTable = "orders",
            recordUuid = "ORD-ORAN-201",
            operationType = "STATUS_DELIVERED",
            actorRole = "MERCHANT",
            payloadSummary = "Commande livrée à Bir El Djir (Oran)"
        )

        dao1.insertAdminUser(
            AdminUserEntity(
                fullName = "Kenza Mansouri",
                phone = "+213 558 42 19 80",
                email = "kenza@beautizy.dz",
                role = "PROFESSIONAL",
                wilayaCode = 31,
                status = "ACTIVE",
                isVerified = true
            )
        )
        dao1.insertAdminUser(
            AdminUserEntity(
                fullName = "Karim Commerçant Oran",
                phone = "+213 661 40 99 12",
                email = "karim@beautizy.dz",
                role = "MERCHANT",
                wilayaCode = 31,
                status = "ACTIVE",
                isVerified = true
            )
        )

        // Close DB1 to simulate full application restart
        db1.close()

        // 2. Reopen persistent Room database (Session 2 after restart) and verify 100% persistence
        val db2 = Room.databaseBuilder(context, BeautizyDatabase::class.java, e2eDbFile.absolutePath)
            .allowMainThreadQueries()
            .build()
        val dao2 = db2.dao()

        val persistedProducts = dao2.getAllMerchantProducts().first()
        val persistedTx = dao2.getAllMerchantTransactions().first()
        val persistedOrders = dao2.getAllOrders().first()
        val persistedEstablishments = dao2.getAllModerationEstablishments().first()
        val persistedUsers = dao2.getAllAdminUsers().first()
        val persistedAppts = dao2.getAllAppointments().first()
        val persistedOutbox = dao2.getAllSyncOutboxItems().first()

        assertEquals(18, persistedProducts.first().stockQuantity)
        assertEquals("DELIVERED", persistedOrders.first().status)
        val revenueSum = persistedTx.filter { it.type == "REVENUE" }.sumOf { it.amountDzd }
        val expenseSum = persistedTx.filter { it.type == "EXPENSE" }.sumOf { it.amountDzd }
        assertEquals(5000, revenueSum - expenseSum) // 6400 - 1400 = 5000 DA net balance
        assertTrue(persistedOutbox.any { it.entityStableId == "ORD-ORAN-201" })

        // Phase P7: Verify OranLaunchManager computes real dashboard metrics and never certifies unverified establishments
        assertTrue(OranLaunchManager.isEstablishmentOfficiallyVerified("est_oran_vero_akid", persistedEstablishments))
        assertFalse(OranLaunchManager.isEstablishmentOfficiallyVerified("est_oran_pending_new", persistedEstablishments))
        assertFalse(OranLaunchManager.isEstablishmentOfficiallyVerified("unknown_salon_id", persistedEstablishments))

        val launchMetrics = OranLaunchManager.computeMetrics(
            establishments = persistedEstablishments,
            adminUsers = persistedUsers,
            merchantProducts = persistedProducts,
            appointments = persistedAppts,
            orders = persistedOrders
        )
        assertEquals(26, launchMetrics.oranOfficialCommunesVerifiedCount)
        assertEquals(26, launchMetrics.oranOfficialCommunesTotalCount)
        assertEquals(2, launchMetrics.totalRegisteredEstablishments)
        assertEquals(1, launchMetrics.verifiedEstablishmentsCount)
        assertEquals(1, launchMetrics.pendingEstablishmentsCount)
        assertEquals(2, launchMetrics.oranRegisteredEstablishmentsCount)
        assertEquals(1, launchMetrics.oranVerifiedEstablishmentsCount)
        assertEquals(1, launchMetrics.activeProfessionalsCount)
        assertEquals(1, launchMetrics.activeMerchantShopsCount)
        assertEquals(1, launchMetrics.totalMerchantProductsCount)
        assertEquals(18, launchMetrics.totalUnitsInStockCount)
        assertEquals(1, launchMetrics.totalAppointmentsCount)
        assertEquals(1, launchMetrics.totalOrdersCount)
        val birElDjirStats = launchMetrics.oranCommuneBreakdown.find { it.communeName == "Bir El Djir" }
        assertNotNull(birElDjirStats)
        assertEquals(1, birElDjirStats!!.verifiedEstablishmentsCount)
        assertEquals(1, birElDjirStats.ordersCount)

        db2.close()
        e2eDbFile.delete()
        }
    }

    @Test
    fun verifyTrilingualSwitchFourBusinessSpacesNavigationAndLocalExports() {
        // Verify FR (LTR), AR (RTL), EN (LTR) dictionaries
        assertFalse(AppStrings.french.isArabic)
        assertTrue(AppStrings.arabic.isArabic)
        assertFalse(AppStrings.english.isArabic)
        assertEquals("DA", AppStrings.french.currencySuffix)
        assertEquals("د.ج", AppStrings.arabic.currencySuffix)
        assertEquals("DZD", AppStrings.english.currencySuffix)

        // Cycle language pill: FR -> AR -> EN -> FR
        composeTestRule.onNodeWithTag("language_switcher_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("language_switcher_pill").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("language_switcher_pill").performClick()
        composeTestRule.waitForIdle()

        // New accounts are customer-only by default; grant the demo workspaces explicitly
        // Written off the main thread (blocking the main looper can deadlock DataStore and Compose),
        // then wait with a time limit so a problem fails the test instead of hanging the build.
        val grantRoles = Thread {
            runBlocking {
                BeautizyPreferencesRepository(ApplicationProvider.getApplicationContext<Context>())
                    .setAuthorizedRolesCsv("CUSTOMER,PROFESSIONAL,MERCHANT,ADMIN")
            }
        }.apply { start() }
        // DataStore runs earlier language edits back on the main looper, which is paused under
        // Robolectric: keep draining it while waiting, or the role write queues behind them forever.
        composeTestRule.waitUntil(timeoutMillis = 60_000) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            !grantRoles.isAlive
        }
        composeTestRule.waitUntil(timeoutMillis = 20_000) {
            composeTestRule.onAllNodesWithTag("role_tab_PROFESSIONAL").fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate across 4 business workspaces from Home RoleSwitcherBar
        composeTestRule.onNodeWithTag("role_tab_PROFESSIONAL").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pro_tab_2").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("bottom_nav_HOME").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("role_tab_MERCHANT").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("merchant_tab_4").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("bottom_nav_HOME").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("role_tab_ADMIN").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_tab_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_tab_4").performClick()
        composeTestRule.waitForIdle()

        // Navigate across Client bottom tabs
        composeTestRule.onNodeWithTag("bottom_nav_EXPLORE").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bottom_nav_APPOINTMENTS").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bottom_nav_MARKETPLACE").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bottom_nav_PROFILE_SETTINGS").performClick()
        composeTestRule.waitForIdle()

        // Verify CSV & TXT local export
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sampleProducts = listOf(
            MerchantProductEntity(
                productId = "p1",
                sku = "DZ-001",
                categoryId = "pcat_serums",
                nameFr = "Élixir Oran",
                nameAr = "إكسير وهران",
                nameEn = "Oran Elixir",
                brand = "Vero DZ",
                supplierName = "Aurès Bio",
                costPriceDzd = 2000,
                salePriceDzd = 4500,
                stockQuantity = 10,
                minStockAlert = 3,
                drawableKey = "elixir"
            )
        )
        val sampleTx = listOf(
            MerchantTransactionEntity(
                type = "REVENUE",
                category = "POS",
                description = "Vente test Oran",
                amountDzd = 4500,
                referenceCode = "POS-9001"
            )
        )
        val sampleOrders = listOf(
            OrderEntity(
                orderCode = "ORD-DZ-1001",
                source = "POS",
                customerName = "Amira Benali",
                customerPhone = "+213 558 42 19 80",
                wilayaCode = 31,
                communeName = "Oran",
                itemsSummary = "1x Élixir Oran",
                subtotalDzd = 4500,
                discountDzd = 0,
                deliveryFeeDzd = 0,
                totalDzd = 4500,
                paymentMethod = "CASH_POS",
                status = "DELIVERED",
                loyaltyPointsEarned = 45
            )
        )

        val csvResult = ReportExportManager.exportCsv(context, sampleTx, sampleProducts, sampleOrders)
        val txtResult = ReportExportManager.exportTxt(context, sampleTx, sampleProducts, sampleOrders)

        assertTrue(File(csvResult.filePath).exists())
        assertTrue(File(txtResult.filePath).exists())
        assertEquals("CSV", csvResult.format)
        assertEquals("TXT", txtResult.format)
        assertTrue(csvResult.contentPreview.contains("POS-9001"))
        assertTrue(txtResult.contentPreview.contains("BEAUTIZY DZ"))
    }
}
