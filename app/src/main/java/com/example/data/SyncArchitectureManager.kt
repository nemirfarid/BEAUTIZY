package com.example.data

import java.util.UUID

/**
 * PHASE O4 — Scalable Offline-First Synchronization Architecture.
 *
 * Design Principles:
 * 1. Room is always the primary local source of truth (100% functional offline at 0 DA).
 * 2. Every mutation is queued in Room's `sync_outbox` table (`SyncOutboxEntity`) with a stable UUID,
 *    entityStableId, createdAt, updatedAt, and explicit syncStatus (`LOCAL_ONLY`, `PENDING_SYNC`, `SYNCED`, `CONFLICT`).
 * 3. Conflict resolution NEVER overwrites newer or pending local edits (`resolveConflictPreserveLocal`).
 * 4. Vendor-independent `RemoteSyncGateway` interface can be connected later to any self-hosted REST API
 *    (e.g., Ktor / Spring Boot / FastAPI + PostgreSQL) without imposing Firebase, Supabase, or paid cloud lock-in.
 * 5. Never pretends a remote server is connected when running in local-only mode.
 */
enum class SyncRecordStatus(val code: String) {
    LOCAL_ONLY("LOCAL_ONLY"),
    PENDING_SYNC("PENDING_SYNC"),
    SYNCED("SYNCED"),
    CONFLICT("CONFLICT")
}

enum class ConflictResolutionOutcome {
    KEEP_LOCAL_MODIFICATION,
    ACCEPT_REMOTE_NON_CONFLICTING,
    FLAGGED_FOR_MANUAL_REVIEW
}

data class SyncConflictDecision(
    val entityStableId: String,
    val outcome: ConflictResolutionOutcome,
    val localUpdatedAt: Long,
    val remoteUpdatedAt: Long,
    val explanationFr: String,
    val explanationAr: String,
    val explanationEn: String
)

data class RemoteSyncBatchResult(
    val isServerConnected: Boolean,
    val pushedCount: Int,
    val pendingCount: Int,
    val conflictsPreservedLocally: Int,
    val statusMessageFr: String,
    val statusMessageAr: String,
    val statusMessageEn: String
)

/**
 * Replaceable, vendor-neutral gateway interface for future self-hosted national backend integration.
 */
interface RemoteSyncGateway {
    val gatewayName: String
    val isRemoteServerConnected: Boolean
    suspend fun pushOutboxBatch(items: List<SyncOutboxEntity>): RemoteSyncBatchResult
}

/**
 * Default 0-DA Offline Gateway: honestly reports that no remote server is connected
 * and preserves all operations safely in the local Room outbox queue.
 */
object OfflineLocalSyncGateway : RemoteSyncGateway {
    override val gatewayName: String = "Local Room Outbox (Aucun serveur distant connecté • 0 DA)"
    override val isRemoteServerConnected: Boolean = false

    override suspend fun pushOutboxBatch(items: List<SyncOutboxEntity>): RemoteSyncBatchResult {
        return RemoteSyncBatchResult(
            isServerConnected = false,
            pushedCount = 0,
            pendingCount = items.size,
            conflictsPreservedLocally = 0,
            statusMessageFr = "Mode local actif : aucun serveur distant configuré. ${items.size} opération(s) conservée(s) dans la file d'attente Room.",
            statusMessageAr = "الوضع المحلي نشط: لا يوجد خادم بعيد متصل. تم الاحتفاظ بـ ${items.size} عملية في قائمة الانتظار المحلية.",
            statusMessageEn = "Local mode active: no remote server connected. ${items.size} operation(s) safely queued in local Room outbox."
        )
    }
}

/**
 * Records mutations as local-only until a remote gateway is explicitly configured.
 * This prevents the outbox from presenting offline work as awaiting server delivery.
 */
internal fun initialSyncStatus(isRemoteConfigured: Boolean): String =
    if (isRemoteConfigured) SyncRecordStatus.PENDING_SYNC.code else SyncRecordStatus.LOCAL_ONLY.code

object SyncArchitectureManager {

    /**
     * Generates a stable, unique identifier for an entity or outbox operation.
     */
    fun generateStableUuid(prefix: String = "bdz"): String {
        return "${prefix}_${UUID.randomUUID()}"
    }

    /**
     * Enqueues a local mutation in Room's `sync_outbox` table so it can be tracked and synchronized
     * when a self-hosted national server is connected in the future.
     */
    suspend fun enqueueLocalOperation(
        dao: BeautizyDao,
        entityType: String,
        entityStableId: String,
        operation: String,
        payloadJson: String,
        actorRole: String,
        isRemoteConfigured: Boolean = false
    ): SyncOutboxEntity {
        val now = System.currentTimeMillis()
        val initialStatus = initialSyncStatus(isRemoteConfigured)
        val item = SyncOutboxEntity(
            uuid = generateStableUuid("sync"),
            entityType = entityType,
            entityStableId = entityStableId,
            operation = operation,
            payloadJson = payloadJson,
            syncStatus = initialStatus,
            actorRole = actorRole,
            createdAt = now,
            updatedAt = now,
            conflictNote = "Créé localement (Source de vérité : Room)"
        )
        dao.upsertSyncOutboxItem(item)
        return item
    }

    suspend fun enqueueLocalOperation(
        dao: BeautizyDao,
        entityTable: String,
        recordUuid: String,
        operationType: String,
        actorRole: String,
        payloadSummary: String
    ): SyncOutboxEntity {
        return enqueueLocalOperation(
            dao = dao,
            entityType = entityTable,
            entityStableId = recordUuid,
            operation = operationType,
            payloadJson = payloadSummary,
            actorRole = actorRole
        )
    }

    /**
     * Conflict resolution rule:
     * NEVER overwrites a local modification that is pending sync or has a timestamp >= remote timestamp.
     */
    fun resolveConflictPreserveLocal(
        entityStableId: String,
        hasLocalPendingEdit: Boolean,
        localUpdatedAt: Long,
        remoteUpdatedAt: Long
    ): SyncConflictDecision {
        return if (hasLocalPendingEdit || localUpdatedAt >= remoteUpdatedAt) {
            SyncConflictDecision(
                entityStableId = entityStableId,
                outcome = ConflictResolutionOutcome.KEEP_LOCAL_MODIFICATION,
                localUpdatedAt = localUpdatedAt,
                remoteUpdatedAt = remoteUpdatedAt,
                explanationFr = "Modification locale préservée (priorité aux données locales non synchronisées).",
                explanationAr = "تم الحفاظ على التعديل المحلي ومنع الكتابة الفوقية.",
                explanationEn = "Local modification preserved (never overwritten by remote)."
            )
        } else {
            SyncConflictDecision(
                entityStableId = entityStableId,
                outcome = ConflictResolutionOutcome.ACCEPT_REMOTE_NON_CONFLICTING,
                localUpdatedAt = localUpdatedAt,
                remoteUpdatedAt = remoteUpdatedAt,
                explanationFr = "Mise à jour distante acceptée sans conflit local.",
                explanationAr = "تم قبول التحديث دون تعارض محلي.",
                explanationEn = "Remote update accepted with no local conflict."
            )
        }
    }

    /**
     * Documented Open REST Contract for future self-hosted deployment (Ktor / FastAPI / PostgreSQL)
     * with zero vendor lock-in.
     */
    val selfHostedArchitectureSpec: List<String> = listOf(
        "POST /api/v1/sync/outbox — Push batch of SyncOutboxEntity (UUID idempotency key)",
        "GET  /api/v1/sync/delta?since={timestamp}&wilaya={code} — Pull non-conflicting delta",
        "GET  /api/v1/territory/wilayas/{code}/communes — Official 58 Wilayas / 1,541 APC registry feed",
        "POST /api/v1/payments/cib-edahabia/intent — Future SATIM/BaridiMob gateway webhook adapter (Non connecté)"
    )
}
