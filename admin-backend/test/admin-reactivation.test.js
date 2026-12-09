"use strict";

const test = require("node:test");
const assert = require("node:assert/strict");
const { createAdminHttpServer } = require("../src/admin-http");

function fakeFirebase({ authFails = false } = {}) {
  const docs = new Map([
    ["roles/admin-1", { active: true, roles: ["ADMIN"] }],
    ["roles/customer-1", { active: false, roles: ["CUSTOMER"] }],
  ]);
  const refs = new Map();
  const ref = (collection, id) => {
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
        doc(id) { return ref(name, id); },
      };
    },
    async runTransaction(callback) {
      return callback({
        get: async (r) => ({ exists: docs.has(r.key), data: () => docs.get(r.key) }),
        update: (r, patch) => docs.set(r.key, { ...docs.get(r.key), ...patch }),
        create: (r, value) => {
          if (docs.has(r.key)) throw new Error("already exists");
          docs.set(r.key, value);
        },
      });
    },
  };
  const adminAuth = {
    verifyIdToken: async () => ({ uid: "admin-1" }),
    updateUser: async () => {
      if (authFails) throw new Error("Auth temporarily unavailable");
      return { uid: "customer-1", disabled: false };
    },
  };
  const fieldValue = { serverTimestamp: () => "SERVER_TIME" };
  return { firestore, adminAuth, fieldValue, docs };
}

async function postReactivate(t, deps) {
  const server = createAdminHttpServer(deps);
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  return fetch("http://127.0.0.1:" + server.address().port + "/v1/admin/users/customer-1/reactivate", {
    method: "POST",
    headers: { authorization: "Bearer valid-admin-token", "content-type": "application/json" },
    body: JSON.stringify({
      requestId: "c7e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1",
      reason: "Réactivation validée après vérification",
    }),
  });
}

test("reactivation enables Auth first, then activates role and writes immutable audit", async (t) => {
  const deps = fakeFirebase();
  const response = await postReactivate(t, deps);
  assert.equal(response.status, 200);
  assert.deepEqual(await response.json(), {
    requestId: "c7e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1",
    status: "SUCCEEDED",
  });
  assert.equal(deps.docs.get("roles/customer-1").active, true);
  assert.equal(deps.docs.get("roles/customer-1").pendingAdminOperationId, null);
  assert.equal(deps.docs.get("admin_operations/c7e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1").status, "SUCCEEDED");
  assert.equal(deps.docs.get("admin_audit_logs/c7e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1").actorUid, "admin-1");
});

test("Auth failure keeps Firestore role inactive and operation pending for same-key retry", async (t) => {
  const deps = fakeFirebase({ authFails: true });
  const response = await postReactivate(t, deps);
  assert.equal(response.status, 400);
  assert.equal(deps.docs.get("roles/customer-1").active, false);
  assert.equal(deps.docs.get("roles/customer-1").pendingAdminOperationId, "c7e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1");
  assert.equal(deps.docs.get("admin_operations/c7e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1").status, "PENDING");
  assert.equal(deps.docs.has("admin_audit_logs/c7e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1"), false);
});
