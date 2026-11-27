# VOPNIRA Admin — Remaining Issues

Updated: 2026-11-28

This file contains only outstanding admin/backend work. Resolved items and old change-by-change notes are intentionally omitted to keep it concise. Android follow-ups remain in `APP.md`.

## High priority

### Reward integrity — requires Android + backend coordination
- `api/points.php` trusts the client-supplied points amount; a modified client can repeatedly add points.
- `api/userLevel.php` trusts client-supplied points and increments level on each request; requests can be replayed and a zero-point request can still level up.
- Replace with server-calculated rewards and one-time, idempotent game-session claims. Keep current endpoints compatible until the Android client is updated and tested; do not disable them abruptly.

### Registration / email uniqueness
- `api/register.php` checks email before insert; simultaneous registrations can race.
- The database email index is currently non-unique. Inspect and reconcile duplicate live emails before adding a unique constraint, then handle duplicate-key errors cleanly.

### Withdrawal accounting
- Admin status action now only allows Pending → Paid; paid requests cannot be returned to Pending or deleted through the panel.
- Pending deletion is labeled and handled as a refund.
- Still needed: immutable withdrawal/balance audit history, consistent cancel/archive behavior, and database-level protection against concurrent duplicate requests. Review live schema/data before migration.

### Initial admin setup
- A blank admin password still permits first-password setup using the admin username alone. Production setup should require a one-time setup secret or explicit setup flag, coordinated with the live installation.

## Medium priority

- Validate and length-limit all app/site settings; validate email and URL fields server-side before saving.
- Add consistent input/method checks and HTTP status codes across API endpoints while preserving the Android app's legacy response format.
- `api/appUpdate.php` reads `versionName` without checking whether it was sent and currently builds the update response using the submitted version instead of clearly returning the configured server version; verify the Android response contract before correcting it.
- Review user deletion for related pending payments/notifications; define a safe retention/refund policy before adding cascading deletes.
- Consider a transactional point ledger for every balance change (user, delta, reason, actor, timestamp, reference).
- Review duplicate legacy assets and unused CSS/JS before deleting anything; verify actual page references first.
- Consolidate repeated admin layout/query helpers and improve mobile responsiveness after functional/security fixes.

## Admin UI

- Added a shared responsive stylesheet for the admin panel, mobile off-canvas navigation, and a Profile/Settings dropdown action to reload stylesheet URLs with a cache-busting query. Verify key admin pages on actual phone/tablet widths after deployment.

## Deployment and validation

- `includes/config.php` is not tracked in the repository; do not add live credentials or secret values to Git.
- FTP deployment workflow is configured for pushes to `main`, but live completion and live behavior must be checked separately. FTP port 21 is unencrypted; confirm FTPS/SFTP support with hosting.
- PHP lint and staging/live smoke tests have not been completed in this environment. After deployment, test admin login/profile/password, user edit/status/delete, notifications and feedback pagination, settings, profile/login/achievement APIs, game rewards, and withdrawals.
- Back up the live database and test migrations on staging before changing indexes or accounting tables.
- Android source and APK were not changed or released during this admin audit. See `APP.md` for remaining Android tasks.
