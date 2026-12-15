const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: can read establishments, cannot write establishments or read/write appointments", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("establishments").get());
  await assertFails(
    unauthDb.collection("establishments").doc("est_1").set({
      nameFr: "Salon Test",
      wilayaCode: 31,
      communeNameFr: "Oran",
      addressFr: "Rue Test",
      rating: 4.8,
      reviewCount: 12,
      phone: "+213 41 00 00 00",
      startingPriceDzd: 2000,
      heroDrawableKey: "salon_luxury_spa",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("appointments").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("appointments").doc("appt_1").set({
      userId: ALICE_UID,
      ticketCode: "VRO-1001",
      establishmentId: "est_1",
      establishmentNameFr: "Salon Test",
      serviceId: "srv_1",
      serviceNameFr: "Soin Visage",
      dateLabel: "Sam 30 Nov",
      timeSlot: "14:00",
      priceDzd: 3500,
      status: "UPCOMING",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid Kotlin appointment create, list, and partial status update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("appointments").doc("appt_1").set({
      userId: ALICE_UID,
      ticketCode: "VRO-3109",
      establishmentId: "est_oran_vero_akid",
      establishmentNameFr: "Maison Vero Luxe",
      establishmentNameAr: "ميزون فيرو لوكس",
      establishmentNameEn: "Maison Vero Luxe",
      serviceId: "srv_1",
      serviceNameFr: "Balayage Signature",
      serviceNameAr: "بالياج",
      serviceNameEn: "Signature Balayage",
      stylistNameFr: "Yasmine Khelifi",
      stylistNameAr: "ياسمين خليفي",
      dateLabel: "Sam 30 Nov",
      timeSlot: "14:00",
      priceDzd: 8500,
      status: "UPCOMING",
      notes: "Nuance miel",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("appointments").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("appointments").doc("appt_1").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject price, salon and service changes after booking
  const apptRef = aliceDb.collection("users").doc(ALICE_UID).collection("appointments").doc("appt_1");
  await assertFails(apptRef.update({ priceDzd: 1, updatedAt: new Date(Date.now() - 900) }));
  await assertFails(apptRef.update({ establishmentId: "est_other", updatedAt: new Date(Date.now() - 900) }));
  await assertFails(apptRef.update({ serviceId: "srv_other", updatedAt: new Date(Date.now() - 900) }));

  // Status can only move to CANCELLED (not back to UPCOMING, not to COMPLETED)
  await assertFails(apptRef.update({ status: "UPCOMING", updatedAt: new Date(Date.now() - 800) }));
  await assertFails(apptRef.update({ status: "COMPLETED", updatedAt: new Date(Date.now() - 800) }));

  // Notes can still be edited
  await assertSucceeds(apptRef.update({ notes: "Merci", updatedAt: new Date(Date.now() - 700) }));

  // Reject immutable createdAt tamper
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("appointments").doc("appt_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject unexpected @DocumentId field inside body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("appointments").doc("appt_2").set({
      id: "appt_2",
      userId: ALICE_UID,
      ticketCode: "VRO-3110",
      establishmentId: "est_1",
      establishmentNameFr: "Maison Vero Luxe",
      serviceId: "srv_1",
      serviceNameFr: "Balayage",
      dateLabel: "Sam 30 Nov",
      timeSlot: "15:00",
      priceDzd: 5000,
      status: "UPCOMING",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Cross-user isolation: Bob cannot read or modify Alice's appointments", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const now = new Date(Date.now() - 5000);
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("appointments").doc("appt_1").set({
      userId: ALICE_UID,
      ticketCode: "VRO-3109",
      establishmentId: "est_1",
      establishmentNameFr: "Maison Vero Luxe",
      serviceId: "srv_1",
      serviceNameFr: "Balayage",
      dateLabel: "Sam 30 Nov",
      timeSlot: "14:00",
      priceDzd: 8500,
      status: "UPCOMING",
      createdAt: now,
      updatedAt: now,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("appointments").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("appointments").doc("appt_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("appointments").doc("appt_1").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Admin can seed establishment with categoryIds; normal user cannot write establishments but can query", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_789", { admin: true }).firestore();
  const now = new Date(Date.now() - 2000);
  const salon = {
    nameFr: "Institut Éclat Oran",
    wilayaCode: 31,
    communeNameFr: "Oran",
    addressFr: "Front de Mer, Oran",
    categoryIds: ["cat_coiffure", "cat_visage", "cat_onglerie", "cat_hammam"],
    rating: 4.9,
    reviewCount: 40,
    phone: "+213 41 11 22 33",
    startingPriceDzd: 2500,
    heroDrawableKey: "salon_luxury_spa",
    updatedAt: now,
  };

  // A normal signed-in user can no longer create or edit salons.
  await assertFails(aliceDb.collection("establishments").doc("est_cat_test").set(salon));

  await assertSucceeds(
    adminDb.collection("establishments").doc("est_cat_test").set(salon)
  );

  await assertFails(
    aliceDb.collection("establishments").doc("est_cat_test").set({ ...salon, rating: 1 })
  );

  await assertSucceeds(
    aliceDb.collection("establishments").where("categoryIds", "array-contains", "cat_visage").get()
  );

  // Reject oversized categoryIds array (>10), even for an admin
  await assertFails(
    adminDb.collection("establishments").doc("est_cat_bad").set({
      nameFr: "Salon Invalid",
      wilayaCode: 16,
      communeNameFr: "Alger",
      addressFr: "Hydra",
      categoryIds: ["1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11"],
      rating: 4.5,
      reviewCount: 10,
      phone: "+213 23 11 22 33",
      startingPriceDzd: 1500,
      heroDrawableKey: "salon_luxury_spa",
      updatedAt: now,
    })
  );
});

test("User favorites: owner can save, list, and remove favorite salon; unauthenticated and cross-user denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const favPayload = {
    userId: ALICE_UID,
    establishmentId: "est_oran_vero_akid",
    establishmentNameFr: "Maison Vero Luxe — Akid Lotfi",
    establishmentNameAr: "ميزون فيرو لوكس",
    establishmentNameEn: "Maison Vero Luxe",
    communeNameFr: "Bir El Djir",
    communeNameAr: "بئر الجير",
    communeNameEn: "Bir El Djir",
    wilayaCode: 31,
    rating: 4.9,
    reviewCount: 148,
    startingPriceDzd: 2500,
    heroDrawableKey: "hero_oran",
    createdAt: now,
  };

  // Unauthenticated denied
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("favorites").doc("est_oran_vero_akid").set(favPayload)
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("favorites").get()
  );

  // Owner Alice can create, list, and delete
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("est_oran_vero_akid").set(favPayload)
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").get()
  );

  // Cross-user Bob denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("favorites").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("favorites").doc("est_oran_vero_akid").delete()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("favorites").doc("est_alger_hydra_luxe").set({
      ...favPayload,
      userId: BOB_UID,
      establishmentId: "est_alger_hydra_luxe",
    })
  );

  // Owner Alice can delete her favorite
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("est_oran_vero_akid").delete()
  );
});

// ---------------------------------------------------------------
// Professional / merchant requests (proApplications) and admins
// ---------------------------------------------------------------
const firestoreLib = require("firebase/firestore");
const CAROL_ADMIN_UID = "carol_admin";

function proRequest(uid, overrides = {}) {
  return {
    uid,
    email: `${uid}@example.dz`,
    requestedRole: "PROFESSIONAL",
    activityType: "HAIR_SALON",
    businessName: "Salon Yasmine",
    contactName: "Yasmine B.",
    phone: "+213 555 12 34 56",
    wilayaCode: 31,
    communeCode: "3101",
    address: "12 rue Larbi Ben M'hidi",
    tradeRegisterNumber: "",
    message: "",
    status: "PENDING",
    createdAt: firestoreLib.serverTimestamp(),
    updatedAt: firestoreLib.serverTimestamp(),
    ...overrides,
  };
}

async function seed(path, data) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(path).set(data);
  });
}

function userDb(uid) {
  return testEnv.authenticatedContext(uid, { email: `${uid}@example.dz` }).firestore();
}

test("Pro request: owner can send a PENDING request and read it, others cannot", async () => {
  const alice = userDb(ALICE_UID);
  const bob = userDb(BOB_UID);
  await assertSucceeds(alice.doc(`proApplications/${ALICE_UID}`).set(proRequest(ALICE_UID)));
  await assertSucceeds(alice.doc(`proApplications/${ALICE_UID}`).get());
  await assertFails(bob.doc(`proApplications/${ALICE_UID}`).get());
  await assertFails(bob.collection("proApplications").get());
  await assertFails(testEnv.unauthenticatedContext().firestore().doc(`proApplications/${ALICE_UID}`).get());
});

test("Pro request: owner cannot approve themselves or write for someone else", async () => {
  const alice = userDb(ALICE_UID);
  await assertFails(alice.doc(`proApplications/${ALICE_UID}`).set(proRequest(ALICE_UID, { status: "APPROVED" })));
  await assertFails(
    alice.doc(`proApplications/${ALICE_UID}`).set(
      proRequest(ALICE_UID, { decisionReason: "ok", decidedBy: ALICE_UID, decidedAt: firestoreLib.serverTimestamp() })
    )
  );
  await assertFails(alice.doc(`proApplications/${BOB_UID}`).set(proRequest(BOB_UID)));
  await assertFails(alice.doc(`proApplications/${ALICE_UID}`).set(proRequest(BOB_UID)));
  // Wrong e-mail, unknown role, activity of another role, extra field.
  await assertFails(alice.doc(`proApplications/${ALICE_UID}`).set(proRequest(ALICE_UID, { email: "other@x.dz" })));
  await assertFails(alice.doc(`proApplications/${ALICE_UID}`).set(proRequest(ALICE_UID, { requestedRole: "ADMIN" })));
  await assertFails(
    alice.doc(`proApplications/${ALICE_UID}`).set(proRequest(ALICE_UID, { requestedRole: "MERCHANT", activityType: "HAIR_SALON" }))
  );
  await assertFails(alice.doc(`proApplications/${ALICE_UID}`).set(proRequest(ALICE_UID, { roles: ["ADMIN"] })));

  await assertSucceeds(alice.doc(`proApplications/${ALICE_UID}`).set(proRequest(ALICE_UID)));
  // Once sent, the owner cannot change a pending request, approve it or delete it.
  await assertFails(alice.doc(`proApplications/${ALICE_UID}`).update({ status: "APPROVED" }));
  await assertFails(alice.doc(`proApplications/${ALICE_UID}`).update({ businessName: "Autre nom" }));
  await assertFails(alice.doc(`proApplications/${ALICE_UID}`).delete());
});

test("Admins collection: nobody can add themselves; an account can only check its own entry", async () => {
  const alice = userDb(ALICE_UID);
  await assertFails(alice.doc(`admins/${ALICE_UID}`).set({ note: "me" }));
  await seed(`admins/${CAROL_ADMIN_UID}`, { note: "set in console" });
  await assertSucceeds(alice.doc(`admins/${ALICE_UID}`).get());
  await assertFails(alice.doc(`admins/${CAROL_ADMIN_UID}`).get());
  await assertFails(alice.collection("admins").get());
  await assertSucceeds(userDb(CAROL_ADMIN_UID).doc(`admins/${CAROL_ADMIN_UID}`).get());
});

test("Pro request: an admin listed in /admins can list, approve and reject with a reason", async () => {
  await seed(`admins/${CAROL_ADMIN_UID}`, { note: "set in console" });
  const alice = userDb(ALICE_UID);
  const carol = userDb(CAROL_ADMIN_UID);
  const bob = userDb(BOB_UID);
  await assertSucceeds(alice.doc(`proApplications/${ALICE_UID}`).set(proRequest(ALICE_UID)));

  await assertSucceeds(carol.collection("proApplications").get());
  // A non-admin cannot decide.
  await assertFails(
    bob.doc(`proApplications/${ALICE_UID}`).update({
      status: "APPROVED",
      decisionReason: "Dossier complet",
      decidedBy: BOB_UID,
      decidedAt: firestoreLib.serverTimestamp(),
    })
  );
  // A decision needs a reason, the admin's own UID and the server time.
  await assertFails(
    carol.doc(`proApplications/${ALICE_UID}`).update({
      status: "APPROVED",
      decidedBy: CAROL_ADMIN_UID,
      decidedAt: firestoreLib.serverTimestamp(),
    })
  );
  await assertFails(
    carol.doc(`proApplications/${ALICE_UID}`).update({
      status: "APPROVED",
      decisionReason: "Dossier complet",
      decidedBy: BOB_UID,
      decidedAt: firestoreLib.serverTimestamp(),
    })
  );
  // The admin cannot rewrite what the applicant typed.
  await assertFails(
    carol.doc(`proApplications/${ALICE_UID}`).update({
      status: "APPROVED",
      requestedRole: "MERCHANT",
      activityType: "PERFUMERY",
      decisionReason: "Dossier complet",
      decidedBy: CAROL_ADMIN_UID,
      decidedAt: firestoreLib.serverTimestamp(),
    })
  );
  await assertSucceeds(
    carol.doc(`proApplications/${ALICE_UID}`).update({
      status: "APPROVED",
      decisionReason: "Dossier complet",
      decidedBy: CAROL_ADMIN_UID,
      decidedAt: firestoreLib.serverTimestamp(),
    })
  );
  // The custom claim admin == true works too.
  const claimAdmin = testEnv.authenticatedContext("claim_admin", { admin: true }).firestore();
  await assertSucceeds(claimAdmin.doc(`proApplications/${ALICE_UID}`).get());
});

test("Pro request: after a rejection the owner can correct and send again, as PENDING", async () => {
  const alice = userDb(ALICE_UID);
  await assertSucceeds(alice.doc(`proApplications/${ALICE_UID}`).set(proRequest(ALICE_UID)));
  await seed(`admins/${CAROL_ADMIN_UID}`, { note: "set in console" });
  await assertSucceeds(
    userDb(CAROL_ADMIN_UID).doc(`proApplications/${ALICE_UID}`).update({
      status: "REJECTED",
      decisionReason: "Adresse incomplète",
      decidedBy: CAROL_ADMIN_UID,
      decidedAt: firestoreLib.serverTimestamp(),
    })
  );
  // Sending again as APPROVED, or keeping the old decision, is refused.
  await assertFails(
    alice.doc(`proApplications/${ALICE_UID}`).update({
      status: "APPROVED",
      updatedAt: firestoreLib.serverTimestamp(),
    })
  );
  await assertFails(
    alice.doc(`proApplications/${ALICE_UID}`).update({
      status: "PENDING",
      address: "12 rue Larbi Ben M'hidi, Oran centre",
      updatedAt: firestoreLib.serverTimestamp(),
    })
  );
  await assertSucceeds(
    alice.doc(`proApplications/${ALICE_UID}`).update({
      status: "PENDING",
      address: "12 rue Larbi Ben M'hidi, Oran centre",
      updatedAt: firestoreLib.serverTimestamp(),
      decisionReason: firestoreLib.deleteField(),
      decidedBy: firestoreLib.deleteField(),
      decidedAt: firestoreLib.deleteField(),
    })
  );
});
