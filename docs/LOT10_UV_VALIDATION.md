# BEAUTIZY — LOT10-U / LOT10-V validation record

Date: 2026-12-09

## LOT10-U — Android Admin API error and redirect policy

Validated commit: `6e2ff96279e8f9080940a043a5bd7846040ffd82`

GitHub Actions run: [48344627355](https://github.com/nemirfarid/BEAUTIZY/actions/runs/48344627355)

All four CI jobs completed successfully:
- Android debug and release compilation.
- JVM and Robolectric unit tests.
- Lint and committed Room schema verification.
- Admin integration tests against local Auth and Firestore emulators, plus Firestore rules.

The first JVM run exposed Android `org.json` behavior not available in the plain JVM test environment. The policy test class now runs with Robolectric; no assertions were removed.

## LOT10-V — endpoint and transport security policy

Current isolated-branch changes:
- Extracted base URL validation into `validateAdminApiBaseUrl`.
- HTTPS is required for remote endpoints.
- Cleartext is accepted only for `localhost`, `127.0.0.1`, and Android emulator host `10.0.2.2`.
- API paths embedded in the base URL are rejected; callers supply only the origin.
- Redirect following remains disabled before credentials are sent.
- Tests cover accepted local/HTTPS origins, rejected remote cleartext and embedded paths, HTTP error mapping, malformed error bodies, and generic status fallback.

These LOT10-V changes are **not validated by CI yet**. The successful LOT10-U run does not cover the newer commits.

## Explicit limits

- The HTTP client remains disconnected from Admin ViewModels and UI.
- No production endpoint, Firebase project configuration, or concrete App Check provider is selected.
- The local backend is emulator-only; no deployment or live Firebase test is claimed.
- No merge to `main`, no merge to the Claude branch, and no production APK/device test is performed.
