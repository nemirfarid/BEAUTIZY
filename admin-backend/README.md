# BEAUTIZY Admin Backend — LOT10-G

This is an executable Node.js HTTP adapter using Firebase Admin SDK. It is intended for local emulator development only until hosting, secrets, cost, and production Firebase project are explicitly approved.

## Implemented route

- `GET /health`
- `POST /v1/admin/users/:uid/suspend`

The suspend route verifies a Firebase ID token (including revocation check), resolves the actor UID only from the verified token, checks `roles/{uid}` for an active ADMIN, rechecks the actor role inside the Firestore transaction, reserves an idempotent operation, marks the target role inactive first, and then disables the Firebase Auth account. After success it creates one immutable central audit record (the PENDING state remains in the operation record). The last active ADMIN cannot be suspended. If Auth fails after Firestore lockout, the account stays locked and the operation remains PENDING (fail closed).

## Local emulator setup

1. Start the Auth and Firestore emulators for a dedicated `demo-*` project.
2. Set `FIREBASE_AUTH_EMULATOR_HOST` and `FIRESTORE_EMULATOR_HOST`.
3. Set `GCLOUD_PROJECT=demo-beautizy-admin`.
4. Start with `npm install && npm start` from this directory.

Use only synthetic emulator users and roles. Do not provide production service-account credentials. The Admin SDK bypasses Firestore rules; correctness depends on this server code and tests.

## Current limitations

Only user suspension is implemented. A durable retry primitive is available in `src/pending-suspension-worker.js`: it queries bounded batches of PENDING USER_SUSPEND operations, repeats the idempotent Firebase Auth disable, and atomically finalizes the operation plus one immutable audit record. It is not scheduled or exposed as an HTTP route yet. Reactivation, role grants/revocations, establishment moderation, category publishing, audit pagination, rate limiting, App Check enforcement, and production deployment remain unimplemented. This is not production-ready.
