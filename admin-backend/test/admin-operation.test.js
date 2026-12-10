"use strict";

const test = require("node:test");
const assert = require("node:assert/strict");
const {
  normalizeAdminRequest,
  reserveOperation,
  transitionOperation,
} = require("../src/admin-operation");

const valid = () => ({
  requestId: "b6d8d2d2-ec11-4a7a-8e30-5c4c57d8d5e1",
  action: "USER_SUSPEND",
  targetType: "USER",
  targetId: "firebase-uid-123",
  reason: "Fraude signalée",
  expectedVersion: 2,
  data: {},
});

test("normalizes and fingerprints a valid administrative request", () => {
  const request = normalizeAdminRequest(valid());
  assert.equal(request.reason, "Fraude signalée");
  assert.match(request.fingerprint, /^[a-f0-9]{64}$/);
});

test("rejects missing/short reasons, unknown actions and client-owned audit fields", () => {
  assert.throws(() => normalizeAdminRequest({ ...valid(), reason: " x " }), /reason/);
  assert.throws(() => normalizeAdminRequest({ ...valid(), action: "DELETE_DATABASE" }), /action/);
  assert.throws(() => normalizeAdminRequest({ ...valid(), data: { actorUid: "forged" } }), /server-owned/);
  assert.throws(() => normalizeAdminRequest({ ...valid(), targetId: "../admin" }), /targetId/);
});

test("allows action-owned status data for establishment moderation", () => {
  const request = normalizeAdminRequest({
    ...valid(),
    action: "ESTABLISHMENT_MODERATE",
    targetType: "ESTABLISHMENT",
    targetId: "establishment-123",
    data: { status: "VERIFIED" },
  });
  assert.equal(request.data.status, "VERIFIED");
  assert.throws(() => normalizeAdminRequest({ ...valid(), data: { status: "VERIFIED" } }), /unsupported or server-owned/);
});

test("reserves an operation once and returns the same operation for an identical retry", () => {
  const request = normalizeAdminRequest(valid());
  const first = reserveOperation(null, request);
  const retry = reserveOperation(first.operation, request);
  assert.equal(first.created, true);
  assert.equal(retry.created, false);
  assert.equal(retry.operation.status, "PENDING");
});

test("rejects idempotency-key reuse with a different payload", () => {
  const request = normalizeAdminRequest(valid());
  const first = reserveOperation(null, request);
  const changed = normalizeAdminRequest({ ...valid(), reason: "Motif différent" });
  assert.throws(() => reserveOperation(first.operation, changed), /reused with different payload/);
});

test("allows only one terminal transition and makes an identical terminal retry harmless", () => {
  const pending = reserveOperation(null, normalizeAdminRequest(valid())).operation;
  const done = transitionOperation(pending, "SUCCEEDED");
  assert.equal(done.status, "SUCCEEDED");
  assert.equal(transitionOperation(done, "SUCCEEDED"), done);
  assert.throws(() => transitionOperation(done, "FAILED", "REMOTE_ERROR"), /terminal operation/);
});

test("requires a stable failure code and rejects failure codes on success", () => {
  const pending = reserveOperation(null, normalizeAdminRequest(valid())).operation;
  assert.throws(() => transitionOperation(pending, "FAILED"), /failureCode required/);
  assert.throws(() => transitionOperation(pending, "SUCCEEDED", "OK"), /cannot have failureCode/);
  assert.equal(transitionOperation(pending, "FAILED", "REMOTE_ERROR").failureCode, "REMOTE_ERROR");
});
