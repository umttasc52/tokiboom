# VOPNIRA Admin / Game Notes

Updated: 2026-11-28

## Current deployment status
- Admin fixes and the Verify Purchase retirement have been committed to `main`; the FTP workflow is configured to deploy main pushes. The live FTP workflow completion and live behavior have not been independently confirmed.
- Live `includes/config.php` was not changed. Database credentials, secret values, and live settings were not touched.
- The FTP workflow uses FTP port 21; transport is unencrypted. Confirm FTPS/SFTP support with hosting before changing the workflow.
- This file is repository documentation. The current FTP workflow excludes README files and DATABASE contents from deployment.
- Android source was not changed or released. Remaining Android Verify Purchase cleanup is tracked in `APP.md`; admin/backend changes do not publish a new Android APK.

## Fixed in this deployment
1. `admin/edit-user.php`: added duplicate-email validation before updating a user.
2. `admin/dashboard.php`: escaped the highest-balance user's name before rendering to prevent stored markup/script injection in that dashboard output.
3. `admin/notifications.php`: changed pagination count to `COUNT(*)`, validates and bounds page input, clamps the page, orders newest first, binds LIMIT/OFFSET as integers, and fixes row numbering/navigation.
4. `admin/feedback.php`: same pagination improvements; uses newest-first order and correct page-offset row numbering.
5. **Verify Purchase retired:** removed the Verify Purchase item from `includes/leftbar.php`, deleted `admin/verify-purchase.php`, and removed the CodeCanyon purchase-code and app-registration checks from `api/profile.php`. Profile endpoint still authenticates the user and enforces account status. This removes the external license calls from normal profile requests.
6. Android achievement Set request: a proposed password-field edit was reverted; Android source on `main` remains unchanged. See `APP.md` for the pending contract review.

## Verify Purchase retirement notes
- Relevant admin commits: `cf07571429b3bc7cb65fdd42225722600f77c70a` (menu), `7bf70ffad9ea97629b2619f1c643d116bd56d87e` (profile API), `ce07f053b21f2bc3e2bb798ca4bf20f876067778` (page deletion).
- The admin table's legacy `purchaseCode`, `api_key`, and `app_url` columns were not dropped. They are no longer used by the removed page/profile gate; no live database schema migration was performed.
- Android still contains a now-obsolete `Not Verified` dialog/response branch and app query parameter. These are recorded in `APP.md` and have not been edited in Android.

## High-priority findings still open (not fixed in this deployment)

### P0/P1 — Client-controlled rewards
- `api/points.php` accepts a client-provided points amount and adds it to the balance (up to 1,000,000 per request); repeated requests can be replayed/farmed.
- `api/userLevel.php` accepts client points and increments level per request. The Android game calls it after a win, but a modified client can call/replay it.
- Proper fix requires server-authoritative reward calculation and one-time/idempotent game-session claims (server-issued session/nonce, validation and limits), plus a coordinated Android update. Do not simply disable the current endpoint; the game relies on it.

### P1 — Registration/email uniqueness
- Registration uses SELECT-before-INSERT, which can race.
- Database email index is non-unique. Check and reconcile duplicate emails in live DB before adding a unique constraint; no destructive migration was performed.

### P1 — Withdrawals
- Admin can move Paid back to Pending; status transitions need restriction and audit history.
- Deleting pending requests refunds points, while deleting paid requests does not. Prefer audited cancel/archive actions and an immutable ledger.
- Concurrent duplicate withdrawals need database-level locking/constraints after schema and existing data are checked.

### P1 — First admin setup
- If the stored admin password is blank, the login flow permits first-password setup by username. Production setup should require a one-time secret/setup flag. Not changed because live initialization must be coordinated.

### P2 — Remaining improvements
- Validate settings/site-settings fields by type, length, and URL.
- Prevent duplicate admin usernames in profile changes.
- Record balance changes in a transactional point ledger (user, delta, reason, admin, timestamp, reference).
- Add API method/input/row checks and stable HTTP status codes while preserving legacy Android response compatibility.
- Review Android loading-dialog error paths.
- Consolidate legacy admin page layout and improve mobile responsiveness.
- Dashboard counts can be consolidated; distinguish pending from paid withdrawals.

## Recommended next steps
1. Back up live database and verify staging environment.
2. Design ledger/audit schema with safe migration.
3. Implement server-authoritative, one-time reward claims and update Android together.
4. Harden withdrawal transitions/refunds and concurrent requests.
5. Clean duplicate emails before adding unique index; fix registration race.
6. Add validation and test pagination/forms.
7. Complete APP-001 Android cleanup, build, and release separately.

## Validation
- PHP lint and full staging smoke tests could not be run in the previous environment because the repository could not be cloned (GitHub network resolution failed). Do not treat deployment as proof that every flow is tested.
- This Verify Purchase removal has not yet been validated with PHP lint or live/staging smoke tests.
- Android Gradle build and manual profile/achievement/reward test remain required.
- Before SQL changes, back up the live database.
- Smoke-test admin login, user edit, notifications, feedback pagination, settings, profile/login, achievements, game reward, and withdrawal flows after deployment.

7. Removed the legacy **BUY IT NOW** CodeCanyon promotional link from `includes/leftbar.php`; no purchase, payment, or game logic was changed by this menu cleanup.
