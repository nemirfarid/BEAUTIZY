"use strict";

const test = require("node:test");
const assert = require("node:assert/strict");
const { createAdminHttpServer } = require("../src/admin-http");

test("HTTP adapter exposes only a local health route without authenticating", async (t) => {
  const server = createAdminHttpServer({
    adminAuth: { verifyIdToken: async () => { throw new Error("must not be called"); } },
    firestore: {},
    fieldValue: {},
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const address = server.address();
  const base = "http://127.0.0.1:" + address.port;
  const health = await fetch(base + "/health");
  assert.equal(health.status, 200);
  assert.deepEqual(await health.json(), { status: "ok", mode: "admin-backend" });
  const missing = await fetch(base + "/unknown");
  assert.equal(missing.status, 404);
});

test("suspension route rejects an invalid token before touching Firestore", async (t) => {
  let firestoreTouched = false;
  const server = createAdminHttpServer({
    adminAuth: { verifyIdToken: async () => { throw new Error("revoked or invalid"); } },
    firestore: {
      collection() {
        firestoreTouched = true;
        throw new Error("Firestore must not be reached for invalid token");
      },
    },
    fieldValue: {},
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const response = await fetch("http://127.0.0.1:" + server.address().port + "/v1/admin/users/target-uid/suspend", {
    method: "POST",
    headers: { authorization: "Bearer invalid-token", "content-type": "application/json" },
    body: JSON.stringify({
      requestId: "b6d8d2d2-ec11-4a7a-8e30-5c4c57d8d5e1",
      reason: "Motif administratif",
    }),
  });
  assert.equal(response.status, 401);
  assert.deepEqual(await response.json(), { error: "UNAUTHENTICATED", message: "Invalid or revoked token" });
  assert.equal(firestoreTouched, false);
});

test("suspension route rejects a verified identity without an active ADMIN role", async (t) => {
  const server = createAdminHttpServer({
    adminAuth: { verifyIdToken: async () => ({ uid: "ordinary-user" }) },
    firestore: {
      collection(name) {
        assert.equal(name, "roles");
        return { doc(uid) {
          assert.equal(uid, "ordinary-user");
          return { get: async () => ({ exists: true, data: () => ({ active: true, roles: ["CUSTOMER"] }) }) };
        } };
      },
    },
    fieldValue: {},
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const response = await fetch("http://127.0.0.1:" + server.address().port + "/v1/admin/users/target-uid/suspend", {
    method: "POST",
    headers: { authorization: "Bearer valid-but-not-admin", "content-type": "application/json" },
    body: JSON.stringify({ requestId: "b6d8d2d2-ec11-4a7a-8e30-5c4c57d8d5e1", reason: "Motif administratif" }),
  });
  assert.equal(response.status, 403);
  assert.deepEqual(await response.json(), { error: "PERMISSION_DENIED", message: "Active ADMIN role required" });
});
