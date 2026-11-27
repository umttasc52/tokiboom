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

Only unresolved work and items requiring live verification are listed here. Completed fix history and temporary test details are intentionally removed to keep this file concise. Preserve the permanent work instructions above.

## Check after latest deployment

- **Users List pagination:** Live log showed repeated `Unsupported operand types: string - int` in `users-list.php`. Pagination input and offset were hardened in the latest commit. Open the live Users List and verify; if the error recurs, compare the deployed PHP file with GitHub and verify the FTP target/path.
- **Withdrawal Requests pagination:** Same defensive pagination change was applied. Verify the live page opens and paginates without a new error.
- **App Settings:** `$msg` initialization fix was deployed, but the latest screenshot still contained an older `site-settings.php:88` log entry. Open the page and inspect only new log entries to confirm it no longer recurs.
- **Sidebar app name:** Removed the undefined `appName()` dependency from `includes/leftbar.php`; verify the live admin pages show the app name correctly and no new undefined-function entry appears.
- PHP logger write test passed on live site. Logger records PHP-side errors; hosting-generated 502/504 errors still require hosting Apache/Nginx/PHP-FPM logs.

## High priority — backend/security

### Game reward integrity (Android + backend)
- `api/points.php` and `api/userLevel.php` trust client-supplied points/reward and can be replayed.
- Design server-owned, expiring, one-time game claims with transaction/idempotency. Do not break legacy endpoints until Android client contract is updated and tested.
- Confirm actual API base URL: Android `Config.java` currently points to `https://ibrahimodeh.com/codecanyon/CandyMatch3`, while current site is `https://mobilprof.gt.tc`. Verify deployed APK/backend pairing before changes.

### Email uniqueness
- Registration pre-check and insert can race; DB email index is non-unique.
- Back up live DB, run duplicate-email preflight, reconcile manually, then apply `DATABASE/upgrade-user-email-unique.sql` unique index. Do not merge/delete accounts automatically.
- Confirm Android handles duplicate-email response and test concurrent same-email registration.

### Withdrawal accounting
- Add immutable balance/withdrawal audit history, safe cancel/archive policy, and database-level protection against concurrent duplicate requests.
- Review live schema/data and take backup before migration.

### Initial admin setup
- Blank admin password still permits first-password setup using admin username alone. Add one-time setup secret or explicit setup flag, coordinated with live installation.

## Medium priority

- Validate and length-limit site/app settings; validate email and URL fields server-side.
- Add consistent API method/input checks and HTTP status codes while preserving legacy Android response formats.
- Review `api/appUpdate.php` version response against Android contract before correcting it.
- Define safe retention/refund behavior for related payments/notifications before changing user deletion.
- Consider transactional point ledger for every balance change.
- Consolidate repeated PHP layout/query helpers after functional/security work.

## Validation / operations

- Live DB backup and staging migration tests required before index/accounting schema changes.
- Confirm hosting supports FTPS/SFTP; FTP port 21 is unencrypted.
- Run admin test-account smoke checks: login/profile/password, user edit/status/delete, notifications/feedback pagination, settings, withdrawals, and phone/tablet layout.
- PHP lint/staging tests and broader API smoke tests remain outstanding.
- Android source and APK remain unchanged/not released; see `APP.md`.
