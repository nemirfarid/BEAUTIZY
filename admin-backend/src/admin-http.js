"use strict";

const http = require("node:http");
const { normalizeAdminRequest } = require("./admin-operation");

const MAX_BODY_BYTES = 16 * 1024;

function json(res, status, body) {
  const payload = JSON.stringify(body);
  res.writeHead(status, {
    "content-type": "application/json; charset=utf-8",
    "cache-control": "no-store",
    "content-length": Buffer.byteLength(payload),
  });
  res.end(payload);
}

function readJson(req) {
  return new Promise((resolve, reject) => {
    let raw = "";
    req.on("data", (chunk) => {
      raw += chunk;
      if (Buffer.byteLength(raw) > MAX_BODY_BYTES) {
        reject(Object.assign(new Error("Request body too large"), { status: 413 }));
        req.destroy();
      }
    });
    req.on("end", () => {
      try { resolve(JSON.parse(raw || "{}")); }
      catch { reject(Object.assign(new Error("Invalid JSON"), { status: 400 })); }
    });
    req.on("error", reject);
  });
}

function createAdminHttpServer({ adminAuth, firestore, fieldValue }) {
  if (!adminAuth || !firestore || !fieldValue) {
    throw new TypeError("Firebase Admin Auth, Firestore and FieldValue are required");
  }

  async function requireAdmin(req) {
    const header = req.headers.authorization || "";
    const match = /^Bearer ([^\s]+)$/.exec(header);
    if (!match) throw Object.assign(new Error("Authentication required"), { status: 401, code: "UNAUTHENTICATED" });
    let decoded;
    try {
      decoded = await adminAuth.verifyIdToken(match[1], true);
    } catch {
      throw Object.assign(new Error("Invalid or revoked token"), { status: 401, code: "UNAUTHENTICATED" });
    }
    const roleSnap = await firestore.collection("roles").doc(decoded.uid).get();
    const role = roleSnap.exists ? roleSnap.data() : null;
    if (!role || role.active !== true || !Array.isArray(role.roles) || !role.roles.includes("ADMIN")) {
      throw Object.assign(new Error("Active ADMIN role required"), { status: 403, code: "PERMISSION_DENIED" });
    }
    return { uid: decoded.uid };
  }

  async function suspendUser(actor, body, targetUid) {
    const request = normalizeAdminRequest({
      ...body,
      action: "USER_SUSPEND",
      targetType: "USER",
      targetId: targetUid,
    });
    const operationRef = firestore.collection("admin_operations").doc(request.requestId);
    const auditRef = firestore.collection("admin_audit_logs").doc(request.requestId);
    const actorRef = firestore.collection("roles").doc(actor.uid);
    const targetRef = firestore.collection("roles").doc(targetUid);

    const reservation = await firestore.runTransaction(async (tx) => {
      const [actorSnap, targetSnap, opSnap] = await Promise.all([
        tx.get(actorRef), tx.get(targetRef), tx.get(operationRef),
      ]);
      const currentActor = actorSnap.exists ? actorSnap.data() : null;
      if (!currentActor || currentActor.active !== true ||
          !Array.isArray(currentActor.roles) || !currentActor.roles.includes("ADMIN")) {
        throw Object.assign(new Error("Admin role is no longer active"), { status: 403, code: "PERMISSION_DENIED" });
      }
      if (!targetSnap.exists) throw Object.assign(new Error("Target user not found"), { status: 404, code: "NOT_FOUND" });

      if (opSnap.exists) {
        const previous = opSnap.data();
        if (previous.fingerprint !== request.fingerprint) {
          throw Object.assign(new Error("Idempotency key reused with different payload"), { status: 409, code: "CONFLICT" });
        }
        return { created: false, status: previous.status, actorUid: previous.actorUid };
      }

      const targetRole = targetSnap.data();
      if (targetUid === actor.uid) {
        throw Object.assign(new Error("Self-suspension is not permitted"), { status: 409, code: "FAILED_PRECONDITION" });
      }
      if (targetRole.active === true && Array.isArray(targetRole.roles) && targetRole.roles.includes("ADMIN")) {
        const adminsQuery = firestore.collection("roles")
          .where("active", "==", true).where("roles", "array-contains", "ADMIN");
        const admins = await tx.get(adminsQuery);
        if (admins.size <= 1) {
          throw Object.assign(new Error("Cannot suspend the last active administrator"), { status: 409, code: "FAILED_PRECONDITION" });
        }
      }

      const now = fieldValue.serverTimestamp();
      tx.create(operationRef, {
        requestId: request.requestId,
        fingerprint: request.fingerprint,
        action: request.action,
        actorUid: actor.uid,
        targetUid,
        reason: request.reason,
        status: "PENDING",
        createdAt: now,
      });
      // Revoke Firestore access first. If Auth update later fails, the account
      // remains locked in Firestore and the PENDING operation can be retried.
      tx.update(targetRef, { active: false, suspendedAt: now });
      return { created: true, status: "PENDING", actorUid: actor.uid };
    });

    if (reservation.status === "SUCCEEDED") {
      return { requestId: request.requestId, status: "SUCCEEDED" };
    }
    if (reservation.status === "FAILED") {
      return { requestId: request.requestId, status: "FAILED" };
    }

    try {
      await adminAuth.updateUser(targetUid, { disabled: true });
      const now = fieldValue.serverTimestamp();
      await firestore.runTransaction(async (tx) => {
        const [actorSnap, opSnap] = await Promise.all([tx.get(actorRef), tx.get(operationRef)]);
        const currentActor = actorSnap.exists ? actorSnap.data() : null;
        if (!currentActor || currentActor.active !== true ||
            !Array.isArray(currentActor.roles) || !currentActor.roles.includes("ADMIN")) {
          throw Object.assign(new Error("Admin role revoked during operation"), { status: 403, code: "PERMISSION_DENIED" });
        }
        if (!opSnap.exists || opSnap.data().fingerprint !== request.fingerprint) {
          throw Object.assign(new Error("Operation reservation missing"), { status: 409, code: "CONFLICT" });
        }
        if (opSnap.data().status !== "SUCCEEDED") {
          tx.update(operationRef, { status: "SUCCEEDED", completedAt: now });
          // Audit records are immutable: create the final record once; never update it.
          tx.create(auditRef, {
            schemaVersion: 1,
            requestId: request.requestId,
            action: request.action,
            actorUid: reservation.actorUid,
            completedByUid: actor.uid,
            targetType: "USER",
            targetId: targetUid,
            reason: request.reason,
            status: "SUCCEEDED",
            createdAt: now,
            completedAt: now,
          });
        }
      });
      return { requestId: request.requestId, status: "SUCCEEDED" };
    } catch (error) {
      // Do not re-enable the role: fail closed. The operation remains PENDING
      // for safe retry if Auth is temporarily unavailable.
      throw error;
    }
  }

  async function reactivateUser(actor, body, targetUid) {
    const request = normalizeAdminRequest({
      ...body, action: "USER_REACTIVATE", targetType: "USER", targetId: targetUid,
    });
    const operationRef = firestore.collection("admin_operations").doc(request.requestId);
    const auditRef = firestore.collection("admin_audit_logs").doc(request.requestId);
    const actorRef = firestore.collection("roles").doc(actor.uid);
    const targetRef = firestore.collection("roles").doc(targetUid);

    const reservation = await firestore.runTransaction(async (tx) => {
      const [actorSnap, targetSnap, opSnap] = await Promise.all([
        tx.get(actorRef), tx.get(targetRef), tx.get(operationRef),
      ]);
      const currentActor = actorSnap.exists ? actorSnap.data() : null;
      if (!currentActor || currentActor.active !== true ||
          !Array.isArray(currentActor.roles) || !currentActor.roles.includes("ADMIN")) {
        throw Object.assign(new Error("Admin role is no longer active"), { status: 403, code: "PERMISSION_DENIED" });
      }
      if (!targetSnap.exists) throw Object.assign(new Error("Target role not found"), { status: 404, code: "NOT_FOUND" });
      if (opSnap.exists) {
        const previous = opSnap.data();
        if (previous.fingerprint !== request.fingerprint) {
          throw Object.assign(new Error("Idempotency key reused with different payload"), { status: 409, code: "CONFLICT" });
        }
        return { status: previous.status, actorUid: previous.actorUid };
      }
      const targetRole = targetSnap.data();
      if (targetRole.active === true) {
        throw Object.assign(new Error("User is already active"), { status: 409, code: "FAILED_PRECONDITION" });
      }
      if (targetRole.pendingAdminOperationId &&
          targetRole.pendingAdminOperationId !== request.requestId) {
        throw Object.assign(new Error("Another administrative operation is pending for this user"), { status: 409, code: "CONFLICT" });
      }
      const now = fieldValue.serverTimestamp();
      tx.create(operationRef, {
        requestId: request.requestId, fingerprint: request.fingerprint,
        action: request.action, actorUid: actor.uid, targetUid,
        reason: request.reason, status: "PENDING", createdAt: now,
      });
      tx.update(targetRef, { pendingAdminOperationId: request.requestId });
      return { status: "PENDING", actorUid: actor.uid };
    });

    if (reservation.status === "SUCCEEDED") return { requestId: request.requestId, status: "SUCCEEDED" };
    if (reservation.status === "FAILED") return { requestId: request.requestId, status: "FAILED" };

    // Enable Auth first. Firestore role access remains inactive until finalization.
    await adminAuth.updateUser(targetUid, { disabled: false });
    await firestore.runTransaction(async (tx) => {
      const [actorSnap, targetSnap, opSnap] = await Promise.all([
        tx.get(actorRef), tx.get(targetRef), tx.get(operationRef),
      ]);
      const currentActor = actorSnap.exists ? actorSnap.data() : null;
      if (!currentActor || currentActor.active !== true ||
          !Array.isArray(currentActor.roles) || !currentActor.roles.includes("ADMIN")) {
        throw Object.assign(new Error("Admin role revoked during operation"), { status: 403, code: "PERMISSION_DENIED" });
      }
      if (!targetSnap.exists || targetSnap.data().pendingAdminOperationId !== request.requestId ||
          !opSnap.exists || opSnap.data().fingerprint !== request.fingerprint) {
        throw Object.assign(new Error("Reactivation reservation changed"), { status: 409, code: "CONFLICT" });
      }
      const now = fieldValue.serverTimestamp();
      tx.update(targetRef, { active: true, pendingAdminOperationId: null, reactivatedAt: now });
      tx.update(operationRef, { status: "SUCCEEDED", completedAt: now });
      tx.create(auditRef, {
        schemaVersion: 1, requestId: request.requestId, action: request.action,
        actorUid: reservation.actorUid, completedByUid: actor.uid,
        targetType: "USER", targetId: targetUid, reason: request.reason,
        status: "SUCCEEDED", createdAt: now, completedAt: now,
      });
    });
    return { requestId: request.requestId, status: "SUCCEEDED" };
  }

  const server = http.createServer(async (req, res) => {
    try {
      if (req.method === "GET" && req.url === "/health") {
        return json(res, 200, { status: "ok", mode: "admin-backend" });
      }
      const match = /^\/v1\/admin\/users\/([^/]+)\/(suspend|reactivate)$/.exec(req.url || "");
      if (req.method !== "POST" || !match) {
        return json(res, 404, { error: "NOT_FOUND" });
      }
      const targetUid = decodeURIComponent(match[1]);
      const action = match[2];
      if (!targetUid || targetUid.length > 128 || /[\\/]/.test(targetUid)) {
        return json(res, 400, { error: "INVALID_ARGUMENT" });
      }
      const actor = await requireAdmin(req);
      const body = await readJson(req);
      const result = action === "suspend"
        ? await suspendUser(actor, body, targetUid)
        : await reactivateUser(actor, body, targetUid);
      return json(res, 200, result);
    } catch (error) {
      const status = error.status || 400;
      return json(res, status, { error: error.code || "INVALID_ARGUMENT", message: error.message || "Request failed" });
    }
  });

  return server;
}

module.exports = { createAdminHttpServer };
