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

const ADMIN_UID = "admin_789";
const PRO_UID = "pro_321";

async function seedRoles() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("roles").doc(ADMIN_UID).set({ roles: ["CUSTOMER", "ADMIN"], active: true });
    await db.collection("roles").doc(PRO_UID).set({
      roles: ["CUSTOMER", "PROFESSIONAL"],
      establishmentIds: ["est_pro_owned"],
      active: true,
    });
  });
}

function sampleEstablishment(overrides = {}) {
  return {
    nameFr: "Institut Test",
    wilayaCode: 31,
    communeNameFr: "Oran",
    addressFr: "Front de Mer, Oran",
    rating: 4.5,
    reviewCount: 10,
    phone: "+213 41 11 22 33",
    startingPriceDzd: 2500,
    heroDrawableKey: "salon_luxury_spa",
    updatedAt: new Date(Date.now() - 2000),
    ...overrides,
  };
}

test("Admin (roles/{uid} ADMIN): can create establishment with categoryIds and query by categoryIds", async () => {
  await seedRoles();
  const aliceDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("establishments").doc("est_cat_test").set({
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
    })
  );

  await assertSucceeds(
    aliceDb.collection("establishments").where("categoryIds", "array-contains", "cat_visage").get()
  );

  // Reject oversized categoryIds array (>10)
  await assertFails(
    aliceDb.collection("establishments").doc("est_cat_bad").set({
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

test("Roles: a plain user cannot create or modify any establishment", async () => {
  await seedRoles();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("establishments").doc("est_pro_owned").set(sampleEstablishment());
  });
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("establishments").doc("est_new").set(sampleEstablishment()));
  await assertFails(aliceDb.collection("establishments").doc("est_pro_owned").update({ phone: "+213 00 00 00 00" }));
});

test("Roles: a professional edits only their own establishment and never rating/reviewCount", async () => {
  await seedRoles();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("establishments").doc("est_pro_owned").set(sampleEstablishment());
    await db.collection("establishments").doc("est_other").set(sampleEstablishment());
  });
  const proDb = testEnv.authenticatedContext(PRO_UID).firestore();
  await assertSucceeds(proDb.collection("establishments").doc("est_pro_owned").update({ phone: "+213 41 99 99 99" }));
  await assertFails(proDb.collection("establishments").doc("est_pro_owned").update({ rating: 5 }));
  await assertFails(proDb.collection("establishments").doc("est_pro_owned").update({ reviewCount: 999 }));
  await assertFails(proDb.collection("establishments").doc("est_other").update({ phone: "+213 41 99 99 99" }));
  await assertFails(proDb.collection("establishments").doc("est_brand_new").set(sampleEstablishment()));
});

test("Roles: nobody can write roles from the client, users read only their own role document", async () => {
  await seedRoles();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const proDb = testEnv.authenticatedContext(PRO_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  // Self-escalation attempts are denied, including for an admin client.
  await assertFails(aliceDb.collection("roles").doc(ALICE_UID).set({ roles: ["ADMIN"], active: true }));
  await assertFails(proDb.collection("roles").doc(PRO_UID).update({ roles: ["ADMIN"] }));
  await assertFails(proDb.collection("roles").doc(PRO_UID).delete());
  await assertFails(adminDb.collection("roles").doc(ALICE_UID).set({ roles: ["ADMIN"], active: true }));

  await assertSucceeds(proDb.collection("roles").doc(PRO_UID).get());
  await assertSucceeds(aliceDb.collection("roles").doc(ALICE_UID).get()); // missing doc => CUSTOMER
  await assertFails(aliceDb.collection("roles").doc(PRO_UID).get());
  await assertFails(aliceDb.collection("roles").get());
  await assertFails(unauthDb.collection("roles").doc(PRO_UID).get());
  await assertSucceeds(adminDb.collection("roles").doc(PRO_UID).get());
});

test("Roles: a revoked (active=false) admin loses admin rights", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("roles").doc(ADMIN_UID).set({ roles: ["ADMIN"], active: false });
  });
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  await assertFails(adminDb.collection("establishments").doc("est_x").set(sampleEstablishment()));
});

test("Appointments: customer cannot create COMPLETED nor mark an appointment COMPLETED", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const base = {
    userId: ALICE_UID,
    ticketCode: "VRO-4000",
    establishmentId: "est_1",
    establishmentNameFr: "Maison Test",
    serviceId: "srv_1",
    serviceNameFr: "Brushing",
    dateLabel: "Lun 2 Déc",
    timeSlot: "10:00",
    priceDzd: 2000,
    createdAt: now,
    updatedAt: now,
  };
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("appointments");
  await assertFails(col.doc("appt_c").set({ ...base, status: "COMPLETED" }));
  await assertSucceeds(col.doc("appt_u").set({ ...base, status: "UPCOMING" }));
  await assertFails(col.doc("appt_u").update({ status: "COMPLETED", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(col.doc("appt_u").update({ ticketCode: "VRO-9999", updatedAt: new Date(Date.now() - 1000) }));
  await assertSucceeds(col.doc("appt_u").update({ status: "CANCELLED", updatedAt: new Date(Date.now() - 1000) }));
  // A cancelled appointment cannot be reopened.
  await assertFails(col.doc("appt_u").update({ status: "UPCOMING", updatedAt: new Date(Date.now() - 500) }));
});

// ---------------------------------------------------------------------------
// LOT 2 — Server-side professional bookings + anti double booking
// ---------------------------------------------------------------------------
function bookingData(uid, overrides = {}) {
  const now = new Date(Date.now() - 3000);
  return {
    customerUid: uid,
    ticketCode: "BZY-261210-ABCDEF",
    serviceId: "srv_1",
    serviceNameFr: "Brushing",
    slotId: "2026-12-10_14-00",
    dateLabel: "Jeu 10 Déc",
    timeSlot: "14:00",
    priceDzd: 2500,
    status: "UPCOMING",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

async function bookWithSlot(db, uid, bookingId, slotId = "2026-12-10_14-00", est = "est_pro_owned") {
  const batch = db.batch();
  const estRef = db.collection("establishments").doc(est);
  batch.set(estRef.collection("slots").doc(slotId), {
    bookingId,
    customerUid: uid,
    createdAt: new Date(Date.now() - 2000),
  });
  batch.set(estRef.collection("bookings").doc(bookingId), bookingData(uid, { slotId }));
  return batch.commit();
}

test("Bookings: customer books a free slot; a second customer cannot double-book it", async () => {
  await seedRoles();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(bookWithSlot(aliceDb, ALICE_UID, "bk_alice"));
  await assertFails(bookWithSlot(bobDb, BOB_UID, "bk_bob")); // same slot already taken
  await assertSucceeds(bookWithSlot(bobDb, BOB_UID, "bk_bob2", "2026-12-10_15-00"));
});

test("Bookings: cannot create without claiming the slot, nor for someone else, nor already COMPLETED", async () => {
  await seedRoles();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bookings = aliceDb.collection("establishments").doc("est_pro_owned").collection("bookings");
  await assertFails(bookings.doc("bk_noslot").set(bookingData(ALICE_UID)));
  await assertFails(bookWithSlot(aliceDb, BOB_UID, "bk_spoof"));
  const batch = aliceDb.batch();
  const est = aliceDb.collection("establishments").doc("est_pro_owned");
  batch.set(est.collection("slots").doc("2026-12-11_09-00"), { bookingId: "bk_done", customerUid: ALICE_UID, createdAt: new Date(Date.now() - 2000) });
  batch.set(est.collection("bookings").doc("bk_done"), bookingData(ALICE_UID, { slotId: "2026-12-11_09-00", status: "COMPLETED" }));
  await assertFails(batch.commit());
});

test("Bookings: owning pro sees and completes; other customers and other pros are denied", async () => {
  await seedRoles();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(bookWithSlot(aliceDb, ALICE_UID, "bk_1"));
  // a second establishment not owned by PRO_UID
  await assertSucceeds(bookWithSlot(aliceDb, ALICE_UID, "bk_other", "2026-12-12_10-00", "est_other"));

  const proDb = testEnv.authenticatedContext(PRO_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ref = (db, est, id) => db.collection("establishments").doc(est).collection("bookings").doc(id);
  const later = () => new Date(Date.now() - 1000);

  await assertSucceeds(ref(proDb, "est_pro_owned", "bk_1").get());
  await assertSucceeds(proDb.collection("establishments").doc("est_pro_owned").collection("bookings").get());
  await assertFails(ref(bobDb, "est_pro_owned", "bk_1").get());
  await assertFails(ref(proDb, "est_other", "bk_other").get());
  await assertFails(ref(proDb, "est_other", "bk_other").update({ status: "COMPLETED", updatedAt: later() }));

  // pro cannot tamper price; can complete
  await assertFails(ref(proDb, "est_pro_owned", "bk_1").update({ priceDzd: 1, updatedAt: later() }));
  await assertSucceeds(ref(proDb, "est_pro_owned", "bk_1").update({ status: "COMPLETED", updatedAt: later() }));
  // final status cannot change anymore
  await assertFails(ref(proDb, "est_pro_owned", "bk_1").update({ status: "CANCELLED", updatedAt: later() }));
});

test("Bookings: customer can only cancel own UPCOMING booking, never complete it; no deletion", async () => {
  await seedRoles();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(bookWithSlot(aliceDb, ALICE_UID, "bk_c"));
  const ref = aliceDb.collection("establishments").doc("est_pro_owned").collection("bookings").doc("bk_c");
  await assertFails(ref.update({ status: "COMPLETED", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(ref.delete());
  await assertSucceeds(ref.update({ status: "CANCELLED", updatedAt: new Date(Date.now() - 1000) }));
  // the customer frees the slot; a slot can never be overwritten in place
  const slot = aliceDb.collection("establishments").doc("est_pro_owned").collection("slots").doc("2026-12-10_14-00");
  await assertFails(slot.update({ bookingId: "bk_x" }));
  await assertSucceeds(slot.delete());
});
