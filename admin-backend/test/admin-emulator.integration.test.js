"use strict";

const test = require("node:test");
const assert = require("node:assert/strict");
const { randomUUID } = require("node:crypto");
const { initializeApp, deleteApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore } = require("firebase-admin/firestore");
const { createAdminHttpServer } = require("../src/admin-http");

const PROJECT_ID = "demo-beautizy-admin";
const AUTH_HOST = process.env.FIREBASE_AUTH_EMULATOR_HOST || "127.0.0.1:9099";
const FIRESTORE_HOST = process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085";
const enabled = Boolean(process.env.RUN_ADMIN_EMULATOR_TESTS === "1");

process.env.GCLOUD_PROJECT = PROJECT_ID;
process.env.FIREBASE_AUTH_EMULATOR_HOST = AUTH_HOST;
process.env.FIRESTORE_EMULATOR_HOST = FIRESTORE_HOST;

let app;
let auth;
let db;
let server;
let baseUrl;

test("admin HTTP integration against Auth + Firestore emulators", {
  skip: !enabled && "Set RUN_ADMIN_EMULATOR_TESTS=1 inside the local emulator suite",
}, async (t) => {
  app = initializeApp({ projectId: PROJECT_ID }, "beautizy-admin-emulator-tests");
  auth = getAuth(app);
  db = getFirestore(app);

  server = createAdminHttpServer({
    adminAuth: auth,
    firestore: db,
    fieldValue: require("firebase-admin/firestore").FieldValue,
  });
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  baseUrl = "http://127.0.0.1:" + server.address().port;

  const createdUsers = [];
  const createdDocs = [];
  t.after(async () => {
    await new Promise((resolve) => server.close(resolve));
    for (const path of createdDocs.reverse()) {
      try { await db.doc(path).delete(); } catch {}
    }
    for (const uid of createdUsers) {
      try { await auth.deleteUser(uid); } catch {}
    }
    await deleteApp(app);
  });

  async function makeUser(label, roles, { active = true, disabled = false } = {}) {
    const email = label + "-" + randomUUID() + "@example.test";
    const user = await auth.createUser({
      email, password: "Emulator-Test-Only-123!", disabled,
    });
    createdUsers.push(user.uid);
    const rolePath = "roles/" + user.uid;
    await db.doc(rolePath).set({
      active, roles, establishmentIds: [], merchantShopIds: [],
    });
    createdDocs.push(rolePath);
    const signIn = await fetch(
      "http://" + AUTH_HOST + "/identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=fake-api-key",
      {
        method: "POST",
        headers: { "content-type": "application/json" },
        body: JSON.stringify({
          email, password: "Emulator-Test-Only-123!", returnSecureToken: true,
        }),
      },
    );
    assert.equal(signIn.status, 200, "Auth emulator sign-in must succeed");
    return { uid: user.uid, token: (await signIn.json()).idToken };
  }

  async function post(token, path, body) {
    return fetch(baseUrl + path, {
      method: "POST",
      headers: { authorization: "Bearer " + token, "content-type": "application/json" },
      body: JSON.stringify(body),
    });
  }

  async function put(token, path, body) {
    return fetch(baseUrl + path, {
      method: "PUT",
      headers: { authorization: "Bearer " + token, "content-type": "application/json" },
      body: JSON.stringify(body),
    });
  }

  await t.test("moderation commits real Firestore state, operation and immutable audit", async () => {
    const admin = await makeUser("admin", ["ADMIN"]);
    const establishmentId = "it-" + randomUUID();
    const establishmentPath = "establishments/" + establishmentId;
    await db.doc(establishmentPath).set({ nameFr: "Emulator Institut", wilayaCode: 31 });
    createdDocs.push(establishmentPath);
    const requestId = randomUUID();
    const body = {
      requestId, reason: "Emulator integration decision",
      expectedVersion: 0, data: { status: "VERIFIED" },
    };
    const first = await post(admin.token,
      "/v1/admin/establishments/" + establishmentId + "/moderation", body);
    assert.equal(first.status, 200, await first.text());
    const result = await db.doc("establishment_moderation/" + establishmentId).get();
    assert.equal(result.data().status, "VERIFIED");
    assert.equal(result.data().version, 1);
    const operation = await db.doc("admin_operations/" + requestId).get();
    const audit = await db.doc("admin_audit_logs/" + requestId).get();
    assert.equal(operation.data().status, "SUCCEEDED");
    assert.deepEqual(audit.data().before, { status: "PENDING", version: 0 });
    assert.deepEqual(audit.data().after, { status: "VERIFIED", version: 1 });
    createdDocs.push("establishment_moderation/" + establishmentId,
      "admin_operations/" + requestId, "admin_audit_logs/" + requestId);

    const retry = await post(admin.token,
      "/v1/admin/establishments/" + establishmentId + "/moderation", body);
    assert.equal(retry.status, 200, await retry.text());
    assert.equal((await db.doc("establishment_moderation/" + establishmentId).get()).data().version, 1);
  });

  await t.test("national category create and update persist versioned documents and audit", async () => {
    const admin = await makeUser("category-admin", ["ADMIN"]);
    const categoryId = "cat_it_" + randomUUID().replaceAll("-", "");
    const firstId = randomUUID();
    const first = await put(admin.token, "/v1/admin/categories/" + categoryId, {
      requestId: firstId, reason: "Create category in emulator",
      expectedVersion: 0,
      data: {
        nameFr: "Soin signature", nameAr: "عناية مميزة", nameEn: "Signature Care",
        isActive: true, sortOrder: 7,
      },
    });
    assert.equal(first.status, 200, await first.text());
    const categoryPath = "admin_categories/" + categoryId;
    const firstOperation = "admin_operations/" + firstId;
    const firstAudit = "admin_audit_logs/" + firstId;
    assert.equal((await db.doc(categoryPath).get()).data().version, 1);
    assert.equal((await db.doc(firstOperation).get()).data().status, "SUCCEEDED");
    assert.equal((await db.doc(firstAudit).get()).data().before, null);

    const secondId = randomUUID();
    const second = await put(admin.token, "/v1/admin/categories/" + categoryId, {
      requestId: secondId, reason: "Disable category in emulator",
      expectedVersion: 1,
      data: {
        nameFr: "Soin signature", nameAr: "عناية مميزة", nameEn: "Signature Care",
        isActive: false, sortOrder: 7,
      },
    });
    assert.equal(second.status, 200, await second.text());
    const saved = (await db.doc(categoryPath).get()).data();
    assert.equal(saved.version, 2);
    assert.equal(saved.isActive, false);
    assert.deepEqual((await db.doc("admin_audit_logs/" + secondId).get()).data().before.isActive, true);
    createdDocs.push(categoryPath, firstOperation, firstAudit,
      "admin_operations/" + secondId, "admin_audit_logs/" + secondId);
  });


  await t.test("audit reader filters and paginates immutable entries", async () => {
    const admin = await makeUser("audit-admin", ["ADMIN"]);
    const { Timestamp } = require("firebase-admin/firestore");
    const prefix = "audit-it-" + randomUUID();
    const created = [];
    for (let i = 0; i < 3; i += 1) {
      const id = prefix + "-" + i;
      const path = "admin_audit_logs/" + id;
      await db.doc(path).set({
        schemaVersion: 1, requestId: id, action: i === 1 ? "USER_SUSPEND" : "CATEGORY_UPSERT",
        actorUid: admin.uid, completedByUid: admin.uid,
        targetType: i === 1 ? "USER" : "CATEGORY", targetId: "target-" + i,
        reason: "Audit emulator test", status: "SUCCEEDED",
        createdAt: Timestamp.fromMillis(Date.now() + i),
      });
      created.push(path);
    }
    const first = await fetch(baseUrl + "/v1/admin/audit?limit=1&actorUid=" +
      encodeURIComponent(admin.uid), { headers: { authorization: "Bearer " + admin.token } });
    assert.equal(first.status, 200, await first.text());
    const firstBody = await first.json();
    assert.equal(firstBody.items.length, 1);
    assert.ok(firstBody.nextCursor);
    const second = await fetch(baseUrl + "/v1/admin/audit?limit=1&actorUid=" +
      encodeURIComponent(admin.uid) + "&cursor=" + encodeURIComponent(firstBody.nextCursor), {
      headers: { authorization: "Bearer " + admin.token },
    });
    assert.equal(second.status, 200, await second.text());
    const secondBody = await second.json();
    assert.equal(secondBody.items.length, 1);
    assert.notEqual(firstBody.items[0].id, secondBody.items[0].id);
    const filtered = await fetch(baseUrl + "/v1/admin/audit?action=USER_SUSPEND&actorUid=" +
      encodeURIComponent(admin.uid), { headers: { authorization: "Bearer " + admin.token } });
    assert.equal(filtered.status, 200, await filtered.text());
    const filteredBody = await filtered.json();
    assert.ok(filteredBody.items.length >= 1);
    assert.ok(filteredBody.items.every((item) => item.action === "USER_SUSPEND"));
    createdDocs.push(...created);
  });

  await t.test("non-admin identity is denied by the real role document", async () => {
    const user = await makeUser("customer", ["CUSTOMER"]);
    const establishmentId = "it-" + randomUUID();
    const path = "establishments/" + establishmentId;
    await db.doc(path).set({ nameFr: "Must remain unchanged", wilayaCode: 31 });
    createdDocs.push(path);
    const response = await post(user.token,
      "/v1/admin/establishments/" + establishmentId + "/moderation", {
        requestId: randomUUID(), reason: "Unauthorized attempt", expectedVersion: 0,
        data: { status: "SUSPENDED" },
      });
    assert.equal(response.status, 403);
    assert.equal((await db.doc("establishment_moderation/" + establishmentId).get()).exists, false);
  });

  await t.test("suspend then reactivate changes Auth and Firestore in the guarded order", async () => {
    const admin = await makeUser("admin-flow", ["ADMIN"]);
    const target = await makeUser("professional", ["PROFESSIONAL"]);
    const suspendId = randomUUID();
    const suspend = await post(admin.token, "/v1/admin/users/" + target.uid + "/suspend", {
      requestId: suspendId, reason: "Emulator suspension test",
    });
    assert.equal(suspend.status, 200, await suspend.text());
    assert.equal((await db.doc("roles/" + target.uid).get()).data().active, false);
    assert.equal((await auth.getUser(target.uid)).disabled, true);
    createdDocs.push("admin_operations/" + suspendId, "admin_audit_logs/" + suspendId);

    const reactivateId = randomUUID();
    const reactivate = await post(admin.token, "/v1/admin/users/" + target.uid + "/reactivate", {
      requestId: reactivateId, reason: "Emulator reactivation test",
    });
    assert.equal(reactivate.status, 200, await reactivate.text());
    assert.equal((await auth.getUser(target.uid)).disabled, false);
    assert.equal((await db.doc("roles/" + target.uid).get()).data().active, true);
    createdDocs.push("admin_operations/" + reactivateId, "admin_audit_logs/" + reactivateId);
  });
});
