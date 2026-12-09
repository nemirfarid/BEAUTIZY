"use strict";

// Local/dev entry point. Never deploy or point this process at production until
// a reviewed secret-management and hosting decision has been made.
const { initializeApp, applicationDefault, getApps } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { createAdminHttpServer } = require("./admin-http");

if (!getApps().length) initializeApp({ credential: applicationDefault() });
const server = createAdminHttpServer({
  adminAuth: getAuth(),
  firestore: getFirestore(),
  fieldValue: FieldValue,
});
const port = Number(process.env.PORT || 8787);
server.listen(port, "127.0.0.1", () => {
  process.stdout.write("BEAUTIZY admin backend listening on 127.0.0.1:" + port + "\\n");
});
