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

test("B2 appointment projection: ISO history requires its matching booking in the same batch", async () => {
  await seedCatalogue();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`establishments/${EST_A}`).set(sampleEstablishment());
  });
  const aliceDb = userDb(ALICE_UID);
  const booking = agendaBooking(ALICE_UID, {
    id: "BZY-B2-PROJECTION-ATOMIC",
    pro: "pro_a1",
    service: "srv_cut",
    date: DAY,
    time: "14:00",
  });
  // The fake helper prefixes ticketCode; normalize it to the real B2 invariant:
  // booking document ID == ticketCode == customer appointment document ID.
  booking.ticketCode = "BZY-B2-PROJECTION-ATOMIC";
  const appointmentRef = aliceDb.doc(`users/${ALICE_UID}/appointments/BZY-B2-PROJECTION-ATOMIC`);
  const bookingRef = aliceDb.doc(`establishments/${EST_A}/bookings/BZY-B2-PROJECTION-ATOMIC`);
  const agendaRef = aliceDb.doc(`establishments/${EST_A}/agendas/pro_a1_${DAY}`);
  const before = await currentCells(aliceDb, EST_A, `pro_a1_${DAY}`);
  const after = markCells(before, "14:00", booking.durationMinutes, "1");
  const projection = {
    userId: ALICE_UID,
    ticketCode: "BZY-B2-PROJECTION-ATOMIC",
    establishmentId: EST_A,
    establishmentNameFr: "Institut Test",
    serviceId: "srv_cut",
    serviceNameFr: CATALOGUE.srv_cut.nameFr,
    stylistNameFr: "pro_a1",
    dateLabel: DAY,
    timeSlot: "14:00",
    priceDzd: CATALOGUE.srv_cut.priceDzd,
    status: "UPCOMING",
    createdAt: serverTime(),
    updatedAt: serverTime(),
  };
  const batch = aliceDb.batch();
  batch.set(bookingRef, booking);
  batch.set(agendaRef, { cells: after, lastOp: "BZY-B2-PROJECTION-ATOMIC:BOOK" });
  batch.set(appointmentRef, projection);
  await assertSucceeds(batch.commit());

  const saved = await appointmentRef.get();
  if (!saved.exists || saved.get("ticketCode") !== projection.ticketCode) {
    throw new Error("atomic B2 history projection was not written");
  }
  await assertFails(appointmentRef.update({ status: "CANCELLED", updatedAt: serverTime() }));

  const forged = aliceDb.doc(`users/${ALICE_UID}/appointments/BZY-FORGED-ISO`);
  await assertFails(forged.set({ ...projection, ticketCode: "BZY-FORGED-ISO" }));
});

test("Legacy VRO appointment projection remains creatable and cancellable", async () => {
  const aliceDb = userDb(ALICE_UID);
  const ref = aliceDb.doc(`users/${ALICE_UID}/appointments/VRO-LEGACY-COMPAT`);
  const payload = {
    userId: ALICE_UID,
    ticketCode: "VRO-LEGACY-COMPAT",
    establishmentId: "est_pro_owned",
    establishmentNameFr: "Institut Test",
    serviceId: "srv_1",
    serviceNameFr: "Brushing",
    dateLabel: "Sam 30 Nov",
    timeSlot: "14:00",
    priceDzd: 2500,
    status: "UPCOMING",
    createdAt: serverTime(),
    updatedAt: serverTime(),
  };
  await assertSucceeds(ref.set(payload));
  await assertSucceeds(ref.update({ status: "CANCELLED", updatedAt: serverTime() }));
  const cancelled = await ref.get();
  if (cancelled.get("status") !== "CANCELLED") throw new Error("legacy cancellation failed");
  await assertFails(userDb(BOB_UID).doc(ref.path).get());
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

// LOT 2d (B2): the legacy slot-only creation path is closed. Legacy bookings that already exist are
// seeded with rules disabled (as historical data) to keep testing their cancel / complete / free rules.
async function seedLegacyBooking(_db, uid, bookingId, slotId = "2026-12-10_14-00", est = "est_pro_owned") {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const estRef = ctx.firestore().collection("establishments").doc(est);
    await estRef.collection("slots").doc(slotId).set({ bookingId, customerUid: uid, createdAt: new Date(Date.now() - 2000) });
    await estRef.collection("bookings").doc(bookingId).set(bookingData(uid, { slotId }));
  });
}

test("Bookings (legacy): slot-only creation is closed for everybody; a seeded legacy slot cannot be double-booked", async () => {
  await seedRoles();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  // LOT 2d (B2): the legacy slot-only creation is refused for everybody (agenda bookings replace it).
  await assertFails(bookWithSlot(aliceDb, ALICE_UID, "bk_alice"));
  await seedLegacyBooking(aliceDb, ALICE_UID, "bk_alice");
  await assertFails(bookWithSlot(bobDb, BOB_UID, "bk_bob")); // same slot already taken
  await assertFails(bookWithSlot(bobDb, BOB_UID, "bk_bob2", "2026-12-10_15-00"));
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
  await assertSucceeds(seedLegacyBooking(aliceDb, ALICE_UID, "bk_1"));
  // a second establishment not owned by PRO_UID
  await assertSucceeds(seedLegacyBooking(aliceDb, ALICE_UID, "bk_other", "2026-12-12_10-00", "est_other"));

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
  await assertSucceeds(seedLegacyBooking(aliceDb, ALICE_UID, "bk_c"));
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
  await assertSucceeds(seedLegacyBooking(userDb(ALICE_UID), ALICE_UID, "bk_b1"));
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
  // Once freed, the legacy slot-only creation stays closed (new bookings use the agenda, B2).
  await assertFails(bookWithSlot(userDb(BOB_UID), BOB_UID, "bk_b1_bob2"));
});

test("LOT 2d B1: COMPLETED keeps its slot; a CANCELLED booking's slot can be freed later by customer or owning pro only", async () => {
  await seedRoles();
  await assertSucceeds(seedLegacyBooking(userDb(ALICE_UID), ALICE_UID, "bk_done", "2026-12-11_09-00"));
  const bookingDone = estOf(userDb(PRO_UID)).collection("bookings").doc("bk_done");
  await assertSucceeds(bookingDone.update({ status: "COMPLETED", updatedAt: serverTime() }));
  for (const uid of [ALICE_UID, PRO_UID, ADMIN_UID]) {
    await assertFails(userDb(uid).doc(`establishments/${EST}/slots/2026-12-11_09-00`).delete());
  }

  await assertSucceeds(seedLegacyBooking(userDb(ALICE_UID), ALICE_UID, "bk_c1", "2026-12-11_10-00"));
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
  await assertSucceeds(seedLegacyBooking(alice, ALICE_UID, "bk_existing", "2026-12-12_13-00"));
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
  await assertSucceeds(seedLegacyBooking(userDb(ALICE_UID), ALICE_UID, "bk_b4", "2026-12-13_10-00"));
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
  await assertSucceeds(seedLegacyBooking(userDb(ALICE_UID), ALICE_UID, "bk_acl", "2026-12-14_10-00", "est_other"));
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

test("LOT 2d concurrency: N customers racing on the closed legacy slot path all fail", async () => {
  await seedRoles();
  const uids = [ALICE_UID, BOB_UID, CAROL_UID, "dave_1", "erin_2", "frank_3"];
  const results = await Promise.allSettled(
    uids.map((uid, i) => bookWithSlot(userDb(uid), uid, `bk_race_${i}`, "2026-12-15_10-00"))
  );
  const winners = results.filter((r) => r.status === "fulfilled").length;
  if (winners !== 0) throw new Error(`legacy creation must be closed, got ${winners}`);
  if ((await readAsAdmin(`establishments/${EST}/slots/2026-12-15_10-00`)) !== null) throw new Error("no slot expected");
});

test("LOT 2d concurrency: completing and cancel+free racing on one booking stay consistent", async () => {
  await seedRoles();
  for (let round = 0; round < 5; round++) {
    const slotId = `2026-12-16_1${round}-00`;
    const id = `bk_rc_${round}`;
    await assertSucceeds(seedLegacyBooking(userDb(ALICE_UID), ALICE_UID, id, slotId));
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

// ---------------------------------------------------------------------------
// LOT 2d (B2) — professional catalogue + per-professional agenda (5-minute cells, Africa/Algiers)
// ---------------------------------------------------------------------------
const CELLS = 288;
const EST_A = "est_pro_owned"; // owned by PRO_UID (see seedRoles)
const EST_B = "est_other";
const zeros = () => "0".repeat(CELLS);
const minutesOf = (hhmm) => parseInt(hhmm.slice(0, 2), 10) * 60 + parseInt(hhmm.slice(3, 5), 10);
function cellsBetween(from, to) {
  const a = minutesOf(from) / 5;
  const b = minutesOf(to) / 5;
  return "0".repeat(a) + "1".repeat(b - a) + "0".repeat(CELLS - b);
}
const WORKDAY = cellsBetween("09:00", "18:00");
const CATALOGUE = {
  srv_cut: { nameFr: "Coupe", durationMinutes: 45, priceDzd: 1500, rituals: {} },
  srv_color: { nameFr: "Coloration", durationMinutes: 120, priceDzd: 6000, rituals: { rit_gold: { bonusMinutes: 25, netAddDzd: 1200 } } },
};

// Algiers calendar helpers (UTC+1, no DST).
function algiersDate(offsetDays) {
  const d = new Date(Date.now() + 3600 * 1000 + offsetDays * 86400 * 1000);
  return d.toISOString().slice(0, 10);
}
function isoDow(dateStr) {
  const d = new Date(`${dateStr}T00:00:00Z`).getUTCDay();
  return d === 0 ? 7 : d;
}
function nextDays(count, predicate, from = 2) {
  const out = [];
  for (let i = from; out.length < count && i < 29; i++) {
    const ds = algiersDate(i);
    if (predicate(ds)) out.push(ds);
  }
  return out;
}
const [DAY, DAY2, CLOSED_DAY, SPECIAL_DAY] = nextDays(4, (d) => isoDow(d) !== 7);
const SUNDAY = nextDays(1, (d) => isoDow(d) === 7)[0];

async function seedCatalogue() {
  await seedRoles();
  const weekly = { "1": WORKDAY, "2": WORKDAY, "3": WORKDAY, "4": WORKDAY, "5": WORKDAY, "6": WORKDAY, "7": zeros() };
  const exceptions = { [CLOSED_DAY]: zeros(), [SPECIAL_DAY]: cellsBetween("14:00", "16:00") };
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const pro = (est, id, serviceIds, active = true) =>
      db.doc(`establishments/${est}/professionals/${id}`).set({ nameFr: id, active, serviceIds, weeklyCells: weekly, exceptions });
    await pro(EST_A, "pro_a1", ["srv_cut", "srv_color"]);
    await pro(EST_A, "pro_a2", ["srv_cut"]);
    await pro(EST_A, "pro_off", ["srv_cut"], false);
    await pro(EST_B, "pro_b1", ["srv_cut", "srv_color"]);
    for (const est of [EST_A, EST_B]) {
      for (const [id, svc] of Object.entries(CATALOGUE)) await db.doc(`establishments/${est}/services/${id}`).set(svc);
    }
  });
}

function catalogueDuration(service, ritual) {
  return CATALOGUE[service].durationMinutes + (ritual ? CATALOGUE[service].rituals[ritual].bonusMinutes : 0);
}
function cataloguePrice(service, ritual) {
  return CATALOGUE[service].priceDzd + (ritual ? CATALOGUE[service].rituals[ritual].netAddDzd : 0);
}

function agendaBooking(uid, o) {
  const duration = o.durationMinutes ?? catalogueDuration(o.service, o.ritual);
  const data = {
    customerUid: uid,
    ticketCode: `BZY-${o.id}`,
    serviceId: o.service,
    serviceNameFr: CATALOGUE[o.service]?.nameFr ?? "Inconnu",
    professionalId: o.pro,
    slotDate: o.date,
    startTime: o.time,
    durationMinutes: duration,
    slotId: `${o.pro}_${o.date}_${o.time.replace(":", "-")}`,
    dateLabel: o.date,
    timeSlot: o.time,
    priceDzd: o.priceDzd ?? cataloguePrice(o.service, o.ritual),
    status: "UPCOMING",
    createdAt: new Date(Date.now() - 2000),
    updatedAt: new Date(Date.now() - 2000),
    ...(o.ritual ? { ritualId: o.ritual } : {}),
    ...(o.extra || {}),
  };
  return data;
}

function markCells(cells, time, minutes, ch) {
  const a = minutesOf(time) / 5;
  const n = minutes / 5;
  return cells.slice(0, a) + ch.repeat(n) + cells.slice(a + n);
}

async function currentCells(db, est, agendaId) {
  const snap = await db.doc(`establishments/${est}/agendas/${agendaId}`).get();
  return snap.exists ? snap.data().cells : zeros();
}

// What the app does: one batch = booking + its agenda cells. Options let a "modified client" cheat.
async function bookAgenda(uid, o) {
  const db = o.db || userDb(uid);
  const est = o.est || EST_A;
  const data = agendaBooking(uid, o);
  const agendaId = `${o.pro}_${o.date}`;
  const before = o.cellsBefore ?? (await currentCells(db, est, agendaId));
  const cells = o.cellsFn ? o.cellsFn(before) : markCells(before, o.time, data.durationMinutes, "1");
  const batch = db.batch();
  if (!o.skipAgenda) batch.set(db.doc(`establishments/${est}/agendas/${agendaId}`), { cells, lastOp: `${o.id}:BOOK` });
  if (!o.skipBooking) batch.set(db.doc(`establishments/${est}/bookings/${o.id}`), data);
  return batch.commit();
}

async function cancelAgenda(uid, o) {
  const db = o.db || userDb(uid);
  const est = o.est || EST_A;
  const booking = await readAsAdmin(`establishments/${est}/bookings/${o.id}`);
  const agendaId = `${booking.professionalId}_${booking.slotDate}`;
  const before = await readAsAdmin(`establishments/${est}/agendas/${agendaId}`);
  const cells = o.cellsFn ? o.cellsFn(before.cells) : markCells(before.cells, booking.startTime, booking.durationMinutes, "0");
  const batch = db.batch();
  if (!o.skipBooking) batch.update(db.doc(`establishments/${est}/bookings/${o.id}`), { status: o.status || "CANCELLED", updatedAt: serverTime() });
  if (!o.skipAgenda) batch.set(db.doc(`establishments/${est}/agendas/${agendaId}`), { cells, lastOp: `${o.lastOpId || o.id}:RELEASE` });
  return batch.commit();
}

// Mode B (first available professional): try the establishment's professionals for this service in
// order, each attempt being one atomic batch. Returns the professional obtained, or null.
async function autoAssign(uid, o, pros) {
  for (const pro of pros) {
    try {
      await bookAgenda(uid, { ...o, pro, id: `${o.id}_${pro}` });
      return pro;
    } catch (e) {
      // conflict or not allowed: try the next professional
    }
  }
  return null;
}

async function agendaCells(est, agendaId) {
  const a = await readAsAdmin(`establishments/${est}/agendas/${agendaId}`);
  return a ? a.cells : zeros();
}

test("B2: two different professionals get the same time; one professional never twice", async () => {
  await seedCatalogue();
  await assertSucceeds(bookAgenda(ALICE_UID, { id: "b2_1", pro: "pro_a1", service: "srv_cut", date: DAY, time: "10:00" }));
  await assertSucceeds(bookAgenda(BOB_UID, { id: "b2_2", pro: "pro_a2", service: "srv_cut", date: DAY, time: "10:00" }));
  // Same professional, same start, or any overlapping start: refused.
  await assertFails(bookAgenda(CAROL_UID, { id: "b2_3", pro: "pro_a1", service: "srv_cut", date: DAY, time: "10:00" }));
  await assertFails(bookAgenda(CAROL_UID, { id: "b2_4", pro: "pro_a1", service: "srv_cut", date: DAY, time: "10:40" }));
  await assertFails(bookAgenda(CAROL_UID, { id: "b2_5", pro: "pro_a1", service: "srv_cut", date: DAY, time: "09:20" }));
  // Back to back is fine.
  await assertSucceeds(bookAgenda(CAROL_UID, { id: "b2_6", pro: "pro_a1", service: "srv_cut", date: DAY, time: "10:45" }));
  await assertSucceeds(bookAgenda(CAROL_UID, { id: "b2_7", pro: "pro_a1", service: "srv_cut", date: DAY, time: "09:15" }));
  // Same professional on another day is independent.
  await assertSucceeds(bookAgenda(BOB_UID, { id: "b2_8", pro: "pro_a1", service: "srv_cut", date: DAY2, time: "10:00" }));
});

test("B2: the real duration (service + ritual) blocks overlaps", async () => {
  await seedCatalogue();
  // Coloration 120 min + ritual 25 min = 145 min: 10:00 -> 12:25.
  await assertSucceeds(bookAgenda(ALICE_UID, { id: "d_1", pro: "pro_a1", service: "srv_color", ritual: "rit_gold", date: DAY, time: "10:00" }));
  const cells = await agendaCells(EST_A, `pro_a1_${DAY}`);
  if (cells !== markCells(zeros(), "10:00", 145, "1")) throw new Error("agenda must hold exactly 145 minutes");
  await assertFails(bookAgenda(BOB_UID, { id: "d_2", pro: "pro_a1", service: "srv_cut", date: DAY, time: "12:20" }));
  await assertFails(bookAgenda(BOB_UID, { id: "d_3", pro: "pro_a1", service: "srv_cut", date: DAY, time: "12:00" }));
  await assertSucceeds(bookAgenda(BOB_UID, { id: "d_4", pro: "pro_a1", service: "srv_cut", date: DAY, time: "12:25" }));
  // An unknown ritual is refused.
  await assertFails(bookAgenda(BOB_UID, { id: "d_5", pro: "pro_a1", service: "srv_color", ritual: "rit_fake", durationMinutes: 120, priceDzd: 6000, date: DAY, time: "15:00" }));
});

test("B2: concurrent bookings of one professional never produce a double booking", async () => {
  await seedCatalogue();
  const uids = [ALICE_UID, BOB_UID, CAROL_UID, "dave_1", "erin_2", "frank_3"];
  // All start times overlap each other (45-minute service).
  const times = ["10:00", "10:00", "10:15", "10:30", "10:15", "10:00"];
  const results = await Promise.allSettled(
    uids.map((uid, i) => bookAgenda(uid, { id: `race_${i}`, pro: "pro_a1", service: "srv_cut", date: DAY, time: times[i], cellsBefore: zeros() }))
  );
  const winners = results.map((r, i) => (r.status === "fulfilled" ? i : -1)).filter((i) => i >= 0);
  if (winners.length !== 1) throw new Error(`expected exactly 1 booking, got ${winners.length}`);
  const w = winners[0];
  if ((await agendaCells(EST_A, `pro_a1_${DAY}`)) !== markCells(zeros(), times[w], 45, "1")) throw new Error("agenda must hold only the winner");
  for (let i = 0; i < uids.length; i++) {
    const b = await readAsAdmin(`establishments/${EST_A}/bookings/race_${i}`);
    if ((b !== null) !== (i === w)) throw new Error(`booking ${i} existence is inconsistent`);
  }
});

test("B2 mode A: only an active professional of THIS establishment who performs the service", async () => {
  await seedCatalogue();
  await assertFails(bookAgenda(ALICE_UID, { id: "m_1", pro: "pro_a2", service: "srv_color", date: DAY, time: "10:00" })); // not his service
  await assertFails(bookAgenda(ALICE_UID, { id: "m_2", pro: "pro_b1", service: "srv_cut", date: DAY, time: "10:00" })); // other establishment
  await assertFails(bookAgenda(ALICE_UID, { id: "m_3", pro: "pro_off", service: "srv_cut", date: DAY, time: "10:00" })); // inactive
  await assertFails(bookAgenda(ALICE_UID, { id: "m_4", pro: "pro_ghost", service: "srv_cut", date: DAY, time: "10:00" })); // unknown
  await assertFails(bookAgenda(ALICE_UID, { id: "m_5", pro: "pro_a1", service: "srv_ghost", durationMinutes: 45, priceDzd: 1500, date: DAY, time: "10:00" }));
  await assertSucceeds(bookAgenda(ALICE_UID, { id: "m_6", pro: "pro_a1", service: "srv_color", date: DAY, time: "10:00" }));
  await assertSucceeds(bookAgenda(ALICE_UID, { id: "m_7", est: EST_B, pro: "pro_b1", service: "srv_cut", date: DAY, time: "10:00" }));
});

test("B2 mode B: automatic assignment picks only an available professional, or fails cleanly", async () => {
  await seedCatalogue();
  const pros = ["pro_a1", "pro_a2"];
  const base = { service: "srv_cut", date: DAY, time: "11:00" };
  if ((await autoAssign(ALICE_UID, { ...base, id: "auto_1" }, pros)) !== "pro_a1") throw new Error("first free professional expected");
  if ((await autoAssign(BOB_UID, { ...base, id: "auto_2" }, pros)) !== "pro_a2") throw new Error("second professional expected");
  if ((await autoAssign(CAROL_UID, { ...base, id: "auto_3" }, pros)) !== null) throw new Error("nobody must be available");
  for (const pro of pros) {
    if ((await readAsAdmin(`establishments/${EST_A}/bookings/auto_3_${pro}`)) !== null) throw new Error("no write on failure");
  }
  // Concurrent automatic assignments: 3 customers, 2 professionals -> exactly 2 succeed, on different professionals.
  const t = { service: "srv_cut", date: DAY, time: "15:00" };
  const got = await Promise.all([ALICE_UID, BOB_UID, CAROL_UID].map((u, i) => autoAssign(u, { ...t, id: `auto_c${i}` }, pros)));
  const assigned = got.filter((g) => g !== null);
  if (assigned.length !== 2 || new Set(assigned).size !== 2) throw new Error(`unexpected assignment ${JSON.stringify(got)}`);
});

test("B2: a modified client cannot cheat on duration, cells, price, key, hours or dates", async () => {
  await seedCatalogue();
  const ok = { pro: "pro_a1", service: "srv_color", date: DAY, time: "10:00" };
  await assertFails(bookAgenda(ALICE_UID, { ...ok, id: "c_1", durationMinutes: 60 })); // shorter duration
  await assertFails(bookAgenda(ALICE_UID, { ...ok, id: "c_2", cellsFn: (c) => markCells(c, "10:00", 60, "1") })); // fewer cells
  await assertFails(bookAgenda(ALICE_UID, { ...ok, id: "c_3", cellsFn: (c) => markCells(c, "10:00", 180, "1") })); // extra cells
  await assertFails(bookAgenda(ALICE_UID, { ...ok, id: "c_4", cellsFn: (c) => markCells(markCells(c, "10:00", 120, "1"), "16:00", 30, "1") }));
  await assertFails(bookAgenda(ALICE_UID, { ...ok, id: "c_5", priceDzd: 100 })); // price
  await assertFails(bookAgenda(ALICE_UID, { ...ok, id: "c_6", extra: { slotId: "anything" } })); // non-deterministic key
  await assertFails(bookAgenda(ALICE_UID, { ...ok, id: "c_7", extra: { timeSlot: "11:00" } }));
  await assertFails(bookAgenda(ALICE_UID, { ...ok, id: "c_8", skipAgenda: true })); // booking without agenda
  await assertFails(bookAgenda(ALICE_UID, { ...ok, id: "c_9", skipBooking: true })); // agenda without booking
  await assertFails(bookAgenda(ALICE_UID, { ...ok, id: "c_10", time: "10:02" })); // off the 5-minute grid
  await assertFails(bookAgenda(ALICE_UID, { ...ok, id: "c_11", time: "08:30" })); // before opening
  await assertFails(bookAgenda(ALICE_UID, { ...ok, id: "c_12", time: "16:30" })); // ends after 18:00
  await assertFails(bookAgenda(ALICE_UID, { ...ok, id: "c_13", date: SUNDAY })); // weekly day off
  await assertFails(bookAgenda(ALICE_UID, { ...ok, id: "c_14", date: CLOSED_DAY })); // exception: closed
  await assertFails(bookAgenda(ALICE_UID, { ...ok, id: "c_15", service: "srv_cut", date: SPECIAL_DAY, time: "10:00" })); // exception hours
  await assertSucceeds(bookAgenda(ALICE_UID, { ...ok, id: "c_16", service: "srv_cut", date: SPECIAL_DAY, time: "14:00" }));
  await assertFails(bookAgenda(ALICE_UID, { ...ok, id: "c_17", date: algiersDate(31) })); // beyond 30 days
  await assertFails(bookAgenda(ALICE_UID, { ...ok, id: "c_18", date: algiersDate(-1) })); // past
  await assertFails(bookAgenda(ALICE_UID, { ...ok, id: "c_19", date: "2026-02-30" })); // not a real date
  await assertFails(bookAgenda(ALICE_UID, { ...ok, id: "c_20", extra: { customerUid: BOB_UID } })); // for someone else
  await assertFails(bookAgenda(ALICE_UID, { ...ok, id: "c_21", extra: { status: "COMPLETED" } }));
  // Taking cells already occupied by someone else, while declaring an empty agenda.
  await assertSucceeds(bookAgenda(BOB_UID, { pro: "pro_a2", service: "srv_cut", date: DAY, time: "10:00", id: "c_22" }));
  await assertFails(bookAgenda(ALICE_UID, { pro: "pro_a2", service: "srv_cut", date: DAY, time: "10:30", id: "c_23", cellsBefore: zeros() }));
  // Wiping someone else's cells while booking elsewhere.
  await assertFails(bookAgenda(ALICE_UID, { pro: "pro_a2", service: "srv_cut", date: DAY, time: "14:00", id: "c_24",
    cellsFn: (c) => markCells(markCells(c, "10:00", 45, "0"), "14:00", 45, "1") }));
  if ((await agendaCells(EST_A, `pro_a2_${DAY}`)) !== markCells(zeros(), "10:00", 45, "1")) throw new Error("agenda must be untouched");
  // Direct agenda writes are never accepted on their own.
  await assertFails(userDb(ALICE_UID).doc(`establishments/${EST_A}/agendas/pro_a2_${DAY}`).set({ cells: zeros(), lastOp: "c_22:RELEASE" }));
  await assertFails(userDb(ALICE_UID).doc(`establishments/${EST_A}/agendas/pro_a2_${DAY}`).delete());
});

test("B2 release (B1): cells are freed only together with a cancellation, never abusively", async () => {
  await seedCatalogue();
  await assertSucceeds(bookAgenda(ALICE_UID, { id: "r_1", pro: "pro_a1", service: "srv_cut", date: DAY, time: "10:00" }));
  await assertFails(cancelAgenda(ALICE_UID, { id: "r_1", skipAgenda: true })); // cancel without release
  await assertFails(cancelAgenda(ALICE_UID, { id: "r_1", skipBooking: true })); // release without cancel
  await assertFails(cancelAgenda(BOB_UID, { id: "r_1" })); // another customer
  await assertFails(cancelAgenda(ALICE_UID, { id: "r_1", cellsFn: (c) => zeros().slice(0, 0) + markCells(c, "10:00", 45, "0").replace(/^0/, "1") }));
  await assertSucceeds(cancelAgenda(ALICE_UID, { id: "r_1" }));
  if ((await agendaCells(EST_A, `pro_a1_${DAY}`)) !== zeros()) throw new Error("cells must be free");
  // Re-booked by Bob; Alice's old booking can never release them again.
  await assertSucceeds(bookAgenda(BOB_UID, { id: "r_2", pro: "pro_a1", service: "srv_cut", date: DAY, time: "10:00" }));
  await assertFails(cancelAgenda(ALICE_UID, { id: "r_1", skipBooking: true }));
  await assertFails(cancelAgenda(ALICE_UID, { id: "r_1" }));
  // The owning professional can cancel + release; a completed booking keeps its cells.
  await assertSucceeds(cancelAgenda(PRO_UID, { id: "r_2" }));
  await assertSucceeds(bookAgenda(CAROL_UID, { id: "r_3", pro: "pro_a1", service: "srv_cut", date: DAY, time: "10:00" }));
  await assertSucceeds(estOf(userDb(PRO_UID)).collection("bookings").doc("r_3").update({ status: "COMPLETED", updatedAt: serverTime() }));
  await assertFails(cancelAgenda(PRO_UID, { id: "r_3" }));
  await assertFails(cancelAgenda(PRO_UID, { id: "r_3", skipBooking: true }));
  if ((await agendaCells(EST_A, `pro_a1_${DAY}`)) !== markCells(zeros(), "10:00", 45, "1")) throw new Error("completed keeps its cells");
  // A professional of another establishment cannot cancel.
  await assertSucceeds(bookAgenda(ALICE_UID, { id: "r_4", est: EST_B, pro: "pro_b1", service: "srv_cut", date: DAY, time: "10:00" }));
  await assertFails(cancelAgenda(PRO_UID, { id: "r_4", est: EST_B }));
});

test("B2 ACL: ESTABLISHMENT-only and unlinked PROFESSIONAL cannot cancel or complete", async () => {
  await seedCatalogue();
  const ESTABLISHMENT_UID = "est_manager_b2_654";
  const UNLINKED_PRO_UID = "pro_unlinked_b2_987";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("roles").doc(ESTABLISHMENT_UID).set({
      roles: ["CUSTOMER", "ESTABLISHMENT"],
      establishmentIds: [EST_A],
      active: true,
    });
    await db.collection("roles").doc(UNLINKED_PRO_UID).set({
      roles: ["CUSTOMER", "PROFESSIONAL"],
      active: true,
    });
  });

  await assertSucceeds(bookAgenda(ALICE_UID, {
    id: "acl_b2_1", pro: "pro_a1", service: "srv_cut", date: DAY, time: "10:00",
  }));
  const bookingPath = `establishments/${EST_A}/bookings/acl_b2_1`;
  const agendaPath = `establishments/${EST_A}/agendas/pro_a1_${DAY}`;
  const establishmentDb = userDb(ESTABLISHMENT_UID);
  const unlinkedDb = userDb(UNLINKED_PRO_UID);

  await assertFails(establishmentDb.doc(bookingPath).update({ status: "COMPLETED", updatedAt: serverTime() }));
  await assertFails(cancelAgenda(ESTABLISHMENT_UID, { id: "acl_b2_1" }));
  await assertFails(unlinkedDb.doc(bookingPath).update({ status: "COMPLETED", updatedAt: serverTime() }));
  await assertFails(cancelAgenda(UNLINKED_PRO_UID, { id: "acl_b2_1" }));

  const booking = await readAsAdmin(bookingPath);
  const agenda = await readAsAdmin(agendaPath);
  if (booking.status !== "UPCOMING") throw new Error("unauthorized actor changed booking status");
  if (agenda.cells !== markCells(zeros(), "10:00", 45, "1")) {
    throw new Error("unauthorized actor changed the professional agenda");
  }
});

test("B2 (B4): professional, date, time, duration, key, ritual and price of a booking are frozen", async () => {
  await seedCatalogue();
  await assertSucceeds(bookAgenda(ALICE_UID, { id: "f_1", pro: "pro_a1", service: "srv_color", ritual: "rit_gold", date: DAY, time: "10:00" }));
  const asPro = estOf(userDb(PRO_UID)).collection("bookings").doc("f_1");
  const frozen = { professionalId: "pro_a2", slotDate: DAY2, startTime: "11:00", durationMinutes: 5, slotId: "x", ritualId: "r", priceDzd: 1, customerUid: BOB_UID };
  for (const [field, value] of Object.entries(frozen)) {
    await assertFails(asPro.update({ status: "COMPLETED", [field]: value, updatedAt: serverTime() }));
  }
  await assertSucceeds(asPro.update({ status: "COMPLETED", updatedAt: serverTime() }));
});

test("B2 catalogue: only an admin writes professionals and services; nobody deletes them", async () => {
  await seedCatalogue();
  const pro = { nameFr: "Nouvelle", active: true, serviceIds: ["srv_cut"], weeklyCells: { "1": WORKDAY }, exceptions: {} };
  for (const uid of [ALICE_UID, PRO_UID]) {
    await assertFails(userDb(uid).doc(`establishments/${EST_A}/professionals/pro_new`).set(pro));
    await assertFails(userDb(uid).doc(`establishments/${EST_A}/professionals/pro_a2`).update({ serviceIds: ["srv_cut", "srv_color"] }));
    await assertFails(userDb(uid).doc(`establishments/${EST_A}/services/srv_cut`).update({ durationMinutes: 5 }));
  }
  await assertSucceeds(userDb(ADMIN_UID).doc(`establishments/${EST_A}/professionals/pro_new`).set(pro));
  await assertSucceeds(userDb(ADMIN_UID).doc(`establishments/${EST_A}/services/srv_new`).set({ nameFr: "Soin", durationMinutes: 50, priceDzd: 2000, rituals: {} }));
  await assertFails(userDb(ADMIN_UID).doc(`establishments/${EST_A}/services/srv_bad`).set({ nameFr: "X", durationMinutes: 47, priceDzd: 1, rituals: {} }));
  await assertFails(userDb(ADMIN_UID).doc(`establishments/${EST_A}/professionals/pro_new`).delete());
  await assertFails(userDb(ADMIN_UID).doc(`establishments/${EST_A}/services/srv_new`).delete());
  // Catalogue and agendas are readable for availability display; agendas require sign-in.
  await assertSucceeds(testEnv.unauthenticatedContext().firestore().doc(`establishments/${EST_A}/professionals/pro_a1`).get());
  await assertFails(testEnv.unauthenticatedContext().firestore().doc(`establishments/${EST_A}/agendas/pro_a1_${DAY}`).get());
});

test("B2 compatibility: historical bookings without professional keep their cancel / complete rules", async () => {
  await seedCatalogue();
  await seedLegacyBooking(null, ALICE_UID, "legacy_1", "2026-12-20_10-00", EST_A);
  await seedLegacyBooking(null, ALICE_UID, "legacy_2", "2026-12-20_11-00", EST_A);
  const alice = userDb(ALICE_UID);
  const batch = alice.batch();
  batch.update(estOf(alice).collection("bookings").doc("legacy_1"), { status: "CANCELLED", updatedAt: serverTime() });
  batch.delete(estOf(alice).collection("slots").doc("2026-12-20_10-00"));
  await assertSucceeds(batch.commit());
  await assertSucceeds(estOf(userDb(PRO_UID)).collection("bookings").doc("legacy_2").update({ status: "COMPLETED", updatedAt: serverTime() }));
  await assertFails(userDb(PRO_UID).doc(`establishments/${EST_A}/slots/2026-12-20_11-00`).delete());
});


// ---------------------------------------------------------------------------
// LOT10-C — Explicit role/tenant boundary regression coverage.
// The current schema has no ESTABLISHMENT role: establishment ownership is
// represented only by PROFESSIONAL + establishmentIds. Do not grant an
// ESTABLISHMENT role implicit access until its owner/tenant model is designed.
// ---------------------------------------------------------------------------
test("LOT10-C: ESTABLISHMENT role and unlinked professionals have no tenant write access", async () => {
  await seedRoles();
  const ESTABLISHMENT_UID = "est_manager_654";
  const UNLINKED_PRO_UID = "pro_unlinked_987";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("roles").doc(ESTABLISHMENT_UID).set({
      roles: ["CUSTOMER", "ESTABLISHMENT"],
      establishmentIds: ["est_pro_owned"],
      active: true,
    });
    await db.collection("roles").doc(UNLINKED_PRO_UID).set({
      roles: ["CUSTOMER", "PROFESSIONAL"],
      active: true,
    });
    await db.collection("establishments").doc("est_pro_owned").set(sampleEstablishment());
    await db.collection("establishments").doc("est_other").set(sampleEstablishment());
    await db.collection("establishments").doc("est_pro_owned")
      .collection("professionals").doc("pro_existing").set({
        nameFr: "Professionnel existant",
        active: true,
        serviceIds: ["srv_existing"],
        weeklyCells: { "1": "1".repeat(288) },
        exceptions: {},
      });
    await db.collection("establishments").doc("est_pro_owned")
      .collection("services").doc("srv_existing").set({
        nameFr: "Service existant",
        durationMinutes: 30,
        priceDzd: 1500,
        rituals: {},
      });
  });

  const linkedPro = userDb(PRO_UID);
  const establishmentAccount = userDb(ESTABLISHMENT_UID);
  const unlinkedPro = userDb(UNLINKED_PRO_UID);

  // The linked PROFESSIONAL can update only its assigned establishment.
  await assertSucceeds(linkedPro.doc("establishments/est_pro_owned").update({ phone: "+213 41 11 11 11" }));
  await assertFails(linkedPro.doc("establishments/est_other").update({ phone: "+213 41 22 22 22" }));

  // An ESTABLISHMENT label alone is not an authorization grant in this schema.
  await assertFails(establishmentAccount.doc("establishments/est_pro_owned").update({ phone: "+213 41 33 33 33" }));
  await assertFails(establishmentAccount.doc("establishments/est_pro_owned/professionals/pro_existing").update({ active: false }));
  await assertFails(establishmentAccount.doc("establishments/est_pro_owned/services/srv_existing").update({ priceDzd: 2000 }));

  // PROFESSIONAL without establishmentIds cannot claim a tenant by role name alone.
  await assertFails(unlinkedPro.doc("establishments/est_pro_owned").update({ phone: "+213 41 44 44 44" }));
});


// ---------------------------------------------------------------------------
// LOT10-E — Central administrative audit collection is server-write-only.
// ---------------------------------------------------------------------------
test("LOT10-E: only active admins can read audit records; no client can forge or mutate them", async () => {
  await seedRoles();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admin_audit_logs").doc("seed_audit_1").set({
      schemaVersion: 1,
      action: "USER_STATUS_CHANGED",
      actorUid: ADMIN_UID,
      targetUid: ALICE_UID,
      reason: "Test fixture only",
      status: "SUCCEEDED",
      createdAt: new Date(),
    });
  });

  const adminDb = userDb(ADMIN_UID);
  const customerDb = userDb(ALICE_UID);
  const proDb = userDb(PRO_UID);
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const auditRef = adminDb.doc("admin_audit_logs/seed_audit_1");

  await assertSucceeds(auditRef.get());
  await assertSucceeds(adminDb.collection("admin_audit_logs").get());
  await assertFails(customerDb.doc("admin_audit_logs/seed_audit_1").get());
  await assertFails(customerDb.collection("admin_audit_logs").get());
  await assertFails(proDb.doc("admin_audit_logs/seed_audit_1").get());
  await assertFails(unauthDb.doc("admin_audit_logs/seed_audit_1").get());

  // Even an authenticated, active ADMIN must not write directly from the client.
  await assertFails(adminDb.collection("admin_audit_logs").add({
    action: "FORGED",
    actorUid: ADMIN_UID,
    targetUid: ALICE_UID,
    reason: "Client forgery",
    status: "SUCCEEDED",
    createdAt: new Date(),
  }));
  await assertFails(auditRef.update({ reason: "Tampered" }));
  await assertFails(auditRef.delete());

  // Revoking the admin role removes read access immediately at the rules layer.
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("roles").doc(ADMIN_UID).update({ active: false });
  });
  await assertFails(auditRef.get());
});


// LOT13 — Customer history reconciliation: B2 bookings can be queried safely
// per establishment with an explicit customerUid equality constraint. This
// deliberately avoids collectionGroup until its recursive-rule behavior is
// separately proven by the emulator.
test("LOT13: customer can list only their own B2 bookings within an establishment", async () => {
  await seedRoles();
  await seedLegacyBooking(userDb(ALICE_UID), ALICE_UID, "history_alice", "2026-12-20_10-00", EST);
  await seedLegacyBooking(userDb(BOB_UID), BOB_UID, "history_bob", "2026-12-20_11-00", EST);

  const aliceBookings = estOf(userDb(ALICE_UID)).collection("bookings");
  const aliceResult = await assertSucceeds(
    aliceBookings.where("customerUid", "==", ALICE_UID).get()
  );
  if (aliceResult.size !== 1 || aliceResult.docs[0].id !== "history_alice") {
    throw new Error("customer query must return only the customer's own B2 booking");
  }

  const bobDb = userDb(BOB_UID);
  await assertFails(
    estOf(bobDb).collection("bookings").where("customerUid", "==", ALICE_UID).get()
  );
  const bobResult = await assertSucceeds(
    estOf(bobDb).collection("bookings").where("customerUid", "==", BOB_UID).get()
  );
  if (bobResult.size !== 1 || bobResult.docs[0].id !== "history_bob") {
    throw new Error("Bob must receive only his own B2 booking");
  }
});
