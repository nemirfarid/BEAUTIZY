"use strict";

const test = require("node:test");
const assert = require("node:assert/strict");
const { createAdminHttpServer } = require("../src/admin-http");

function fixture({ adminCount = 2, authTargetDisabled = false, authTargetMissing = false } = {}) {
  let adminQuerySizeOverride = null;
  const docs = new Map();
  docs.set("roles/admin-1", { active: true, roles: ["ADMIN"], establishmentIds: [], merchantShopIds: [], adminVersion: 0 });
  if (adminCount > 1) docs.set("roles/admin-2", { active: true, roles: ["ADMIN"], establishmentIds: [], merchantShopIds: [], adminVersion: 0 });
  docs.set("roles/user-1", { active: true, roles: ["PROFESSIONAL"], establishmentIds: ["salon-1"], merchantShopIds: [], adminVersion: 2 });
  const refs = new Map();
  function docRef(collection, id) {
    const key = collection + "/" + id;
    if (!refs.has(key)) refs.set(key, {
      key,
      get: async () => ({ exists: docs.has(key), data: () => docs.get(key) }),
    });
    return refs.get(key);
  }
  const rolesCollection = {
    doc: (id) => docRef("roles", id),
    where(field, op, value) {
      return {
        where(field2, op2, value2) {
          return {
            __query: true,
            matches(data) {
              return data && data[field] === value && Array.isArray(data[field2]) && data[field2].includes(value2);
            },
          };
        },
      };
    },
  };
  const firestore = {
    collection(name) {
      if (name === "roles") return rolesCollection;
      return { doc: (id) => docRef(name, id) };
    },
    async runTransaction(callback) {
      return callback({
        get: async (ref) => {
          if (ref.__query) {
            const matches = [...docs.values()].filter(ref.matches);
            return { size: adminQuerySizeOverride === null ? matches.length : adminQuerySizeOverride, docs: matches };
          }
          return { exists: docs.has(ref.key), data: () => docs.get(ref.key) };
        },
        update: (ref, patch) => docs.set(ref.key, { ...docs.get(ref.key), ...patch }),
        create: (ref, value) => {
          if (docs.has(ref.key)) throw new Error("already exists");
          docs.set(ref.key, value);
        },
      });
    },
  };
  const adminAuth = {
    verifyIdToken: async () => ({ uid: "admin-1" }),
    getUser: async (uid) => {
      if (authTargetMissing) throw Object.assign(new Error("not found"), { code: "auth/user-not-found" });
      return { uid, disabled: authTargetDisabled };
    },
  };
  const fieldValue = { serverTimestamp: () => "SERVER_TIME" };
  return { docs, firestore, adminAuth, fieldValue, setAdminQuerySize: (value) => { adminQuerySizeOverride = value; } };
}

async function roleRequest(t, deps, targetUid, data, requestId = "d7e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1", expectedVersion = 2) {
  const server = createAdminHttpServer(deps);
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  t.after(() => new Promise((resolve) => server.close(resolve)));
  return fetch("http://127.0.0.1:" + server.address().port + "/v1/admin/users/" + targetUid + "/roles", {
    method: "PUT",
    headers: { authorization: "Bearer admin-token", "content-type": "application/json" },
    body: JSON.stringify({ requestId, reason: "Décision administrative validée", expectedVersion, data }),
  });
}

test("grants MERCHANT atomically, preserves existing role associations and writes audit", async (t) => {
  const deps = fixture();
  const response = await roleRequest(t, deps, "user-1", { operation: "GRANT", role: "MERCHANT" });
  assert.equal(response.status, 200);
  assert.equal((await response.json()).status, "SUCCEEDED");
  const target = deps.docs.get("roles/user-1");
  assert.deepEqual(target.roles.sort(), ["MERCHANT", "PROFESSIONAL"]);
  assert.deepEqual(target.establishmentIds, ["salon-1"]);
  assert.equal(target.adminVersion, 3);
  const audit = deps.docs.get("admin_audit_logs/d7e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1");
  assert.equal(audit.action, "ROLE_GRANT");
  assert.deepEqual(audit.after.roles.sort(), ["MERCHANT", "PROFESSIONAL"]);
});

test("refuses a last-admin revocation when the transactional count reaches one", async (t) => {
  const deps = fixture();
  deps.docs.set("roles/admin-2", { active: true, roles: ["ADMIN"], establishmentIds: [], merchantShopIds: [], adminVersion: 0 });
  deps.setAdminQuerySize(1);
  const response = await roleRequest(t, deps, "admin-2", { operation: "REVOKE", role: "ADMIN" }, "e8e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1", 0);
  assert.equal(response.status, 409);
  assert.equal(deps.docs.get("roles/admin-2").roles.includes("ADMIN"), true);
  assert.equal(deps.docs.has("admin_audit_logs/e8e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1"), false);
});

test("refuses self role changes", async (t) => {
  const deps = fixture();
  const response = await roleRequest(t, deps, "admin-1", { operation: "GRANT", role: "MERCHANT" });
  assert.equal(response.status, 409);
  assert.equal(deps.docs.get("roles/admin-1").roles.includes("MERCHANT"), false);
});

test("refuses unsupported roles and customer assignment", async (t) => {
  const deps = fixture();
  const response = await roleRequest(t, deps, "user-1", { operation: "GRANT", role: "CUSTOMER" });
  assert.equal(response.status, 400);
  assert.equal(deps.docs.get("roles/user-1").roles.includes("CUSTOMER"), false);
});

test("role grants do not reactivate a suspended account", async (t) => {
  const deps = fixture();
  deps.docs.set("roles/user-1", { active: false, roles: ["PROFESSIONAL"], establishmentIds: [], merchantShopIds: [], adminVersion: 2 });
  const response = await roleRequest(t, deps, "user-1", { operation: "GRANT", role: "MERCHANT" });
  assert.equal(response.status, 200);
  assert.equal(deps.docs.get("roles/user-1").active, false);
});

test("revokes only the requested role and preserves other role associations", async (t) => {
  const deps = fixture();
  const response = await roleRequest(t, deps, "user-1", { operation: "REVOKE", role: "PROFESSIONAL" });
  assert.equal(response.status, 200);
  const target = deps.docs.get("roles/user-1");
  assert.deepEqual(target.roles, []);
  assert.deepEqual(target.establishmentIds, ["salon-1"]);
  assert.equal(target.active, true);
});

test("rejects stale role document versions", async (t) => {
  const deps = fixture();
  const response = await roleRequest(t, deps, "user-1", { operation: "GRANT", role: "MERCHANT" },
    "f9e9e3e2-ec11-4a7a-8e30-5c4c57d8d5e1", 1);
  assert.equal(response.status, 409);
  assert.deepEqual(deps.docs.get("roles/user-1").roles, ["PROFESSIONAL"]);
});

test("rejects malformed role documents without dropping unknown values", async (t) => {
  const deps = fixture();
  deps.docs.set("roles/user-1", { active: true, roles: ["PROFESSIONAL", "OWNER"], establishmentIds: [], merchantShopIds: [], adminVersion: 2 });
  const response = await roleRequest(t, deps, "user-1", { operation: "GRANT", role: "MERCHANT" });
  assert.equal(response.status, 409);
  assert.deepEqual(deps.docs.get("roles/user-1").roles, ["PROFESSIONAL", "OWNER"]);
});

test("refuses to grant a role to a disabled Auth account", async (t) => {
  const deps = fixture({ authTargetDisabled: true });
  const response = await roleRequest(t, deps, "user-1", { operation: "GRANT", role: "MERCHANT" });
  assert.equal(response.status, 409);
  assert.deepEqual(deps.docs.get("roles/user-1").roles, ["PROFESSIONAL"]);
});

test("refuses role changes for a missing Firebase Auth user", async (t) => {
  const deps = fixture({ authTargetMissing: true });
  const response = await roleRequest(t, deps, "user-1", { operation: "GRANT", role: "MERCHANT" });
  assert.equal(response.status, 404);
  assert.deepEqual(deps.docs.get("roles/user-1").roles, ["PROFESSIONAL"]);
});

test("refuses to revoke a role when no role document exists", async (t) => {
  const deps = fixture();
  deps.docs.delete("roles/user-1");
  const response = await roleRequest(t, deps, "user-1", { operation: "REVOKE", role: "MERCHANT" });
  assert.equal(response.status, 404);
  assert.equal(deps.docs.has("roles/user-1"), false);
});
