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
- **Status:** App currently has no working/active APK. Admin/backend phase only; Android changes are deferred and documented below. User will move to app work later, then implement these steps sequentially. Do not wait for an APK to continue admin-only work.
- **Backend findings:**
  - `api/points.php` accepts client-submitted points (1–1,000,000) and adds them to `users.mocions` after email/password authentication. No one-time claim or idempotency exists.
  - `api/userLevel.php` accepts client points (including 0), increments `users.level` and adds points on every authenticated request; repeated calls can repeatedly advance/reward.
- **Android call flow:** `GameView.java` locally determines win by score and launches `GameOverActivity`; `Levels.java` holds level/reward values on-device; `GameOverActivity.java` sends email, password, and points to `USER_LEVEL_URL` after the win confirmation. The server currently receives a client assertion of victory, not verifiable gameplay.
- **Proposed direction:** server-owned reward table/curve; authenticated game-attempt record with expiry; unique claim reference per attempt; transactionally enforce one claim and update level/balance; audit/ledger row. Define retry behavior so a lost response can safely retry without duplicate credit.
- **Security limitation:** issuing a nonce/token alone cannot prove an offline match-3 game was genuinely completed. For stronger anti-cheat, the server must validate game state/move events or adopt an explicit limited anti-cheat policy (e.g. rate limits, server-owned progression/reward caps). Do not promise complete cheat prevention with client-side score alone.
- **Compatibility gate:** do not remove or change existing `points.php` / `userLevel.php` contracts until the active APK is supplied, call sites are confirmed, and an updated APK is built and tested. Android source and APK remain unchanged/unreleased.
- **Implementation sequence for the future app phase:**
  1. Confirm the app's real API base URL and map every callsite for `points.php` and `userLevel.php`.
  2. Agree on a server-owned reward/level contract and compatibility strategy.
  3. Implement backend attempt/claim tables and server-side reward calculation with expiry, uniqueness, transactions, and safe retries.
  4. Update Android client to use the new contract and avoid sending trusted reward totals/passwords where possible.
  5. Build and test the APK; verify duplicate/replay, expired claims, invalid auth, rollback, and progression.
  6. Only after the updated app is tested, retire or restrict legacy reward endpoints.
- **Current admin phase:** Do not modify Android source or claim APK testing. Any backend change that would break the existing app contract stays queued until the app phase.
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
