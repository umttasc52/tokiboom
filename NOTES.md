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

# VOPNIRA Admin — Açık İşler
Son güncelleme: 2026-11-28

Bu bölümde yalnızca henüz tamamlanmamış işler tutulur. Tamamlanan işler listeden çıkarılır. Yukarıdaki kalıcı talimatlar korunmalıdır.

## Öncelikli — Ödül sistemi ve canlı doğrulama
- [ ] **Canlı ortamda sahibi tarafından doğrulama:** Dağıtım ve veritabanı geçişinden sonra eski `api/points.php` ve `api/userLevel.php` uç noktalarının bakiyeyi/seviyeyi değiştirmeden HTTP 410 döndürdüğünü kontrol et. Yeni API'yi yalnızca veritabanı geçişi uygulandıktan sonra test et. Burada canlı veritabanı/API isteği yapılmadı.

## Diğer backend işleri
- [ ] API yanıt durum kodlarını Android'in mevcut davranışıyla karşılaştırıp ortaklaştır; mevcut metin yanıtlarını ve uygulama uyumluluğunu bozmadan test et.
- [ ] **E-posta benzersizliği:** Veritabanını yedekle, yinelenen e-postalar için ön kontrol yap, varsa kayıtları elle uzlaştır ve ardından `DATABASE/upgrade-user-email-unique.sql` geçişini uygula. Kullanıcı kayıtlarını otomatik silme veya birleştirme.
- [ ] **Para çekme muhasebesi:** Değiştirilemez bakiye/çekim denetim geçmişi ve eşzamanlı işlem koruması ekle. Geçişten önce canlı şemayı/verileri incele ve yedek al.
- [ ] **API doğrulama standardı:** Android'in mevcut yanıt biçimlerini bozmadan HTTP yöntemi, giriş verileri ve durum kodları için tutarlı doğrulama uygula.
- [ ] **Kullanıcı silme ve iade davranışı:** Kullanıcı silindiğinde bekleyen ödemeler ve bildirimler için güvenli saklama/iade politikasını belirle.
- [ ] **Güvenli dosya aktarımı:** Hosting'in FTPS/SFTP destekleyip desteklemediğini doğrula. FTP 21. port şifrelenmemiş aktarım yapar.

## Admin paneli — proje sahibinin test sonucu
- [x] Admin giriş/çıkış ve ayarlar: tüm kontroller başarılı.
- [x] Uygulama ayarları: geçerli değerleri kaydetme başarılı; geçersiz minimum çekim değeri ve boş alan kontrolleri başarılı.
- [x] Para çekme talepleri listesi açılıyor.
- [x] Kullanıcı listesi açılıyor.
- [x] Admin profil/parola işlemleri başarılı.
- [x] `logs/error.log` kontrol edildi; yeni hata kaydı görülmedi.
- [ ] Para çekme onay/red akışı, aktif uygulama ve kullanıcı bulunmadığı için test edilemedi.
- [ ] Bildirim ve geri bildirim akışlarının bazıları aktif uygulama/kullanıcı olmadığı için test edilemedi.
- [ ] Log dosyasına sunucunun yazma izni, yalnızca başlangıç satırından kesinleşmez. İleride kontrollü hata oluştuğunda loga eklenip eklenmediğini doğrula; `777` izni verme. Hosting kaynaklı 502/504 için hosting hata kayıtlarını kontrol et.

## Güvenlik ve dağıtım
- `includes/config.php` Git tarafından izlenmiyor; canlı kimlik bilgilerini veya gizli anahtarları asla commit etme.
- İndeks/muhasebe tablolarını değiştirmeden önce canlı veritabanını yedekle ve geçişleri test ortamında dene.
- FTP workflow'unun başarılı olması canlı davranışın doğrulandığı anlamına gelmez. Workflow sonucunu kontrol et ve canlı kontrolleri ayrıca yap.
- Testler proje sahibi tarafından yapılır; gerçek kullanıcı yok ve APK aktif/yayımlanmış değil.


## Admin paneli ayrıntılı kod incelemesi — 2026-11-28
İncelenen özel admin kodları: admin altındaki PHP sayfaları, admin-responsive/login CSS, admin'in bs-init/theme JS dosyaları, ortak includes/admin-security.php ve includes/leftbar.php. Bootstrap, Chart.js ve Font Awesome gibi üçüncü taraf minified vendor dosyaları satır satır yeniden incelenmedi; yalnızca admin sayfalarındaki kullanım/bağlantıları kontrol edildi. Bu bölüm kod incelemesi bulgularıdır; canlıda ayrıca yeniden test edilmediler. Aşağıdaki maddeler henüz kodda düzeltilmedi.

### Öncelikli düzeltmeler
- [ ] **Geri bildirim ve bildirim sayfalarının HTML tablo yapısı:** `admin/feedback.php` ve `admin/notifications.php` sonuç satırlarını `<tr><td>` ile yazıyor, ancak sayfa kodunda bu satırlardan önce uygun `<table>`, `<thead>` ve `<tbody>` açılış yapısı görünmüyor; buna karşılık `</tbody></table>` kapanışları var. Tarayıcı otomatik HTML düzeltmesiyle tablo yanlış konumda/bozuk görünebilir. Her iki sayfada da tabloyu eksiksiz ve geçerli HTML olarak kur; boş sonuç görünümünü de tablo içinde tut.
- [ ] **Çıkış işlemi GET ile çalışıyor:** `admin/logout.php` oturumu GET isteğinde sonlandırıyor ve CSRF token kontrolü yapmıyor. SameSite=Lax tek başına üst seviye GET navigasyonuyla tetiklenen çıkışı engellemez. Çıkışı CSRF korumalı POST formuna dönüştür ve token doğrula.
- [ ] **Para çekme kaydının silinmesi denetim izini yok ediyor:** `admin/withdrawal-requests.php` bekleyen isteği silip puanı iade ediyor; işlem kaydı ve neden kalmıyor. Silme yerine reddedildi/iade edildi gibi kalıcı durum, işlem zamanı, admin kimliği ve iade kaydıyla muhasebe/audit akışına bağla. Kullanıcı silinmişse email üzerinden kullanıcı bulma/iade adımı da çalışmayabilir; silinmiş kullanıcı + bekleyen ödeme senaryosunu politika ve işlemle ele al.
- [ ] **Ödeme “Mark paid” işlemi audit kaydı üretmiyor:** Ödeme durumu `confirm=1` olarak değişiyor; hangi adminin ne zaman ödediği/işaretlediği tutulmuyor. Ödeme işlem geçmişi ve idempotent denetim ekle; finansal ledger işiyle birlikte ele al.

### Veri tutarlılığı ve form davranışı
- [ ] `admin/edit-user.php` adminin kullanıcı puanını doğrudan `users.mocions` alanında değiştirmesine izin veriyor; değişiklik için gerekçe/ledger kaydı yok. Puan muhasebesi kurulurken bu admin düzenlemesini de aynı değiştirilemez işlem geçmişine bağla.
- [ ] `admin/profile.php` kullanıcı adı/e-posta güncellemesinde `rowCount() >= 0` koşulu her zaman true olduğundan “Profile updated” mesajı gerçek değişiklik başarısını kanıtlamıyor. İşlem sonucu/exception doğru ele alınmalı; e-posta alanı için DB benzersizlik kuralı ve alan uzunluğu şemayla karşılaştırılmalı.
- [ ] `admin/settings.php` ve `admin/site-settings.php` güncelleme sorguları `WHERE id=1` kullanıyor; satır bulunmasa bile uygulama başarı mesajı verebilir. Başlangıçta gerekli singleton satırının bulunduğunu doğrula ve affected rows/DB sonucuna göre mesaj göster.
- [ ] `admin/settings.php` pointsConvert alanı yalnızca boşluk/uzunluk kontrolünden geçiyor; dönüşüm değerinin Android/backend'in beklediği biçim ve aralıkla uyumu doğrulanmalı. `withName/withMethod/note` alanlarının DB sütun uzunlukları da form limitleriyle karşılaştırılmalı.
- [ ] `admin/users-list.php` kullanıcı silme işleminde kullanıcı satırı siliniyor ve yalnızca email `deleteduser` tablosuna ekleniyor; kullanıcının bekleyen ödemeleri/bildirimleri ve ilişkili kayıtları için açık bir bütünlük politikası/transaction kapsamı yok. Silme akışını ilişkili veriler ve bekleyen ödeme/iade politikasıyla birlikte ele al.
- [ ] `admin/withdrawal-requests.php` refund hesabı puanları PHP integer'a çevirerek topluyor ve kayıt siliniyor. Veri aralığı/taşma, negatif veya beklenmeyen DB değerleri ve refund idempotency kontrol edilmeli; finansal işlemler için DB düzeyinde transaction/ledger kullan.
- [ ] `admin/login.php` kullanıcı adı alanı varsayılan olarak `admin` değerini dolduruyor. Kullanılabilirlik için konmuş olsa da admin kullanıcı adını gereksiz yere ifşa eder; varsayılanı boş bırakmayı değerlendir.

### Tekrarlar, HTML/CSS/JS ve bakım
- [ ] `admin/feedback.php`, `admin/notifications.php`, `admin/dashboard.php`, `admin/settings.php` içinde eski oturum kontrolü/redirect mantığı tekrar ediyor; zaten `admin_require_login()` çağrılıyor. Tek merkezli kontrol kullan, erişimden sonra redirect için `exit` ile akışı sonlandır.
- [ ] Sayfalarda `appName()` fonksiyonu farklı dosyalarda tekrar tanımlanıyor ve SQL/HTML çıktı mantığı farklı. Ortak helper'a taşı; tek kaçış/UTF-8 standardı kullan. Aynı isimli fonksiyonlar tek request içinde birden fazla include edilirse redeclare riski doğurabilir.
- [ ] Admin sayfalarının bir kısmı `fontawesome-all.min.css`, `font-awesome.min.css` ve `fontawesome5-overrides.min.css` dosyalarını aynı anda yüklüyor. Birden fazla Font Awesome sürüm/kurallarının çakışma ve gereksiz yük oluşturma riski var; tek uyumlu paket seçip ikonları kontrol et.
- [ ] Eski sayfaların (dashboard/feedback/notifications/settings) HTML'i yeni kısa admin sayfalarına göre çok fazla iç içe kapanış, inline stil ve inline `onclick` içeriyor. Sayfa şablonu/layout ortaklaştır; doğrulanmış markup ve erişilebilir form/button kullanımıyla sadeleştir.
- [ ] `includes/leftbar.php` içinde CSS yenileme ve mobil sidebar davranışı için inline JS var; `admin/assets/js/theme.js` de sidebar toggle davranışını yönetiyor. Mobil overlay'i kapatma kodu yalnızca `e.target === document.body` durumunu dinliyor; pseudo-element overlay tıklamasının body target olacağı garanti değil. Mobilde menüyü dış alana tıklayarak kapatma ve ESC ile kapatma gerçek cihazda test edilip tek JS modülünde düzenlenmeli.
- [ ] `admin/assets/css/admin-responsive.css` genel `table{min-width:560px}` ve `body{overflow-x:hidden}` kuralları tüm admin tablolarına/ekranlarına uygulanıyor. Küçük ekranlarda yatay kaydırma ve içerik kırpılma durumlarını sayfa bazında kontrol et; gereksiz global selectorları kapsamlandır.
- [ ] `admin/assets/js/bs-init.js` her `data-bss-chart` öğesinde `JSON.parse` ve `new Chart` çalıştırıyor; Chart veya geçersiz JSON yoksa hata oluşabilir. Chart.js varlığını, JSON parse hatasını ve boş/eksik canvas durumunu güvenli ele al.
- [ ] Admin sayfalarında dil tutarsızlığı var (login ve bazı form bildirimleri İngilizce, site ayarları Türkçe); arayüz metinlerini tek dile/terminolojiye getir.
- [ ] Bazı admin sayfalarında `error_reporting(E_ALL & ~E_NOTICE)` ile notice'lar bastırılıyor. Üretimde hataları ekrana basmak yerine güvenli loglamayı kullan; geliştirme/test ortamında gerçek uyarıları görünür tut.
- [ ] Admin özel CSS/JS dosyalarının cache-busting sürümü bazı sayfalarda sabit (ör. leftbar'da `admin-responsive.css?v=2`); değişiklik sonrası eski cache görülürse sürümleme/deploy cache davranışını sistematik hale getir.

### İnceleme kapsamı ve doğrulama sınırı
- [ ] Bu kontrol repo kodu üzerinden yapıldı; PHP runtime lint, tarayıcı DOM/console testi, mobil cihazda CSS/JS testi ve gerçek admin aksiyonlarının canlı testi bu inceleme içinde yapılmadı. Düzeltmelerden sonra tüm admin sayfalarını PHP lint + canlı admin smoke test ile ayrı doğrula.
