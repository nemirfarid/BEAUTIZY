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

function moderationFixture({ adminActive = true, establishmentExists = true } = {}) {
  const docs = new Map([
    ["roles/admin-1", { active: adminActive, roles: ["ADMIN"] }],
  ]);
  if (establishmentExists) docs.set("establishments/est-123", { nameFr: "Institut Test", wilayaCode: 31 });
  const refs = new Map();
  const refFor = (collection, id) => {
    const key = collection + "/" + id;
    if (!refs.has(key)) refs.set(key, {
      key,
      get: async () => ({ exists: docs.has(key), data: () => docs.get(key) }),
    });
    return refs.get(key);
  };
  const firestore = {
    collection(name) {
      return {
        doc: (id) => refFor(name, id),
      };
    },
    async runTransaction(callback) {
      return callback({
        get: async (ref) => ({ exists: docs.has(ref.key), data: () => docs.get(ref.key) }),
        update: (ref, value) => docs.set(ref.key, { ...docs.get(ref.key), ...value }),
        create: (ref, value) => {
          if (docs.has(ref.key)) throw new Error("already exists");
          docs.set(ref.key, value);
        },
      });
    },
  };
  const adminAuth = {
    verifyIdToken: async () => ({ uid: "admin-1" }),
  };
  return { docs, firestore, adminAuth, fieldValue: { serverTimestamp: () => "SERVER_TIME" } };
}

async function moderationRequest(t, deps, data, requestId = "a7e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1", expectedVersion = 0) {
  const server = createAdminHttpServer(deps);
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  return fetch("http://127.0.0.1:" + server.address().port + "/v1/admin/establishments/est-123/moderation", {
    method: "POST",
    headers: { authorization: "Bearer admin-token", "content-type": "application/json" },
    body: JSON.stringify({ requestId, reason: "Décision de contrôle réglementaire", expectedVersion, data }),
  });
}

test("establishment moderation writes separate state, operation and immutable before-after audit", async (t) => {
  const deps = moderationFixture();
  const response = await moderationRequest(t, deps, { status: "VERIFIED" });
  assert.equal(response.status, 200, await response.clone().text());
  assert.deepEqual(await response.json(), {
    requestId: "a7e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1",
    status: "SUCCEEDED",
    version: 1,
  });
  assert.deepEqual(deps.docs.get("establishment_moderation/est-123"), {
    establishmentId: "est-123", status: "VERIFIED", version: 1,
    reason: "Décision de contrôle réglementaire", actorUid: "admin-1", updatedAt: "SERVER_TIME",
  });
  assert.equal(deps.docs.get("establishments/est-123").nameFr, "Institut Test");
  assert.equal(deps.docs.get("admin_operations/a7e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1").status, "SUCCEEDED");
  const audit = deps.docs.get("admin_audit_logs/a7e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1");
  assert.deepEqual(audit.before, { status: "PENDING", version: 0 });
  assert.deepEqual(audit.after, { status: "VERIFIED", version: 1 });
});

test("establishment moderation rejects unknown states and unknown payload fields", async (t) => {
  const deps = moderationFixture();
  const response = await moderationRequest(t, deps, { status: "APPROVED", ownerUid: "attacker" });
  assert.equal(response.status, 400);
  assert.equal(deps.docs.has("establishment_moderation/est-123"), false);
});

test("establishment moderation rejects missing public establishments", async (t) => {
  const deps = moderationFixture({ establishmentExists: false });
  const response = await moderationRequest(t, deps, { status: "SUSPENDED" });
  assert.equal(response.status, 404, await response.clone().text());
  assert.equal(deps.docs.has("establishment_moderation/est-123"), false);
});

test("establishment moderation rejects stale versions", async (t) => {
  const deps = moderationFixture();
  deps.docs.set("establishment_moderation/est-123", { status: "PENDING", version: 3 });
  const response = await moderationRequest(t, deps, { status: "SUSPENDED" },
    "b7e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1", 2);
  assert.equal(response.status, 409);
  assert.equal(deps.docs.get("establishment_moderation/est-123").status, "PENDING");
});

test("establishment moderation rechecks active ADMIN role in transaction", async (t) => {
  const deps = moderationFixture({ adminActive: false });
  const response = await moderationRequest(t, deps, { status: "SUSPENDED" });
  assert.equal(response.status, 403);
  assert.equal(deps.docs.has("establishment_moderation/est-123"), false);
});

test("establishment moderation refuses malformed existing state rather than overwriting it", async (t) => {
  const deps = moderationFixture();
  deps.docs.set("establishment_moderation/est-123", { status: "APPROVED", version: "old" });
  const response = await moderationRequest(t, deps, { status: "VERIFIED" });
  assert.equal(response.status, 409);
  assert.deepEqual(deps.docs.get("establishment_moderation/est-123"), { status: "APPROVED", version: "old" });
});

test("establishment moderation is idempotent for the same request ID and payload", async (t) => {
  const deps = moderationFixture();
  const first = await moderationRequest(t, deps, { status: "VERIFIED" });
  assert.equal(first.status, 200);
  const second = await moderationRequest(t, deps, { status: "VERIFIED" });
  assert.equal(second.status, 200);
  assert.equal(deps.docs.get("establishment_moderation/est-123").version, 1);
});

test("establishment moderation rejects a reused request ID with a different payload", async (t) => {
  const deps = moderationFixture();
  await moderationRequest(t, deps, { status: "VERIFIED" });
  const second = await moderationRequest(t, deps, { status: "SUSPENDED" });
  assert.equal(second.status, 409);
  assert.equal(deps.docs.get("establishment_moderation/est-123").status, "VERIFIED");
});

async function categoryRequest(t, deps, data, expectedVersion, requestId = "c7e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1") {
  const server = createAdminHttpServer(deps);
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  return fetch("http://127.0.0.1:" + server.address().port + "/v1/admin/categories/cat_test", {
    method: "PUT",
    headers: { authorization: "Bearer admin-token", "content-type": "application/json" },
    body: JSON.stringify({
      requestId, reason: "Décision de catalogue national",
      expectedVersion, data,
    }),
  });
}

const validCategory = (overrides = {}) => ({
  nameFr: "Coiffure signature",
  nameAr: "تصفيف الشعر",
  nameEn: "Signature Hair",
  isActive: true,
  sortOrder: 4,
  ...overrides,
});

test("category upsert creates a versioned Firestore record and immutable audit", async (t) => {
  const deps = moderationFixture();
  const response = await categoryRequest(t, deps, validCategory(), 0);
  assert.equal(response.status, 200, await response.text());
  assert.deepEqual(deps.docs.get("admin_categories/cat_test"), {
    ...validCategory(), version: 1, updatedAt: "SERVER_TIME",
    updatedByUid: "admin-1", createdAt: "SERVER_TIME",
  });
  const audit = deps.docs.get("admin_audit_logs/c7e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1");
  assert.equal(audit.before, null);
  assert.deepEqual(audit.after, { ...validCategory(), version: 1 });
});

test("category upsert updates an existing category only at the expected version", async (t) => {
  const deps = moderationFixture();
  deps.docs.set("admin_categories/cat_test", {
    ...validCategory(), version: 1, createdAt: "CREATED", updatedAt: "OLD",
  });
  const response = await categoryRequest(t, deps, validCategory({ isActive: false, sortOrder: 5 }), 1,
    "d7e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1");
  assert.equal(response.status, 200, await response.text());
  const saved = deps.docs.get("admin_categories/cat_test");
  assert.equal(saved.version, 2);
  assert.equal(saved.isActive, false);
  assert.equal(saved.createdAt, "CREATED");
  assert.deepEqual(deps.docs.get("admin_audit_logs/d7e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1").before, {
    nameFr: "Coiffure signature", nameAr: "تصفيف الشعر", nameEn: "Signature Hair",
    isActive: true, sortOrder: 4, version: 1,
  });
});

test("category upsert rejects stale versions and malformed existing documents", async (t) => {
  const deps = moderationFixture();
  deps.docs.set("admin_categories/cat_test", { ...validCategory(), version: 3 });
  const stale = await categoryRequest(t, deps, validCategory(), 2,
    "e7e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1");
  assert.equal(stale.status, 409);
  deps.docs.set("admin_categories/cat_test", { nameFr: "Broken", version: "1" });
  const malformed = await categoryRequest(t, deps, validCategory(), 1,
    "f7e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1");
  assert.equal(malformed.status, 409);
  assert.deepEqual(deps.docs.get("admin_categories/cat_test"), { nameFr: "Broken", version: "1" });
});

test("category upsert rejects invalid names, payload fields and missing expectedVersion", async (t) => {
  const deps = moderationFixture();
  const invalid = await categoryRequest(t, deps, validCategory({ nameFr: " " , hidden: true }), 0);
  assert.equal(invalid.status, 400);
  const missingVersion = await categoryRequest(t, deps, validCategory(), undefined,
    "a8e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1");
  assert.equal(missingVersion.status, 400);
  assert.equal(deps.docs.has("admin_categories/cat_test"), false);
});

test("category upsert is idempotent and rejects request ID reuse with changed data", async (t) => {
  const deps = moderationFixture();
  const requestId = "b8e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1";
  const first = await categoryRequest(t, deps, validCategory(), 0, requestId);
  assert.equal(first.status, 200);
  const retry = await categoryRequest(t, deps, validCategory(), 0, requestId);
  assert.equal(retry.status, 200);
  assert.equal(deps.docs.get("admin_categories/cat_test").version, 1);
  const changed = await categoryRequest(t, deps, validCategory({ isActive: false }), 0, requestId);
  assert.equal(changed.status, 409);
  assert.equal(deps.docs.get("admin_categories/cat_test").isActive, true);
});

test("audit endpoint requires an active ADMIN identity before reading logs", async (t) => {
  let firestoreTouched = false;
  const server = createAdminHttpServer({
    adminAuth: { verifyIdToken: async () => { throw new Error("invalid token"); } },
    firestore: {
      collection() {
        firestoreTouched = true;
        throw new Error("Firestore must not be queried for an invalid token");
      },
    },
    fieldValue: {},
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const response = await fetch("http://127.0.0.1:" + server.address().port + "/v1/admin/audit?limit=10", {
    headers: { authorization: "Bearer invalid-token" },
  });
  assert.equal(response.status, 401);
  assert.equal(firestoreTouched, false);
});

test("admin rate limit returns 429 and Retry-After after the configured IP quota", async (t) => {
  const server = createAdminHttpServer({
    adminAuth: { verifyIdToken: async () => ({ uid: "rate-admin" }) },
    firestore: { collection: () => ({ doc: () => ({
      get: async () => ({ exists: true, data: () => ({ active: true, roles: ["ADMIN"] }) }),
    }) }) },
    fieldValue: {},
    rateLimit: { windowMs: 60_000, ipLimit: 1, uidLimit: 10 },
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const url = "http://127.0.0.1:" + server.address().port + "/v1/admin/audit";
  const headers = { authorization: "Bearer valid-admin-token" };
  const first = await fetch(url, { headers });
  assert.equal(first.status, 400); // Authenticated; the minimal fixture has no audit query implementation.
  const second = await fetch(url, { headers });
  assert.equal(second.status, 429);
  assert.equal((await second.json()).error, "RATE_LIMITED");
  assert.ok(Number(second.headers.get("retry-after")) >= 1);
});

test("App Check enforcement fails closed before Firebase Auth or Firestore access", async (t) => {
  let authTouched = false;
  let firestoreTouched = false;
  let appCheckCalls = 0;
  const server = createAdminHttpServer({
    adminAuth: { verifyIdToken: async () => { authTouched = true; return { uid: "admin" }; } },
    firestore: { collection() { firestoreTouched = true; throw new Error("must not query"); } },
    fieldValue: {},
    appCheck: { verifyToken: async () => { appCheckCalls += 1; throw new Error("invalid app token"); } },
    requireAppCheck: true,
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const url = "http://127.0.0.1:" + server.address().port + "/v1/admin/audit";
  const missing = await fetch(url, { headers: { authorization: "Bearer admin-token" } });
  assert.equal(missing.status, 401);
  assert.equal((await missing.json()).error, "APP_CHECK_REQUIRED");
  const invalid = await fetch(url, {
    headers: { authorization: "Bearer admin-token", "x-firebase-appcheck": "invalid-app-token" },
  });
  assert.equal(invalid.status, 401);
  assert.equal((await invalid.json()).error, "APP_CHECK_INVALID");
  assert.equal(appCheckCalls, 1);
  assert.equal(authTouched, false);
  assert.equal(firestoreTouched, false);
});

test("App Check enforcement cannot be enabled without a verifier", () => {
  assert.throws(() => createAdminHttpServer({
    adminAuth: { verifyIdToken: async () => ({ uid: "admin" }) },
    firestore: {},
    fieldValue: {},
    requireAppCheck: true,
  }), /App Check verifier is required/);
});

test("per-UID quota is enforced after token verification but before Firestore role reads", async (t) => {
  let roleReads = 0;
  const server = createAdminHttpServer({
    adminAuth: { verifyIdToken: async () => ({ uid: "uid-limited-admin" }) },
    firestore: { collection: () => ({ doc: () => ({
      get: async () => {
        roleReads += 1;
        return { exists: true, data: () => ({ active: true, roles: ["ADMIN"] }) };
      },
    }) }) },
    fieldValue: {},
    rateLimit: { windowMs: 60_000, ipLimit: 10, uidLimit: 1 },
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const url = "http://127.0.0.1:" + server.address().port + "/v1/admin/audit";
  const headers = { authorization: "Bearer valid-admin-token" };
  await fetch(url, { headers });
  const second = await fetch(url, { headers });
  assert.equal(second.status, 429);
  assert.equal((await second.json()).error, "RATE_LIMITED");
  assert.equal(roleReads, 1);
});

test("audit reader rejects malformed cursors before querying the audit collection", async (t) => {
  const server = createAdminHttpServer({
    adminAuth: { verifyIdToken: async () => ({ uid: "cursor-admin" }) },
    firestore: {
      collection(name) {
        if (name === "roles") return { doc: () => ({
          get: async () => ({ exists: true, data: () => ({ active: true, roles: ["ADMIN"] }) }),
        }) };
        throw new Error("Audit collection must not be queried for malformed cursor");
      },
    },
    fieldValue: {},
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  const response = await fetch("http://127.0.0.1:" + server.address().port +
    "/v1/admin/audit?cursor=not%20base64!!", {
    headers: { authorization: "Bearer valid-admin-token" },
  });
  assert.equal(response.status, 400);
  assert.equal((await response.json()).error, "INVALID_ARGUMENT");
});
