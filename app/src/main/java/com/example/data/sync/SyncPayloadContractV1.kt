package com.example.data.sync

import java.util.UUID

/**
 * Typed, local-only representation of the proposed Sync Payload Contract V1.
 *
 * This is deliberately NOT a JSON parser/serializer, outbox adapter, or network client.
 * It accepts only the three candidate payload shapes documented in
 * app/SYNC_PAYLOAD_CONTRACT_V1.md. Server authorization remains mandatory.
 */
data class SyncPayloadEnvelopeV1(
    val schemaVersion: Int,
    val operationId: String,
    val entity: SyncPayloadEntityV1,
    val operation: String,
    val occurredAt: String,
    val data: SyncPayloadDataV1
)

data class SyncPayloadEntityV1(
    val type: String,
    val id: String
)

sealed interface SyncPayloadDataV1

data class CategoryUpsertDataV1(
    val nameFr: String,
    val nameAr: String?,
    val nameEn: String?,
    val isActive: Boolean,
    val sortOrder: Int
) : SyncPayloadDataV1

data class CategoryToggleDataV1(val isActive: Boolean) : SyncPayloadDataV1

data class EstablishmentModerationDataV1(val status: String) : SyncPayloadDataV1

enum class SyncPayloadValidationErrorV1 {
    UNSUPPORTED_VERSION,
    INVALID_OPERATION_ID,
    INVALID_ENTITY_ID,
    INVALID_OCCURRED_AT,
    OPERATION_ENTITY_MISMATCH,
    INVALID_DATA,
    UNSUPPORTED_OPERATION
}

sealed interface SyncPayloadValidationResultV1 {
    data object Valid : SyncPayloadValidationResultV1
    data class Invalid(val error: SyncPayloadValidationErrorV1) : SyncPayloadValidationResultV1
}

/**
 * Validates only typed candidate objects. It does not establish permission to transmit them.
 * The moderation values mirror the existing Room model's documented status vocabulary.
 */
object SyncPayloadValidatorV1 {
    private val entityIdPattern = Regex("^[A-Za-z0-9][A-Za-z0-9._:-]{0,127}$")
    private val timestampPattern =
        Regex("^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(?:\\.\\d{1,9})?(?:Z|[+-]\\d{2}:\\d{2})$")
    private val establishmentStatuses = setOf("PENDING", "VERIFIED", "SUSPENDED")

    fun validate(envelope: SyncPayloadEnvelopeV1): SyncPayloadValidationResultV1 {
        if (envelope.schemaVersion != 1) return invalid(SyncPayloadValidationErrorV1.UNSUPPORTED_VERSION)

        val parsedId = try {
            UUID.fromString(envelope.operationId)
        } catch (_: IllegalArgumentException) {
            return invalid(SyncPayloadValidationErrorV1.INVALID_OPERATION_ID)
        }
        if (parsedId.toString() != envelope.operationId.lowercase()) {
            return invalid(SyncPayloadValidationErrorV1.INVALID_OPERATION_ID)
        }

        if (!entityIdPattern.matches(envelope.entity.id)) {
            return invalid(SyncPayloadValidationErrorV1.INVALID_ENTITY_ID)
        }
        if (!timestampPattern.matches(envelope.occurredAt)) {
            return invalid(SyncPayloadValidationErrorV1.INVALID_OCCURRED_AT)
        }

        return when (envelope.operation) {
            "category.upsert" -> {
                if (envelope.entity.type != "category" || envelope.data !is CategoryUpsertDataV1) {
                    invalid(SyncPayloadValidationErrorV1.OPERATION_ENTITY_MISMATCH)
                } else if (!isValidCategoryUpsert(envelope.data)) {
                    invalid(SyncPayloadValidationErrorV1.INVALID_DATA)
                } else {
                    SyncPayloadValidationResultV1.Valid
                }
            }
            "category.toggle" -> if (
                envelope.entity.type == "category" && envelope.data is CategoryToggleDataV1
            ) SyncPayloadValidationResultV1.Valid
            else invalid(SyncPayloadValidationErrorV1.OPERATION_ENTITY_MISMATCH)

            "establishment.moderation" -> {
                if (envelope.entity.type != "establishment" ||
                    envelope.data !is EstablishmentModerationDataV1
                ) {
                    invalid(SyncPayloadValidationErrorV1.OPERATION_ENTITY_MISMATCH)
                } else if (envelope.data.status !in establishmentStatuses) {
                    invalid(SyncPayloadValidationErrorV1.INVALID_DATA)
                } else {
                    SyncPayloadValidationResultV1.Valid
                }
            }
            else -> invalid(SyncPayloadValidationErrorV1.UNSUPPORTED_OPERATION)
        }
    }

    private fun isValidCategoryUpsert(data: CategoryUpsertDataV1): Boolean =
        data.nameFr.isNotBlank() &&
            data.nameFr.length <= 120 &&
            data.nameAr.orEmpty().length <= 120 &&
            data.nameEn.orEmpty().length <= 120 &&
            data.sortOrder in 0..100_000

    private fun invalid(error: SyncPayloadValidationErrorV1) =
        SyncPayloadValidationResultV1.Invalid(error)
}
