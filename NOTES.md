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

Only unresolved work is listed here. Completed fixes are removed from this checklist. Permanent instructions above must remain unchanged.

## High priority — reward security / live verification
- [ ] **Owner live verification:** after deployment and migration, verify legacy `api/points.php` and `api/userLevel.php` return HTTP 410 without changing balance/level; test the new API only after migration. No live DB/API request has been performed here.

## Other backend items
- [ ] **Email uniqueness:** back up DB, run duplicate-email preflight, manually reconcile any duplicates, then apply `DATABASE/upgrade-user-email-unique.sql`. Never auto-delete/merge users.
- [ ] **Withdrawal accounting:** add immutable balance/withdrawal audit history and concurrency protection; inspect live schema/data and back up before migration.
- [ ] **Initial admin setup:** replace username-only first-password setup with one-time setup secret or explicit setup flag; coordinate with live install.
- [x] Landing page settings (`admin/site-settings.php`): server-side trim/type checks, name/about/email limits, email validation, optional HTTP(S) URL validation and length limits added. Live form tests still pending.
- [ ] Apply the same validation review to remaining app/admin settings fields; inspect their storage limits and validation rules before changing them.
- [ ] Standardize API method/input/status validation while preserving existing Android response formats.
- [ ] Verify Android contract before correcting `api/appUpdate.php` version response.
- [ ] Define safe retention/refund behavior for user deletion and related pending payments/notifications.
- [ ] Confirm hosting supports FTPS/SFTP; FTP port 21 is unencrypted.

## Admin live checks
- [ ] Check `admin/site-settings.php` for new `$msg` warnings after the fix; use only fresh log timestamps.
- [ ] Continue admin-only smoke tests with owner test account: login/profile/password, user edit/status/delete, notifications/feedback pagination, settings, withdrawals, and mobile layout. APK is not required for these admin checks.
- [ ] Verify PHP can append to `logs/error.log` (the visible `[Log initialized]` line is only the initializer; it does not confirm write permission). Trigger/check a controlled admin error or inspect hosting permissions; do not use `777`. Check the log after admin tests. Hosting-generated 502/504 may require hosting control-panel logs.

## Safety / deployment
- `includes/config.php` is not tracked; never commit live credentials or secrets.
- Back up live DB and test migrations on staging before changing indexes/accounting tables.
- Successful FTP workflow is not proof of live behavior; verify workflow completion and perform live checks separately.
- Testing is owner-only; no real users and no active/distributed APK.
