const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const firebase = require("firebase/compat/app");
require("firebase/compat/firestore");
const serverTime = () => firebase.firestore.FieldValue.serverTimestamp();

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

  // LOT 2d: updatedAt must be the server time (the app sends FieldValue.serverTimestamp()).
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("appointments").doc("appt_1").update({
      status: "CANCELLED",
      updatedAt: serverTime(),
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
      updatedAt: serverTime(),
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
  await assertFails(col.doc("appt_u").update({ status: "COMPLETED", updatedAt: serverTime() }));
  await assertFails(col.doc("appt_u").update({ ticketCode: "VRO-9999", updatedAt: serverTime() }));
  await assertSucceeds(col.doc("appt_u").update({ status: "CANCELLED", updatedAt: serverTime() }));
  // A cancelled appointment cannot be reopened.
  await assertFails(col.doc("appt_u").update({ status: "UPCOMING", updatedAt: serverTime() }));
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
  const later = () => serverTime(); // LOT 2d: updatedAt must be the server time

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
  await assertFails(ref.update({ status: "COMPLETED", updatedAt: serverTime() }));
  await assertFails(ref.delete());
  await assertSucceeds(ref.update({ status: "CANCELLED", updatedAt: serverTime() }));
  // the customer frees the slot; a slot can never be overwritten in place
  const slot = aliceDb.collection("establishments").doc("est_pro_owned").collection("slots").doc("2026-12-10_14-00");
  await assertFails(slot.update({ bookingId: "bk_x" }));
  await assertSucceeds(slot.delete());
});

// ---------------------------------------------------------------------------
// LOT 2d step 3 — users/{uid}/appointments: frozen fields, cancel / reschedule only, no delete
// ---------------------------------------------------------------------------
const LEGACY_CREATED_AT = new Date(Date.now() - 60000); // fixed so a full rewrite keeps createdAt unchanged

function legacyAppointment(overrides = {}) {
  const past = LEGACY_CREATED_AT;
  return {
    userId: ALICE_UID,
    ticketCode: "BZY-261207-AAAA-BBBB-CCCC-DDDD",
    establishmentId: "est_oran_vero_akid",
    establishmentNameFr: "Maison Test",
    establishmentNameAr: "دار تجريبية",
    establishmentNameEn: "Test House",
    serviceId: "srv_1",
    serviceNameFr: "Brushing",
    serviceNameAr: "تصفيف",
    serviceNameEn: "Blow-dry",
    stylistNameFr: "Équipe Salon",
    stylistNameAr: "فريق الصالون",
    dateLabel: "Lun 14 Déc",
    timeSlot: "10:00",
    priceDzd: 2500,
    status: "UPCOMING",
    notes: "Première visite",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

async function seedAppointment(id, overrides = {}) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("appointments").doc(id)
      .set(legacyAppointment(overrides));
  });
}

const aliceAppt = (id) =>
  testEnv.authenticatedContext(ALICE_UID).firestore().collection("users").doc(ALICE_UID).collection("appointments").doc(id);

test("LOT 2d appointments: cancellation allowed only as status + updatedAt(server time) to CANCELLED", async () => {
  await seedAppointment("a_cancel");
  const ref = aliceAppt("a_cancel");
  // updatedAt must equal request.time: a client clock value or a missing updatedAt is refused.
  await assertFails(ref.update({ status: "CANCELLED", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(ref.update({ status: "CANCELLED" }));
  // Cancellation mixed with any other change is refused.
  await assertFails(ref.update({ status: "CANCELLED", notes: "x", updatedAt: serverTime() }));
  await assertFails(ref.update({ status: "CANCELLED", priceDzd: 0, updatedAt: serverTime() }));
  await assertSucceeds(ref.update({ status: "CANCELLED", updatedAt: serverTime() }));
  // Final: no reopen, no reschedule, no second cancellation.
  await assertFails(ref.update({ status: "UPCOMING", updatedAt: serverTime() }));
  await assertFails(ref.update({ dateLabel: "Mar 15 Déc", updatedAt: serverTime() }));
  await assertFails(ref.update({ status: "CANCELLED", updatedAt: serverTime() }));
});

test("LOT 2d appointments: reschedule allowed only on dateLabel, timeSlot, notes + updatedAt, status kept UPCOMING", async () => {
  await seedAppointment("a_move");
  const ref = aliceAppt("a_move");
  await assertSucceeds(ref.update({ dateLabel: "Mar 15 Déc", timeSlot: "11:30", notes: "Décalé", updatedAt: serverTime() }));
  await assertSucceeds(ref.update({ timeSlot: "12:00", updatedAt: serverTime() }));
  await assertFails(ref.update({ timeSlot: "13:00", updatedAt: new Date(Date.now() - 1000) }));
  // Reschedule mixed with a status change or a frozen field is refused.
  await assertFails(ref.update({ timeSlot: "13:00", status: "CANCELLED", updatedAt: serverTime() }));
  await assertFails(ref.update({ timeSlot: "13:00", serviceId: "srv_2", updatedAt: serverTime() }));
  // Field rules still apply (length limits).
  await assertFails(ref.update({ timeSlot: "x".repeat(31), updatedAt: serverTime() }));
});

test("LOT 2d appointments: price, establishment, service, stylist and identity fields are frozen", async () => {
  await seedAppointment("a_frozen");
  const ref = aliceAppt("a_frozen");
  const frozen = {
    priceDzd: 1,
    establishmentId: "est_other",
    establishmentNameFr: "Autre",
    establishmentNameAr: "آخر",
    establishmentNameEn: "Other",
    serviceId: "srv_9",
    serviceNameFr: "Autre",
    serviceNameAr: "آخر",
    serviceNameEn: "Other",
    stylistNameFr: "Autre",
    stylistNameAr: "آخر",
    userId: BOB_UID,
    ticketCode: "BZY-FAKE",
    createdAt: new Date(Date.now() - 120000),
  };
  for (const [field, value] of Object.entries(frozen)) {
    await assertFails(ref.update({ [field]: value, updatedAt: serverTime() }));
  }
  // Removing a frozen optional field is a change too.
  await assertFails(ref.update({ establishmentNameAr: firebase.firestore.FieldValue.delete(), updatedAt: serverTime() }));
  // The document is untouched.
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const snap = await ctx.firestore().collection("users").doc(ALICE_UID).collection("appointments").doc("a_frozen").get();
    const data = snap.data();
    if (data.priceDzd !== 2500 || data.establishmentId !== "est_oran_vero_akid" || data.ticketCode !== "BZY-261207-AAAA-BBBB-CCCC-DDDD") {
      throw new Error("frozen appointment fields were modified");
    }
  });
});

test("LOT 2d appointments: client can never reach COMPLETED, add fields, or delete", async () => {
  await seedAppointment("a_misc");
  const ref = aliceAppt("a_misc");
  await assertFails(ref.update({ status: "COMPLETED", updatedAt: serverTime() }));
  await assertFails(ref.update({ status: "UNKNOWN", updatedAt: serverTime() }));
  await assertFails(ref.update({ isPaid: true, updatedAt: serverTime() }));
  await assertFails(ref.update({ updatedAt: serverTime(), id: "a_misc" }));
  await assertFails(ref.set({ ...legacyAppointment(), status: "CANCELLED", updatedAt: serverTime(), extra: 1 }));
  await assertFails(ref.delete());
  // A full-document set that only cancels is still a valid cancellation.
  await assertSucceeds(ref.set({ ...legacyAppointment(), status: "CANCELLED", updatedAt: serverTime() }));
  await assertFails(ref.delete());
  // Already COMPLETED (written by the server side): frozen for the client.
  await seedAppointment("a_done", { status: "COMPLETED" });
  await assertFails(aliceAppt("a_done").update({ status: "CANCELLED", updatedAt: serverTime() }));
  await assertFails(aliceAppt("a_done").update({ dateLabel: "Mar 15 Déc", updatedAt: serverTime() }));
  await assertFails(aliceAppt("a_done").delete());
});

test("LOT 2d appointments: another user cannot read, cancel, reschedule or delete them", async () => {
  await seedAppointment("a_alice");
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ref = bobDb.collection("users").doc(ALICE_UID).collection("appointments").doc("a_alice");
  await assertFails(ref.get());
  await assertFails(ref.update({ status: "CANCELLED", updatedAt: serverTime() }));
  await assertFails(ref.update({ timeSlot: "18:00", updatedAt: serverTime() }));
  await assertFails(ref.delete());
  // Bob cannot create an appointment in Alice's space either, even with his own userId.
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("appointments").doc("a_bob")
      .set(legacyAppointment({ userId: BOB_UID, createdAt: new Date(Date.now() - 1000), updatedAt: new Date(Date.now() - 1000) }))
  );
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("appointments").doc("a_alice").get());
});

// ---------------------------------------------------------------------------
// LOT 2d step 4 — establishments/{id}/bookings + slots: B1 (active slot), B3 (orphans), B4 (frozen fields)
// ---------------------------------------------------------------------------
const EST = "est_pro_owned";
const estOf = (db, est = EST) => db.collection("establishments").doc(est);
const userDb = (uid) => testEnv.authenticatedContext(uid).firestore();
const CAROL_UID = "carol_654";

async function readAsAdmin(path) {
  let data;
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const snap = await ctx.firestore().doc(path).get();
    data = snap.exists ? snap.data() : null;
  });
  return data;
}

async function seedRaw(path, data) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(path).set(data);
  });
}

test("LOT 2d B1: a slot cannot be freed while its booking is UPCOMING or COMPLETED, only once CANCELLED", async () => {
  await seedRoles();
  await assertSucceeds(bookWithSlot(userDb(ALICE_UID), ALICE_UID, "bk_b1"));
  const slotPathStr = `establishments/${EST}/slots/2026-12-10_14-00`;
  // UPCOMING: nobody can free it (customer, owning pro, admin).
  for (const uid of [ALICE_UID, PRO_UID, ADMIN_UID]) {
    await assertFails(userDb(uid).doc(slotPathStr).delete());
  }
  // Another customer can never free it.
  await assertFails(userDb(BOB_UID).doc(slotPathStr).delete());
  // The slot is still held: a second booking of the same slot is refused.
  await assertFails(bookWithSlot(userDb(BOB_UID), BOB_UID, "bk_b1_bob"));

  // Cancel + free in ONE batch is allowed for the customer.
  const alice = userDb(ALICE_UID);
  const batch = alice.batch();
  batch.update(estOf(alice).collection("bookings").doc("bk_b1"), { status: "CANCELLED", updatedAt: serverTime() });
  batch.delete(alice.doc(slotPathStr));
  await assertSucceeds(batch.commit());
  if ((await readAsAdmin(slotPathStr)) !== null) throw new Error("slot should be freed");
  // Once freed, another customer can book the same slot with a new booking.
  await assertSucceeds(bookWithSlot(userDb(BOB_UID), BOB_UID, "bk_b1_bob2"));
});

test("LOT 2d B1: COMPLETED keeps its slot; a CANCELLED booking's slot can be freed later by customer or owning pro only", async () => {
  await seedRoles();
  await assertSucceeds(bookWithSlot(userDb(ALICE_UID), ALICE_UID, "bk_done", "2026-12-11_09-00"));
  const bookingDone = estOf(userDb(PRO_UID)).collection("bookings").doc("bk_done");
  await assertSucceeds(bookingDone.update({ status: "COMPLETED", updatedAt: serverTime() }));
  for (const uid of [ALICE_UID, PRO_UID, ADMIN_UID]) {
    await assertFails(userDb(uid).doc(`establishments/${EST}/slots/2026-12-11_09-00`).delete());
  }

  await assertSucceeds(bookWithSlot(userDb(ALICE_UID), ALICE_UID, "bk_c1", "2026-12-11_10-00"));
  await assertSucceeds(estOf(userDb(ALICE_UID)).collection("bookings").doc("bk_c1").update({ status: "CANCELLED", updatedAt: serverTime() }));
  await assertFails(userDb(BOB_UID).doc(`establishments/${EST}/slots/2026-12-11_10-00`).delete());
  await assertSucceeds(userDb(PRO_UID).doc(`establishments/${EST}/slots/2026-12-11_10-00`).delete());
});

test("LOT 2d B3: no orphan slot can be created, and an existing orphan slot cannot be claimed", async () => {
  await seedRoles();
  const alice = userDb(ALICE_UID);
  const slots = estOf(alice).collection("slots");
  const created = () => new Date(Date.now() - 2000);
  // Slot alone (no booking in the batch).
  await assertFails(slots.doc("2026-12-12_10-00").set({ bookingId: "bk_ghost", customerUid: ALICE_UID, createdAt: created() }));
  // Slot whose booking points to ANOTHER slot.
  let batch = alice.batch();
  batch.set(slots.doc("2026-12-12_11-00"), { bookingId: "bk_mismatch", customerUid: ALICE_UID, createdAt: created() });
  batch.set(slots.doc("2026-12-12_12-00"), { bookingId: "bk_mismatch", customerUid: ALICE_UID, createdAt: created() });
  batch.set(estOf(alice).collection("bookings").doc("bk_mismatch"), bookingData(ALICE_UID, { slotId: "2026-12-12_11-00" }));
  await assertFails(batch.commit());
  // Slot pointing to a booking that already exists (not created in the same batch).
  await assertSucceeds(bookWithSlot(alice, ALICE_UID, "bk_existing", "2026-12-12_13-00"));
  await assertFails(slots.doc("2026-12-12_14-00").set({ bookingId: "bk_existing", customerUid: ALICE_UID, createdAt: created() }));
  // Slot created by Alice for a booking of Bob in the same batch.
  batch = alice.batch();
  batch.set(slots.doc("2026-12-12_15-00"), { bookingId: "bk_bob_x", customerUid: ALICE_UID, createdAt: created() });
  batch.set(estOf(alice).collection("bookings").doc("bk_bob_x"), bookingData(BOB_UID, { slotId: "2026-12-12_15-00" }));
  await assertFails(batch.commit());

  // A legacy orphan slot (written before these rules) cannot be claimed by a new booking...
  await seedRaw(`establishments/${EST}/slots/2026-12-12_16-00`, { bookingId: "bk_future", customerUid: BOB_UID, createdAt: new Date(Date.now() - 5000) });
  await assertFails(estOf(userDb(BOB_UID)).collection("bookings").doc("bk_future").set(bookingData(BOB_UID, { slotId: "2026-12-12_16-00" })));
  // ...and can be cleaned up by its customer or the owning pro, never by another customer.
  await assertFails(userDb(CAROL_UID).doc(`establishments/${EST}/slots/2026-12-12_16-00`).delete());
  await assertSucceeds(userDb(PRO_UID).doc(`establishments/${EST}/slots/2026-12-12_16-00`).delete());
});

test("LOT 2d B4: a booking update can only change status and updatedAt (server time)", async () => {
  await seedRoles();
  await assertSucceeds(bookWithSlot(userDb(ALICE_UID), ALICE_UID, "bk_b4", "2026-12-13_10-00"));
  const asAlice = estOf(userDb(ALICE_UID)).collection("bookings").doc("bk_b4");
  const asPro = estOf(userDb(PRO_UID)).collection("bookings").doc("bk_b4");
  const frozen = {
    customerUid: BOB_UID, ticketCode: "BZY-FAKE", serviceId: "srv_9", serviceNameFr: "Autre",
    slotId: "2026-12-13_11-00", dateLabel: "Ven 11 Déc", timeSlot: "18:00", priceDzd: 1,
    notes: "x", createdAt: new Date(Date.now() - 100000),
  };
  for (const [field, value] of Object.entries(frozen)) {
    await assertFails(asAlice.update({ status: "CANCELLED", [field]: value, updatedAt: serverTime() }));
    await assertFails(asPro.update({ status: "COMPLETED", [field]: value, updatedAt: serverTime() }));
  }
  await assertFails(asPro.update({ status: "COMPLETED", extra: true, updatedAt: serverTime() }));
  await assertFails(asPro.update({ status: "COMPLETED", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(asPro.update({ status: "UNKNOWN", updatedAt: serverTime() }));
  await assertFails(asAlice.update({ status: "COMPLETED", updatedAt: serverTime() }));
  await assertFails(asPro.delete());
  await assertSucceeds(asPro.update({ status: "COMPLETED", updatedAt: serverTime() }));
  const data = await readAsAdmin(`establishments/${EST}/bookings/bk_b4`);
  if (data.priceDzd !== 2500 || data.timeSlot !== "14:00" || data.slotId !== "2026-12-13_10-00") {
    throw new Error("frozen booking fields were modified");
  }
});

test("LOT 2d: unauthenticated users and other professionals cannot touch bookings or slots", async () => {
  await seedRoles();
  await assertSucceeds(bookWithSlot(userDb(ALICE_UID), ALICE_UID, "bk_acl", "2026-12-14_10-00", "est_other"));
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.doc("establishments/est_other/slots/2026-12-14_10-00").get());
  await assertFails(unauth.doc("establishments/est_other/bookings/bk_acl").get());
  await assertFails(bookWithSlot(unauth, ALICE_UID, "bk_unauth", "2026-12-14_11-00", "est_other"));
  // PRO_UID does not own est_other: cannot read, complete, cancel or free.
  await assertFails(userDb(PRO_UID).doc("establishments/est_other/bookings/bk_acl").get());
  await assertFails(userDb(PRO_UID).doc("establishments/est_other/bookings/bk_acl").update({ status: "CANCELLED", updatedAt: serverTime() }));
  await assertSucceeds(userDb(ALICE_UID).doc("establishments/est_other/bookings/bk_acl").update({ status: "CANCELLED", updatedAt: serverTime() }));
  await assertFails(userDb(PRO_UID).doc("establishments/est_other/slots/2026-12-14_10-00").delete());
  await assertFails(userDb(BOB_UID).doc("establishments/est_other/slots/2026-12-14_10-00").delete());
  await assertSucceeds(userDb(ADMIN_UID).doc("establishments/est_other/slots/2026-12-14_10-00").delete());
});

test("LOT 2d concurrency: N customers booking the same slot at once, exactly one succeeds", async () => {
  await seedRoles();
  const uids = [ALICE_UID, BOB_UID, CAROL_UID, "dave_1", "erin_2", "frank_3"];
  const results = await Promise.allSettled(
    uids.map((uid, i) => bookWithSlot(userDb(uid), uid, `bk_race_${i}`, "2026-12-15_10-00"))
  );
  const winners = results.filter((r) => r.status === "fulfilled").length;
  if (winners !== 1) throw new Error(`expected exactly 1 booking, got ${winners}`);
  const slot = await readAsAdmin(`establishments/${EST}/slots/2026-12-15_10-00`);
  const winnerIndex = results.findIndex((r) => r.status === "fulfilled");
  if (slot.bookingId !== `bk_race_${winnerIndex}`) throw new Error("slot does not point to the winning booking");
  for (let i = 0; i < uids.length; i++) {
    const b = await readAsAdmin(`establishments/${EST}/bookings/bk_race_${i}`);
    if ((b !== null) !== (i === winnerIndex)) throw new Error(`booking ${i} existence is inconsistent`);
  }
});

test("LOT 2d concurrency: completing and cancel+free racing on one booking stay consistent", async () => {
  await seedRoles();
  for (let round = 0; round < 5; round++) {
    const slotId = `2026-12-16_1${round}-00`;
    const id = `bk_rc_${round}`;
    await assertSucceeds(bookWithSlot(userDb(ALICE_UID), ALICE_UID, id, slotId));
    const alice = userDb(ALICE_UID);
    const cancelAndFree = alice.batch();
    cancelAndFree.update(estOf(alice).collection("bookings").doc(id), { status: "CANCELLED", updatedAt: serverTime() });
    cancelAndFree.delete(estOf(alice).collection("slots").doc(slotId));
    const complete = estOf(userDb(PRO_UID)).collection("bookings").doc(id).update({ status: "COMPLETED", updatedAt: serverTime() });
    const [c, p] = await Promise.allSettled([cancelAndFree.commit(), complete]);
    const booking = await readAsAdmin(`establishments/${EST}/bookings/${id}`);
    const slot = await readAsAdmin(`establishments/${EST}/slots/${slotId}`);
    if ((c.status === "fulfilled") === (p.status === "fulfilled")) throw new Error(`round ${round}: exactly one must win`);
    if (booking.status === "CANCELLED" && slot !== null) throw new Error(`round ${round}: cancelled but slot kept`);
    if (booking.status === "COMPLETED" && slot === null) throw new Error(`round ${round}: completed but slot freed`);
  }
});
