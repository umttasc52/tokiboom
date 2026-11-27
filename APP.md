# Android App Follow-up Notes (APP.md)

Updated: 2026-11-28

## Purpose
This file lives in the **VOPNIRA-admin** repository as a shared backlog for Android app work that may be needed while maintaining the admin panel/backend.

- Admin panel changes and their history belong in `NOTES.md`.
- Android source changes are not made as part of admin-panel work unless the user explicitly asks for them.
- Record Android-related issues, proposed changes, dependencies, and validation here first.
- When an Android item is implemented later, update its status and record files, commit, tests, and release/version.

## Android items to review

### APP-001 — Remove Verify Purchase feature completely
- **Status:** Planned; Android code not changed.
- **Reason:** User confirmed the Verify Purchase flow is unnecessary and wants it removed completely.
- **Scope to inspect:** Verify Purchase UI/button or screen, event handlers, verification request/API call, response handling, and feature-specific strings/configuration that become unused.
- **Expected result:** No Verify Purchase feature entry point or verification request remains in the Android app.
- **Safety:** Do not remove unrelated purchase, payment, or reward functionality. Check whether any backend/admin references are shared or still needed before changing them; backend removal must be tracked separately and not done implicitly.
- **Files:** Exact paths to be identified by searching the Android project during implementation.
- **Validation:** Search for remaining Verify Purchase references; build the app; test affected UI and ensure unrelated purchase/reward flows still work.

### APP-002 — Review achievement update authentication contract
- **Status:** Needs review; not implemented.
- **Context:** Previous audit noted a possible mismatch between the Android achievement Set request and the backend authentication fields.
- **Next step:** Compare the current Android request with the backend API contract before proposing a fix.
- **Security note:** Prefer authenticated session/token handling over sending a raw account password.
- **Validation:** Test achievement Set/Get against staging and verify invalid/expired authentication is rejected; ensure credentials are not logged.

## Change history
- **2026-11-28:** Created this file in the admin repository at the user's direction. Consolidated Android follow-up notes here; the Android repository's `APP.md` is not the tracking location for this admin workflow.
- **2026-11-28:** Recorded Verify Purchase removal as planned only. No Android code was changed.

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
