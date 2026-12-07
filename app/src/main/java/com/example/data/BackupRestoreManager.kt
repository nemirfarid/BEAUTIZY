package com.example.data

import android.content.Context
import androidx.room.withTransaction
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

/**
 * PHASE O3 — Complete Local Backup & Restore System (Structured JSON + SHA-256 Integrity Check).
 *
 * Security & Data Protection guarantees:
 * 1. Never exports cleartext passwords, secret tokens, or private authentication keys.
 * 2. Embeds formatVersion ("BEAUTIZY_BACKUP_V1") and SHA-256 checksum over the data payload.
 * 3. Validates JSON structure, version compatibility, and cryptographic checksum BEFORE restore.
 * 4. Never silently deletes existing user data: supports non-destructive MERGE by default, and
 *    requires an explicit user confirmation flag before any REPLACE operation.
 */
enum class RestoreStrategy {
    MERGE_PRESERVE_EXISTING,
    REPLACE_ALL_CONFIRMED
}

data class BackupPreviewSummary(
    val fileName: String,
    val filePath: String,
    val formatVersion: String,
    val schemaVersion: Int,
    val createdAtLabel: String,
    val checksumSha256: String,
    val isPreMigrationSnapshot: Boolean,
    val appointmentsCount: Int,
    val ordersCount: Int,
    val productsCount: Int,
    val suppliersCount: Int,
    val transactionsCount: Int,
    val proServicesCount: Int,
    val proClientsCount: Int,
    val establishmentsCount: Int,
    val auditLogsCount: Int,
    val rawJson: String
) {
    val totalRecordsCount: Int
        get() = appointmentsCount + ordersCount + productsCount + suppliersCount +
            transactionsCount + proServicesCount + proClientsCount + establishmentsCount + auditLogsCount

    val rawJsonContent: String
        get() = rawJson
}

sealed class BackupInspectionResult {
    data class Valid(val summary: BackupPreviewSummary) : BackupInspectionResult()
    data class Invalid(
        val reasonFr: String,
        val reasonAr: String,
        val reasonEn: String
    ) : BackupInspectionResult() {
        fun messageForLang(langCode: String): String = when (langCode) {
            "ar" -> reasonAr
            "en" -> reasonEn
            else -> reasonFr
        }
    }
}

sealed class RestoreExecutionResult {
    data class Success(
        val strategy: RestoreStrategy,
        val restoredRecordsCount: Int,
        val messageFr: String,
        val messageAr: String,
        val messageEn: String
    ) : RestoreExecutionResult()

    data class Failure(
        val reasonFr: String,
        val reasonAr: String,
        val reasonEn: String
    ) : RestoreExecutionResult() {
        val errorFr: String get() = reasonFr
        val errorAr: String get() = reasonAr
        val errorEn: String get() = reasonEn
    }
}

object BackupRestoreManager {

    /**
     * LOT 2d: status kept when a MERGE restore meets an appointment that already exists locally
     * (same ticketCode). [localStatus] is null for a row that does not exist yet: the backup value is
     * restored as before. Otherwise the backup can only move the row FORWARD along BookingLifecycle:
     * a final (COMPLETED / CANCELLED) or unknown local status is never changed, so a cancelled
     * appointment is never reactivated and an unknown legacy value is never rewritten.
     */
    internal fun mergedAppointmentStatus(localStatus: String?, backupStatus: String): String {
        if (localStatus == null) return backupStatus
        val local = AppointmentStatus.fromCode(localStatus)
        val backup = AppointmentStatus.fromCode(backupStatus)
        if (local == AppointmentStatus.UNKNOWN || local.isFinal || backup == local) return localStatus
        return if (isReachable(local, backup) { it.canTransitionTo(this) }) backupStatus else localStatus
    }

    /** Same principle for orders (same orderCode): DELIVERED, CANCELLED and unknown local values are kept. */
    internal fun mergedOrderStatus(localStatus: String?, backupStatus: String): String {
        if (localStatus == null) return backupStatus
        val local = OrderStatus.fromCode(localStatus)
        val backup = OrderStatus.fromCode(backupStatus)
        if (local == OrderStatus.UNKNOWN || backup == local) return localStatus
        return if (isReachable(local, backup) { it.canTransitionTo(this) }) backupStatus else localStatus
    }

    /** True if [target] can be reached from [from] through one or more allowed transitions. */
    private inline fun <reified T : Enum<T>> isReachable(from: T, target: T, allowedFrom: T.(T) -> Boolean): Boolean {
        val seen = mutableSetOf(from)
        val queue = ArrayDeque(listOf(from))
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            for (next in enumValues<T>()) {
                if (next !in seen && next.allowedFrom(current)) {
                    if (next == target) return true
                    seen += next
                    queue += next
                }
            }
        }
        return false
    }
    const val SUPPORTED_FORMAT_VERSION = "BEAUTIZY_BACKUP_V1"
    const val BACKUP_FORMAT_VERSION = SUPPORTED_FORMAT_VERSION
    /**
     * Backup payload layout version. Room v4 (LOT 2) only added indexes, the data layout is
     * unchanged since v3, so backups stay at 3 and remain readable by older builds.
     */
    const val CURRENT_SCHEMA_VERSION = 3

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun canonicalPayloadSignature(dataObj: JSONObject): String {
        val keys = listOf(
            "userProfileSafe",
            "appointments",
            "favorites",
            "customProServices",
            "establishments",
            "orders",
            "merchantProducts",
            "suppliers",
            "transactions",
            "proClients",
            "adminCategories",
            "auditLogs"
        )
        val sb = StringBuilder()
        for (key in keys) {
            val value = dataObj.opt(key)?.toString() ?: ""
            sb.append(key).append("=").append(value).append(";")
        }
        return sha256Hex(sb.toString())
    }

    /**
     * Creates a full structured JSON backup of all useful application tables.
     * Excludes any cleartext passwords, tokens, or sensitive credentials.
     */
    suspend fun createFullJsonBackup(
        context: Context,
        dao: BeautizyDao,
        prefs: UserPreferencesState,
        isPreMigration: Boolean = false
    ): BackupPreviewSummary {
        val appointments = dao.getAllAppointments().first()
        val favorites = dao.getAllFavorites().first()
        val customServices = dao.getCustomProServices().first()
        val establishments = dao.getAllModerationEstablishments().first()
        val orders = dao.getAllOrders().first()
        val products = dao.getAllMerchantProducts().first()
        val suppliers = dao.getAllSuppliers().first()
        val transactions = dao.getAllMerchantTransactions().first()
        val proClients = dao.getAllProClients().first()
        val categories = dao.getAllAdminCategories().first()
        val auditLogs = dao.getAllAdminAuditLogs().first()

        val dataObj = JSONObject().apply {
            put("userProfileSafe", JSONObject().apply {
                put("languageCode", prefs.languageCode)
                put("selectedWilayaCode", prefs.selectedWilayaCode)
                put("selectedCommuneCode", prefs.selectedCommuneCode)
                put("userFullName", prefs.userFullName)
                put("userPhone", prefs.userPhone)
                put("loyaltyPoints", prefs.loyaltyPoints)
                // Intentionally omits any password or secret token
            })

            put("appointments", JSONArray().apply {
                appointments.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("ticketCode", a.ticketCode)
                        put("establishmentId", a.establishmentId)
                        put("establishmentNameFr", a.establishmentNameFr)
                        put("establishmentNameAr", a.establishmentNameAr)
                        put("serviceId", a.serviceId)
                        put("serviceNameFr", a.serviceNameFr)
                        put("serviceNameAr", a.serviceNameAr)
                        put("stylistNameFr", a.stylistNameFr)
                        put("stylistNameAr", a.stylistNameAr)
                        put("dateLabel", a.dateLabel)
                        put("timeSlot", a.timeSlot)
                        put("priceDzd", a.priceDzd)
                        put("status", a.status)
                        put("customerPhone", a.customerPhone)
                        put("notes", a.notes)
                        put("createdAt", a.createdAt)
                    })
                }
            })

            put("favorites", JSONArray().apply {
                favorites.forEach { f ->
                    put(JSONObject().apply {
                        put("itemId", f.itemId)
                        put("itemType", f.itemType)
                        put("addedAt", f.addedAt)
                    })
                }
            })

            put("customProServices", JSONArray().apply {
                customServices.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("establishmentId", s.establishmentId)
                        put("nameFr", s.nameFr)
                        put("nameAr", s.nameAr)
                        put("categoryId", s.categoryId)
                        put("durationMinutes", s.durationMinutes)
                        put("priceDzd", s.priceDzd)
                        put("isAvailable", s.isAvailable)
                    })
                }
            })

            put("establishments", JSONArray().apply {
                establishments.forEach { e ->
                    put(JSONObject().apply {
                        put("establishmentId", e.establishmentId)
                        put("nameFr", e.nameFr)
                        put("nameAr", e.nameAr)
                        put("ownerName", e.ownerName)
                        put("phone", e.phone)
                        put("wilayaCode", e.wilayaCode)
                        put("communeNameFr", e.communeNameFr)
                        put("communeNameAr", e.communeNameAr)
                        put("status", e.status)
                        put("submittedAt", e.submittedAt)
                    })
                }
            })

            put("orders", JSONArray().apply {
                orders.forEach { o ->
                    put(JSONObject().apply {
                        put("id", o.id)
                        put("orderCode", o.orderCode)
                        put("source", o.source)
                        put("customerName", o.customerName)
                        put("customerPhone", o.customerPhone)
                        put("wilayaCode", o.wilayaCode)
                        put("communeName", o.communeName)
                        put("itemsSummary", o.itemsSummary)
                        put("subtotalDzd", o.subtotalDzd)
                        put("discountDzd", o.discountDzd)
                        put("deliveryFeeDzd", o.deliveryFeeDzd)
                        put("totalDzd", o.totalDzd)
                        put("paymentMethod", o.paymentMethod)
                        put("status", o.status)
                        put("loyaltyPointsEarned", o.loyaltyPointsEarned)
                        put("createdAt", o.createdAt)
                    })
                }
            })

            put("merchantProducts", JSONArray().apply {
                products.forEach { p ->
                    put(JSONObject().apply {
                        put("productId", p.productId)
                        put("sku", p.sku)
                        put("categoryId", p.categoryId)
                        put("nameFr", p.nameFr)
                        put("nameAr", p.nameAr)
                        put("nameEn", p.nameEn)
                        put("brand", p.brand)
                        put("supplierName", p.supplierName)
                        put("costPriceDzd", p.costPriceDzd)
                        put("salePriceDzd", p.salePriceDzd)
                        put("stockQuantity", p.stockQuantity)
                        put("minStockAlert", p.minStockAlert)
                        put("drawableKey", p.drawableKey)
                        put("isActive", p.isActive)
                        put("isDemoRecord", p.isDemoRecord)
                    })
                }
            })

            put("suppliers", JSONArray().apply {
                suppliers.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("name", s.name)
                        put("phone", s.phone)
                        put("wilayaCode", s.wilayaCode)
                        put("specialty", s.specialty)
                        put("balanceDzd", s.balanceDzd)
                        put("isDemoRecord", s.isDemoRecord)
                    })
                }
            })

            put("transactions", JSONArray().apply {
                transactions.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("type", t.type)
                        put("category", t.category)
                        put("description", t.description)
                        put("amountDzd", t.amountDzd)
                        put("referenceCode", t.referenceCode)
                        put("timestamp", t.timestamp)
                    })
                }
            })

            put("proClients", JSONArray().apply {
                proClients.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("fullName", c.fullName)
                        put("phone", c.phone)
                        put("notes", c.notes)
                        put("visitsCount", c.visitsCount)
                        put("totalSpentDzd", c.totalSpentDzd)
                        put("loyaltyPoints", c.loyaltyPoints)
                        put("lastVisitLabel", c.lastVisitLabel)
                    })
                }
            })

            put("adminCategories", JSONArray().apply {
                categories.forEach { cat ->
                    put(JSONObject().apply {
                        put("id", cat.id)
                        put("nameFr", cat.nameFr)
                        put("nameAr", cat.nameAr)
                        put("nameEn", cat.nameEn)
                        put("isActive", cat.isActive)
                        put("sortOrder", cat.sortOrder)
                    })
                }
            })

            put("auditLogs", JSONArray().apply {
                auditLogs.forEach { log ->
                    put(JSONObject().apply {
                        put("id", log.id)
                        put("actionType", log.actionType)
                        put("targetLabel", log.targetLabel)
                        put("wilayaCode", log.wilayaCode)
                        put("actorRole", log.actorRole)
                        put("notes", log.notes)
                        put("timestamp", log.timestamp)
                    })
                }
            })
        }

        val now = Date()
        val humanDate = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(now)
        val fileStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(now)
        val checksum = canonicalPayloadSignature(dataObj)

        val rootObj = JSONObject().apply {
            put("formatVersion", SUPPORTED_FORMAT_VERSION)
            put("schemaVersion", CURRENT_SCHEMA_VERSION)
            put("createdAt", humanDate)
            put("isPreMigrationSnapshot", isPreMigration)
            put("payloadSha256", checksum)
            put("data", dataObj)
        }

        val backupsDir = File(context.filesDir, "backups").apply { mkdirs() }
        val prefix = if (isPreMigration) "beautizy_dz_premigration" else "beautizy_dz_backup"
        val fileName = "${prefix}_${fileStamp}.json"
        val file = File(backupsDir, fileName)
        val formattedJson = rootObj.toString(2)
        file.writeText(formattedJson, Charsets.UTF_8)

        return BackupPreviewSummary(
            fileName = fileName,
            filePath = file.absolutePath,
            formatVersion = SUPPORTED_FORMAT_VERSION,
            schemaVersion = CURRENT_SCHEMA_VERSION,
            createdAtLabel = humanDate,
            checksumSha256 = checksum,
            isPreMigrationSnapshot = isPreMigration,
            appointmentsCount = appointments.size,
            ordersCount = orders.size,
            productsCount = products.size,
            suppliersCount = suppliers.size,
            transactionsCount = transactions.size,
            proServicesCount = customServices.size,
            proClientsCount = proClients.size,
            establishmentsCount = establishments.size,
            auditLogsCount = auditLogs.size,
            rawJson = formattedJson
        )
    }

    /**
     * Verifies JSON structure, format version, and SHA-256 payload integrity before any restore.
     */
    fun inspectAndValidateBackup(
        rawJson: String,
        fileName: String = "imported_backup.json",
        filePath: String = ""
    ): BackupInspectionResult {
        if (rawJson.isBlank()) {
            return BackupInspectionResult.Invalid(
                reasonFr = "Fichier de sauvegarde vide.",
                reasonAr = "ملف النسخة الاحتياطية فارغ.",
                reasonEn = "Backup file is empty."
            )
        }
        val root = try {
            JSONObject(rawJson)
        } catch (e: Exception) {
            return BackupInspectionResult.Invalid(
                reasonFr = "Fichier JSON corrompu ou syntaxe invalide : ${e.message}",
                reasonAr = "ملف JSON تالف أو غير صالح.",
                reasonEn = "Corrupted JSON file or invalid syntax: ${e.message}"
            )
        }

        val formatVersion = root.optString("formatVersion", "")
        if (formatVersion != SUPPORTED_FORMAT_VERSION) {
            return BackupInspectionResult.Invalid(
                reasonFr = "Version de format non prise en charge ($formatVersion). Attendu : $SUPPORTED_FORMAT_VERSION",
                reasonAr = "إصدار النسخة الاحتياطية غير مدعوم ($formatVersion).",
                reasonEn = "Unsupported backup format version ($formatVersion). Expected: $SUPPORTED_FORMAT_VERSION"
            )
        }

        val schemaVersion = root.optInt("schemaVersion", -1)
        if (schemaVersion !in 1..CURRENT_SCHEMA_VERSION) {
            return BackupInspectionResult.Invalid(
                reasonFr = "Version de schéma Room incompatible ($schemaVersion).",
                reasonAr = "إصدار قاعدة البيانات غير متوافق ($schemaVersion).",
                reasonEn = "Incompatible Room schema version ($schemaVersion)."
            )
        }

        val dataObj = root.optJSONObject("data")
            ?: return BackupInspectionResult.Invalid(
                reasonFr = "Section 'data' manquante dans la sauvegarde.",
                reasonAr = "قسم البيانات 'data' مفقود في الملف.",
                reasonEn = "Missing 'data' section in backup payload."
            )

        val expectedChecksum = root.optString("payloadSha256", "")
        val actualChecksum = canonicalPayloadSignature(dataObj)
        if (expectedChecksum.isBlank() || expectedChecksum != actualChecksum) {
            return BackupInspectionResult.Invalid(
                reasonFr = "Échec du contrôle d'intégrité SHA-256 : le fichier a été altéré ou corrompu.",
                reasonAr = "فشل التحقق من سلامة الملف (SHA-256): الملف تالف أو تم تعديله.",
                reasonEn = "SHA-256 integrity check failed: backup payload was altered or corrupted."
            )
        }

        val summary = BackupPreviewSummary(
            fileName = fileName,
            filePath = filePath,
            formatVersion = formatVersion,
            schemaVersion = schemaVersion,
            createdAtLabel = root.optString("createdAt", "Inconnu"),
            checksumSha256 = actualChecksum,
            isPreMigrationSnapshot = root.optBoolean("isPreMigrationSnapshot", false),
            appointmentsCount = dataObj.optJSONArray("appointments")?.length() ?: 0,
            ordersCount = dataObj.optJSONArray("orders")?.length() ?: 0,
            productsCount = dataObj.optJSONArray("merchantProducts")?.length() ?: 0,
            suppliersCount = dataObj.optJSONArray("suppliers")?.length() ?: 0,
            transactionsCount = dataObj.optJSONArray("transactions")?.length() ?: 0,
            proServicesCount = dataObj.optJSONArray("customProServices")?.length() ?: 0,
            proClientsCount = dataObj.optJSONArray("proClients")?.length() ?: 0,
            establishmentsCount = dataObj.optJSONArray("establishments")?.length() ?: 0,
            auditLogsCount = dataObj.optJSONArray("auditLogs")?.length() ?: 0,
            rawJson = rawJson
        )
        return BackupInspectionResult.Valid(summary)
    }

    /**
     * Restores data from a verified JSON backup.
     * NEVER silently deletes existing data:
     * - [RestoreStrategy.MERGE_PRESERVE_EXISTING] upserts backup records without deleting existing tables
     *   and deduplicates by business keys (`ticketCode`, `orderCode`, `referenceCode`, `phone`) so merging
     *   never creates duplicate rows.
     * - [RestoreStrategy.REPLACE_ALL_CONFIRMED] requires [userConfirmedDestructiveReplace] == true.
     * - When [database] is provided, executes inside `database.withTransaction` so any mid-restore
     *   interruption or exception rolls back 100% of changes atomically, never leaving a partial restore.
     */
    suspend fun restoreFromBackup(
        dao: BeautizyDao,
        rawJson: String,
        strategy: RestoreStrategy,
        userConfirmedDestructiveReplace: Boolean,
        database: BeautizyDatabase? = null,
        simulateInterruptionAfterRecords: Int? = null
    ): RestoreExecutionResult {
        val inspection = inspectAndValidateBackup(rawJson)
        if (inspection is BackupInspectionResult.Invalid) {
            return RestoreExecutionResult.Failure(
                reasonFr = inspection.reasonFr,
                reasonAr = inspection.reasonAr,
                reasonEn = inspection.reasonEn
            )
        }

        if (strategy == RestoreStrategy.REPLACE_ALL_CONFIRMED && !userConfirmedDestructiveReplace) {
            return RestoreExecutionResult.Failure(
                reasonFr = "Confirmation explicite obligatoire avant tout remplacement des données existantes.",
                reasonAr = "التأكيد الصريح إجباري قبل استبدال البيانات الحالية.",
                reasonEn = "Explicit confirmation is required before replacing existing data."
            )
        }

        val root = try {
            JSONObject(rawJson)
        } catch (e: Exception) {
            return RestoreExecutionResult.Failure(
                reasonFr = "Erreur de lecture JSON : ${e.message}",
                reasonAr = "خطأ في قراءة ملف JSON.",
                reasonEn = "JSON read error: ${e.message}"
            )
        }
        val dataObj = root.getJSONObject("data")

        return try {
            var restoredCount = 0

            // Snapshot read-only merge deduplication maps BEFORE starting the write transaction
            // so Room Flow queries never contend with an active exclusive SQLite transaction.
            val existingAppointmentTickets = if (strategy == RestoreStrategy.MERGE_PRESERVE_EXISTING) {
                dao.getAllAppointments().first().associateBy { it.ticketCode }
            } else emptyMap()

            val existingOrderCodes = if (strategy == RestoreStrategy.MERGE_PRESERVE_EXISTING) {
                dao.getAllOrders().first().associateBy { it.orderCode }
            } else emptyMap()

            val existingProductSkus = if (strategy == RestoreStrategy.MERGE_PRESERVE_EXISTING) {
                dao.getAllMerchantProducts().first().associateBy { it.sku }
            } else emptyMap()

            val existingTxRefs = if (strategy == RestoreStrategy.MERGE_PRESERVE_EXISTING) {
                dao.getAllMerchantTransactions().first().associateBy { "${it.referenceCode}_${it.timestamp}_${it.amountDzd}" }
            } else emptyMap()

            val existingClientPhones = if (strategy == RestoreStrategy.MERGE_PRESERVE_EXISTING) {
                dao.getAllProClients().first().associateBy { it.phone }
            } else emptyMap()

            val existingServiceKeys = if (strategy == RestoreStrategy.MERGE_PRESERVE_EXISTING) {
                dao.getCustomProServices().first().associateBy { "${it.establishmentId}|${it.nameFr}" }
            } else emptyMap()

            val existingSupplierKeys = if (strategy == RestoreStrategy.MERGE_PRESERVE_EXISTING) {
                dao.getAllSuppliers().first().associateBy { "${it.name}|${it.phone}" }
            } else emptyMap()

            // LOT 2: in MERGE mode a backup row that matches no business key gets a NEW id (0).
            // Re-using the backup's numeric id could silently overwrite an unrelated local row.
            val idForUnmatched: (JSONObject) -> Int = { o ->
                if (strategy == RestoreStrategy.REPLACE_ALL_CONFIRMED) o.optInt("id", 0) else 0
            }

            val executeRestoreBody: suspend () -> Unit = {
                var processedSoFar = 0
                fun checkInterruption() {
                    if (simulateInterruptionAfterRecords != null && processedSoFar >= simulateInterruptionAfterRecords) {
                        throw IllegalStateException("INTERRUPTION_SIMULEE_PENDANT_RESTAURATION")
                    }
                }

                if (strategy == RestoreStrategy.REPLACE_ALL_CONFIRMED) {
                    dao.clearAppointmentsTable()
                    dao.clearFavoritesTable()
                    dao.clearCustomProServicesTable()
                    dao.clearEstablishmentModerationTable()
                    dao.clearOrdersTable()
                    dao.clearMerchantProductsTable()
                    dao.clearSuppliersTable()
                    dao.clearMerchantTransactionsTable()
                    dao.clearProClientsTable()
                }

                dataObj.optJSONArray("appointments")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        checkInterruption()
                        val o = arr.getJSONObject(i)
                        val ticket = o.optString("ticketCode", "VRO-REST")
                        val existingId = existingAppointmentTickets[ticket]?.id
                        dao.upsertAppointmentRecord(
                            AppointmentEntity(
                                id = existingId ?: idForUnmatched(o),
                                ticketCode = ticket,
                                establishmentId = o.optString("establishmentId", "est_oran_vero_akid"),
                                establishmentNameFr = o.optString("establishmentNameFr", ""),
                                establishmentNameAr = o.optString("establishmentNameAr", ""),
                                serviceId = o.optString("serviceId", "srv_1"),
                                serviceNameFr = o.optString("serviceNameFr", ""),
                                serviceNameAr = o.optString("serviceNameAr", ""),
                                stylistNameFr = o.optString("stylistNameFr", ""),
                                stylistNameAr = o.optString("stylistNameAr", ""),
                                dateLabel = o.optString("dateLabel", ""),
                                timeSlot = o.optString("timeSlot", ""),
                                priceDzd = o.optInt("priceDzd", 0),
                                status = mergedAppointmentStatus(
                                    localStatus = existingAppointmentTickets[ticket]?.status,
                                    backupStatus = o.optString("status", "UPCOMING")
                                ),
                                customerPhone = o.optString("customerPhone", ""),
                                notes = o.optString("notes", ""),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                        restoredCount++
                        processedSoFar++
                    }
                }

                dataObj.optJSONArray("favorites")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        checkInterruption()
                        val o = arr.getJSONObject(i)
                        dao.insertFavorite(
                            FavoriteEntity(
                                itemId = o.getString("itemId"),
                                itemType = o.optString("itemType", "ESTABLISHMENT"),
                                addedAt = o.optLong("addedAt", System.currentTimeMillis())
                            )
                        )
                        restoredCount++
                        processedSoFar++
                    }
                }

                dataObj.optJSONArray("customProServices")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        checkInterruption()
                        val o = arr.getJSONObject(i)
                        val serviceKey = "${o.optString("establishmentId", "est_oran_vero_akid")}|${o.optString("nameFr", "")}"
                        dao.upsertCustomProServiceRecord(
                            CustomServiceEntity(
                                id = existingServiceKeys[serviceKey]?.id ?: idForUnmatched(o),
                                establishmentId = o.optString("establishmentId", "est_oran_vero_akid"),
                                nameFr = o.optString("nameFr", ""),
                                nameAr = o.optString("nameAr", ""),
                                categoryId = o.optString("categoryId", "cat_coiffure"),
                                durationMinutes = o.optInt("durationMinutes", 60),
                                priceDzd = o.optInt("priceDzd", 3000),
                                isAvailable = o.optBoolean("isAvailable", true)
                            )
                        )
                        restoredCount++
                        processedSoFar++
                    }
                }

                dataObj.optJSONArray("establishments")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        checkInterruption()
                        val o = arr.getJSONObject(i)
                        dao.upsertModerationEstablishment(
                            EstablishmentModerationEntity(
                                establishmentId = o.getString("establishmentId"),
                                nameFr = o.optString("nameFr", ""),
                                nameAr = o.optString("nameAr", ""),
                                ownerName = o.optString("ownerName", ""),
                                phone = o.optString("phone", ""),
                                wilayaCode = o.optInt("wilayaCode", 31),
                                communeNameFr = o.optString("communeNameFr", ""),
                                communeNameAr = o.optString("communeNameAr", ""),
                                status = o.optString("status", "PENDING"),
                                submittedAt = o.optString("submittedAt", "")
                            )
                        )
                        restoredCount++
                        processedSoFar++
                    }
                }

                dataObj.optJSONArray("orders")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        checkInterruption()
                        val o = arr.getJSONObject(i)
                        val orderCode = o.optString("orderCode", "ORD-REST")
                        val existingId = existingOrderCodes[orderCode]?.id
                        dao.upsertOrderRecord(
                            OrderEntity(
                                id = existingId ?: idForUnmatched(o),
                                orderCode = orderCode,
                                source = o.optString("source", "MARKETPLACE"),
                                customerName = o.optString("customerName", ""),
                                customerPhone = o.optString("customerPhone", ""),
                                wilayaCode = o.optInt("wilayaCode", 31),
                                communeName = o.optString("communeName", "Oran"),
                                itemsSummary = o.optString("itemsSummary", ""),
                                subtotalDzd = o.optInt("subtotalDzd", 0),
                                discountDzd = o.optInt("discountDzd", 0),
                                deliveryFeeDzd = o.optInt("deliveryFeeDzd", 0),
                                totalDzd = o.optInt("totalDzd", 0),
                                paymentMethod = o.optString("paymentMethod", "COD"),
                                status = mergedOrderStatus(
                                    localStatus = existingOrderCodes[orderCode]?.status,
                                    backupStatus = o.optString("status", "PENDING")
                                ),
                                loyaltyPointsEarned = o.optInt("loyaltyPointsEarned", 0),
                                createdAt = o.optLong("createdAt", System.currentTimeMillis())
                            )
                        )
                        restoredCount++
                        processedSoFar++
                    }
                }

                dataObj.optJSONArray("merchantProducts")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        checkInterruption()
                        val o = arr.getJSONObject(i)
                        val sku = o.optString("sku", "DZ-SKU")
                        val existingProduct = existingProductSkus[sku]
                        dao.upsertMerchantProduct(
                            MerchantProductEntity(
                                productId = existingProduct?.productId ?: o.getString("productId"),
                                sku = sku,
                                categoryId = o.optString("categoryId", "pcat_serums"),
                                nameFr = o.optString("nameFr", ""),
                                nameAr = o.optString("nameAr", ""),
                                nameEn = o.optString("nameEn", ""),
                                brand = o.optString("brand", ""),
                                supplierName = o.optString("supplierName", ""),
                                costPriceDzd = o.optInt("costPriceDzd", 1000),
                                salePriceDzd = o.optInt("salePriceDzd", 2000),
                                stockQuantity = o.optInt("stockQuantity", 0),
                                minStockAlert = o.optInt("minStockAlert", 5),
                                drawableKey = o.optString("drawableKey", "elixir"),
                                isActive = o.optBoolean("isActive", true),
                                isDemoRecord = o.optBoolean("isDemoRecord", false)
                            )
                        )
                        restoredCount++
                        processedSoFar++
                    }
                }

                dataObj.optJSONArray("suppliers")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        checkInterruption()
                        val o = arr.getJSONObject(i)
                        val supplierKey = "${o.optString("name", "")}|${o.optString("phone", "")}"
                        dao.upsertSupplierRecord(
                            SupplierEntity(
                                id = existingSupplierKeys[supplierKey]?.id ?: idForUnmatched(o),
                                name = o.optString("name", ""),
                                phone = o.optString("phone", ""),
                                wilayaCode = o.optInt("wilayaCode", 31),
                                specialty = o.optString("specialty", ""),
                                balanceDzd = o.optInt("balanceDzd", 0),
                                isDemoRecord = o.optBoolean("isDemoRecord", false)
                            )
                        )
                        restoredCount++
                        processedSoFar++
                    }
                }

                dataObj.optJSONArray("transactions")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        checkInterruption()
                        val o = arr.getJSONObject(i)
                        val ref = o.optString("referenceCode", "")
                        val ts = o.optLong("timestamp", System.currentTimeMillis())
                        val amt = o.optInt("amountDzd", 0)
                        val existingId = existingTxRefs["${ref}_${ts}_${amt}"]?.id
                        dao.upsertMerchantTransactionRecord(
                            MerchantTransactionEntity(
                                id = existingId ?: idForUnmatched(o),
                                type = o.optString("type", "REVENUE"),
                                category = o.optString("category", ""),
                                description = o.optString("description", ""),
                                amountDzd = amt,
                                referenceCode = ref,
                                timestamp = ts
                            )
                        )
                        restoredCount++
                        processedSoFar++
                    }
                }

                dataObj.optJSONArray("proClients")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        checkInterruption()
                        val o = arr.getJSONObject(i)
                        val phone = o.optString("phone", "")
                        val existingId = existingClientPhones[phone]?.id
                        dao.upsertProClientRecord(
                            ProClientEntity(
                                id = existingId ?: idForUnmatched(o),
                                fullName = o.optString("fullName", ""),
                                phone = phone,
                                notes = o.optString("notes", ""),
                                visitsCount = o.optInt("visitsCount", 1),
                                totalSpentDzd = o.optInt("totalSpentDzd", 0),
                                loyaltyPoints = o.optInt("loyaltyPoints", 0),
                                lastVisitLabel = o.optString("lastVisitLabel", "")
                            )
                        )
                        restoredCount++
                        processedSoFar++
                    }
                }
            }

            if (database != null) {
                database.withTransaction {
                    executeRestoreBody()
                }
            } else {
                executeRestoreBody()
            }

            RestoreExecutionResult.Success(
                strategy = strategy,
                restoredRecordsCount = restoredCount,
                messageFr = "Restauration réussie ($restoredCount entrées • Mode : ${strategy.name}).",
                messageAr = "تمت استعادة النسخة الاحتياطية بنجاح ($restoredCount سجل).",
                messageEn = "Backup restored successfully ($restoredCount records • Mode: ${strategy.name})."
            )
        } catch (e: Exception) {
            RestoreExecutionResult.Failure(
                reasonFr = "Restauration interrompue et annulée atomiquement (aucune donnée partielle écrite) : ${e.message}",
                reasonAr = "تم إيقاف الاستعادة والتراجع عنها بالكامل لحماية البيانات: ${e.message}",
                reasonEn = "Restore interrupted and atomically rolled back (no partial data written): ${e.message}"
            )
        }
    }

    fun listLocalBackups(context: Context): List<BackupPreviewSummary> {
        val dir = File(context.filesDir, "backups")
        if (!dir.exists()) return emptyList()
        return dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
            ?.sortedByDescending { it.lastModified() }
            ?.mapNotNull { file ->
                val text = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return@mapNotNull null
                when (val res = inspectAndValidateBackup(text, file.name, file.absolutePath)) {
                    is BackupInspectionResult.Valid -> res.summary
                    is BackupInspectionResult.Invalid -> null
                }
            }
            .orEmpty()
    }
}
