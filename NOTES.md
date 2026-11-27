# VOPNIRA Admin / Game Notes

Updated: 2026-11-28

## Current deployment status
- Admin fixes were reviewed and are being deployed to the live admin site from `main` as explicitly requested.
- Live `includes/config.php` was not changed. Database credentials, secret values, and live settings were not touched.
- The FTP workflow deploys on pushes to `main`; it uses FTP port 21. FTP transport is unencrypted. Confirm FTPS/SFTP support with hosting before changing the workflow.
- This file is repository documentation. The current FTP workflow excludes README files and DATABASE contents from deployment.
- Android source changes are on `audit/game-integration`; merging the admin repo does not publish/update the installed Android app. A separate Android build/release is required.

## Fixed in this deployment
1. `admin/edit-user.php`: added duplicate-email validation before updating a user, preventing this admin form from creating an email collision.
2. `admin/dashboard.php`: escaped the highest-balance user's name before rendering, preventing stored user-controlled markup/script injection in this dashboard output.
3. `admin/notifications.php`: changed pagination count to `COUNT(*)`, validates and bounds page input, clamps the page, orders newest first, binds LIMIT/OFFSET as integers, and fixes row numbering/navigation.
4. `admin/feedback.php`: same pagination improvements; uses newest-first order and correct page-offset row numbering.
5. Android repo branch `audit/game-integration`, `GameActivity.java`: achievement Set request now includes the stored password because `api/achievements.php` authenticates email + password. This change is not part of the admin FTP deployment and still needs Android build/release.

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
7. Test admin and game flows, then release Android separately.

## Validation
- PHP lint and full staging smoke tests could not be run in the previous environment because the repository could not be cloned (GitHub network resolution failed). Do not treat deployment as proof that every flow is tested.
- Android Gradle build and manual achievement/reward test remain required.
- Before SQL changes, back up the live database.
- Smoke-test login, user edit, notifications, feedback pagination, settings, achievements, game reward and withdrawal flows after deployment.
