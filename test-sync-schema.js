const fs = require("node:fs");
const path = require("node:path");
const test = require("node:test");
const assert = require("node:assert/strict");
const Ajv2020 = require("ajv/dist/2020");
const addFormats = require("ajv-formats");

const schemaPath = path.join(__dirname, "app", "schemas", "sync-payload-v1.schema.json");
const schema = JSON.parse(fs.readFileSync(schemaPath, "utf8"));
const ajv = new Ajv2020({ allErrors: true, strict: true, validateFormats: true });
addFormats(ajv);
const validate = ajv.compile(schema);

const base = {
  schemaVersion: 1,
  operationId: "550e8400-e29b-41d4-a716-446655440000",
  entity: { type: "category", id: "category-123" },
  operation: "category.upsert",
  occurredAt: "2026-12-09T18:00:00Z",
  data: {
    nameFr: "Coiffure",
    nameAr: "حلاقة",
    nameEn: "Hair",
    isActive: true,
    sortOrder: 10
  }
};

function isValid(payload) {
  return validate(payload);
}

test("accepts the documented category upsert payload", () => {
  assert.equal(isValid(structuredClone(base)), true);
});

test("accepts category toggle and establishment moderation allowlist", () => {
  const toggle = {
    ...structuredClone(base),
    operation: "category.toggle",
    data: { isActive: false }
  };
  assert.equal(isValid(toggle), true);

  for (const status of ["PENDING", "VERIFIED", "SUSPENDED"]) {
    const moderation = {
      ...structuredClone(base),
      entity: { type: "establishment", id: "est-123" },
      operation: "establishment.moderation",
      data: { status }
    };
    assert.equal(isValid(moderation), true, status);
  }
});

test("rejects unknown envelope, entity and operation data fields", () => {
  for (const payload of [
    { ...structuredClone(base), unexpected: true },
    { ...structuredClone(base), entity: { ...base.entity, role: "ADMIN" } },
    { ...structuredClone(base), data: { ...base.data, phone: "0550000000" } }
  ]) {
    assert.equal(isValid(payload), false);
  }
});

test("rejects operation/entity mismatches and unsupported operations", () => {
  const mismatch = {
    ...structuredClone(base),
    entity: { type: "category", id: "est-123" },
    operation: "establishment.moderation",
    data: { status: "VERIFIED" }
  };
  assert.equal(isValid(mismatch), false);
  assert.equal(isValid({ ...structuredClone(base), operation: "order.create" }), false);
});

test("rejects invalid UUID, date-time and moderation status", () => {
  assert.equal(isValid({ ...structuredClone(base), operationId: "not-a-uuid" }), false);
  assert.equal(isValid({ ...structuredClone(base), occurredAt: "yesterday" }), false);
  assert.equal(isValid({
    ...structuredClone(base),
    entity: { type: "establishment", id: "est-123" },
    operation: "establishment.moderation",
    data: { status: "APPROVED" }
  }), false);
});

test("rejects blank labels, excessive lengths and invalid sort order", () => {
  for (const data of [
    { ...base.data, nameFr: "   " },
    { ...base.data, nameFr: "x".repeat(121) },
    { ...base.data, sortOrder: -1 },
    { ...base.data, sortOrder: 100001 }
  ]) {
    assert.equal(isValid({ ...structuredClone(base), data }), false);
  }
});
