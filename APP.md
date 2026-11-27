# Android App Follow-up Notes (APP.md)

Updated: 2026-11-28

## Purpose
This file lives in the **VOPNIRA-admin** repository as a shared backlog for Android app work discovered while maintaining the admin panel/backend.

- Admin panel/backend changes and history belong in `NOTES.md`.
- Android source changes are tracked here first.
- The Android app currently has no working/active APK; the user is focused on fixing the admin/backend first.
- Do not directly change Android source during the admin phase. Record every app-side change here as ordered steps. Begin implementing these steps only when the user explicitly moves the work to the app phase.
- When an Android item is implemented, record exact files, reason, expected behavior, risks, tests, commit, and release/version.

## Android items to review

### APP-001 — Remove remaining Android Verify Purchase checks
- **Status:** Planned; admin/backend verification gate removed from admin repo `main`; Android source not changed.
- **Reason:** User asked to remove the Verify Purchase system completely.
- **Files identified:**
  - `app/src/main/java/com/example/match3game2/MainActivity.java` — response handling for `Not Verified` and the `showDialogNotVer()` dialog that closes the app.
  - `app/src/main/java/com/example/match3game2/Config.java` — `USER_PROFILE` currently appends an `app=` query parameter, which the backend no longer requires for profile authentication.
- **Proposed Android cleanup:** Remove the now-dead `Not Verified` response branch/dialog and stop appending the obsolete app-verification query parameter, while keeping the profile request's email/password authentication and blocked-account handling intact.
- **Expected result:** App startup/profile refresh no longer depends on CodeCanyon purchase verification or the vendor's app registration service.
- **Risk:** Preserve existing profile response parsing, authentication errors, and account status/blocked handling. Old app versions may still send the extra `app` query parameter; the updated backend safely ignores it.
- **Validation:** Android Gradle build; test valid login/profile refresh, invalid credentials, and blocked account; search for remaining `Not Verified`, `showDialogNotVer`, `purchaseCode`, and app verification references.

### APP-002 — Review achievement update authentication contract
- **Status:** Needs review; not implemented.
- **Context:** Previous audit noted a possible mismatch between the Android achievement Set request and the backend authentication fields.
- **Next step:** Compare the current Android request with the backend API contract before proposing a fix.
- **Security note:** Prefer authenticated session/token handling over sending a raw account password.
- **Validation:** Test achievement Set/Get against staging and verify invalid/expired authentication is rejected; ensure credentials are not logged.

### APP-003 — Secure game reward and level claims
- **Status:** Backend reward security endpoints are prepared; Android integration is deferred because the app currently has no working/active APK. Admin/backend work proceeds now; app-side steps are implemented in order when the user moves to the app phase. The SQL migration still must be applied before the new endpoints can operate.
- **Backend findings:**
  - `api/points.php` accepts client-submitted points (1–1,000,000) and adds them to `users.mocions` after email/password authentication. No one-time claim or idempotency exists.
  - `api/userLevel.php` accepts client points (including 0), increments `users.level` and adds points on every authenticated request; repeated calls can repeatedly advance/reward.
- **Android call flow:** `GameView.java` locally determines win by score and launches `GameOverActivity`; `Levels.java` holds level/reward values on-device; `GameOverActivity.java` sends email, password, and points to `USER_LEVEL_URL` after the win confirmation. The server currently receives a client assertion of victory, not verifiable gameplay. `Config.USER_POINTS` points to `points.php`, but no Java callsite was found in the tracked 25 Java/Kotlin files.
- **Backend implementation (admin repo):** added `api/gameRewardStart.php` and `api/gameRewardClaim.php`; server computes the existing 70-level reward curve (`level + 9`), issues a random 20-minute attempt token (only its SHA-256 hash is stored), allows one claim per user/level, enforces a 60-second minimum attempt duration, updates balance+level in a transaction, and writes an audit ledger. Added `DATABASE/upgrade-game-reward-security.sql` for attempt and ledger tables. Apply a live DB backup and then this migration before using the new endpoints.
- **Legacy endpoint status:** `api/points.php` and `api/userLevel.php` now return HTTP 410 and no longer modify balance/level. This deliberately stops the replayable reward vulnerability; the old app reward flow will not work until Android is updated to the new API. No active APK exists currently.
- **Security limitation:** issuing a nonce/token alone cannot prove an offline match-3 game was genuinely completed. For stronger anti-cheat, the server must validate game state/move events or adopt an explicit limited anti-cheat policy (e.g. rate limits, server-owned progression/reward caps). Do not promise complete cheat prevention with client-side score alone.
- **Compatibility gate:** backend legacy reward endpoints are already disabled. Android source and APK remain unchanged/unreleased. New endpoints are not usable until the SQL migration is applied and the Android client is integrated.
- **Implementation sequence for the future app phase:**
  1. Confirm the real API base URL and callsites; current `Config.java` URL differs from the recorded live site.
  2. Apply `DATABASE/upgrade-game-reward-security.sql` to the live DB after backup and verify both tables exist.
  3. Update Android to POST email/password to `api/gameRewardStart.php` before starting the level; parse and retain `attempt_token` and server-provided level/points.
  4. After local win, POST email/password/attempt_token to `api/gameRewardClaim.php`; show success only from the JSON success response and server-returned points/level.
  5. Handle 409 active/claimed attempts, 410 expired attempts, auth failures, and safe retry after a lost response; do not call old `points.php` or `userLevel.php`.
  6. Build and test APK; verify replay, expiry, invalid auth, simultaneous claim, transaction rollback, and progression.
- **Current admin phase:** Android source is not modified. The backend has stopped the insecure legacy endpoints; migration and live DB checks remain admin/backend work. The new app calls and response handling are documented for the future app phase.
- **Validation:** staging DB migration; valid/invalid auth; claim expiry; duplicate/replay claim; concurrent claim; failed transaction rollback; retry after response loss; level/reward progression; legacy app compatibility.

## Change history
- **2026-11-28:** Created this file in the admin repository at the user's direction. Android follow-up items belong here; admin changes belong in `NOTES.md`.
- **2026-11-28:** Verify Purchase was inspected. The admin menu/page and backend CodeCanyon/app-registration gate were removed from admin repo `main`; remaining Android cleanup is recorded as APP-001. No Android source was changed.
- **2026-11-28:** Previous proposed achievement source edit was reverted; Android source remains unchanged and no APK was built/released.

## Entry template
For each future Android issue, record:
- ID and title
- Status (Planned / In progress / Implemented / Tested / Released / Reverted)
- Android file paths
- Reason and proposed change
- Expected behavior
- Risks and backend dependencies
- Build/test results
- Commit SHA and release/version, if applicable
