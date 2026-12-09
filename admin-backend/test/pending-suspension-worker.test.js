"use strict";

const test = require("node:test");
const assert = require("node:assert/strict");
const { createPendingSuspensionProcessor } = require("../src/pending-suspension-worker");

function setup({ authFails = false, alreadySucceeded = false, auditExists = false } = {}) {
  const writes = [];
  const operation = {
    requestId: "b6d8d2d2-ec11-4a7a-8e30-5c4c57d8d5e1",
    fingerprint: "a".repeat(64),
    action: "USER_SUSPEND",
    actorUid: "original-admin",
    targetUid: "target-user",
    reason: "Motif administratif",
    status: alreadySucceeded ? "SUCCEEDED" : "PENDING",
    createdAt: "created-at",
  };
  const operationRef = {
    get: async () => ({ exists: true, data: () => operation }),
  };
  const auditRef = { path: "admin_audit_logs/" + operation.requestId };
  const firestore = {
    collection(name) {
      if (name === "admin_audit_logs") return { doc: () => auditRef };
      throw new Error("unexpected collection " + name);
    },
    runTransaction: async (callback) => callback({
      get: async (ref) => ref === operationRef
        ? { exists: true, data: () => operation }
        : { exists: auditExists, data: () => ({}) },
      update: (ref, value) => writes.push({ type: "update", ref, value }),
      create: (ref, value) => writes.push({ type: "create", ref, value }),
    }),
  };
  const authCalls = [];
  const adminAuth = {
    updateUser: async (...args) => {
      authCalls.push(args);
      if (authFails) throw Object.assign(new Error("Auth unavailable"), { code: "auth/internal-error" });
      return { uid: args[0] };
    },
  };
  const fieldValue = { serverTimestamp: () => "SERVER_TIME" };
  const worker = createPendingSuspensionProcessor({ adminAuth, firestore, fieldValue });
  return { worker, writes, authCalls, operation, operationRef };
}

test("retry disables Auth and writes immutable audit attributed to original admin", async () => {
  const s = setup();
  const result = await s.worker.processOne(s.operationRef);
  assert.equal(result.status, "SUCCEEDED");
  assert.deepEqual(s.authCalls, [["target-user", { disabled: true }]]);
  assert.equal(s.writes[0].type, "update");
  assert.equal(s.writes[1].type, "create");
  assert.equal(s.writes[1].value.actorUid, "original-admin");
  assert.equal(s.writes[1].value.completedByUid, "SYSTEM_RETRY_WORKER");
});

test("Auth failure leaves operation pending and does not write success audit", async () => {
  const s = setup({ authFails: true });
  await assert.rejects(() => s.worker.processOne(s.operationRef), /Auth unavailable/);
  assert.equal(s.writes.length, 0);
});

test("already completed operation is a no-op", async () => {
  const s = setup({ alreadySucceeded: true });
  const result = await s.worker.processOne(s.operationRef);
  assert.equal(result.status, "SUCCEEDED");
  assert.equal(s.authCalls.length, 0);
  assert.equal(s.writes.length, 0);
});

test("does not duplicate an existing immutable audit record", async () => {
  const s = setup({ auditExists: true });
  await s.worker.processOne(s.operationRef);
  assert.equal(s.writes.length, 1);
  assert.equal(s.writes[0].type, "update");
});
