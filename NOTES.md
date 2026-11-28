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
11. **Şu an site de uygulama da aktif kullanımda değil.** Gerçek kullanıcı yok; yalnızca proje sahibinin kendisi ve test hesabı bulunuyor. Bu nedenle canlı kullanıcı/gerçek işlem varmış gibi varsayım yapma; gerçek kullanıcı verisi veya aktif kullanıcı akışı üzerinden test edildiğini söyleme. Admin/backend düzeltmelerine bu test hesabıyla devam et. Android tarafında yapılması gerekenleri adım adım `APP.md` içine kaydet. Kullanıcı uygulama tarafına geçtiğini söyleyince APP.md listesinden sırayla uygula; bu admin aşamasında Android kaynak kodunu değiştirme veya APK yayımlandığını/aktif olduğunu söyleme.

---

# VOPNIRA Admin — Proje Notları

> Bu dosya admin/backend çalışma durumunu, açık işleri, test kayıtlarını ve teknik inceleme bulgularını tutar. Çözülmüş kod görevlerini açık iş listesinden çıkar. Kalıcı çalışma talimatları yukarıda aynen korunur.

Son kod/SQL incelemesi ve ilk güvenli hazırlık: 2026-11-28

## 0. Veritabanı düzeltmeleri — güncel durum

- Önceki DB safety branch `maintenance/db-safety-step1-2` PR #2 ile `main` dalına birleştirildi. NOTES/admin audit PR #3 de `main` ile birleştirildi ve FTP workflow #181 başarıyla tamamlandı. Son layout/language düzeltmeleri PR #4 ile `main` dalına birleştirildi; FTP workflow #182 başarıyla tamamlandı.
- Kullanıcı `DATABASE/migrate-db-safety-complete.sql` dosyasını canlı phpMyAdmin'de çalıştırdı; ekran görüntüsü **106 sorgunun başarılı tamamlandığını** gösteriyor. SQL migration adımı tamamlandı.
- Kullanıcının son yüklediği 2026-11-28 SQL export'u `DATABASE/latest-schema-2026-11-28.sql` olarak eklendi. Admin parola hash'i içeren admin INSERT satırı ve sunucu/veritabanı kimlikleri repo kopyasından çıkarıldı.
- Yeni boş DB için `DATABASE/if0_43508747_V.sql` temiz kurulum şemasıdır. `latest-schema-2026-11-28.sql` son export'tan üretilen şema snapshot'ıdır; mevcut/live DB üzerine içe aktarılmamalıdır.
- Admin satırı gerekiyorsa private `DATABASE/restore-admin.sql` akışını kullan; parola değiştir. Gerçek yedekleri Git dışında tut.
- Migration başarılı import edilmiş olsa da çekim/ödül/red/iade/hesap silme uygulama smoke testleri henüz tamamlanmadı. Import mesajı tek başına tüm PHP akışlarının canlıda test edildiği anlamına gelmez.
- Eski hassas SQL blob'u Git geçmişinde kalmış olabilir; çalışma ağacından dosya çıkarmak geçmişi temizlemez. History rewrite ve parola/anahtar döndürme ayrı güvenlik işi olarak kalır.

## 1. Proje durumu

- Admin/backend deposu: `VOPNIRA-admin`, `main` dalı.
- Canlı site: https://mobilprof.gt.tc
- Android deposu: https://github.com/umttasc52/VOPNIRA
- Site ve uygulama şu an aktif kullanımda değil. Gerçek kullanıcı yok; yalnızca proje sahibi ve test hesabı var. APK aktif/yayımlanmış değil.
- Admin/backend çalışmaları devam eder. Android kaynak kodu bu aşamada değiştirilmez; uygulama işleri `APP.md` içinde tutulur.
- Commit/push GitHub Actions FTP dağıtımını tetikler. Workflow başarısı canlı testin yerine geçmez.

## 2. Kodda doğrulanan mevcut durum

- Eski `api/points.php` ve `api/userLevel.php` HTTP 410 ile kapalı; istemciden doğrudan puan/seviye yazma kaldırılmış.
- Yeni ödül akışı `gameRewardStart.php` / `gameRewardClaim.php` sunucu kontrollü attempt ve özel reward ledger kullanır; claim artık unified `account_ledger` kaydını da yazar. Android entegrasyonu `APP.md` içinde ve canlı DB geçişi bekliyor.
- `DATABASE/if0_43508747_V.sql` temiz kurulum SQL'i; admin credential seed'i yok, yalnız güvenli başlangıç frontend/settings ayarları var.
- `DATABASE/migrate-db-safety-complete.sql` eski şemayı tek seferde hizalar; malformed numeric değerleri otomatik 0'a çevirmek yerine numeric ALTER adımlarını atlayıp uyarı verir. Duplicate email varsa UNIQUE index ekleme adımını atlar.
- `DATABASE/restore-admin.sql` admin satırını geri yüklemek için ayrı, hassas hash içeren dosyadır; public paylaşma.
- Önceden not edilmiş `upgrade-user-email-unique.sql`, `upgrade-game-reward-security.sql` ve eski alignment migration bu branch'te yok/yerine tek tam migration geçti; varmış gibi çalıştırma.

## 3. Öncelikli açık işler

### P0 — Finansal kayıt güvenliği ve tutarlılığı

Kod ve temiz şema düzeltmeleri branch üzerinde yapıldı:
- Bakiye hareketleri için `account_ledger`; ödül, withdrawal debit, refund credit ve admin adjustment olayları idempotency anahtarıyla kaydediliyor.
- Çekim isteği artık `payments.user_id` ile kullanıcıya bağlı; sender e-posta yalnızca görüntüleme snapshot'ı.
- Admin “paid” ve “reject/refund” durumları transaction içinde; reddedilen talep silinmiyor, confirm=2 ve iade ledger kaydı tutuluyor.
- Kullanıcı bakiyesi admin tarafından değiştirildiğinde gerekçe zorunlu ve credit/debit ledger + audit log yazılıyor.
- Admin/API kullanıcı silme, bekleyen çekim varken engelleniyor; ödeme ve ledger geçmişi korunuyor.
- Mevcut kullanıcı bakiyeleri unified ledger'a opening-balance snapshot olarak kaydedilir; eski hareketler uydurulmaz. Oyun reward ledger ve ödeme geçmişi idempotent aktarılır. Eski withdrawal kayıtlarında before/after bakiye bilinmediğinden yalnızca `info` geçmişi olarak tutulur.
- **Kalan P0 adımı:** migration kullanıcı tarafından başarıyla içe aktarıldı (106 sorgu). Test hesabıyla yeni çekim/ödül/red/iade akışını smoke test et ve sonucu kaydet.

### P1 — SQL şeması ve form uyumsuzlukları

Şema ve kod uyumsuzlukları branch üzerinde giderildi:
- frontend kolon limitleri form ile eşleşti (name 80, email 254, playStore 2048, about 500).
- users/admin/deleteduser/feedback sender/notification notiuser e-posta alanları 254 ASCII; users.email unique ve admin username/email unique.
- users.mocions, payments.mocions, settings.withMin ve giftPoints sayısal tip; payments.confirm 0/1/2 durumuna normalize ediliyor.
- payments.user_id eklendi; sender e-posta snapshot'ı korunuyor, kullanıcı email değişse de çekim kaydı bağlantısı kaybolmuyor.
- settings/site-settings kayıt satırı yoksa başarı mesajı verilmiyor; Points Convert formatı Android'in mevcut metin protokolüne göre doğrulanıyor.
- Admin profil e-posta limit/duplicate kontrolü ve gerçek işlem sonucu düzeltildi.
- Canlı DB migration import'u kullanıcı tarafından başarıyla tamamlandı; yüklenen son SQL snapshot'ı beklenen kolon/index/ledger yapısını içeriyor. Uygulama smoke testleri ve Android kaynak kodundaki limit/API uyumu `APP.md` içinde kalır.

### P1 — Admin güvenliği ve HTML hataları

- [x] **Feedback tablosu:** `admin/feedback.php` yeniden düzenlendi; geçerli table/thead/tbody, responsive wrapper ve boş durum eklendi.
- [x] **Notifications tablosu:** `admin/notifications.php` yeniden düzenlendi; geçerli table/thead/tbody, responsive wrapper ve boş durum eklendi.
- [x] **Logout CSRF:** `includes/leftbar.php` logout artık CSRF token'lı POST formu; `admin/logout.php` yalnız POST + oturum + CSRF doğrulamasıyla kapatıyor.
- [x] **Login username varsayılanı:** `admin/login.php` kullanıcı adı alanı boş başlıyor.
- [ ] **SQL dump geçmişindeki hassas içerik:** Çalışma ağacındaki dump sanitize edildi; ancak eski commitlerde orijinal hassas içerik kalmış olabilir. Gerçek DB yedeğini repo dışında tut; repo erişimi genişlediyse admin parolasını yenile ve gerekirse erişim token/anahtarlarını döndür. Git geçmişini temizleme (history rewrite) tüm klonlar/Actions etkisi değerlendirilmeden yapılmamalı. Parola/hash/kimlik bilgilerini notlara veya commit mesajına kopyalama.

### P2 — Kod bakımı, arayüz ve dayanıklılık

- [x] **Tek oturum kontrolü:** feedback/notifications/dashboard/settings sayfaları tek `admin_require_login()` kullanacak şekilde sadeleştirildi; site-settings'teki tekrar kontrol kaldırıldı.
- [x] **Ortak appName helper:** `admin_app_name()` `includes/admin-security.php` içine alındı; dashboard/settings/site-settings/profile/users-list/withdrawal-requests/edit-user/deleted-users/feedback/notifications ve sidebar ortak helper kullanıyor; çıktı HTML escape ediliyor ve DB hata durumunda güvenli `Admin` fallback/logging var.
- [x] **Font Awesome yükleri:** kontrol edilen admin sayfalarında çakışan `font-awesome.min.css` ve `fontawesome5-overrides.min.css` kaldırıldı; `fontawesome-all.min.css` tek paket olarak bırakıldı. Görsel ikon testi tarayıcıda ayrıca yapılmalı.
- [x] **Ortak sayfa şablonu / markup:** 12 admin ekranının statik HTML tag dengesi ortak sidebar/topbar ile birlikte kontrol edildi; açık/misnested tag bulunmadı. Admin sayfalarında inline `style` ve `onclick` kaldırıldı; dashboard navigasyonu link oldu, user/withdrawal confirmation ortak event handler üzerinden çalışıyor. Sidebar/topbar, app-name ve CSS/JS cache helper'ları ortaklaştırıldı.
- [x] **Mobil sidebar kodu:** `admin/assets/js/theme.js` tek kontrol sahibi; gerçek overlay butonu, ESC ile kapatma, focus dönüşü ve aria-controls/expanded eklendi. [ ] Gerçek mobil/desktop tarayıcıda görsel ve klavye testi yapılmalı.
- [x] **Responsive tablolar:** genel tablo min-width kaldırıldı; 560px minimum yalnız `.table-responsive table` için uygulanıyor. [ ] Küçük ekranlarda gerçek görünüm kontrolü yapılmalı.
- [x] **Grafik JS dayanıklılığı:** Chart.js yokluğu, eksik dataset ve bozuk JSON/config try/catch ile güvenli ele alınıyor.
- [x] **Dil tutarlılığı:** Admin panel dili İngilizce olarak standardize edildi; site-settings validation mesajları da İngilizceye çevrildi. 12 admin ekranında Türkçe karakterli UI metni kalmadığı kontrol edildi. [ ] Gerçek tarayıcıda görsel/terminoloji son kontrolü yapılmalı.
- [x] **Hata yönetimi:** denetlenen admin sayfalarından `E_NOTICE` bastırma kaldırıldı; `includes/error-logger.php` display_errors kapatıp log_errors açıyor ve exception/fatal logluyor. [ ] Hostingte log dosyası yazma izni kontrollü hata ile doğrulanmalı; `777` verme.
- [x] **Cache-busting:** `includes/leftbar.php` admin-responsive.css ve theme.js için `filemtime()` query parametresi kullanıyor; manuel sürüm artırma gereği kaldırıldı.

## 4. SQL dump incelemesi — 2026-11-28

- [x] Temiz kurulum SQL'i güncellendi; gerçek admin/user/activity INSERT verileri yok, güvenli başlangıç frontend/settings seed satırları korunuyor.
- [x] E-posta, site ayarı, puan/çekim veri tipleri ve unique indeksler temiz şemaya işlendi.
- [x] Payment durumları ve user_id, account_ledger/admin_audit_log şeması eklendi.
- [x] Tek tam migration hazırlandı: `DATABASE/migrate-db-safety-complete.sql`.
- [x] Canlı DB migration kullanıcı tarafından başarıyla import edildi (106 sorgu). Son yüklenen SQL snapshot'ı beklenen yeni şema ve indexleri içeriyor. [ ] Canlı uygulama akışları test edilmeli.
- [ ] Eski hassas SQL blob'u Git geçmişinde kalmış olabilir; history cleanup/credential rotation ayrı güvenlik işi.

## 5. Proje sahibinin admin test kayıtları

### Başarılı olduğu bildirilen kontroller
- [x] Admin giriş/çıkış ve ayarlar kontrol edildi; temiz DB sonrası admin satırı restore edilerek girişin çalıştığı kullanıcı tarafından doğrulandı.
- [x] Geçerli uygulama ayarlarını kaydetme başarılı.
- [x] Geçersiz minimum çekim değeri ve boş alan kontrolleri başarılı.
- [x] Para çekme talepleri listesi açılıyor.
- [x] Kullanıcı listesi açılıyor.
- [x] Admin profil/parola işlemleri başarılı.
- [x] `logs/error.log` kontrol edildi; o kontrolde yeni hata görülmedi.

### Henüz doğrulanmamış
- [ ] Para çekme onay/red/iade akışı; aktif kullanıcı/uygulama olmadığı için gerçek işlem test edilmedi.
- [ ] Bildirim/feedback akışlarının tümü; aktif kullanıcı olmadığı için uçtan uca test edilmedi.
- [ ] Log dosyasına yazma izni kontrollü hata ile doğrulanmadı; `777` izni verme.
- [ ] Hosting kaynaklı 502/504 için hosting error logları kontrol edilmeli.
- [ ] Eski ödül endpoint'lerinin canlıda 410 döndürmesi ve yeni reward tablolarının canlı DB'de bulunması runtime olarak doğrulanmadı.

## 6. Son doğrulama sırası

- [x] Kullanıcı son DB export'unu paylaştı; gerçek yedek yine repo dışında saklanmalı (yedek konumu doğrulanmadı).
- [x] `DATABASE/migrate-db-safety-complete.sql` kullanıcı tarafından çalıştırıldı; phpMyAdmin 106 sorgu başarılı bildirdi.
- [x] Son yüklenen veritabanı export'u SHOW sonrası şema snapshot'ı olarak incelendi; users.email/admin identity unique indexleri, numeric alanlar, payments.user_id indexi ve ledger/audit tabloları mevcut. Canlı uygulama akış testleri ayrıca bekliyor.
- [ ] Test hesabıyla kayıt/login, admin profile/settings, çekim talebi, paid, reject/refund, admin balance adjustment ve hesap silme engelini smoke test et.
- [x] PR #3 PHP 7.4 lint ve Node JavaScript syntax check başarılı. [ ] Follow-up branch için CI ve FTP deploy sonucunu ayrıca doğrula.
- [ ] Android reward entegrasyonunu yalnız kullanıcı app aşamasına geçtiğinde `APP.md` sırasıyla yap.


## Live DB schema check and migration result (2026-11-28)

- The earlier phpMyAdmin screenshots were taken before the migration and showed old widths/indexes: users.email VARCHAR(50) with a non-unique email index; frontend name/email/playStore/about limits 50/100/100/100; deleteduser/notification email limits 50; payments.sender VARCHAR(50) and old sender/confirm index.
- The owner subsequently imported `DATABASE/migrate-db-safety-complete.sql`. phpMyAdmin reported: **import completed successfully, 106 queries executed**.
- The owner then supplied the latest database export. Its schema shows the updated 254-character ASCII email fields, unique users email index, unique admin identity indexes, expanded frontend fields, numeric balances/payment amount, payments.user_id with user/status index, and account_ledger/admin_audit_log tables. This export is preserved as the sanitized `DATABASE/latest-schema-2026-11-28.sql`.
- Migration execution and schema snapshot are now recorded as completed. The next verification is application-level smoke testing of reward, withdrawal, paid/reject/refund, admin adjustment, and account deletion behavior. No live application flow has been claimed as tested.
- The exported admin row contained a password hash; it was omitted from the repository snapshot. The live admin account remains managed separately; do not expose the original raw export or hash.

## 7. NOTES audit and implementation — 2026-11-28

Changes were prepared on `maintenance/notes-audit-fixes` (at the time of this entry), then merged via PR #3 and deployed successfully by FTP workflow #181:
- Feedback and notifications pages rebuilt with valid responsive table structure, headings, safe escaped content, pagination, and explicit empty states.
- Logout changed from GET link to POST + CSRF; logout endpoint rejects other methods and unauthenticated requests.
- Admin login username no longer prefilled.
- Shared `admin_app_name()` helper added; duplicate per-page app-name database queries removed from checked admin pages and sidebar.
- Redundant auth wrappers and notice suppression removed from checked admin pages.
- Checked pages now load a single Font Awesome stylesheet.
- Sidebar uses a real overlay button, Escape close, focus return and ARIA state; manual browser test remains.
- Responsive table minimum width scoped to `.table-responsive`.
- Chart initialization now safely handles missing Chart.js and invalid JSON/config.
- CSS/JS cache-busting uses `filemtime()`.
- CI workflow includes Node syntax checks for the admin JavaScript.
- Latest user SQL export was added as sanitized `DATABASE/latest-schema-2026-11-28.sql`; admin hash row and server/database names were removed.
- Remaining work: verify CI, manually test admin flows and responsive sidebar, finish whole-panel language consistency, and keep secrets/history cleanup as a separate controlled task.


## 8. Follow-up NOTES audit — 2026-11-28

Prepared on `maintenance/notes-followup`, merged via PR #4, and deployed successfully by FTP workflow #182:
- Dashboard navigation buttons converted to normal links; inline styles removed and duplicate class attribute corrected.
- User-list and withdrawal confirmation moved from inline `onsubmit` to the shared `data-confirm` handler.
- Admin login inline styles moved to CSS; login CSS also uses `filemtime()` cache busting.
- Site-settings validation/success/error messages standardized to English.
- Shared sidebar close behavior consolidated in `admin/assets/js/theme.js`; the duplicate body-click handler was removed from `includes/leftbar.php`.
- The 12 admin pages were checked together with the shared leftbar: static HTML tags are balanced, and no inline `style` or `onclick` attributes remain. The admin pages were checked for Turkish-character UI strings; none remain.
- Remaining manual/environment items: finance/reward smoke tests using the owner's test account, hosting error-log inspection, log write-permission test, browser visual/keyboard test, and careful decision on Git history cleanup/credential rotation. These cannot be safely asserted from repository/CI alone.


## 9. Latest deployment record — 2026-11-28

- PR #4 (`maintenance/notes-followup`) merged into `main`.
- PHP 7.4 lint and Node syntax check passed in non-deploy CI.
- FTP deployment workflow #182 completed successfully; the updated admin/backend files are deployed.
- SQL files under `DATABASE/` are excluded from FTP by the deploy workflow. The sanitized latest schema snapshot is repository documentation/backup material, not a live migration.
- Live authenticated financial/reward flows were not browser-tested in this session. Owner/test-account smoke tests remain the final runtime gate.
