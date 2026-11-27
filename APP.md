# Android App Follow-up Notes (APP.md)

Updated: 2026-11-28

## Purpose
This file lives in the **VOPNIRA-admin** repository as a shared backlog for Android app work discovered while maintaining the admin panel/backend.

- Admin panel/backend changes and history belong in `NOTES.md`.
- Android source changes are tracked here first.
- Do not directly change Android source as part of admin-panel work unless the user explicitly asks.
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
