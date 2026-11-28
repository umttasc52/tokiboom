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
- [ ] **E-posta benzersizliği:** Veritabanını yedekle, yinelenen e-postalar için ön kontrol yap, varsa kayıtları elle uzlaştır ve ardından `DATABASE/upgrade-user-email-unique.sql` geçişini uygula. Kullanıcı kayıtlarını otomatik silme veya birleştirme.
- [ ] **Para çekme muhasebesi:** Değiştirilemez bakiye/çekim denetim geçmişi ve eşzamanlı işlem koruması ekle. Geçişten önce canlı şemayı/verileri incele ve yedek al.
- [ ] **İlk admin kurulumu:** İlk parola belirleme sürecini yalnızca kullanıcı adına dayalı olmaktan çıkar; tek kullanımlık kurulum anahtarı veya açık bir kurulum bayrağı kullan. Canlı kurulumla birlikte planla.
- [ ] **Diğer ayar alanlarının doğrulaması:** Uygulama ve admin ayarlarının kalan alanlarını gözden geçir. Değişiklik yapmadan önce veritabanı uzunluklarını ve mevcut doğrulamaları incele.
- [ ] **API doğrulama standardı:** Android'in mevcut yanıt biçimlerini bozmadan HTTP yöntemi, giriş verileri ve durum kodları için tutarlı doğrulama uygula.
- [ ] **Uygulama güncelleme API'si:** `api/appUpdate.php` sürüm yanıtını düzeltmeden önce Android tarafındaki API sözleşmesini doğrula.
- [ ] **Kullanıcı silme ve iade davranışı:** Kullanıcı silindiğinde bekleyen ödemeler ve bildirimler için güvenli saklama/iade politikasını belirle.
- [ ] **Güvenli dosya aktarımı:** Hosting'in FTPS/SFTP destekleyip desteklemediğini doğrula. FTP 21. port şifrelenmemiş aktarım yapar.

## Admin paneli — canlı testler
- [ ] `admin/site-settings.php` üzerinde düzeltmeden sonra oluşan yeni `$msg` uyarılarını kontrol et; yalnızca yeni tarihli log kayıtlarını dikkate al.
- [ ] Proje sahibinin test hesabıyla admin kontrollerine devam et: giriş, profil/parola, kullanıcı düzenleme/durum/silme, bildirim ve geri bildirim sayfalaması, ayarlar, para çekme ve mobil görünüm. Bu testler için APK gerekmez.
- [ ] **Log dosyasına yazma iznini doğrula:** `logs/error.log` içindeki `[Log initialized]` satırı yalnızca başlangıç mesajıdır; sunucunun dosyaya yazabildiğini kanıtlamaz. Kontrollü bir admin hatasıyla veya hosting izinlerini inceleyerek doğrula. `777` izni verme. Admin testlerinden sonra logu kontrol et. Hosting kaynaklı 502/504 hataları için hosting kontrol panelindeki hata kayıtları gerekebilir.

## Güvenlik ve dağıtım
- `includes/config.php` Git tarafından izlenmiyor; canlı kimlik bilgilerini veya gizli anahtarları asla commit etme.
- İndeks/muhasebe tablolarını değiştirmeden önce canlı veritabanını yedekle ve geçişleri test ortamında dene.
- FTP workflow'unun başarılı olması canlı davranışın doğrulandığı anlamına gelmez. Workflow sonucunu kontrol et ve canlı kontrolleri ayrıca yap.
- Testler proje sahibi tarafından yapılır; gerçek kullanıcı yok ve APK aktif/yayımlanmış değil.
