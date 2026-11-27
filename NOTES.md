# KALICI ÇALIŞMA TALİMATLARI — SİLME / ÜZERİNE YAZMA

> **Bu bölüm proje çalışma sözleşmesidir.** Yeni not eklerken bu bölümü aynen koru. Kullanıcı açıkça değiştirmedikçe silme, kısaltma, yeniden yazma veya başka içerikle üzerine yazma. NOTES.md güncellenirken mevcut notlar korunmalı; yeni bilgiler eklenmeli veya ilgili madde dikkatlice güncellenmeli. Tam dosya yeniden oluşturulacaksa bu bölüm mutlaka başta tutulmalıdır.

## Proje ve canlı site
- Canlı web sitesi: https://mobilprof.gt.tc
- Admin/backend kaynak deposu: https://github.com/umttasc52/VOPNIRA-admin
- Android kaynak deposu: https://github.com/umttasc52/VOPNIRA
- Admin/backend çalışmaları ve dağıtım değişiklikleri `VOPNIRA-admin` deposunda, `main` dalında yapılır.
- Android kaynak kodu ayrı depodadır. Kullanıcı açıkça istemedikçe Android kaynak dosyalarını değiştirme. Android'e yönelik yapılacakları ve uyumluluk notlarını `APP.md` dosyasına yaz.
- Admin/backend'de açık kalan işler, hata kayıtları, teknik kararlar ve çalışma kuralları `NOTES.md` içinde tutulur.

## Şu anki çalışma şeklimiz
1. Kullanıcı bir işi tarif eder; önce ilgili kodu ve mevcut davranışı incele, sonra en az riskli çözümü uygula.
2. Kullanıcı doğrudan repo düzenleme ve commit yetkisi verdi: admin/backend değişikliklerini `main` dalında yapabilirsin.
3. Repo push/commit ile GitHub Actions üzerinden FTP dağıtımı tetiklenir. Her dağıtımın başarıyla tamamlandığını workflow sonucundan doğrula; kuyrukta veya çalışıyor durumdaysa tamamlandı deme.
4. Dağıtım başarılı olsa bile canlı siteyi ve gerçek kullanıcı akışlarını test etmiş gibi davranma. Gerçek test yapılmadıysa açıkça belirt.
5. Android ile backend arasında API sözleşmesi varsa, Android tarafını bozmamak için mevcut yanıt formatını ve endpoint davranışını incele; uyumluluk gerektiren değişiklikleri `APP.md` içine not et.
6. Gereksiz dosya, kod, görsel ve bağlantıları temizlerken önce kullanım referanslarını ara. Kullanılan dosyaları veya canlı verileri tahminle silme.
7. Kullanıcı tarafından özellikle belirtilen dosya yolları, isimler ve kısıtlamalar aynen uygulanır. Secret, parola, API anahtarı veya canlı veritabanı bilgisi Git'e eklenmez.
8. Hata oluşursa ayrıntıyı güvenli şekilde `logs/error.log` içine kaydet; ziyaretçiye hassas teknik detay gösterme. Sunucu/PHP dışında oluşan 502/504 hataları için hosting error loglarını da kontrol et.
9. Yapılan işin sonunda kısa şekilde ne değiştiğini, hangi commit/dağıtımın oluştuğunu ve test edilip edilmediğini bildir. Başarısız veya doğrulanmamış işleri başarı gibi sunma.
10. Kullanıcı yeni bir çalışma kuralı verdiğinde bu bölüme ekle; mevcut kuralları sessizce kaldırma.
11. Şu an yalnızca admin paneli test ediliyor. Kullanıcı sayısı yalnızca proje sahibi (tek kişi); gerçek kullanıcılar yok ve APK dağıtılmış/aktif kullanıcı cihazında test edilmiş değil. Admin paneli için proje sahibinin oluşturduğu test hesabını kullan. Gerçek kullanıcı akışları, APK entegrasyonu veya canlı kullanıcı davranışı varmış gibi varsayım yapma; bu durum değişirse kullanıcıdan gelen bilgiyle notları güncelle. Android tarafında istenen değişiklikleri şimdilik `APP.md` içinde kaydet; kullanıcı açıkça istemedikçe Android kaynak kodunu değiştirme veya APK yayımlandığını söyleme.

---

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


## Reward integrity — investigation started (2026-11-28)

### Confirmed findings
- `api/points.php` authenticates the user but then trusts POST `points` and adds any integer from 1 to 1,000,000 directly to `users.mocions`. Authentication alone does not prove that the reward was earned; repeated calls can mint points.
- `api/userLevel.php` authenticates the user but trusts POST `points`, adds that value to the balance, and increments `users.level` on every accepted request. It currently accepts zero points, so a replay/zero-value request can still increase the level.
- Android's `GameOverActivity` calls `userLevel.php` after a locally detected win and sends the points from the client. Android `Levels.java` defines level reward values locally (level 1 starts at 10 points and increases by level). The backend currently does not verify the level completed or a one-time game claim.
- Android `Config.java` declares `USER_POINTS` for `api/points.php`; call sites still need a full-project search. Do not assume this endpoint is unused just because no call was found in the first inspected screens.
- Both endpoints had a duplicated `require_once error-logger.php` line. Removed the redundant duplicate while investigating; this does not change reward behavior.

### Safe implementation plan
1. Trace every Android call site and confirm the deployed app/API base URL before changing endpoint behavior. Keep Android source untouched until the user approves the coordinated client update.
2. Design a server-owned game session/claim flow: backend issues an unpredictable session/claim ID tied to user and current level; backend stores expiry and status; reward and next level are calculated from server-side level/reward rules; claim is accepted once in a DB transaction with a unique constraint/idempotency key.
3. Do not accept client-supplied reward amount or next level as authoritative. Client may report game outcome, but a purely local game can still be modified; strong validation requires server-verifiable game state or a realistic anti-cheat policy.
4. Migrate Android to the new start/claim contract and test against staging. Only then retire or restrict the legacy `points.php` and `userLevel.php` paths. Avoid abruptly breaking the currently installed app.
5. Before schema changes, inspect the live database structure and existing levels/balances, take a backup, and test the migration. Never put live DB credentials in Git.

### Still pending
- Full Android project search for `USER_POINTS`, `points.php`, and `userLevel.php` call sites.
- Confirm the actual API base URL used by the installed/live Android app versus repository configuration.
- Android repository `Config.java` currently defines `API_URL` as `https://ibrahimodeh.com/codecanyon/CandyMatch3`, while the recorded current live site is `https://mobilprof.gt.tc`. Verify which API base URL the installed APK actually uses before deploying endpoint changes; do not assume the repository URL and live backend are already aligned.
- Implement and test the server-side session/claim table and transactional endpoint after compatibility is confirmed.
- Add replay, wrong-user, expired-session, wrong-level, zero/negative/oversized amount, and concurrent-claim tests.


## Registration email uniqueness — issue 2 started (2026-11-28)

### Confirmed findings
- `api/register.php` normalizes email to lowercase and checks for an existing email before insertion, but the check and insert are not protected against concurrent requests.
- The checked-in schema `DATABASE/CandyMatch3.sql` defines a non-unique `idx_users_email` index. A unique database constraint is required to close the race reliably.
- The live database has not been inspected for duplicate email rows. Do not run the unique-index migration until the duplicate report is reviewed and any conflicts are reconciled with the user.
- Registration now catches MySQL duplicate-key errors (SQLSTATE 23000 / error 1062) and returns the existing `This email is already used!` message instead of a generic 500. The existing pre-insert check remains for the normal path.
- Removed a redundant duplicate error-logger include from `api/register.php`.

### Migration
- Added `DATABASE/upgrade-user-email-unique.sql` with a duplicate-email preflight query and the index conversion from `idx_users_email` to unique `uq_users_email`.
- First back up the live database, run the preflight query, reconcile duplicate accounts safely, then run the ALTER statement. Do not merge accounts or delete user data automatically.

### Validation still required
- Confirm Android registration handles the duplicate-email response string correctly.
- Run the duplicate report against the live database; this has not been done.
- Apply the unique-index migration only after backup and duplicate reconciliation.
- Test simultaneous same-email registration: exactly one account should be created; the other request should receive the duplicate-email response.

### Logger self-test completed (2026-11-28)
- Owner ran the temporary admin-only test page and provided a screenshot showing the test marker was written to and verified in `logs/error.log`.
- Live PHP logger behavior and log-file write access are confirmed by this test. The temporary test endpoint has been removed after verification.
- `logs/.htaccess` denies direct web access on Apache-compatible hosting. The test does not verify hosting-generated 502/504 errors; those still require hosting-side Apache/Nginx/PHP-FPM logs.

## Live error.log review — 2026-11-28

Owner shared the live `logs/error.log` screenshot. Entries seen (27-Nov-2026, America/New_York):
- `leftbar.php:11`: `appName()` undefined, 3 occurrences. Fixed in repository by removing the sidebar's dependency on page-defined `appName()`; sidebar now safely reads the app name from the database with an escaped `Admin` fallback.
- `settings.php:88`: `$msg` undefined, 2 occurrences. Fixed by initializing `$msg = ''` before handling/rendering settings.
- `users-list.php:6` and `withdrawal-requests.php:6`: `Unsupported operand types: string - int`. Current `main` code casts the page query parameter to int before pagination arithmetic, so the exact logged expression does not reproduce in the current repository version. The logged line numbers correspond to the live deployed version at that time; verify after deployment and inspect the current live file if it recurs.
- `LOGGER_SELF_TEST...` in `logger-self-test.php:14` is the intentional harmless test warning and confirms the logger; the temporary test page has already been removed.
- Changes from this review: sidebar fallback fix and settings message initialization. FTP workflows completed successfully (runs 46080587027 and 46080590767); live admin-page smoke test by the owner is still pending.

### Pagination TypeError recurrence — 2026-11-28
- Owner supplied a newer live `error.log` screenshot showing four more `Unsupported operand types: string - int` entries for `users-list.php:6` at 18:10:18–18:10:21 (America/New_York), after the earlier logged occurrence.
- The repository's earlier code already cast `page` to int, but live errors persisted. Hardened both `admin/users-list.php` and `admin/withdrawal-requests.php`: validate the query value as a scalar integer string, fall back to page 1 for invalid input, clamp to >=1, and explicitly cast the calculated offset.
- This source change alone cannot prove why the deployed live PHP still logged a string subtraction (possibly the live file was an older version or deployment target differs). Confirm workflow success and test the live pages. If the error recurs after the deployment, inspect hosting FTP target/path and compare the actual deployed PHP file.
