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

## 0. Veritabanı düzeltmeleri — branch durumu

- Branch: `maintenance/db-safety-step1-2` (main'e merge/deploy edilmedi).
- `DATABASE/if0_43508747_V.sql` temiz kurulum şeması güncellendi: e-posta alanları 254 ASCII karakter, users/admin e-posta ve admin kullanıcı adı unique, puan/çekim alanları sayısal, payment durumları 0=pending / 1=paid / 2=rejected, payment satırlarında user_id ve kullanıcı/durum indexi.
- `account_ledger` bakiye hareket defteri ve `admin_audit_log` admin işlem kaydı eklendi. Ödül, çekim, iade ve admin bakiye değişiklikleri yeni kodda transaction ve idempotency kaydıyla tutuluyor.
- Tek seferlik tam geçiş dosyası: `DATABASE/migrate-db-safety-complete.sql`. Eski `migrate-schema-alignment.sql` kaldırıldı; iki farklı migration dosyasının karıştırılması önlendi.
- Migration canlı DB'de çalıştırılmadı. Hosting'e buradan bağlanıp yedek alamıyorum; uygulamadan önce tam DB export'u repo dışında al ve migration sonrası SHOW çıktılarıyla sonucu doğrula.
- Eski SQL dosyasının Git geçmişindeki hassas blob'u ayrıca ele alınmalı; temiz çalışma ağacı geçmişi otomatik temizlemez.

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
- **Açık kalan tek P0 adımı:** canlı DB yedeği sonrası migration'ı uygulamak ve test hesabıyla yeni çekim/ödül/red akışını doğrulamak.

### P1 — SQL şeması ve form uyumsuzlukları

Şema ve kod uyumsuzlukları branch üzerinde giderildi:
- frontend kolon limitleri form ile eşleşti (name 80, email 254, playStore 2048, about 500).
- users/admin/deleteduser/feedback sender/notification notiuser e-posta alanları 254 ASCII; users.email unique ve admin username/email unique.
- users.mocions, payments.mocions, settings.withMin ve giftPoints sayısal tip; payments.confirm 0/1/2 durumuna normalize ediliyor.
- payments.user_id eklendi; sender e-posta snapshot'ı korunuyor, kullanıcı email değişse de çekim kaydı bağlantısı kaybolmuyor.
- settings/site-settings kayıt satırı yoksa başarı mesajı verilmiyor; Points Convert formatı Android'in mevcut metin protokolüne göre doğrulanıyor.
- Admin profil e-posta limit/duplicate kontrolü ve gerçek işlem sonucu düzeltildi.
- Canlı DB migration/post-flight doğrulaması yapılmadı. Android kaynak kodundaki limit/API uyumu `APP.md` içinde kalır.

### P1 — Admin güvenliği ve HTML hataları

- [ ] **Feedback tablosu:** `admin/feedback.php` içinde sonuçlar `<tr><td>` olarak üretiliyor; bunlardan önce uygun `<table>`, `<thead>`, `<tbody>` açılışları görünmüyor, fakat kapanış etiketleri var. Geçerli tablo ve boş durum markup'ı oluştur.
- [ ] **Notifications tablosu:** `admin/notifications.php` için eksik/uygunsuz tablo açılışlarını düzelt; HTML etiketlerini eşleştir.
- [ ] **Logout CSRF:** `includes/leftbar.php` logout bağlantısı GET ile `admin/logout.php` çağırıyor. `admin/logout.php` POST/CSRF doğrulaması yapmadan oturumu kapatıyor. CSRF token'lı POST formu yap ve yalnızca POST kabul et.
- [ ] **Login username varsayılanı:** `admin/login.php` username alanı varsayılan `admin` ile dolduruluyor. Boş varsayılanı tercih et.
- [ ] **SQL dump geçmişindeki hassas içerik:** Çalışma ağacındaki dump sanitize edildi; ancak eski commitlerde orijinal hassas içerik kalmış olabilir. Gerçek DB yedeğini repo dışında tut; repo erişimi genişlediyse admin parolasını yenile ve gerekirse erişim token/anahtarlarını döndür. Git geçmişini temizleme (history rewrite) tüm klonlar/Actions etkisi değerlendirilmeden yapılmamalı. Parola/hash/kimlik bilgilerini notlara veya commit mesajına kopyalama.

### P2 — Kod bakımı, arayüz ve dayanıklılık

- [ ] **Tek oturum kontrolü:** `feedback.php`, `notifications.php`, `dashboard.php`, `settings.php` zaten `admin_require_login()` çağırıyor; ardından eski session kontrolü/redirect wrapper'ı da bulunuyor. Tek kontrol kullan, redirect sonrası `exit`.
- [ ] **Ortak appName helper:** Birçok admin sayfasında `appName()` aynı/benzer şekilde tekrar tanımlanıyor. Tek ortak helper'a taşı; HTML kaçış ve hata durumunu standartlaştır.
- [ ] **Font Awesome yükleri:** Eski admin sayfalarında `fontawesome-all.min.css`, `font-awesome.min.css`, `fontawesome5-overrides.min.css` birlikte yükleniyor. Tek uyumlu paket seç ve ikonları test et.
- [ ] **Ortak sayfa şablonu:** Eski admin sayfalarındaki iç içe HTML kapanışları, inline CSS ve inline `onclick` kullanımlarını sadeleştir; ortak layout ve erişilebilir form/button yapısı kullan.
- [ ] **Mobil sidebar doğrulaması:** `includes/leftbar.php` inline davranış ve `admin/assets/js/theme.js` toggle kodu birlikte çalışıyor. Overlay dışına tıklama/ESC ile kapatma ve klavye erişimini gerçek mobil/desktop tarayıcıda test et; gerekiyorsa tek modülde birleştir.
- [ ] **Responsive tablolar:** `admin/assets/css/admin-responsive.css` genel `table{min-width:560px}` kuralı kullanıyor. `.table-responsive` içinde yatay kaydırma beklenen olabilir; gerçek küçük ekranda kırpılma/taşma kontrolü yap ve yalnız sorunlu sayfalarda selectorları daralt.
- [ ] **Grafik JS dayanıklılığı:** `admin/assets/js/bs-init.js` doğrudan `Chart` ve `JSON.parse` çağırıyor. Chart.js yokluğu, bozuk JSON veya eksik canvas durumlarını güvenli ele al.
- [ ] **Dil tutarlılığı:** Admin sayfalarında Türkçe/İngilizce karışık metinler var; tek dil ve tutarlı terminolojiye getir.
- [ ] **Hata yönetimi:** Bazı sayfalar `error_reporting(E_ALL & ~E_NOTICE)` ile notice'ları bastırıyor. Üretimde hassas hata gösterme; güvenli loglama kullan. Test ortamında uyarıları görünür tut.
- [ ] **Cache-busting:** `includes/leftbar.php` içinde `admin-responsive.css?v=2` sabit sürümü kullanılıyor. CSS/JS güncellemesinde cache invalidation yöntemini sistematik hale getir.

## 4. SQL dump incelemesi — 2026-11-28

- [x] Temiz kurulum SQL'i güncellendi; gerçek admin/user/activity INSERT verileri yok, güvenli başlangıç frontend/settings seed satırları korunuyor.
- [x] E-posta, site ayarı, puan/çekim veri tipleri ve unique indeksler temiz şemaya işlendi.
- [x] Payment durumları ve user_id, account_ledger/admin_audit_log şeması eklendi.
- [x] Tek tam migration hazırlandı: `DATABASE/migrate-db-safety-complete.sql`.
- [ ] Canlı DB'de yedek + migration + post-flight doğrulaması yapılmalı. Ekran görüntüsündeki eski canlı şema, migration sonrası doğrulama yerine geçmez.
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

- [ ] Canlı DB'nin tam export'unu repo dışında sakla.
- [ ] Tek migration dosyasını `DATABASE/migrate-db-safety-complete.sql` çalıştır; numeric/duplicate uyarısı varsa ilgili dönüşüm tamamlanmamış sayılır, hatalı veriyi otomatik silme.
- [ ] Migration sonrası SHOW COLUMNS/SHOW INDEX sonuçlarında users.email ve admin identity unique, numeric balance/withdrawal kolonları, payments.user_id indexi ve ledger/audit tablolarını doğrula.
- [ ] Test hesabıyla kayıt/login, admin profile/settings, çekim talebi, paid, reject/refund, admin balance adjustment ve hesap silme engelini smoke test et.
- [ ] PHP lint çalıştır; GitHub Actions sonucu ve canlı smoke testini ayrı raporla.
- [ ] Android reward entegrasyonunu yalnız kullanıcı app aşamasına geçtiğinde `APP.md` sırasıyla yap.


## Live DB schema check from phpMyAdmin screenshots (2026-11-28)
- User confirmed the site/app are inactive and only owner/test account exists; no real user data assumed.
- Screenshot shows duplicate normalized-email preflight returned zero rows.
- Live `users` schema shown as email `VARCHAR(50)` and indexes PRIMARY + non-unique `idx_users_email`; no unique email index yet in the shown preflight.
- Live `frontend` columns shown match the dump baseline: name 50, email 100, playStore 100, about 100.
- Live `deleteduser.email` and `notification.notiuser/notireciver` screenshot baseline is VARCHAR(50); the migration widens non-indexed email fields and keeps indexed `notireciver` at 50 for old-server index safety.
- Live feedback table uses `receiver`; clean schema and current PHP code now also use `receiver`. The old original dump/code typo was `reciver`; migration does not rename the live column.
- Live `payments.sender` screenshot baseline is VARCHAR(50) with a sender/confirm index. The new migration drops that email-based index, widens sender to 254 ASCII characters and adds an indexed `payments.user_id`/status link; not yet applied live.
- Screenshots show successful SQL result panels, but do not conclusively show the post-flight column values after ALTER. Do not claim migration applied unless post-flight output confirms it.
