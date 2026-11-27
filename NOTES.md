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
- Consolidate repeated PHP layout/query helpers after functional/security fixes. Responsive styles and shared navigation scripts are in place; real-device smoke testing remains.

## Admin UI

- Added shared responsive admin styles, mobile off-canvas navigation, and a Profile/Settings CSS refresh action.
- Shared Bootstrap/navigation scripts now load through `includes/leftbar.php`; duplicate page-level loads and login-only stylesheets were removed from admin pages.
- Simplified `admin/assets/js/theme.js` by removing unused collapse/fixed-nav handlers and keeping sidebar toggles plus the dashboard scroll-to-top behavior.
- Removed unused PHP helpers/counters and changed dashboard feedback/notification/withdrawal totals to `COUNT(*)`; the best-user query now runs once instead of twice.
- Removed repository `.DS_Store` metadata, an empty header image, unused login/Ionicons styles, an unreferenced FontAwesome OTF, and duplicate background image. Shared favicon and required font assets remain where referenced.
- Verify key admin pages on actual phone/tablet widths after deployment.

## Deployment and validation

- `includes/config.php` is not tracked in the repository; do not add live credentials or secret values to Git.
- FTP deployment workflow is configured for pushes to `main`, but live completion and live behavior must be checked separately. FTP port 21 is unencrypted; confirm FTPS/SFTP support with hosting.
- PHP lint and staging/live smoke tests have not been completed in this environment. After deployment, test admin login/profile/password, user edit/status/delete, notifications and feedback pagination, settings, profile/login/achievement APIs, game rewards, and withdrawals.
- Back up the live database and test migrations on staging before changing indexes or accounting tables.
- Android source and APK were not changed or released during this admin audit. See `APP.md` for remaining Android tasks.


## Error logging (2026-11-28)

- Added `includes/error-logger.php` to capture PHP warnings/notices, uncaught exceptions, and fatal shutdown errors without exposing stack details to visitors.
- Admin pages that load `includes/admin-security.php` now register the central logger automatically.
- Added the logger to tracked `api/*.php` endpoints, including withdrawal and app-settings APIs, so API-side gateway/backend exceptions can be recorded too.
- Log target: `logs/error.log`; `logs/.htaccess` denies direct web access. The PHP/FTP account must have write permission to the `logs` directory/file.
- The logger records PHP-side failures only. Reverse-proxy/hosting-generated HTTP 502/504 errors may occur before PHP starts; check the hosting control panel's Apache/Nginx/PHP-FPM error logs for those.
- After deployment, deliberately verify that a harmless PHP test error is recorded, then remove the test. Do not log passwords, payment secrets, or request bodies.
