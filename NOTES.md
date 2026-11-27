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
11. Şu an yalnızca proje sahibi admin panelini test ediyor; gerçek kullanıcılar yok ve APK dağıtılmış/aktif durumda değil. Admin/backend düzeltmelerine devam et ve admin sayfalarını proje sahibinin test hesabıyla şimdi kontrol et; admin testleri APK beklemez. Android tarafında yapılması gerekenleri adım adım `APP.md` içine kaydet. Kullanıcı uygulama tarafına geçtiğini söyleyince APP.md listesinden sırayla uygula; bu admin aşamasında Android kaynak kodunu değiştirme veya APK yayımlandığını söyleme.

---

# VOPNIRA Admin — Open Items
Updated: 2026-11-28

Only unresolved work is listed here. Confirmed fixes and completed cleanup are intentionally omitted to keep this file short. Do not delete or change the permanent instructions above.

## Check after latest deployment

- [ ] Re-open Site Settings (`admin/site-settings.php`) and confirm no new `$msg` warning. The latest screenshot contained the old warning; check only for new entries after the fix.
- [ ] Check the live `logs/error.log` for new entries after testing. The PHP logger write test succeeded. Hosting-generated 502/504 errors may require the hosting control panel's server logs.
- [ ] **Admin panel smoke test:** continue admin-only checks now with the owner’s test account; this does not depend on an APK. Check remaining admin pages and mark each tested only after owner confirmation. No PHP lint, staging test, or full smoke test has been performed here.

## High priority — backend
- [ ] **Game reward integrity (current task):** `api/points.php` accepts client-supplied points and adds them to balance; `api/userLevel.php` accepts client points, increments level and balance on every authenticated request, and has no one-time claim/idempotency. Android calculates win/reward locally and posts to `userLevel.php`. Reward security needs an Android protocol change. Record the backend/API work and step-by-step Android migration in `APP.md`; do not begin Android changes during the admin phase. Implement and test the integrated reward change when the user moves to app work. See `APP.md` APP-003.
- [ ] **Email uniqueness:** registration checks duplicates but the live DB unique constraint is not confirmed. Back up DB, run duplicate-email preflight, reconcile manually, then apply `DATABASE/upgrade-user-email-unique.sql`. Never auto-delete/merge users.
- [ ] **Withdrawal accounting:** add immutable balance/withdrawal audit history and concurrency protection; review live schema/data and backup before migration.
- [ ] **Initial admin setup:** replace username-only first-password setup with a one-time setup secret or explicit setup flag, coordinated with the live installation.

## Medium priority — backend
- [ ] Validate and length-limit app/site settings; validate email/URL inputs server-side.
- [ ] Standardize API method/input/status validation while preserving legacy Android response formats.
- [ ] Verify Android contract before correcting `api/appUpdate.php` version response.
- [ ] Define safe retention/refund behavior for user deletion and related pending payments/notifications.
- [ ] Consider a transactional points ledger (user, delta, reason, actor, timestamp, reference).
- [ ] Confirm hosting supports FTPS/SFTP; FTP port 21 is unencrypted.

## Android coordination (do not edit Android source without explicit request)
- [ ] Full Android call-site search for `USER_POINTS`, `points.php`, and `userLevel.php`.
- [ ] Confirm actual API base URL used by the app. Android repo `Config.java` currently lists `https://ibrahimodeh.com/codecanyon/CandyMatch3`, while the recorded site is `https://mobilprof.gt.tc`; verify before API changes.
- [ ] Coordinate and test server-issued reward claims with Android. Android source/APK has not been changed or released.

## Safety / deployment
- `includes/config.php` is not tracked; never commit live credentials or secrets.
- Back up live DB and test migrations on staging before changing indexes/accounting tables.
- Successful FTP workflow is not proof of live behavior; verify workflow completion and perform live smoke tests separately.
- Current testing is owner-only with a test account; no real users and no distributed APK.

### Latest error.log screenshot (27-Nov-2026 18:13–18:14 America/New_York)
- New entries show `$msg` warning in `admin/site-settings.php:88`, pagination TypeErrors in `users-list.php`, `withdrawal-requests.php`, and `deleted-users.php`.
- Fixed the exact `admin/site-settings.php` file named by the log by initializing `$msg` before rendering. Earlier initialization had been applied to the separate `admin/settings.php` page, which was not the file in this log.
- Hardened `admin/deleted-users.php` pagination as well. All three pagination pages still require owner live verification after deployment; if they error again, compare deployed FTP files and `FTP_SERVER_DIR` with the actual live document root.


### Pagination issue root cause (2026-11-28)
- Found the actual collision in `includes/leftbar.php`: it assigned `basename($_SERVER['PHP_SELF'])` to `$page`, overwriting the integer pagination variable in each included admin page. Pagination links then attempted string-minus-integer arithmetic.
- Renamed the sidebar variable to `$currentAdminPage` and updated its active-menu comparisons. Verified repository source no longer assigns the sidebar filename to `$page`; live smoke test after deployment is still required.


### Game reward integrity audit — 2026-11-28
- `api/points.php`: validates a positive client-supplied `points` value (up to 1,000,000), then adds it to `users.mocions` after email/password authentication. No server-issued claim or idempotency key.
- `api/userLevel.php`: accepts client-supplied `points` (including 0), increments `users.level` by one and adds submitted points to balance for every authenticated call. Repeated calls can repeatedly advance level/reward.
- Android audit: `GameView.java` locally checks score and launches the win screen; `Levels.java` stores reward values locally; `GameOverActivity.java` posts email/password/points to `USER_LEVEL_URL` after the win dialog. This is client-asserted game completion, not server-verifiable completion.
- Safe direction: define server-authoritative reward amounts and a one-time, expiring claim/session with DB uniqueness + transaction; however, a claim token alone does not prove an offline game was honestly completed. Stronger validation requires server-verifiable game events/logic or a clear anti-cheat policy. Keep existing endpoints compatible until an active APK is provided and tested.
