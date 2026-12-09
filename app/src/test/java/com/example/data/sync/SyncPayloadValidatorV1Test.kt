package com.example.data.sync

import org.junit.Assert.assertEquals
import org.junit.Test

class SyncPayloadValidatorV1Test {
    private fun envelope(
        operation: String = "category.upsert",
        entityType: String = "category",
        data: SyncPayloadDataV1 = CategoryUpsertDataV1("Coiffure", "حلاقة", "Hair", true, 10),
        schemaVersion: Int = 1,
        operationId: String = "550e8400-e29b-41d4-a716-446655440000",
        entityId: String = "category-123",
        occurredAt: String = "2026-12-09T18:00:00Z"
    ) = SyncPayloadEnvelopeV1(
        schemaVersion, operationId, SyncPayloadEntityV1(entityType, entityId),
        operation, occurredAt, data
    )

    @Test
    fun acceptsDocumentedCategoryUpsertShape() {
        assertEquals(SyncPayloadValidationResultV1.Valid,
            SyncPayloadValidatorV1.validate(envelope()))
    }

    @Test
    fun acceptsCategoryToggleAndKnownModerationStatuses() {
        assertEquals(SyncPayloadValidationResultV1.Valid,
            SyncPayloadValidatorV1.validate(envelope(
                operation = "category.toggle",
                data = CategoryToggleDataV1(false)
            )))
        listOf("PENDING", "VERIFIED", "SUSPENDED").forEach { status ->
            assertEquals(
                SyncPayloadValidationResultV1.Valid,
                SyncPayloadValidatorV1.validate(envelope(
                    operation = "establishment.moderation",
                    entityType = "establishment",
                    data = EstablishmentModerationDataV1(status)
                ))
            )
        }
    }

    @Test
    fun rejectsUnknownSchemaVersionAndInvalidOperationId() {
        assertEquals(
            SyncPayloadValidationErrorV1.UNSUPPORTED_VERSION,
            (SyncPayloadValidatorV1.validate(envelope(schemaVersion = 2)) as
                SyncPayloadValidationResultV1.Invalid).error
        )
        assertEquals(
            SyncPayloadValidationErrorV1.INVALID_OPERATION_ID,
            (SyncPayloadValidatorV1.validate(envelope(operationId = "not-a-uuid")) as
                SyncPayloadValidationResultV1.Invalid).error
        )
    }

    @Test
    fun rejectsInvalidEntityIdAndTimestamp() {
        assertEquals(
            SyncPayloadValidationErrorV1.INVALID_ENTITY_ID,
            (SyncPayloadValidatorV1.validate(envelope(entityId = "../category")) as
                SyncPayloadValidationResultV1.Invalid).error
        )
        assertEquals(
            SyncPayloadValidationErrorV1.INVALID_OCCURRED_AT,
            (SyncPayloadValidatorV1.validate(envelope(occurredAt = "yesterday")) as
                SyncPayloadValidationResultV1.Invalid).error
        )
    }

    @Test
    fun rejectsOperationEntityAndPayloadMismatches() {
        assertEquals(
            SyncPayloadValidationErrorV1.OPERATION_ENTITY_MISMATCH,
            (SyncPayloadValidatorV1.validate(envelope(
                operation = "category.toggle",
                data = CategoryUpsertDataV1("Coiffure", null, null, true, 1)
            )) as SyncPayloadValidationResultV1.Invalid).error
        )
        assertEquals(
            SyncPayloadValidationErrorV1.OPERATION_ENTITY_MISMATCH,
            (SyncPayloadValidatorV1.validate(envelope(
                operation = "establishment.moderation",
                entityType = "category",
                data = EstablishmentModerationDataV1("VERIFIED")
            )) as SyncPayloadValidationResultV1.Invalid).error
        )
    }

    @Test
    fun rejectsInvalidCategoryData() {
        val blankLabel = envelope(data = CategoryUpsertDataV1(" ", null, null, true, 1))
        val longLabel = envelope(data = CategoryUpsertDataV1("x".repeat(121), null, null, true, 1))
        val invalidOrder = envelope(data = CategoryUpsertDataV1("Coiffure", null, null, true, -1))

        listOf(blankLabel, longLabel, invalidOrder).forEach { candidate ->
            assertEquals(
                SyncPayloadValidationErrorV1.INVALID_DATA,
                (SyncPayloadValidatorV1.validate(candidate) as
                    SyncPayloadValidationResultV1.Invalid).error
            )
        }
    }

    @Test
    fun rejectsUnknownOperationsAndUnknownModerationStatuses() {
        assertEquals(
            SyncPayloadValidationErrorV1.UNSUPPORTED_OPERATION,
            (SyncPayloadValidatorV1.validate(envelope(operation = "order.create")) as
                SyncPayloadValidationResultV1.Invalid).error
        )
        assertEquals(
            SyncPayloadValidationErrorV1.INVALID_DATA,
            (SyncPayloadValidatorV1.validate(envelope(
                operation = "establishment.moderation",
                entityType = "establishment",
                data = EstablishmentModerationDataV1("APPROVED")
            )) as SyncPayloadValidationResultV1.Invalid).error
        )
    }
}
