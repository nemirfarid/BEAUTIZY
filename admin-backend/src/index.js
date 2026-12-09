"use strict";

// Deliberately emulator-only. This executable refuses to start without both
// emulator endpoints and a demo-* project id. It cannot target production.
const projectId = process.env.GCLOUD_PROJECT || "demo-beautizy-admin";
const { assertLocalEmulatorHost } = require("./emulator-guard");

if (!projectId.startsWith("demo-") ||
    !process.env.FIREBASE_AUTH_EMULATOR_HOST ||
    !process.env.FIRESTORE_EMULATOR_HOST) {
  throw new Error("EMULATOR_ONLY: set GCLOUD_PROJECT=demo-* and both Auth/Firestore emulator hosts");
}
assertLocalEmulatorHost("FIREBASE_AUTH_EMULATOR_HOST", process.env.FIREBASE_AUTH_EMULATOR_HOST);
assertLocalEmulatorHost("FIRESTORE_EMULATOR_HOST", process.env.FIRESTORE_EMULATOR_HOST);

const { initializeApp, getApps } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getAppCheck } = require("firebase-admin/app-check");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { createAdminHttpServer } = require("./admin-http");

if (!getApps().length) initializeApp({ projectId });
const requireAppCheck = process.env.REQUIRE_APP_CHECK === "true";
const server = createAdminHttpServer({
  adminAuth: getAuth(),
  firestore: getFirestore(),
  fieldValue: FieldValue,
  appCheck: requireAppCheck ? getAppCheck() : undefined,
  requireAppCheck,
  rateLimit: {
    windowMs: Number(process.env.ADMIN_RATE_WINDOW_MS || 60_000),
    ipLimit: Number(process.env.ADMIN_RATE_IP_LIMIT || 120),
    uidLimit: Number(process.env.ADMIN_RATE_UID_LIMIT || 60),
  },
});
const port = Number(process.env.PORT || 8787);
server.listen(port, "127.0.0.1", () => {
  process.stdout.write("BEAUTIZY admin backend (emulator only) on 127.0.0.1:" + port + "\\n");
});
