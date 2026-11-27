# VOPNIRA Admin / Game Audit Notes

Date: 2026-11-28
Audit branches:
- Admin: `audit/admin-hardening`
- Android game: `audit/game-integration`

## Deployment safety
- The admin FTP workflow deploys automatically on pushes to `main`. Work in the audit branch only; do not merge or push to `main` until review and smoke tests are complete.
- The live `includes/config.php` is deployment-specific. Do not overwrite it, replace credentials, change database connection values, or copy local/sample config into production.
- The workflow uses FTP on port 21. FTP does not encrypt transport; confirm hosting supports FTPS/SFTP before changing the workflow, because changing protocol without checking could break deployment.
- The current workflow excludes README files and DATABASE contents from FTP deployment, so this note is repository documentation and will not be copied to the live site.

## Changes made in this audit branch
1. Android `GameActivity.java`: achievement Set requests now include the stored user password. The backend `api/achievements.php` authenticates email + password, while the previous client request sent only email/action/achID; achievement updates were therefore rejected. File is in the Android repo branch `audit/game-integration`.
2. Admin `admin/edit-user.php`: check for another account already using the edited email before updating. This prevents the admin edit form from creating duplicate email addresses (the database does not enforce uniqueness).
3. Admin `admin/dashboard.php`: escape the highest-balance user's name before output. The name is user-controlled, so raw output could allow stored HTML/script injection in the admin dashboard.

## High-priority security / correctness findings (not silently changed)
### P0/P1 — Client-controlled reward endpoints
- `api/points.php` accepts an authenticated user's `points` value and adds it to their balance (up to 1,000,000 per request). Repeated requests can be replayed/farmed.
- `api/userLevel.php` accepts a client-provided points amount, increments level on every request, and adds those points. Android calls it from `GameOverActivity` after a win, but a modified client can call it directly or replay it.
- These cannot be made trustworthy by validating only email/password. The reward calculation and one-time game-session completion must be server-authoritative (server-issued session/nonce, score/move validation, idempotent claim, and limits). Do not simply disable these endpoints without updating the game because the current game relies on `userLevel.php` to award points/level.

### P1 — Registration/email uniqueness
- `api/register.php` performs a SELECT-before-INSERT duplicate email check; concurrent requests can still race.
- The schema has a non-unique index `idx_users_email`, not a unique constraint. Before adding a unique index, check and reconcile existing duplicate emails in the live database; never run a destructive uniqueness migration blindly.

### P1 — Withdrawal workflow
- `admin/withdrawal-requests.php` permits toggling a payment from Paid back to Pending. Restrict status transitions and record who changed them.
- Deleting a pending request refunds points; deleting a paid request does not refund. This is business-sensitive and currently has no audit trail. Prefer archive/cancel actions and an immutable transaction ledger over hard deletion.
- A concurrent duplicate withdrawal is possible because the pending-request check and insert do not have a database-enforced uniqueness/locking strategy. Review after confirming schema/engine and existing pending rows.

### P1 — First admin setup
- `admin/login.php` allows anyone who knows the admin username to set the first password when the stored password is blank. That is convenient for fresh installs but unsafe if a blank-password admin is exposed on a public server. Production setup should require a one-time secret or a setup flag removed after initialization. Do not change this live without coordinating the initial setup path.

### P2 — Admin forms and data handling
- `admin/settings.php` and `admin/site-settings.php` accept many fields without strict server-side length/type/URL validation. Add per-column validation and clear error feedback.
- `admin/profile.php` allows username changes without checking for duplicate usernames; the session username is also used to look up the admin record.
- `admin/edit-user.php` checks email uniqueness in the form, but the database still lacks a unique email constraint; registration must be fixed too.
- User balance edits are direct and not recorded. Add a ledger table (user_id, delta, reason, admin_id, timestamp, reference) and perform balance changes transactionally before offering unrestricted balance edits.

### P2 — Lists / reporting
- `admin/notifications.php` fetches all notification rows before paginating, has weak page input handling, and can generate invalid/negative page offsets on malformed or empty data. Replace with COUNT(*) + bounded page query only.
- `admin/feedback.php` also fetches all rows for its count, uses ascending order, and has inconsistent/fragile pagination for empty or invalid pages.
- Dashboard counts are computed with several separate queries; consider one aggregate query and show pending withdrawals separately from paid.
- Admin pages use mixed legacy and compact PHP/HTML patterns and inconsistent layout assets. Introduce shared layout/header/sidebar/footer and a consistent responsive theme after behavior is stabilized.

### P2 — API robustness
- `api/App-Settings.php`, `api/appUpdate.php`, and some older endpoints assume POST fields and database rows exist; add explicit method/input checks and stable HTTP status codes.
- API responses mix plain strings and delimited text. Preserve compatibility for the current Android client during any migration; version new JSON endpoints rather than changing response formats in place.
- Android `GameActivity.java` can leave its loading dialog open when the profile response is malformed or the request fails. Review UI lifecycle and loading state handling.
- Android game points and levels are client-derived. Treat them as untrusted until server-side reward verification is implemented.

## Recommended implementation order
1. Keep the audit branches isolated; validate PHP syntax and Android build.
2. Add admin audit log / point ledger schema and UI, with a migration that is safe for existing records.
3. Redesign reward claim API with server-issued one-time session tokens and idempotent claims; update Android together.
4. Harden withdrawal state transitions, refunds, and audit records.
5. Add uniqueness after live duplicate cleanup; fix registration race.
6. Fix list pagination and form validation.
7. Refactor admin shared layout and improve dashboard.
8. Confirm live FTP target and secrets, then deploy only after review.

## Validation still required
- PHP lint for changed PHP files and full admin smoke test against a staging database.
- Android Gradle build and manual achievement flow test.
- Test register/login, disabled account, achievements, game win/reward, withdrawal request/refund, admin user edit, and mobile admin layout.
- Back up live database before any SQL migration.

## Additional fixes in audit branch
4. `admin/notifications.php` and `admin/feedback.php`: replaced full-table fetches used for pagination counts with `COUNT(*)`, bounded/validated page input, clamped page numbers, used descending newest-first ordering, and bound LIMIT/OFFSET as integers. Feedback now starts the row numbering at the current page offset. Previous navigation is enabled only when a prior page exists.
