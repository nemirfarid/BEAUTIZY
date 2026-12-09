# BEAUTIZY Admin Backend — LOT10-N

This is an executable Node.js HTTP adapter using Firebase Admin SDK. It is intended for local emulator development only until hosting, secrets, cost, and production Firebase project are explicitly approved.

## Implemented route

- `GET /health`
- `GET /v1/admin/audit`
- `POST /v1/admin/users/:uid/suspend`
- `POST /v1/admin/users/:uid/reactivate`
- `PUT /v1/admin/users/:uid/roles`
- `POST /v1/admin/establishments/:id/moderation`
- `PUT /v1/admin/categories/:id`

The routes verify a Firebase ID token (including revocation check), resolve the actor UID only from the verified token, check `roles/{uid}` for an active ADMIN, and recheck the actor role inside Firestore transactions. Suspension marks the target role inactive before disabling Firebase Auth. Reactivation enables Firebase Auth first while the Firestore role remains inactive, then activates the role in a final transaction. Reactivation reserves a per-user pending-operation marker to prevent concurrent requests from racing. Both flows use idempotent operation records and immutable audit entries. The last active ADMIN cannot be suspended. Failures leave Firestore access closed and the operation PENDING for same-request retry.

## Local emulator setup

1. Start the Auth and Firestore emulators for a dedicated `demo-*` project.
2. Set `FIREBASE_AUTH_EMULATOR_HOST` and `FIRESTORE_EMULATOR_HOST`.
3. Set `GCLOUD_PROJECT=demo-beautizy-admin`.
4. Start with `npm install && npm start` from this directory.

Use only synthetic emulator users and roles. Do not provide production service-account credentials. The Admin SDK bypasses Firestore rules; correctness depends on this server code and tests.

## Role grant and revocation

The role route accepts only `PROFESSIONAL`, `MERCHANT`, or `ADMIN` (CUSTOMER is implicit):
`PUT /v1/admin/users/:uid/roles` with `data: { "operation": "GRANT" | "REVOKE", "role": "PROFESSIONAL" | "MERCHANT" | "ADMIN" }`.
It rejects self role changes, malformed role documents, stale `expectedVersion` values, and attempts to remove the last active ADMIN. The Firestore role document, idempotent operation record, and immutable before/after audit entry are committed in one transaction. Existing establishment/shop associations are preserved; this endpoint does not create tenant associations or reactivate suspended accounts.

## Establishment moderation

`POST /v1/admin/establishments/:id/moderation` accepts only `PENDING`, `VERIFIED`, or `SUSPENDED` in `data.status`, with a required reason and optional `expectedVersion`. It verifies an existing public `establishments/{id}` document and rechecks the active ADMIN role inside the transaction. The moderation state is stored separately in `establishment_moderation/{id}`; the public profile is not rewritten. An idempotent operation and immutable before/after audit entry are committed in the same Firestore transaction. The route does not validate business registration documents; it records the administrator's decision only.

## National category management

`PUT /v1/admin/categories/:id` creates or updates a record in `admin_categories/{id}` using the same fields as the observed Room `AdminCategoryEntity`: `nameFr`, `nameAr`, `nameEn`, `isActive`, and `sortOrder`. All fields are validated; `expectedVersion` is mandatory (0 for creation, current version for update). Each mutation rechecks the active ADMIN role and atomically writes the versioned category, idempotent operation, and immutable before/after audit. This endpoint does not yet replace the Android Room/outbox workflow or publish categories into the client-facing `BeautizyCatalog`/Firestore establishment filters.


## Audit log reader

`GET /v1/admin/audit` requires a verified Firebase ID token and an active ADMIN role. It supports `limit` (1–100, default 25), an opaque `cursor`, exact-match filters `action`, `actorUid`, `targetType`, `targetId`, `status`, and ISO date bounds `from` / `to`. Results are ordered newest first with a document-ID tie-breaker. The endpoint returns a whitelist of audit fields only and never exposes mutation methods. It scans at most 1,000 audit documents per request to bound reads; when that scan cap is reached, `nextCursor` allows the caller to continue. Firestore audit records remain immutable.

## Request protection (LOT10-O)

The adapter applies a fixed-window in-memory rate limit before and after identity resolution. Defaults are 120 requests per IP and 60 per verified ADMIN UID per 60 seconds; configure `ADMIN_RATE_WINDOW_MS`, `ADMIN_RATE_IP_LIMIT`, and `ADMIN_RATE_UID_LIMIT`. Responses use HTTP 429, `RATE_LIMITED`, and `Retry-After`. The limiter is local to one process and resets on restart; it does not coordinate multiple instances. The per-UID quota is checked immediately after token verification, before the Firestore role lookup.

App Check can be enforced with `REQUIRE_APP_CHECK=true`. The adapter then requires `X-Firebase-AppCheck` and verifies it through Firebase Admin App Check before verifying the Firebase Auth ID token. Missing/invalid tokens fail closed. The emulator-only entry point leaves this disabled by default because the Firebase Auth/Firestore emulators do not provide an App Check emulator. Unit tests cover the enforcement gate with a verifier stub; a real App Check token and staging verification are still required before deployment.

## Current limitations

User suspension and reactivation are implemented. A durable retry primitive is available in `src/pending-suspension-worker.js`: it queries bounded batches of PENDING USER_SUSPEND operations, repeats the idempotent Firebase Auth disable, and atomically finalizes the operation plus one immutable audit record. It is not scheduled or exposed as an HTTP route yet. Client-facing category catalogue synchronization, distributed rate limiting, real-token App Check validation on staging, Android integration of the new admin routes, and production deployment remain unimplemented. A dedicated Auth+Firestore Emulator integration suite and CI job now exercise the HTTP routes against synthetic emulator users and documents; the first CI run is pending. 
The emulator suite additionally exercises reciprocal concurrent suspension of two active ADMIN users. Exactly one suspension may succeed; the other administrator must remain active, preventing removal of every active administrator. This concurrency assertion is pending CI execution.

This is not production-ready.
