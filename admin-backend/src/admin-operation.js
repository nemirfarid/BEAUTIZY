"use strict";

const { createHash } = require("node:crypto");

const ACTIONS = new Set([
  "USER_SUSPEND",
  "USER_REACTIVATE",
  "ROLE_GRANT",
  "ROLE_REVOKE",
  "ESTABLISHMENT_MODERATE",
  "CATEGORY_UPSERT",
]);

const STATES = new Set(["PENDING", "SUCCEEDED", "FAILED"]);

function normalizeAdminRequest(input) {
  if (!input || typeof input !== "object" || Array.isArray(input)) {
    throw new TypeError("INVALID_ARGUMENT: request must be an object");
  }
  const { requestId, action, targetType, targetId, reason, expectedVersion = null, data = {} } = input;
  if (typeof requestId !== "string" ||
      !/^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i.test(requestId)) {
    throw new TypeError("INVALID_ARGUMENT: requestId must be a UUID v4");
  }
  if (!ACTIONS.has(action)) throw new TypeError("INVALID_ARGUMENT: unsupported action");
  if (typeof targetType !== "string" || !/^[A-Z_]{2,40}$/.test(targetType)) {
    throw new TypeError("INVALID_ARGUMENT: invalid targetType");
  }
  if (typeof targetId !== "string" || targetId.trim().length < 1 ||
      targetId.length > 128 || /[\/\\]/.test(targetId)) {
    throw new TypeError("INVALID_ARGUMENT: invalid targetId");
  }
  const cleanReason = typeof reason === "string" ? reason.trim() : "";
  if (cleanReason.length < 4 || cleanReason.length > 500) {
    throw new TypeError("INVALID_ARGUMENT: reason must contain 4 to 500 characters");
  }
  if (expectedVersion !== null &&
      (!Number.isSafeInteger(expectedVersion) || expectedVersion < 0)) {
    throw new TypeError("INVALID_ARGUMENT: expectedVersion must be a non-negative integer");
  }
  if (!data || typeof data !== "object" || Array.isArray(data)) {
    throw new TypeError("INVALID_ARGUMENT: data must be an object");
  }
  // The caller must pass a server-validated allow-listed data shape per action.
  // Identity, actor, operation result and timestamps are deliberately not accepted here.
  // "status" is action data for establishment moderation; action handlers validate its enum.
  for (const forbidden of ["actorUid", "actorRole", "createdAt", "completedAt", "result"]) {
    if (Object.hasOwn(data, forbidden)) {
      throw new TypeError("INVALID_ARGUMENT: server-owned field in data: " + forbidden);
    }
  }
  const canonical = {
    requestId, action, targetType, targetId, reason: cleanReason, expectedVersion, data,
  };
  const fingerprint = createHash("sha256").update(JSON.stringify(canonical)).digest("hex");
  return Object.freeze({ ...canonical, fingerprint });
}

function reserveOperation(existing, request) {
  if (!request || typeof request.fingerprint !== "string") {
    throw new TypeError("INVALID_ARGUMENT: normalized request required");
  }
  if (existing) {
    if (existing.requestId !== request.requestId) {
      throw new Error("CONFLICT: operation key mismatch");
    }
    if (existing.fingerprint !== request.fingerprint) {
      throw new Error("CONFLICT: requestId reused with different payload");
    }
    return { operation: existing, created: false };
  }
  const operation = Object.freeze({
    requestId: request.requestId,
    fingerprint: request.fingerprint,
    action: request.action,
    targetType: request.targetType,
    targetId: request.targetId,
    reason: request.reason,
    status: "PENDING",
  });
  return { operation, created: true };
}

function transitionOperation(operation, nextStatus, failureCode = null) {
  if (!operation || !STATES.has(operation.status) ||
      !["SUCCEEDED", "FAILED"].includes(nextStatus)) {
    throw new TypeError("INVALID_ARGUMENT: invalid operation transition");
  }
  if (operation.status !== "PENDING") {
    if (operation.status === nextStatus && (operation.failureCode || null) === failureCode) {
      return operation;
    }
    throw new Error("FAILED_PRECONDITION: terminal operation cannot be changed");
  }
  if (nextStatus === "FAILED" &&
      (typeof failureCode !== "string" || !/^[A-Z_]{2,40}$/.test(failureCode))) {
    throw new TypeError("INVALID_ARGUMENT: failureCode required for FAILED");
  }
  if (nextStatus === "SUCCEEDED" && failureCode !== null) {
    throw new TypeError("INVALID_ARGUMENT: successful operation cannot have failureCode");
  }
  return Object.freeze({ ...operation, status: nextStatus, failureCode });
}

module.exports = { ACTIONS, normalizeAdminRequest, reserveOperation, transitionOperation };
