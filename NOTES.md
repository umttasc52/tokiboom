# KALICI ÇALIŞMA TALİMATLARI — SİLME / ÜZERİNE YAZMA

> **Bu bölüm proje çalışma sözleşmesidir.** Yeni not eklerken bu bölümü aynen koru. Kullanıcı açıkça değiştirmedikçe silme, kısaltma, yeniden yazma veya başka içerikle üzerine yazma. NOTES.md güncellenirken mevcut notlar korunmalı; yeni bilgiler eklenmeli veya ilgili madde dikkatlice güncellenmeli. Tam dosya yeniden oluşturulacaksa bu bölüm mutlaka başta tutulmalıdır.

## Proje ve canlı site
- Canlı web sitesi: https://mobilprof.gt.tc
- Admin/backend kaynak deposu: https://github.com/umttasc52/VOPNIRA-admin
- Android kaynak deposu: https://github.com/umttasc52/VOPNIRA
- Admin/backend çalışmaları ve dağıtım değişiklikleri \`VOPNIRA-admin\` deposunda, \`main\` dalında yapılır.
- Android kaynak kodu ayrı depodadır. Kullanıcı açıkça istemedikçe Android kaynak dosyalarını değiştirme. Android'e yönelik yapılacakları ve uyumluluk notlarını \`APP.md\` dosyasına yaz.
- Admin/backend'de açık kalan işler, hata kayıtları, teknik kararlar ve çalışma kuralları \`NOTES.md\` içinde tutulur.

## Şu anki çalışma şeklimiz
1. Kullanıcı bir işi tarif eder; önce ilgili kodu ve mevcut davranışı incele, sonra en az riskli çözümü uygula.
2. Kullanıcı doğrudan repo düzenleme ve commit yetkisi verdi: admin/backend değişikliklerini \`main\` dalında yapabilirsin.
3. Repo push/commit ile GitHub Actions üzerinden FTP dağıtımı tetiklenir. Her dağıtımın başarıyla tamamlandığını workflow sonucundan doğrula; kuyrukta veya çalışıyor durumdaysa tamamlandı deme.
4. Dağıtım başarılı olsa bile canlı siteyi ve gerçek kullanıcı akışlarını test etmiş gibi davranma. Gerçek test yapılmadıysa açıkça belirt.
5. Android ile backend arasında API sözleşmesi varsa, Android tarafını bozmamak için mevcut yanıt formatını ve endpoint davranışını incele; uyumluluk gerektiren değişiklikleri \`APP.md\` içine not et.
6. Gereksiz dosya, kod, görsel ve bağlantıları temizlerken önce kullanım referanslarını ara. Kullanılan dosyaları veya canlı verileri tahminle silme.
7. Kullanıcı tarafından özellikle belirtilen dosya yolları, isimler ve kısıtlamalar aynen uygulanır. Secret, parola, API anahtarı veya canlı veritabanı bilgisi Git'e eklenmez.
8. Hata oluşursa ayrıntıyı güvenli şekilde \`logs/error.log\` içine kaydet; ziyaretçiye hassas teknik detay gösterme. Sunucu/PHP dışında oluşan 502/504 hataları için hosting error loglarını da kontrol et.
9. Yapılan işin sonunda kısa şekilde ne değiştiğini, hangi commit/dağıtımın oluştuğunu ve test edilip edilmediğini bildir. Başarısız veya doğrulanmamış işleri başarı gibi sunma.
10. Kullanıcı yeni bir çalışma kuralı verdiğinde bu bölüme ekle; mevcut kuralları sessizce kaldırma.
11. Şu an yalnızca proje sahibi admin panelini test ediyor; gerçek kullanıcılar yok ve APK dağıtılmış/aktif durumda değil. Admin/backend düzeltmelerine devam et ve admin sayfalarını proje sahibinin test hesabıyla şimdi kontrol et; admin testleri APK beklemez. Android tarafında yapılması gerekenleri adım adım \`APP.md\` içine kaydet. Kullanıcı uygulama tarafına geçtiğini söyleyince APP.md listesinden sırayla uygula; bu admin aşamasında Android kaynak kodunu değiştirme veya APK yayımlandığını söyleme.

---

# VOPNIRA Admin — Proje Notları

> Bu dosya admin/backend için çalışma durumunu, açık işleri, test kayıtlarını ve kod inceleme bulgularını tutar. Tamamlanan maddeleri açık iş listesinden çıkar; önemli test sonuçlarını aşağıdaki tamamlananlar bölümünde sakla. Kalıcı talimatlar yukarıdaki bölümde korunur.

Son düzenleme: 2026-11-28

## 1. Proje durumu ve kapsam

- Admin/backend deposu: \`VOPNIRA-admin\`, \`main\` dalı.
- Canlı site: https://mobilprof.gt.tc
- Android deposu: https://github.com/umttasc52/VOPNIRA
- Admin/backend üzerinde çalışmaya devam ediliyor.
- Şu anda proje sahibi admin panelini test ediyor; gerçek kullanıcı yok ve APK aktif/yayımlanmış değil.
- Android kaynak koduna bu aşamada dokunulmaz. Android ile ilgili yapılacaklar ve uyumluluk notları \`APP.md\` içinde tutulur.
- Commit/push, GitHub Actions üzerinden FTP dağıtımını tetikler. Workflow başarısı ve canlı site testi birbirinden ayrı doğrulamalardır.

## 2. Öncelik sırasına göre açık işler

### P0 — Güvenlik ve finansal veri bütünlüğü

- [ ] **Bakiye/çekim ledger sistemi:** Değiştirilemez bakiye ve çekim denetim geçmişi oluştur; eşzamanlı işlemlere karşı koruma ekle. Önce canlı şemayı ve veriyi incele, yedek al ve geçişi test et.
- [ ] **Çekim onay/red/iade akışı:** Bekleyen talebi silip puanı geri vermek yerine kalıcı durum (reddedildi/iade edildi), işlem zamanı, admin kimliği ve iade kaydı tut. İade işlemini idempotent yap; aynı iade iki kez uygulanmasın.
- [ ] **Ödeme audit kaydı:** “Mark paid” işlemi için ödemeyi hangi adminin, ne zaman ve hangi kayıt için işaretlediğini sakla. Ledger/audit tasarımıyla birlikte ele al.
- [ ] **Admin bakiye düzenlemesi:** \`admin/edit-user.php\` üzerinden yapılan puan değişikliklerini gerekçe ve ledger kaydıyla ilişkilendir; doğrudan bakiye değişikliğini denetimsiz bırakma.
- [ ] **Kullanıcı silme ve bekleyen ödemeler:** Kullanıcı silindiğinde bekleyen çekimler, bildirimler ve ilişkili kayıtlar için açık saklama/iade politikası belirle. Gerekli işlemleri transaction içinde yürüt.
- [ ] **Canlı ödül API doğrulaması:** Veritabanı geçişinden sonra eski \`api/points.php\` ve \`api/userLevel.php\` uç noktalarının bakiye/seviye değiştirmeden HTTP 410 döndürdüğünü kontrol et. Yeni API'yi yalnızca geçiş uygulandıktan sonra test et. Bu not yazılırken canlı API/veritabanı isteği yapılmadı.

### P1 — Veritabanı ve API uyumluluğu

- [ ] **E-posta benzersizliği:** Veritabanını yedekle; yinelenen e-postaları önceden tespit et; varsa kayıtları elle uzlaştır; ardından \`DATABASE/upgrade-user-email-unique.sql\` geçişini uygula. Kullanıcı kayıtlarını otomatik silme veya birleştirme.
- [ ] **API durum kodları:** HTTP yanıt kodlarını Android'in mevcut davranışıyla karşılaştırıp tutarlı hale getir; uygulama uyumluluğunu bozmadığını test et.
- [ ] **API doğrulama standardı:** HTTP yöntemi, giriş verileri ve durum kodları için tutarlı doğrulama uygula; mevcut Android yanıt biçimlerini koru.
- [ ] **Profil güncelleme sonucu:** \`admin/profile.php\` içindeki \`rowCount() >= 0\` kontrolü her zaman doğru olduğundan başarı mesajını gerçek işlem sonucuna göre üret. E-posta benzersizliği ve alan uzunluklarını şemayla karşılaştır.
- [ ] **Ayar kayıtlarının varlığı:** \`admin/settings.php\` ve \`admin/site-settings.php\` içindeki \`WHERE id=1\` güncellemelerinde kayıt yoksa başarı mesajı gösterilmesini önle; gerekli singleton kaydını ve affected rows/DB sonucunu kontrol et.
- [ ] **Ayar alanı doğrulaması:** \`pointsConvert\` değerinin beklenen biçim/aralıkta olduğunu doğrula. \`withName\`, \`withMethod\`, \`note\` alanlarının form limitlerini DB sütun uzunluklarıyla karşılaştır.
- [ ] **Çekim iadesi güvenliği:** PHP integer dönüşümünde taşma, negatif veya beklenmeyen DB değerleri ve idempotency kontrol et; finansal iade işlemlerini DB transaction/ledger üzerinden yap.
- [ ] **Kullanıcı silme bütünlüğü:** \`admin/users-list.php\` silme işleminin ilişkili kayıtları ve \`deleteduser\` tablosunu nasıl etkilediğini incele; işlem kapsamını ve transaction politikasını belirle.

### P1 — Admin sayfaları ve güvenlik

- [ ] **Geri bildirim tablosu:** \`admin/feedback.php\` içinde eksik/uygunsuz \`<table>\`, \`<thead>\` ve \`<tbody>\` yapısını düzelt; boş sonuç görünümünü de geçerli tablo içinde göster.
- [ ] **Bildirim tablosu:** \`admin/notifications.php\` için tablo HTML yapısını eksiksiz kur; açılış ve kapanış etiketlerini eşleştir.
- [ ] **CSRF korumalı çıkış:** \`admin/logout.php\` oturumu GET ile sonlandırıyor ve CSRF token kontrol etmiyor. Çıkışı CSRF korumalı POST formuna dönüştür; token doğrula.
- [ ] **Admin giriş kullanıcı adı:** \`admin/login.php\` kullanıcı adı alanındaki varsayılan \`admin\` değerini kaldırmayı değerlendir; gereksiz kullanıcı adı ifşasını önle.

### P2 — Kod bakımı, arayüz ve dayanıklılık

- [ ] **Tek oturum kontrolü:** \`feedback.php\`, \`notifications.php\`, \`dashboard.php\`, \`settings.php\` içindeki tekrarlanan login/redirect mantığını \`admin_require_login()\` ile birleştir; erişim reddi/redirect sonrası \`exit\` kullan.
- [ ] **Ortak \`appName()\` helper'ı:** Farklı dosyalardaki tekrarları tek helper'a taşı; SQL/HTML çıktı ve UTF-8 kaçış standardını birleştir. Aynı isimli fonksiyonların yeniden tanımlanma riskini gider.
- [ ] **Font Awesome yükleri:** \`fontawesome-all.min.css\`, \`font-awesome.min.css\` ve \`fontawesome5-overrides.min.css\` aynı anda yükleniyor olabilir. Tek uyumlu paket seç; ikonları kontrol et.
- [ ] **Ortak sayfa şablonu:** Eski sayfalardaki fazla iç içe HTML, inline CSS ve inline \`onclick\` kullanımlarını sadeleştir; doğrulanmış markup ve erişilebilir form/button kullanımı oluştur.
- [ ] **Mobil sidebar:** \`includes/leftbar.php\` inline JS ve \`admin/assets/js/theme.js\` sidebar davranışlarını birlikte yönetiyor. Overlay dışına tıklama ve ESC ile kapatma davranışını tek modülde düzenle ve gerçek cihazda test et.
- [ ] **Responsive tablolar:** \`admin/assets/css/admin-responsive.css\` içindeki genel \`table{min-width:560px}\` ve \`body{overflow-x:hidden}\` kurallarının küçük ekranlarda kaydırma/kırpma oluşturup oluşturmadığını kontrol et; selectorları gerektiğinde sayfa bazında kapsamlandır.
- [ ] **Grafik JS dayanıklılığı:** \`admin/assets/js/bs-init.js\` içinde Chart.js yokluğu, hatalı JSON, boş/eksik canvas durumlarını güvenli ele al.
- [ ] **Dil tutarlılığı:** Admin arayüzündeki İngilizce/Türkçe karışıklığını tek dil ve tutarlı terminolojiye getir.
- [ ] **Hata yönetimi:** Üretimde hataları ekrana basma; güvenli loglama kullan. Geliştirme/test ortamında gerçek uyarıları görünür tut. Bazı sayfalardaki \`error_reporting(E_ALL & ~E_NOTICE)\` ile notice'ların bastırılmasını gözden geçir.
- [ ] **Cache-busting:** CSS/JS sürümleri bazı sayfalarda sabit (ör. \`admin-responsive.css?v=2\`). Değişiklik sonrası eski cache sorunlarını önlemek için sürümleme/dağıtım davranışını düzenle.

## 3. Proje sahibinin yaptığı admin testleri

### Başarılı kontroller
- [x] Admin giriş/çıkış ve ayarlar: kontroller başarılı.
- [x] Uygulama ayarları: geçerli değerleri kaydetme başarılı.
- [x] Geçersiz minimum çekim değeri ve boş alan kontrolleri başarılı.
- [x] Para çekme talepleri listesi açılıyor.
- [x] Kullanıcı listesi açılıyor.
- [x] Admin profil/parola işlemleri başarılı.
- [x] \`logs/error.log\` kontrol edildi; yeni hata kaydı görülmedi.

### Henüz test edilemeyen / takip edilecekler
- [ ] Para çekme onay/red akışı: aktif uygulama ve kullanıcı bulunmadığı için test edilemedi.
- [ ] Bildirim ve geri bildirim akışlarının bazıları: aktif uygulama/kullanıcı olmadığı için test edilemedi.
- [ ] Log dosyasına sunucunun yazma izni: başlangıç satırı tek başına yazma iznini kanıtlamaz. Kontrollü hata oluştuğunda loga yazıldığını doğrula; \`777\` izni verme.
- [ ] Hosting kaynaklı 502/504 hatalarında hosting error loglarını kontrol et.

## 4. Güvenlik ve dağıtım hatırlatmaları

- \`includes/config.php\` Git tarafından izlenmiyor. Canlı kimlik bilgilerini veya gizli anahtarları asla commit etme.
- İndeks/muhasebe tablolarını değiştirmeden önce canlı veritabanını yedekle; geçişleri test ortamında dene.
- FTP workflow'unun başarılı olması canlı davranışın doğrulandığı anlamına gelmez. Workflow sonucunu kontrol et ve canlı kontrolleri ayrıca yap.
- FTP 21. port şifrelenmemiş aktarım yapar; hosting FTPS/SFTP destekliyorsa güvenli aktarımı değerlendir.
- Gerçek kullanıcı yok ve APK aktif/yayımlanmış değil; test kapsamını raporlarken bu durumu belirt.

## 5. 2026-11-28 kod incelemesi — kapsam ve sınırlar

İncelenen özel admin kodları: admin altındaki PHP sayfaları, admin-responsive/login CSS, admin'in bs-init/theme JS dosyaları, ortak \`includes/admin-security.php\` ve \`includes/leftbar.php\`.

Bootstrap, Chart.js ve Font Awesome gibi üçüncü taraf minified vendor dosyaları satır satır yeniden incelenmedi; yalnızca admin sayfalarındaki kullanım/bağlantıları kontrol edildi. Bu bölüm repo kodu üzerinden yapılan inceleme bulgularıdır; canlıda ayrıca yeniden test edilmediler. Yukarıdaki açık işlerin hiçbiri bu inceleme notu yazılırken kodda düzeltilmiş sayılmaz.

## 6. Sonraki doğrulama adımları

- [ ] Açık P0 maddelerini çözmeden finansal akışları canlıda deneme.
- [ ] Değişikliklerden sonra PHP lint çalıştır.
- [ ] Admin sayfalarını tarayıcıda kontrol et; DOM, console ve responsive görünümü doğrula.
- [ ] Proje sahibinin admin test hesabıyla login, ayarlar, kullanıcı, bildirim, geri bildirim ve çekim ekranlarını smoke test et.
- [ ] Para çekme/ödeme gibi gerçek finansal işlemleri yalnızca güvenli test verisi ve açık test planıyla doğrula.
- [ ] GitHub Actions workflow sonucunu kontrol et; canlı site smoke testini ayrıca raporla.
