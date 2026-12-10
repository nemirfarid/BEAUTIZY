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

function createAdminHttpServer({ adminAuth, firestore, fieldValue, appCheck, requireAppCheck = false, rateLimit = {} }) {
  if (!adminAuth || !firestore || !fieldValue) {
    throw new TypeError("Firebase Admin Auth, Firestore and FieldValue are required");
  }
  if (requireAppCheck && (!appCheck || typeof appCheck.verifyToken !== "function")) {
    throw new TypeError("App Check verifier is required when App Check enforcement is enabled");
  }

  const rateWindowMs = Number.isSafeInteger(rateLimit.windowMs) && rateLimit.windowMs >= 1000
    ? rateLimit.windowMs : 60_000;
  const ipLimit = Number.isSafeInteger(rateLimit.ipLimit) && rateLimit.ipLimit > 0
    ? rateLimit.ipLimit : 120;
  const uidLimit = Number.isSafeInteger(rateLimit.uidLimit) && rateLimit.uidLimit > 0
    ? rateLimit.uidLimit : 60;
  const rateBuckets = new Map();

  function consumeRateLimit(key, limit) {
    const now = Date.now();
    let bucket = rateBuckets.get(key);
    if (!bucket || now - bucket.startedAt >= rateWindowMs) {
      bucket = { startedAt: now, count: 0 };
      rateBuckets.set(key, bucket);
    }
    bucket.count += 1;
    if (bucket.count > limit) {
      const retryAfter = Math.max(1, Math.ceil((rateWindowMs - (now - bucket.startedAt)) / 1000));
      throw Object.assign(new Error("Too many administrative requests"), {
        status: 429, code: "RATE_LIMITED", retryAfter,
      });
    }
    if (rateBuckets.size > 10_000) {
      for (const [bucketKey, value] of rateBuckets) {
        if (now - value.startedAt >= rateWindowMs) rateBuckets.delete(bucketKey);
      }
    }
  }

  async function requireAdmin(req) {
    const ip = (req.socket && req.socket.remoteAddress) || "unknown";
    consumeRateLimit("ip:" + ip, ipLimit);
    if (requireAppCheck) {
      const appCheckToken = req.headers["x-firebase-appcheck"];
      if (typeof appCheckToken !== "string" || !appCheckToken.trim()) {
        throw Object.assign(new Error("App Check token required"), {
          status: 401, code: "APP_CHECK_REQUIRED",
        });
      }
      try {
        await appCheck.verifyToken(appCheckToken);
      } catch {
        throw Object.assign(new Error("Invalid App Check token"), {
          status: 401, code: "APP_CHECK_INVALID",
        });
      }
    }
    const header = req.headers.authorization || "";
    const match = /^Bearer ([^\s]+)$/.exec(header);
    if (!match) throw Object.assign(new Error("Authentication required"), { status: 401, code: "UNAUTHENTICATED" });
    let decoded;
    try {
      decoded = await adminAuth.verifyIdToken(match[1], true);
    } catch {
      throw Object.assign(new Error("Invalid or revoked token"), { status: 401, code: "UNAUTHENTICATED" });
    }
    consumeRateLimit("uid:" + decoded.uid, uidLimit);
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

  async function updateUserRole(actor, body, targetUid) {
    const data = body && body.data;
    const role = data && data.role;
    const operation = data && data.operation;
    const allowedRoles = new Set(["PROFESSIONAL", "MERCHANT", "ADMIN"]);
    if (!allowedRoles.has(role) || !["GRANT", "REVOKE"].includes(operation)) {
      throw Object.assign(new Error("data.role or data.operation is invalid"), { status: 400, code: "INVALID_ARGUMENT" });
    }
    if (targetUid === actor.uid) {
      throw Object.assign(new Error("Self role changes are not permitted"), { status: 409, code: "FAILED_PRECONDITION" });
    }
    const action = operation === "GRANT" ? "ROLE_GRANT" : "ROLE_REVOKE";
    const request = normalizeAdminRequest({ ...body, action, targetType: "USER", targetId: targetUid, data: { operation, role } });
    const rolesRef = firestore.collection("roles");
    const actorRef = rolesRef.doc(actor.uid);
    const targetRef = rolesRef.doc(targetUid);
    const operationRef = firestore.collection("admin_operations").doc(request.requestId);
    const auditRef = firestore.collection("admin_audit_logs").doc(request.requestId);
    let authTarget;
    try {
      authTarget = await adminAuth.getUser(targetUid);
    } catch {
      throw Object.assign(new Error("Target Firebase Auth user not found"), {
        status: 404, code: "NOT_FOUND",
      });
    }
    return firestore.runTransaction(async (tx) => {
      const [actorSnap, targetSnap, operationSnap] = await Promise.all([
        tx.get(actorRef), tx.get(targetRef), tx.get(operationRef),
      ]);
      const actorRole = actorSnap.exists ? actorSnap.data() : null;
      if (!actorRole || actorRole.active !== true || !Array.isArray(actorRole.roles) || !actorRole.roles.includes("ADMIN")) {
        throw Object.assign(new Error("Admin role is no longer active"), { status: 403, code: "PERMISSION_DENIED" });
      }
      if (operationSnap.exists) {
        const previous = operationSnap.data();
        if (previous.fingerprint !== request.fingerprint) {
          throw Object.assign(new Error("Idempotency key reused with different payload"), { status: 409, code: "CONFLICT" });
        }
        return { requestId: request.requestId, status: previous.status };
      }
      const before = targetSnap.exists ? targetSnap.data() : null;
      if (!before && operation === "REVOKE") {
        throw Object.assign(new Error("Target has no role document to revoke"), {
          status: 404, code: "NOT_FOUND",
        });
      }
      if (operation === "GRANT" && authTarget.disabled === true) {
        throw Object.assign(new Error("Cannot grant a role to a disabled Firebase Auth account"), {
          status: 409, code: "FAILED_PRECONDITION",
        });
      }
      if (before && before.pendingAdminOperationId) {
        throw Object.assign(new Error("Target has another pending administrative operation"), { status: 409, code: "CONFLICT" });
      }
      const currentVersion = before && Number.isSafeInteger(before.adminVersion) ? before.adminVersion : 0;
      if (request.expectedVersion !== null && request.expectedVersion !== currentVersion) {
        throw Object.assign(new Error("Role document version changed"), { status: 409, code: "CONFLICT" });
      }
      const rawRoles = before && before.roles !== undefined ? before.roles : [];
      if (!Array.isArray(rawRoles) || rawRoles.some((value) => !allowedRoles.has(value))) {
        throw Object.assign(new Error("Target role document contains an unsupported role value"), {
          status: 409, code: "FAILED_PRECONDITION",
        });
      }
      const currentRoles = [...new Set(rawRoles)];
      const hasRole = currentRoles.includes(role);
      const nextRoles = operation === "GRANT"
        ? (hasRole ? currentRoles : [...currentRoles, role])
        : currentRoles.filter((value) => value !== role);
      if (operation === "REVOKE" && role === "ADMIN" && hasRole && before && before.active === true) {
        const adminsQuery = rolesRef.where("active", "==", true).where("roles", "array-contains", "ADMIN");
        const admins = await tx.get(adminsQuery);
        if (admins.size <= 1) {
          throw Object.assign(new Error("Cannot revoke the last active administrator"), { status: 409, code: "FAILED_PRECONDITION" });
        }
      }
      const now = fieldValue.serverTimestamp();
      const nextVersion = currentVersion + 1;
      const next = {
        roles: nextRoles, active: before ? before.active === true : true,
        establishmentIds: Array.isArray(before && before.establishmentIds) ? before.establishmentIds : [],
        merchantShopIds: Array.isArray(before && before.merchantShopIds) ? before.merchantShopIds : [],
        adminVersion: nextVersion, rolesUpdatedAt: now,
      };
      const audit = {
        schemaVersion: 1, requestId: request.requestId, action,
        actorUid: actor.uid, completedByUid: actor.uid,
        targetType: "USER", targetId: targetUid, reason: request.reason,
        before: { roles: currentRoles, active: before ? before.active === true : false },
        after: { roles: nextRoles, active: next.active },
        status: "SUCCEEDED", createdAt: now, completedAt: now,
      };
      const operationDoc = {
        requestId: request.requestId, fingerprint: request.fingerprint,
        action, targetType: "USER", targetId: targetUid, targetUid,
        actorUid: actor.uid, reason: request.reason,
        expectedVersion: request.expectedVersion, resultVersion: nextVersion,
        status: "SUCCEEDED", createdAt: now, completedAt: now,
      };
      if (targetSnap.exists) tx.update(targetRef, next);
      else tx.create(targetRef, next);
      tx.create(operationRef, operationDoc);
      tx.create(auditRef, audit);
      return { requestId: request.requestId, status: "SUCCEEDED", version: nextVersion };
    });
  }

  async function moderateEstablishment(actor, body, establishmentId) {
    const data = body && body.data;
    const status = data && data.status;
    const allowedStatuses = new Set(["PENDING", "VERIFIED", "SUSPENDED"]);
    if (!allowedStatuses.has(status) || Object.keys(data || {}).some((key) => key !== "status")) {
      throw Object.assign(new Error("data.status must be PENDING, VERIFIED, or SUSPENDED"), {
        status: 400, code: "INVALID_ARGUMENT",
      });
    }
    const request = normalizeAdminRequest({
      ...body,
      action: "ESTABLISHMENT_MODERATE",
      targetType: "ESTABLISHMENT",
      targetId: establishmentId,
      data: { status },
    });
    const actorRef = firestore.collection("roles").doc(actor.uid);
    const establishmentRef = firestore.collection("establishments").doc(establishmentId);
    // Moderation is deliberately stored separately from the public establishment profile.
    const moderationRef = firestore.collection("establishment_moderation").doc(establishmentId);
    const operationRef = firestore.collection("admin_operations").doc(request.requestId);
    const auditRef = firestore.collection("admin_audit_logs").doc(request.requestId);

    return firestore.runTransaction(async (tx) => {
      const [actorSnap, establishmentSnap, moderationSnap, operationSnap] = await Promise.all([
        tx.get(actorRef), tx.get(establishmentRef), tx.get(moderationRef), tx.get(operationRef),
      ]);
      const actorRole = actorSnap.exists ? actorSnap.data() : null;
      if (!actorRole || actorRole.active !== true ||
          !Array.isArray(actorRole.roles) || !actorRole.roles.includes("ADMIN")) {
        throw Object.assign(new Error("Admin role is no longer active"), {
          status: 403, code: "PERMISSION_DENIED",
        });
      }
      if (!establishmentSnap.exists) {
        throw Object.assign(new Error("Establishment not found"), { status: 404, code: "NOT_FOUND" });
      }
      if (operationSnap.exists) {
        const previous = operationSnap.data();
        if (previous.fingerprint !== request.fingerprint) {
          throw Object.assign(new Error("Idempotency key reused with different payload"), {
            status: 409, code: "CONFLICT",
          });
        }
        return { requestId: request.requestId, status: previous.status, version: previous.resultVersion };
      }

      const before = moderationSnap.exists ? moderationSnap.data() : null;
      if (before && (!allowedStatuses.has(before.status) ||
          !Number.isSafeInteger(before.version) || before.version < 1)) {
        throw Object.assign(new Error("Existing establishment moderation record is malformed"), {
          status: 409, code: "FAILED_PRECONDITION",
        });
      }
      const currentVersion = before ? before.version : 0;
      if (request.expectedVersion !== null && request.expectedVersion !== currentVersion) {
        throw Object.assign(new Error("Moderation version changed"), { status: 409, code: "CONFLICT" });
      }
      const previousStatus = before ? before.status : "PENDING";
      const now = fieldValue.serverTimestamp();
      const nextVersion = currentVersion + 1;
      const next = {
        establishmentId,
        status,
        version: nextVersion,
        reason: request.reason,
        actorUid: actor.uid,
        updatedAt: now,
      };
      const operationDoc = {
        requestId: request.requestId,
        fingerprint: request.fingerprint,
        action: request.action,
        targetType: request.targetType,
        targetId: establishmentId,
        actorUid: actor.uid,
        reason: request.reason,
        status: "SUCCEEDED",
        resultVersion: nextVersion,
        createdAt: now,
        completedAt: now,
      };
      const audit = {
        schemaVersion: 1,
        requestId: request.requestId,
        action: request.action,
        actorUid: actor.uid,
        completedByUid: actor.uid,
        targetType: "ESTABLISHMENT",
        targetId: establishmentId,
        reason: request.reason,
        before: { status: previousStatus, version: currentVersion },
        after: { status, version: nextVersion },
        status: "SUCCEEDED",
        createdAt: now,
        completedAt: now,
      };
      if (moderationSnap.exists) tx.update(moderationRef, next);
      else tx.create(moderationRef, next);
      tx.create(operationRef, operationDoc);
      tx.create(auditRef, audit);
      return { requestId: request.requestId, status: "SUCCEEDED", version: nextVersion };
    });
  }

  async function upsertAdminCategory(actor, body, categoryId) {
    const data = body && body.data;
    const allowedKeys = new Set(["nameFr", "nameAr", "nameEn", "isActive", "sortOrder"]);
    if (!data || typeof data !== "object" || Array.isArray(data) ||
        Object.keys(data).some((key) => !allowedKeys.has(key)) ||
        typeof data.nameFr !== "string" || data.nameFr.trim().length < 1 || data.nameFr.trim().length > 80 ||
        typeof data.nameAr !== "string" || data.nameAr.trim().length < 1 || data.nameAr.trim().length > 80 ||
        typeof data.nameEn !== "string" || data.nameEn.trim().length < 1 || data.nameEn.trim().length > 80 ||
        typeof data.isActive !== "boolean" ||
        !Number.isSafeInteger(data.sortOrder) || data.sortOrder < 0 || data.sortOrder > 10000) {
      throw Object.assign(new Error("Category data must contain valid nameFr/nameAr/nameEn, isActive and sortOrder fields"), {
        status: 400, code: "INVALID_ARGUMENT",
      });
    }
    if (!Number.isSafeInteger(body.expectedVersion) || body.expectedVersion < 0) {
      throw Object.assign(new Error("expectedVersion is required and must be a non-negative integer"), {
        status: 400, code: "INVALID_ARGUMENT",
      });
    }
    const category = {
      nameFr: data.nameFr.trim(),
      nameAr: data.nameAr.trim(),
      nameEn: data.nameEn.trim(),
      isActive: data.isActive,
      sortOrder: data.sortOrder,
    };
    const request = normalizeAdminRequest({
      ...body, action: "CATEGORY_UPSERT", targetType: "CATEGORY",
      targetId: categoryId, data: category,
    });
    const actorRef = firestore.collection("roles").doc(actor.uid);
    const categoryRef = firestore.collection("admin_categories").doc(categoryId);
    const operationRef = firestore.collection("admin_operations").doc(request.requestId);
    const auditRef = firestore.collection("admin_audit_logs").doc(request.requestId);

    return firestore.runTransaction(async (tx) => {
      const [actorSnap, categorySnap, operationSnap] = await Promise.all([
        tx.get(actorRef), tx.get(categoryRef), tx.get(operationRef),
      ]);
      const actorRole = actorSnap.exists ? actorSnap.data() : null;
      if (!actorRole || actorRole.active !== true ||
          !Array.isArray(actorRole.roles) || !actorRole.roles.includes("ADMIN")) {
        throw Object.assign(new Error("Admin role is no longer active"), {
          status: 403, code: "PERMISSION_DENIED",
        });
      }
      if (operationSnap.exists) {
        const previous = operationSnap.data();
        if (previous.fingerprint !== request.fingerprint) {
          throw Object.assign(new Error("Idempotency key reused with different payload"), {
            status: 409, code: "CONFLICT",
          });
        }
        return { requestId: request.requestId, status: previous.status, version: previous.resultVersion };
      }
      const before = categorySnap.exists ? categorySnap.data() : null;
      if (before && (!Number.isSafeInteger(before.version) || before.version < 1 ||
          typeof before.nameFr !== "string" || typeof before.nameAr !== "string" ||
          typeof before.nameEn !== "string" || typeof before.isActive !== "boolean" ||
          !Number.isSafeInteger(before.sortOrder))) {
        throw Object.assign(new Error("Existing category record is malformed"), {
          status: 409, code: "FAILED_PRECONDITION",
        });
      }
      const currentVersion = before ? before.version : 0;
      if (request.expectedVersion !== currentVersion) {
        throw Object.assign(new Error("Category version changed"), { status: 409, code: "CONFLICT" });
      }
      const now = fieldValue.serverTimestamp();
      const nextVersion = currentVersion + 1;
      const next = {
        ...category,
        version: nextVersion,
        updatedAt: now,
        updatedByUid: actor.uid,
      };
      const operationDoc = {
        requestId: request.requestId, fingerprint: request.fingerprint,
        action: request.action, targetType: request.targetType, targetId: categoryId,
        actorUid: actor.uid, reason: request.reason, expectedVersion: currentVersion,
        resultVersion: nextVersion, status: "SUCCEEDED",
        createdAt: now, completedAt: now,
      };
      const audit = {
        schemaVersion: 1, requestId: request.requestId, action: request.action,
        actorUid: actor.uid, completedByUid: actor.uid,
        targetType: "CATEGORY", targetId: categoryId, reason: request.reason,
        before: before ? {
          nameFr: before.nameFr, nameAr: before.nameAr, nameEn: before.nameEn,
          isActive: before.isActive, sortOrder: before.sortOrder, version: currentVersion,
        } : null,
        after: { ...category, version: nextVersion },
        status: "SUCCEEDED", createdAt: now, completedAt: now,
      };
      if (categorySnap.exists) tx.update(categoryRef, next);
      else tx.create(categoryRef, { ...next, createdAt: now });
      tx.create(operationRef, operationDoc);
      tx.create(auditRef, audit);
      return { requestId: request.requestId, status: "SUCCEEDED", version: nextVersion };
    });
  }

  async function listAuditLogs(req) {
    const url = new URL(req.url, "http://127.0.0.1");
    const allowed = new Set(["limit", "cursor", "action", "actorUid", "targetType", "targetId", "status", "from", "to"]);
    for (const key of url.searchParams.keys()) {
      if (!allowed.has(key)) {
        throw Object.assign(new Error("Unsupported audit filter"), { status: 400, code: "INVALID_ARGUMENT" });
      }
    }
    const rawLimit = url.searchParams.get("limit") || "25";
    if (!/^(?:[1-9]|[1-9][0-9]|100)$/.test(rawLimit)) {
      throw Object.assign(new Error("limit must be an integer from 1 to 100"), { status: 400, code: "INVALID_ARGUMENT" });
    }
    const limit = Number(rawLimit);
    const filters = {};
    for (const key of ["action", "actorUid", "targetType", "targetId", "status"]) {
      const value = url.searchParams.get(key);
      if (value !== null) {
        if (!value.trim() || value.length > 128) {
          throw Object.assign(new Error("Invalid " + key + " filter"), { status: 400, code: "INVALID_ARGUMENT" });
        }
        filters[key] = value;
      }
    }
    const fromRaw = url.searchParams.get("from");
    const toRaw = url.searchParams.get("to");
    const from = fromRaw === null ? null : Date.parse(fromRaw);
    const to = toRaw === null ? null : Date.parse(toRaw);
    if ((fromRaw !== null && !Number.isFinite(from)) ||
        (toRaw !== null && !Number.isFinite(to)) ||
        (from !== null && to !== null && from > to)) {
      throw Object.assign(new Error("Invalid audit date range"), { status: 400, code: "INVALID_ARGUMENT" });
    }
    const cursor = url.searchParams.get("cursor");
    let cursorSnapshot = null;
    if (cursor !== null) {
      let cursorId;
      try {
        if (!/^[A-Za-z0-9_-]+$/.test(cursor)) throw new Error("Invalid base64url");
        cursorId = Buffer.from(cursor, "base64url").toString("utf8");
        if (Buffer.from(cursorId, "utf8").toString("base64url") !== cursor) {
          throw new Error("Non-canonical base64url");
        }
      } catch {
        throw Object.assign(new Error("Invalid audit cursor"), { status: 400, code: "INVALID_ARGUMENT" });
      }
      if (!cursorId || cursorId.length > 1500 || /[\\/]/.test(cursorId)) {
        throw Object.assign(new Error("Invalid audit cursor"), { status: 400, code: "INVALID_ARGUMENT" });
      }
      const cursorRef = firestore.collection("admin_audit_logs").doc(cursorId);
      cursorSnapshot = await cursorRef.get();
      if (!cursorSnapshot.exists || !cursorSnapshot.data() ||
          typeof cursorSnapshot.data().requestId !== "string" ||
          !cursorSnapshot.data().createdAt ||
          typeof cursorSnapshot.data().createdAt.toMillis !== "function") {
        throw Object.assign(new Error("Audit cursor is invalid or not an audit record"), {
          status: 400, code: "INVALID_ARGUMENT",
        });
      }
    }

    const matches = [];
    let scanned = 0;
    let lastScanned = cursorSnapshot;
    let exhausted = false;
    while (matches.length <= limit && scanned < 1000 && !exhausted) {
      let query = firestore.collection("admin_audit_logs")
        .orderBy("createdAt", "desc").orderBy("__name__", "desc").limit(Math.min(100, 1000 - scanned));
      if (lastScanned) query = query.startAfter(lastScanned);
      const page = await query.get();
      if (page.empty) {
        exhausted = true;
        break;
      }
      for (const doc of page.docs) {
        scanned += 1;
        lastScanned = doc;
        const data = doc.data();
        const createdAt = data.createdAt && typeof data.createdAt.toMillis === "function"
          ? data.createdAt.toMillis()
          : data.createdAt instanceof Date ? data.createdAt.getTime() : null;
        if (Object.entries(filters).some(([key, value]) => data[key] !== value)) continue;
        if (from !== null && (createdAt === null || createdAt < from)) continue;
        if (to !== null && (createdAt === null || createdAt > to)) continue;
        const item = { id: doc.id };
        for (const key of [
          "schemaVersion", "requestId", "action", "actorUid", "completedByUid",
          "targetType", "targetId", "reason", "before", "after", "status",
          "createdAt", "completedAt",
        ]) {
          if (data[key] !== undefined) item[key] = data[key];
        }
        matches.push(item);
        if (matches.length > limit) break;
      }
      if (page.size < Math.min(100, 1000 - (scanned - page.size))) exhausted = true;
    }
    const hasMoreMatches = matches.length > limit;
    const items = matches.slice(0, limit);
    const cursorDoc = hasMoreMatches ? items[items.length - 1] : null;
    let nextCursor = null;
    if (cursorDoc) nextCursor = Buffer.from(cursorDoc.id).toString("base64url");
    else if (!hasMoreMatches && scanned >= 1000 && !exhausted && lastScanned) {
      nextCursor = Buffer.from(lastScanned.id).toString("base64url");
    }
    return { items, nextCursor, scanned };
  }

  const server = http.createServer(async (req, res) => {
    try {
      if (req.method === "GET" && req.url === "/health") {
        return json(res, 200, { status: "ok", mode: "admin-backend" });
      }
      const auditListRoute = req.method === "GET" && /^\/v1\/admin\/audit(?:\?|$)/.test(req.url || "");
      if (auditListRoute) {
        await requireAdmin(req);
        return json(res, 200, await listAuditLogs(req));
      }
      const roleMatch = /^\/v1\/admin\/users\/([^/]+)\/roles$/.exec(req.url || "");
      const moderationMatch = /^\/v1\/admin\/establishments\/([^/]+)\/moderation$/.exec(req.url || "");
      const categoryMatch = /^\/v1\/admin\/categories\/([^/]+)$/.exec(req.url || "");
      const match = /^\/v1\/admin\/users\/([^/]+)\/(suspend|reactivate)$/.exec(req.url || "");
      if (!roleMatch && !moderationMatch && !categoryMatch && (req.method !== "POST" || !match)) {
        return json(res, 404, { error: "NOT_FOUND" });
      }
      if (roleMatch && req.method !== "PUT") {
        return json(res, 405, { error: "METHOD_NOT_ALLOWED" });
      }
      if (moderationMatch && req.method !== "POST") {
        return json(res, 405, { error: "METHOD_NOT_ALLOWED" });
      }
      if (categoryMatch && req.method !== "PUT") {
        return json(res, 405, { error: "METHOD_NOT_ALLOWED" });
      }
      const targetId = decodeURIComponent((roleMatch || moderationMatch || categoryMatch || match)[1]);
      const action = match ? match[2] : null;
      if (!targetId || targetId.length > 128 || /[\\/]/.test(targetId)) {
        return json(res, 400, { error: "INVALID_ARGUMENT" });
      }
      const actor = await requireAdmin(req);
      const body = await readJson(req);
      const result = roleMatch
        ? await updateUserRole(actor, body, targetId)
        : moderationMatch
          ? await moderateEstablishment(actor, body, targetId)
          : categoryMatch
            ? await upsertAdminCategory(actor, body, targetId)
            : action === "suspend"
            ? await suspendUser(actor, body, targetId)
            : await reactivateUser(actor, body, targetId);
      return json(res, 200, result);
    } catch (error) {
      const status = error.status || 400;
      if (status === 429 && error.retryAfter) res.setHeader("retry-after", String(error.retryAfter));
      return json(res, status, { error: error.code || "INVALID_ARGUMENT", message: error.message || "Request failed" });
    }
  });

  return server;
}

module.exports = { createAdminHttpServer };
