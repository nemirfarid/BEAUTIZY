"use strict";

// Durable retry primitive for a trusted scheduler/worker. It only processes
// already-authorized USER_SUSPEND operations reserved by the HTTP endpoint.
function createPendingSuspensionProcessor({ adminAuth, firestore, fieldValue }) {
  if (!adminAuth || !firestore || !fieldValue) {
    throw new TypeError("Firebase Admin Auth, Firestore and FieldValue are required");
  }

  async function processOne(operationRef) {
    const initial = await operationRef.get();
    if (!initial.exists) return { status: "MISSING" };
    const operation = initial.data();
    if (operation.status !== "PENDING") return { status: operation.status };
    if (operation.action !== "USER_SUSPEND" ||
        typeof operation.targetUid !== "string" ||
        typeof operation.actorUid !== "string" ||
        typeof operation.requestId !== "string" ||
        typeof operation.reason !== "string") {
      return { status: "INVALID_OPERATION" };
    }

    // Auth disable is idempotent. A crash after this call but before the
    // Firestore transaction is safe: the next worker attempt repeats it.
    await adminAuth.updateUser(operation.targetUid, { disabled: true });

    const auditRef = firestore.collection("admin_audit_logs").doc(operation.requestId);
    await firestore.runTransaction(async (tx) => {
      const [currentOp, existingAudit] = await Promise.all([
        tx.get(operationRef),
        tx.get(auditRef),
      ]);
      if (!currentOp.exists) return;
      const current = currentOp.data();
      if (current.status === "SUCCEEDED") return;
      if (current.status !== "PENDING" ||
          current.fingerprint !== operation.fingerprint ||
          current.targetUid !== operation.targetUid) {
        throw new Error("FAILED_PRECONDITION: operation changed while retrying");
      }
      const now = fieldValue.serverTimestamp();
      tx.update(operationRef, { status: "SUCCEEDED", completedAt: now });
      if (!existingAudit.exists) {
        tx.create(auditRef, {
          schemaVersion: 1,
          requestId: operation.requestId,
          action: operation.action,
          actorUid: operation.actorUid,
          completedByUid: "SYSTEM_RETRY_WORKER",
          targetType: "USER",
          targetId: operation.targetUid,
          reason: operation.reason,
          status: "SUCCEEDED",
          createdAt: operation.createdAt || now,
          completedAt: now,
        });
      }
    });
    return { status: "SUCCEEDED", requestId: operation.requestId };
  }

  async function processBatch(limit = 50) {
    if (!Number.isInteger(limit) || limit < 1 || limit > 100) {
      throw new TypeError("limit must be an integer from 1 to 100");
    }
    const snapshot = await firestore.collection("admin_operations")
      .where("status", "==", "PENDING")
      .where("action", "==", "USER_SUSPEND")
      .limit(limit)
      .get();
    const results = [];
    for (const doc of snapshot.docs) {
      try {
        results.push(await processOne(doc.ref));
      } catch (error) {
        results.push({
          requestId: doc.id,
          status: "PENDING",
          errorCode: error.code || "RETRYABLE_ERROR",
        });
      }
    }
    return results;
  }

  return { processOne, processBatch };
}

module.exports = { createPendingSuspensionProcessor };
