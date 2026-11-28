# Android App Follow-up Notes (APP.md)

Updated: 2026-11-29

## Purpose

This file tracks Android work found while maintaining the VOPNIRA admin panel and backend.

- Admin panel/backend history belongs in `NOTES.md`.
- Android source changes and their status are tracked here.
- The user has explicitly moved this work into the Android implementation phase.
- Every app-side change must record exact files, reason, expected behavior, dependencies, tests, commit, and release/version.
- Do not describe a feature as tested or released until the corresponding build/runtime evidence exists.

## Android implementation

### APP-001 — Remove remaining Android Verify Purchase checks

- **Status:** Implemented in source; Android build/runtime validation pending.
- **Reason:** Remove the former CodeCanyon purchase/app-registration gate while retaining account login and blocked-account protection.
- **Files changed:**
  - `uygulama/app/src/main/java/com/example/match3game2/MainActivity.java` — removed the `Not Verified` response branch and the `showDialogNotVer()` dialog. Kept the AlertDialog-based blocked-account dialog.
  - `uygulama/app/src/main/java/com/example/match3game2/Config.java` — changed `USER_PROFILE` to the plain `api/profile.php` URL; no `app=` query parameter is appended.
- **Backend contract:** `api/profile.php` already authenticates with email/password and keeps blocked-account status handling; it no longer requires purchase verification.
- **Expected behavior:** Login and profile refresh do not depend on the vendor's purchase verification service.
- **Validation still required:** Build the Android app and test valid login/profile refresh, invalid credentials, and blocked accounts. The previous `Not Verified` gate is removed from the Android MainActivity.

### APP-002 — Align achievement update authentication

- **Status:** Implemented in source; Android/API runtime validation pending.
- **Finding:** `api/achievements.php` requires a valid email and password for both `Get` and `Set`. The Android `Get` call supplied both fields, but the `Set` call omitted password and was rejected by the backend.
- **Files changed:**
  - `uygulama/app/src/main/java/com/example/match3game2/activities/GameActivity.java` — achievement `Set` now submits email, password, action, and achievement ID.
- **Expected behavior:** Achievement updates authenticate through the same existing account-authentication contract as achievement reads.
- **Security follow-up:** This aligns the existing contract; it does **not** implement session/token authentication. The app still sends its account password over HTTPS because the current backend APIs require it. Replacing that pattern requires a coordinated login/session-token change across the backend and all Android API calls; do not treat that larger change as completed.
- **Validation still required:** Test achievement Get/Set with valid credentials and verify invalid credentials are rejected. Ensure no passwords are written to logs.

### APP-003 — Secure game reward and level claims

- **Status:** Android/backend source integration committed; live database migration and end-to-end tests pending.
- **Backend findings:** The former `api/points.php` and `api/userLevel.php` accepted repeatable client reward/level assertions. Both endpoints now return HTTP 410 and do not update balances or levels.
- **Backend implementation already present:** `api/gameRewardStart.php`, `api/gameRewardClaim.php`, and `includes/game-reward.php` calculate the reward on the server (`level + 9`, levels 1–70), issue a random 20-minute attempt token while storing only its SHA-256 hash, enforce a 60-second minimum attempt duration, prevent repeat claims for the same user/level, and update balance and level in a transaction.
- **Files changed in this implementation:**
  - `uygulama/app/src/main/java/com/example/match3game2/Config.java` — added start, claim, and cancel endpoint constants; removed the obsolete `app=` profile query. The API base URL now comes from generated `BuildConfig.API_BASE_URL`, not the old CodeCanyon demo host.
  - `uygulama/app/src/main/java/com/example/match3game2/activities/GameActivity.java` — fetches the current profile level, requests a server attempt before constructing the game board, validates and keeps the attempt token, uses server-returned reward points, and sends the password in achievement Set calls.
  - `uygulama/app/src/main/java/com/example/match3game2/game/GameView.java` — passes the attempt token to GameOverActivity for win and loss paths.
  - `uygulama/app/src/main/java/com/example/match3game2/activities/GameOverActivity.java` — sends email/password/attempt token to the claim endpoint (never a client-supplied points amount); only shows the reward after a JSON success response; handles expiry, short duration, authentication failure, and retry.
  - `api/gameRewardCancel.php` — new authenticated cancellation endpoint so abandoned/lost attempts can be marked cancelled rather than blocking a new attempt until expiry.
  - `api/gameRewardClaim.php` — removed an undocumented `account_ledger` insert dependency. The reward claim and its audit entry use the `game_reward_ledger` table defined by the included migration.
  - `DATABASE/upgrade-game-reward-security.sql` — creates `game_reward_attempts` and `game_reward_ledger`.
  - `uygulama/app/build.gradle` and `uygulama/README.md` — require an explicitly configured live HTTPS API base URL before an APK can be built.
- **Expected behavior:** A game starts only after the server issues a level-bound attempt token. After a local win, the app submits that token and account authentication; the server alone determines the credited points and next level. A retry after a lost response is safe because the claim endpoint returns the prior ledger result without crediting twice.
- **Database dependency:** The SQL migration has been added to the repository but has **not** been applied to the live database. Take and verify a database backup, confirm the target database/column compatibility, then import the SQL manually using the hosting database tool. The FTP workflow excludes `DATABASE/**`; the SQL file is intentionally not copied to the public web root.
- **API base URL dependency:** Set the real deployed HTTPS site root (including any hosting subdirectory) when building, for example:
  `./gradlew assembleDebug -PvopniraApiBaseUrl=https://YOUR-LIVE-DOMAIN`
  Alternatively set `vopniraApiBaseUrl` in a user-level Gradle properties file. The correct production host was not present in the repository, so it was not guessed or hardcoded.
- **Security limitation:** The current game still detects a match-3 win locally. A token, 60-second minimum, and one-time server claim prevent simple replay/arbitrary-points submissions but do not cryptographically prove that an offline match was genuinely completed. Stronger anti-cheat requires server-verifiable gameplay events or an explicitly limited anti-cheat policy.
- **Validation completed:** PHP syntax lint and FTP deployment succeeded in GitHub Actions run `46202965125` for commit `22c41d8cf0948daf0fd5d015a5dcf0cbc6b3a4ae`.
- **Validation pending:** Android Gradle build (requires the real HTTPS API URL), live SQL migration, and staging/live tests for start, claim, replay, expiry, invalid authentication, concurrent claims, cancellation, transaction rollback, level progression, and account balance. No APK has been built or released as part of this commit.

## Change history

- **2026-11-28:** Created this file in the admin repository at the user's direction. Android follow-up items belong here; admin/backend changes belong in `NOTES.md`.
- **2026-11-28:** Admin menu/page and backend CodeCanyon app-registration gate were removed; Android follow-up items were recorded.
- **2026-11-29:** Implemented APP-001/APP-002 source changes and APP-003 Android reward integration, cancellation endpoint, claim-ledger dependency cleanup, API URL build configuration, and the missing database migration. Commit: `22c41d8cf0948daf0fd5d015a5dcf0cbc6b3a4ae`. PHP lint and FTP deployment passed; Android build and live DB/runtime verification remain pending.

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
