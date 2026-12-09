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
