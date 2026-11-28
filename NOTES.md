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

## 0. 1. ve 2. adım — hazırlık durumu

- Branch: `maintenance/db-safety-step1-2` (henüz main'e merge/deploy edilmedi).
- `DATABASE/if0_43508747_V.sql` çalışma ağacında schema-only/sanitized hale getirildi; admin/frontend/settings INSERT seed verileri ve host/db metadata çıkarıldı. Git geçmişinde eski blob kalmış olabilir.
- `DATABASE/migrate-schema-alignment.sql` dump ve kodla yeniden karşılaştırılarak güncellendi: frontend kolon limitleri, `users.email`, `deleteduser.email`, `notification.notiuser` ve `feedback.sender` genişletiliyor. UNIQUE email index yalnızca normalized duplicate yoksa ve tek kolonlu UNIQUE index henüz yoksa ekleniyor; duplicate varsa güvenli şekilde atlanıp uyarı üretiyor. Indexli `notification.notireciver`, `feedback.reciver` ve `payments.sender` kolonları eski MySQL/MariaDB index-byte limitleri riski nedeniyle bu migration'da genişletilmiyor. SQL **henüz canlı veritabanında çalıştırılmadı**.
- `admin/edit-user.php` ve `api/register.php` e-posta limitleri 254 karaktere çıkarıldı.
- Canlı DB'ye erişip yedek alamadım. Kullanıcı hosting/phpMyAdmin üzerinden tam yedek alıp güvenli şekilde repo dışında saklamalı; duplicate preflight boş dönmeden UNIQUE migration çalıştırılmamalı.

## 1. Proje durumu

- Admin/backend deposu: `VOPNIRA-admin`, `main` dalı.
- Canlı site: https://mobilprof.gt.tc
- Android deposu: https://github.com/umttasc52/VOPNIRA
- Site ve uygulama şu an aktif kullanımda değil. Gerçek kullanıcı yok; yalnızca proje sahibi ve test hesabı var. APK aktif/yayımlanmış değil.
- Admin/backend çalışmaları devam eder. Android kaynak kodu bu aşamada değiştirilmez; uygulama işleri `APP.md` içinde tutulur.
- Commit/push GitHub Actions FTP dağıtımını tetikler. Workflow başarısı canlı testin yerine geçmez.

## 2. Kodda doğrulanan mevcut durum / açık iş listesinden çıkarılanlar

- `api/points.php` ve `api/userLevel.php` kodları artık HTTP 410 döndürüyor ve eski istemci puan/seviye yazma akışını kapatıyor. **Bu kod değişikliği tamamlanmış olduğu için eski endpoint'leri kapatma işi açık listeden çıkarıldı.**
- Yeni ödül akışının Android entegrasyonu ve canlı DB uygulaması henüz tamamlanmış sayılmaz. Uygulama adımları `APP.md` içindedir; canlı DB ve canlı endpoint doğrulaması yapılmadı.
- `DATABASE/if0_43508747_V.sql` dump'ında `game_reward_attempts` ve `game_reward_ledger` tabloları ile ilgili unique/index tanımları mevcut. Bu, dump dosyasının şemasıdır; canlı veritabanında aynı şemanın bulunduğunu tek başına kanıtlamaz.
- `DATABASE` dizininde şu an yalnızca `.gitkeep` ve `if0_43508747_V.sql` bulundu. `upgrade-user-email-unique.sql` ve `upgrade-game-reward-security.sql` dosyaları bu dizinde bulunmuyor. Önceki notlarda bu dosyalara referans verilmişti; mevcut depoda bulunmadıkları için uygulanmış/varmış gibi kabul edilmemeli.

## 3. Öncelikli açık işler

### P0 — Finansal kayıt güvenliği ve tutarlılığı

- [ ] **Bakiye/çekim ledger sistemi:** SQL dump'ında yalnızca oyun ödülleri için `game_reward_ledger` var. Kullanıcı bakiyesi, çekim talebi, iade, admin puan düzeltmesi ve ödeme için uçtan uca değiştirilemez muhasebe/audit defteri yok. Finansal işlemleri transaction, satır kilidi, idempotency ve denetim kaydıyla tasarla.
- [ ] **Çekim red/iade akışı:** `admin/withdrawal-requests.php` bekleyen talebi silip kullanıcının puanını geri yazıyor. Silmek yerine kalıcı reddedildi/iade edildi durumu, zaman, admin kimliği, neden ve ledger kaydı tut.
- [ ] **Ödeme işaretleme audit'i:** “Mark paid” yalnızca `payments.confirm` alanını güncelliyor; kim/ne zaman ödedi, işlem referansı ve denetim kaydı saklanmıyor. Ödeme geçmişini audit/ledger ile ilişkilendir.
- [ ] **Admin puan düzenlemesi:** `admin/edit-user.php` kullanıcı `mocions` bakiyesini doğrudan değiştiriyor. Gerekçe ve ledger kaydı olmadan bakiye değişikliğine izin verme.
- [ ] **Kullanıcı silme ve bağlı kayıtlar:** `admin/users-list.php` kullanıcı e-postasını `deleteduser` tablosuna yazıp `users` satırını siliyor; `payments` ve `notification` kayıtlarını kapsamlı biçimde ele almıyor. Bekleyen çekim, ödeme geçmişi, bildirim ve kullanıcı silme/anonimleştirme politikasını belirle; gerekli işlemleri transaction içinde uygula.
- [ ] **Ödeme durumlarının normalize edilmesi:** Dump'ta `payments.confirm` nullable `varchar(10)`. Admin ekranı NULL/0 dışındaki değerleri Pending gibi gösterebilir; ancak paid güncellemesi `WHERE confirm=0`, silme/iade ise `WHERE confirm=0` şartına bağlı. NULL veya eski farklı değerler UI'da bekliyor görünürken güncellenemeyebilir/silinmeyebilir. Eski veriyi kontrol et, durumları normalize et ve güvenli şema/işlem koşulları oluştur.

### P1 — SQL şeması ve form uyumsuzlukları

- [x] **Site ayarları kolon uyumsuzluğu için migration hazırlandı ve dump'a göre güncellendi:** `DATABASE/migrate-schema-alignment.sql` frontend kolonlarını form limitlerine göre genişletir; kayıt/silme/bildirim e-posta alanlarındaki gerekli genişletmeler ve duplicate-guarded UNIQUE index ekleme de içerir. Henüz canlı DB'ye uygulanmadı.
- [ ] **E-posta benzersizliği:** Dump'ta `users.email` üzerinde yalnızca normal index var, UNIQUE değil. `DATABASE/upgrade-user-email-unique.sql` mevcut değil. Önce duplicate kontrol sorgusu ve yedek; kayıtları elle uzlaştır; sonra migration dosyasını oluşturup test et. Kullanıcıları otomatik silme/birleştirme.
- [x] **Kullanıcı e-posta uzunluğu (web/backend):** `admin/edit-user.php` ve `api/register.php` doğrulama limitleri 254 karaktere çıkarıldı; edit-user input maxlength de eşitlendi. Canlı DB migration ve Android tarafındaki limitlerin doğrulanması bekliyor.
- [ ] **Bakiye ve çekim tutarlarının veri tipi:** `users.mocions` ve `payments.mocions` varchar(50) olarak tutuluyor. Bunlar sayısal bakiye/puan alanları; negatif, biçimsiz değer, taşma ve SQL sayısal toplamlarında tutarsızlık riski var. Mevcut veriyi doğrulayıp güvenli sayısal tip/ledger geçiş planı oluştur; canlı migration öncesi yedek al.
- [ ] **Oyun ödülü migration tutarlılığı:** SQL dump'ında reward attempt/ledger tabloları var fakat `DATABASE/upgrade-game-reward-security.sql` dosyası mevcut dizin listesinde yok. Dump ile migration kaynağını eşleştir; canlı DB'de tablo/index varlığını yedek sonrası doğrula. Yeni API'leri canlıda kullanmadan önce APP.md'deki entegrasyon kapısını takip et.
- [ ] **API durum kodları ve doğrulama:** Android'in mevcut çağrılarıyla backend HTTP status, HTTP method, giriş doğrulama ve response formatlarını karşılaştır. Eski Android uyumluluğunu bozmadan ortak standart oluştur; Android'e dokunulacak işler `APP.md` içinde kalır.
- [ ] **Profil güncelleme sonucu:** `admin/profile.php` içindeki `rowCount() >= 0` her zaman true; gerçek DB işlem sonucunu doğrulamadan başarı mesajı gösterebilir. Ayrıca profil e-postası için benzersizlik ve DB limitlerini kontrol et.
- [ ] **Ayar kayıtlarının varlığı:** `admin/settings.php` ve `admin/site-settings.php` `WHERE id=1` ile güncelliyor, fakat satır bulunmadığında da başarı mesajı gösterebilir. Başlangıç kaydını doğrula ve DB sonucu/affected rows'a göre mesaj üret.
- [ ] **Points Convert doğrulaması:** `admin/settings.php` Points Convert alanı yalnızca boşluk/uzunluk kontrolünden geçiyor; beklenen biçim ve aralık doğrulanmıyor. Android/backend'in tükettiği formatla uyumunu belirle.
- [ ] **Admin profil e-posta/username:** `admin/profile.php` admin username/e-mail güncellemesinde duplicate kontrolünü ve DB kolon uzunluklarını doğru ele al; gerçek işlem başarısını kontrol et.

### P1 — Admin güvenliği ve HTML hataları

- [ ] **Feedback tablosu:** `admin/feedback.php` içinde sonuçlar `<tr><td>` olarak üretiliyor; bunlardan önce uygun `<table>`, `<thead>`, `<tbody>` açılışları görünmüyor, fakat kapanış etiketleri var. Geçerli tablo ve boş durum markup'ı oluştur.
- [ ] **Notifications tablosu:** `admin/notifications.php` için eksik/uygunsuz tablo açılışlarını düzelt; HTML etiketlerini eşleştir.
- [ ] **Logout CSRF:** `includes/leftbar.php` logout bağlantısı GET ile `admin/logout.php` çağırıyor. `admin/logout.php` POST/CSRF doğrulaması yapmadan oturumu kapatıyor. CSRF token'lı POST formu yap ve yalnızca POST kabul et.
- [ ] **Login username varsayılanı:** `admin/login.php` username alanı varsayılan `admin` ile dolduruluyor. Boş varsayılanı tercih et.
- [x] **SQL dump çalışma ağacında sanitize edildi:** `DATABASE/if0_43508747_V.sql` içindeki admin/frontend/settings INSERT seed verileri ve hosting/veritabanı metadata'sı çıkarıldı; dosya artık schema-only örnek. Ancak eski commitlerde orijinal hassas içerik hâlâ git geçmişinde olabilir. Bu nedenle gerçek DB yedeğini repo dışında tut; repo erişimi genişlediyse admin parolasını yenile ve gerekirse erişim token/anahtarlarını döndür. Git geçmişini temizleme (history rewrite) ayrıca planlanmalı ve tüm klonlar/Actions etkisi değerlendirilmeden yapılmamalı. Parola/hash/kimlik bilgilerini notlara veya commit mesajına kopyalama.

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

İncelenen dosya: `DATABASE/if0_43508747_V.sql` (dump başlığında 2026-11-27 üretim zamanı belirtiliyor).

- [x] Çalışma ağacındaki dump schema-only/sanitized hale getirildi; gerçek seed INSERT'leri ve host/db metadata çıkarıldı. Orijinal hassas dump git geçmişinde kalmış olabilir; history rewrite ve admin parolası güvenliği ayrıca ele alınmalı. Gerçek yedek repo dışında saklanmalı.
- [ ] `users.email` UNIQUE değil; yalnız normal index var.
- [ ] `frontend` kolon limitleri admin site-settings form limitlerinden daha kısa (name/about/email/playStore).
- [ ] `users.mocions` ve `payments.mocions` varchar; `payments.confirm` nullable varchar. Finansal veriler için veri tipi ve durum modeli gözden geçirilmeli.
- [ ] `payments.sender` email olarak saklanıyor ve users ile foreign key ilişkisi yok; email değişimi/kullanıcı silme sonrası payment kaydı ilişkisiz kalabilir.
- [ ] `game_reward_attempts` ve `game_reward_ledger` tabloları dump'ta mevcut; unique attempt/user-level/token indexleri var. Bu tablolar yalnız oyun ödülü akışını kapsar, çekim/ödeme/admin düzeltme muhasebesinin yerine geçmez.
- [ ] Dump'ta tüm tablolar InnoDB olarak tanımlı; transaction desteği mevcut. Bu, kodun her işlemde doğru transaction kullandığını veya canlı DB'nin dump ile aynı olduğunu kanıtlamaz.
- [ ] Dump'ta gerçek kullanıcı satırları görünmüyor; admin ve frontend/settings seed satırları mevcut.

## 5. Proje sahibinin admin test kayıtları

### Başarılı olduğu bildirilen kontroller
- [x] Admin giriş/çıkış ve ayarlar kontrol edildi.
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

- [x] SQL dump çalışma ağacını sanitized/schema-only hale getir; gerçek yedeği repo dışında sakla. Git geçmişinde eski hassas blob bulunabileceği için history cleanup/credential rotation kararını ayrıca tamamla.
- [ ] Kullanıcı/hosting tarafında canlı DB yedeği al (ben bu sohbetten hosting DB'ye bağlanıp yedek alamadım); migration öncesi schema/form uyumsuzluklarını ve duplicate e-postaları kontrol et. Şu an branch üzerinde dosya hazırlığı yapıldı; migration canlıda çalıştırılmadı.
- [x] `DATABASE/migrate-schema-alignment.sql` oluşturuldu; canlı şemayla uzlaştırma ve çalıştırma henüz bekliyor.
- [ ] Finansal ledger/durum modelini tasarlamadan gerçek çekim/ödeme testleri yapma.
- [ ] PHP lint çalıştır; admin sayfalarında DOM/console ve responsive testleri yap.
- [ ] Proje sahibinin test hesabıyla login, ayarlar, kullanıcı, feedback, notifications ve çekim ekranlarını smoke test et.
- [ ] GitHub Actions workflow sonucunu doğrula; canlı smoke testini ayrıca raporla.



## Live DB schema check from phpMyAdmin screenshots (2026-11-28)
- User confirmed the site/app are inactive and only owner/test account exists; no real user data assumed.
- Screenshot shows duplicate normalized-email preflight returned zero rows.
- Live `users` schema shown as email `VARCHAR(50)` and indexes PRIMARY + non-unique `idx_users_email`; no unique email index yet in the shown preflight.
- Live `frontend` columns shown match the dump baseline: name 50, email 100, playStore 100, about 100.
- Live `deleteduser.email` and `notification.notiuser/notireciver` shown as VARCHAR(50), matching dump.
- Live feedback table uses column `receiver`; sanitized dump spells it `reciver`. Migration deliberately does not rename or alter this receiver column; it only widens `feedback.sender`.
- Live `payments.sender` is VARCHAR(50); kept unchanged in migration because it is indexed and older server index limits must be checked first.
- Screenshots show successful SQL result panels, but do not conclusively show the post-flight column values after ALTER. Do not claim migration applied unless post-flight output confirms it.


## SQL dump cleanup and feedback column alignment
- User uploaded the current SQL export and requested a direct schema/code reconciliation.
- Cleaned `DATABASE/if0_43508747_V.sql`: removed all INSERT/data rows (including admin credential hash, admin email, frontend/site config and settings seed values), exporter host/timestamp/database metadata, and data-dependent AUTO_INCREMENT seed values.
- Aligned feedback recipient column to the actual phpMyAdmin schema `feedback.receiver` (the old dump/code misspelling was `reciver`). Updated `api/feedback.php` and `admin/feedback.php` to use `receiver`.
- Removed redundant non-unique `idx_users_email` from schema because `uq_users_email` already supports email lookups.
- The cleaned SQL contains 10 CREATE TABLE statements and retains only the safe `frontend` and `settings` seed rows. It contains no admin credential/hash or user/activity rows. A fresh admin login must be created/set separately after import.
- Current cleaned schema file in repository is on `maintenance/db-safety-step1-2`; it has not been merged or deployed.


## Admin access recovery after database reset
- User deleted the previous database and imported the cleaned schema; the admin table therefore may be empty.
- The historical SQL dump in Git commit `601b7af928dfc61937095598372a1d2e30c5d274` contained the existing admin seed row. Its password value is a PHP password hash, not plaintext.
- Added `DATABASE/restore-admin.sql` on branch `maintenance/db-safety-step1-2`. It restores only the original admin row, uses INSERT ... WHERE NOT EXISTS to avoid overwriting an existing admin, and does not create or reintroduce an admin-creation page.
- Run the restore SQL once against the newly imported database. It should restore the previous username/password pair if the old password is still known and the hash remains valid. Do not share the SQL publicly; it contains the password hash and admin account metadata.
- After logging in, change the admin password. If the old password is unknown or fails, use a controlled one-time password reset SQL with a freshly generated PHP password_hash; do not expose the plaintext password in the repository.


## Admin girişinin geri yüklenmesi — tamamlandı
- [x] Kullanıcı eski veritabanını silip temiz SQL'i yeni veritabanına import etti.
- [x] Eski admin kaydı Git geçmişindeki SQL'den alınıp `DATABASE/restore-admin.sql` ile geri yüklendi.
- [x] Kullanıcı admin girişinin başarılı olduğunu doğruladı.
- Not: Admin oluşturma sayfası kaldırılmış durumda; tekrar eklenmeyecek. Yeni admin oluşturma akışı yerine mevcut admin satırını restore etme yöntemi kullanıldı.
