"use strict";

const test = require("node:test");
const assert = require("node:assert/strict");
const { assertLocalEmulatorHost } = require("../src/emulator-guard");

test("accepts only explicit local emulator endpoints with valid ports", () => {
  for (const host of [
    "localhost:9099",
    "127.0.0.1:8085",
    "[::1]:9099",
  ]) {
    assert.equal(assertLocalEmulatorHost("FIREBASE_AUTH_EMULATOR_HOST", host), true);
  }
});

test("rejects remote hosts and non-loopback IP addresses", () => {
  for (const host of [
    "firebase.example.com:9099",
    "192.168.1.20:8085",
    "8.8.8.8:53",
    "0.0.0.0:9099",
    "[2001:db8::1]:9099",
  ]) {
    assert.throws(
      () => assertLocalEmulatorHost("FIRESTORE_EMULATOR_HOST", host),
      /EMULATOR_ONLY/,
    );
  }
});

test("rejects malformed endpoints, schemes and invalid ports", () => {
  for (const host of [
    "",
    " localhost:9099",
    "localhost",
    "http://localhost:9099",
    "localhost:0",
    "localhost:65536",
    "localhost:not-a-port",
    "::1:9099",
    "[::1]9099",
  ]) {
    assert.throws(
      () => assertLocalEmulatorHost("FIREBASE_AUTH_EMULATOR_HOST", host),
      /EMULATOR_ONLY/,
    );
  }
});
