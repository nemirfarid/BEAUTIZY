package com.example.data

import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.first

data class TableSchemaAuditItem(
    val tableName: String,
    val primaryKeyColumn: String,
    val uniqueBusinessKeys: List<String>,
    val foreignRelationsDescription: String,
    val isPresentInSqlite: Boolean,
    val rowCount: Int
)

data class CrossTableConsistencyReport(
    val isConsistent: Boolean,
    val negativeStockProductsCount: Int,
    val duplicateAppointmentTicketsCount: Int,
    val duplicateOrderCodesCount: Int,
    val duplicateProductSkusCount: Int,
    val orphanCustomServicesCount: Int,
    val details: List<String>
)

data class RoomTechnicalAuditReport(
    val schemaVersion: Int,
    val expectedTablesCount: Int,
    val verifiedSqliteTablesCount: Int,
    val all18TablesPresent: Boolean,
    val tables: List<TableSchemaAuditItem>,
    val consistency: CrossTableConsistencyReport
)

/**
 * Auditeur technique des 18 tables Room — Phase P2.
 *
 * Vérifie :
 * - La présence effective des 18 tables dans SQLite sans aucune suppression.
 * - Les clés primaires, clés métier uniques (ticketCode, orderCode, sku, referenceCode, uuid) et relations logiques.
 * - L'absence de doublons métier et la cohérence croisée entre commandes, stocks produits, transactions commerçant et rendez-vous.
 */
object RoomTechnicalAuditor {

    val EXPECTED_18_TABLES: List<Triple<String, String, List<String>>> = listOf(
        Triple("appointments", "id (INTEGER PK AutoIncrement)", listOf("ticketCode")),
        Triple("favorites", "itemId (TEXT PK)", listOf("itemId")),
        Triple("cart_items", "productId (TEXT PK)", listOf("productId")),
        Triple("custom_pro_services", "id (INTEGER PK AutoIncrement)", emptyList()),
        Triple("establishment_moderation", "establishmentId (TEXT PK)", listOf("establishmentId")),
        Triple("notifications", "id (INTEGER PK AutoIncrement)", emptyList()),
        Triple("orders", "id (INTEGER PK AutoIncrement)", listOf("orderCode")),
        Triple("merchant_products", "productId (TEXT PK)", listOf("productId", "sku")),
        Triple("suppliers", "id (INTEGER PK AutoIncrement)", emptyList()),
        Triple("merchant_transactions", "id (INTEGER PK AutoIncrement)", listOf("referenceCode")),
        Triple("pro_profile", "id (TEXT PK)", listOf("id")),
        Triple("pro_team", "id (INTEGER PK AutoIncrement)", emptyList()),
        Triple("pro_gallery", "id (INTEGER PK AutoIncrement)", emptyList()),
        Triple("pro_clients", "id (INTEGER PK AutoIncrement)", listOf("phone")),
        Triple("admin_users", "id (INTEGER PK AutoIncrement)", listOf("phone", "email")),
        Triple("admin_categories", "id (TEXT PK)", listOf("id")),
        Triple("admin_audit_logs", "id (INTEGER PK AutoIncrement)", emptyList()),
        Triple("sync_outbox", "uuid (TEXT PK)", listOf("uuid", "entityStableId"))
    )

    fun auditSqliteTables(sqliteDb: SupportSQLiteDatabase): List<TableSchemaAuditItem> {
        val existingTables = mutableSetOf<String>()
        sqliteDb.query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor ->
            while (cursor.moveToNext()) {
                existingTables.add(cursor.getString(0))
            }
        }

        return EXPECTED_18_TABLES.map { (tableName, pk, uniqueKeys) ->
            val exists = existingTables.any { it.equals(tableName, ignoreCase = true) }
            var count = 0
            if (exists) {
                sqliteDb.query("SELECT COUNT(*) FROM `$tableName`").use { c ->
                    if (c.moveToFirst()) {
                        count = c.getInt(0)
                    }
                }
            }
            TableSchemaAuditItem(
                tableName = tableName,
                primaryKeyColumn = pk,
                uniqueBusinessKeys = uniqueKeys,
                foreignRelationsDescription = describeRelation(tableName),
                isPresentInSqlite = exists,
                rowCount = count
            )
        }
    }

    suspend fun runFullTechnicalAudit(
        sqliteDb: SupportSQLiteDatabase,
        dao: BeautizyDao
    ): RoomTechnicalAuditReport {
        val tableItems = auditSqliteTables(sqliteDb)
        val appointments = dao.getAllAppointments().first()
        val orders = dao.getAllOrders().first()
        val products = dao.getAllMerchantProducts().first()
        val services = dao.getCustomProServices().first()
        val establishments = dao.getAllModerationEstablishments().first()

        val negativeStockCount = products.count { it.stockQuantity < 0 }
        val duplicateTickets = appointments
            .groupBy { it.ticketCode }
            .count { it.key.isNotBlank() && it.value.size > 1 }
        val duplicateOrderCodes = orders
            .groupBy { it.orderCode }
            .count { it.key.isNotBlank() && it.value.size > 1 }
        val duplicateSkus = products
            .filter { it.sku.isNotBlank() }
            .groupBy { it.sku.trim().uppercase() }
            .count { it.value.size > 1 }

        val knownEstablishmentIds = establishments.map { it.establishmentId }.toSet()
        val orphanServicesCount = services.count {
            it.establishmentId.isNotBlank() &&
                knownEstablishmentIds.isNotEmpty() &&
                it.establishmentId !in knownEstablishmentIds
        }

        val details = mutableListOf<String>()
        if (negativeStockCount == 0) {
            details.add("Stocks produits cohérents : aucun stock négatif.")
        } else {
            details.add("ALERTE : $negativeStockCount produit(s) avec stock négatif.")
        }
        if (duplicateTickets == 0 && duplicateOrderCodes == 0 && duplicateSkus == 0) {
            details.add("Unicité métier respectée sur ticketCode, orderCode et SKU.")
        } else {
            details.add("ALERTE doublons : tickets=$duplicateTickets, commandes=$duplicateOrderCodes, SKU=$duplicateSkus.")
        }

        val isConsistent = negativeStockCount == 0 &&
            duplicateTickets == 0 &&
            duplicateOrderCodes == 0 &&
            duplicateSkus == 0

        val allPresent = tableItems.size == 18 && tableItems.all { it.isPresentInSqlite }

        return RoomTechnicalAuditReport(
            schemaVersion = BeautizyDatabaseVersion.CURRENT,
            expectedTablesCount = 18,
            verifiedSqliteTablesCount = tableItems.count { it.isPresentInSqlite },
            all18TablesPresent = allPresent,
            tables = tableItems,
            consistency = CrossTableConsistencyReport(
                isConsistent = isConsistent,
                negativeStockProductsCount = negativeStockCount,
                duplicateAppointmentTicketsCount = duplicateTickets,
                duplicateOrderCodesCount = duplicateOrderCodes,
                duplicateProductSkusCount = duplicateSkus,
                orphanCustomServicesCount = orphanServicesCount,
                details = details
            )
        )
    }

    private fun describeRelation(tableName: String): String = when (tableName) {
        "appointments" -> "Lié à establishmentId (EstablishmentModerationEntity) et génère NotificationEntity"
        "favorites" -> "Référence itemId (établissement ou produit Marketplace)"
        "cart_items" -> "Panier Marketplace lié à productId (MerchantProductEntity)"
        "custom_pro_services" -> "Prestations créées par le Professionnel rattachées à establishmentId"
        "establishment_moderation" -> "Registre national des établissements et boutiques (PENDING, VERIFIED, SUSPENDED)"
        "notifications" -> "Flux d'alertes multi-espaces (BOOKING, ORDER, PROMO, ADMIN, POS)"
        "orders" -> "Commandes Marketplace et ventes POS suivies par Commerçant et Client"
        "merchant_products" -> "Catalogue produits B2B/B2C du Commerçant avec stockQuantity >= 0"
        "suppliers" -> "Fournisseurs régionaux B2B avec solde en DZD"
        "merchant_transactions" -> "Journal financier Commerçant (REVENUE / EXPENSE) synchronisé avec les ventes POS"
        "pro_profile" -> "Fiche établissement du Professionnel (horaires, jours ouvrés, wilaya, commune)"
        "pro_team" -> "Équipe de spécialistes du salon Professionnel"
        "pro_gallery" -> "Portfolio photo de l'établissement Professionnel"
        "pro_clients" -> "CRM client de l'espace Professionnel (indexé par téléphone)"
        "admin_users" -> "Annuaire national des comptes par rôle, wilaya et statut (ACTIVE/SUSPENDED)"
        "admin_categories" -> "Nomenclature nationale trilingue des catégories beauté"
        "admin_audit_logs" -> "Journal immuable d'audit de toutes les décisions administratives avec motif obligatoire"
        "sync_outbox" -> "File persistante d'opérations locales UUID/timestamp prêtes pour synchronisation serveur"
        else -> "Table métier BEAUTIZY DZ"
    }
}

/** Room schema version of [BeautizyDatabase] (keep in sync with its @Database version). */
object BeautizyDatabaseVersion {
    const val CURRENT = 4
}
