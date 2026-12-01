# TokıBoom - Proje Notları

## Proje yapısı
- Repo: `umttasc52/tokiboom`.
- Android: `app/` (Java/XML), görünen uygulama dili İngilizce.
- Web, API ve admin paneli: `tokıboom/` (Türkçe noktasız `ı` karakterini koru).
- Hosting: SevApp.

## Çalışma kuralları
- İşe başlamadan hedef dalın güncel dosyasını ve SHA değerini kontrol et.
- Küçük, kontrollü değişiklikler yap; aynı dosyaya paralel yazma yapma.
- `tokıboom/includes/config.php` dosyasını değiştirme veya üzerine yazma.
- Canlı veritabanı, kullanıcı, bakiye ve ödeme verilerine dokunma. Migration'ları otomatik çalıştırma.
- Android build/APK üretimini kullanıcı açıkça istemedikçe yapma; PR CI build/test sonuçları otomatik doğrulama için kullanılabilir.
- PHP değişikliklerini `main` dalına almadan önce PHP CI, oyun simülasyonu ve Java/PHP parite kontrollerini doğrula.
- Başarılı FTP dağıtımı demeden önce GitHub Actions sonucunu kontrol et.
- Kullanıcı açıkça `main`/deploy isterse ayrıca onay isteme; uyumluluk ve canlı sistem etkilerini önceden belirt.
- Bir sorun düzeltilip test edildiğinde yalnızca açık sorunları tutmak için ilgili maddeyi bu dosyadan kaldır.

## CI/CD
- Android: `.github/workflows/android-build.yml`; PR'larda derleme ve JUnit testleri.
- PHP: `.github/workflows/php-lint.yml`; PHP 7.4 sözdizimi, ödül simülasyonu, Java/PHP oyun paritesi ve rate-limit testleri.
- Web dağıtımı: `.github/workflows/ftp-deploy.yml`; PHP, oyun paritesi ve rate-limit kontrollerinden sonra explicit FTPS (port 21, strict sertifika doğrulaması) kullanır.
- Hosting FTPS desteklemeli ve geçerli TLS sertifikası sunmalı. Düz FTP'ye geri dönme.
- FTP sırları yalnızca GitHub Actions secrets içinde tutulur: `FTP_SERVER`, `FTP_USERNAME`, `FTP_PASSWORD`.
- `includes/config.php`, loglar ve `logs/auth-rate-limit.json` dağıtıma dahil edilmez.

## Oyun / API sözleşmesi
- 9x9 tahta ve 1–70 seviye kuralları Android ve PHP tarafında aynı kalmalı.
- 4'lü yatay/dikey eşleşme roket, 5+ düz eşleşme renk bombası, T/L kesişimi alan bombası oluşturur.
- Özel taş değerleri: normal 1–6, özel taş türü*10+renk.
- Sunucu ödül talebini `moves_json` ile yeniden oynatır; istemci puanı tek başına ödül vermez.
- Reklam bonusu yalnızca imzalı AdMob SSV callback'i doğrulandıktan sonra hesaba yazılır.
- Oyun ve çekim bakiyeleri için işlem kayıtları `account_ledger` üzerinden izlenir.

## Veritabanı
- Ek uygulama tabloları için `database/migrations/001_create_additive_application_tables.sql` eklendi.
- Migration yalnızca `CREATE TABLE IF NOT EXISTS` kullanır; kullanıcı, ödeme, çekim, ayar veya bakiye kayıtlarını değiştirmez.
- Uygulamadan önce veritabanı yedeği al, mevcut tablo tanımlarını karşılaştır ve migration'ı yetkili ortamda elle uygula.
- `IF NOT EXISTS` mevcut tablo varsa kolon/index farklarını onarmaz; canlı şema ayrıca kontrol edilmelidir.
- Migration CI/FTP dağıtımı tarafından otomatik çalıştırılmaz.

## Bekleyen doğrulamalar
1. **CI doğrulandı:** `aa29d0a9` commitinde Android debug build/JUnit ve PHP 7.4 lint, oyun simülasyonu, rate-limit, normal/karıştırılmış Java-PHP paritesi ve admin JS kontrolleri başarılı. Sonraki uygulama/kural kodu değişikliklerinde yeniden çalıştır.
2. **Canlı şema:** Migration'daki tablolar mevcutsa tanım ve indeksleri karşılaştır; farklı şema varsa yedek sonrası ayrı bir uyumluluk migration'ı hazırla.
3. **FTPS hosting:** Workflow explicit FTPS ve strict sertifika doğrulamasıyla hazırlandı; SevApp hosting'in bunu desteklediği henüz doğrulanmadı. PR merge edilmedi ve canlı deploy yapılmadı. Merge sonrasında deploy sonucunu ayrıca kontrol et.
4. **Cihaz testi:** İngilizce arayüz; yeni/eski token oturumu, kayıt, giriş, hesap silme, cüzdan minimum tutarı, bakiye yenileme, tam hamle sınırı, kilitli tahtanın karıştırılması, normal ödül ve AdMob SSV bonusu kontrol edilmeli.
5. **Ekran/erişilebilirlik:** Küçük ekran, tablet, farklı en-boy oranı, font ölçeği, TalkBack ve Android 37 edge-to-edge davranışı cihazda denenmeli.
6. **Yayın:** Yeni Android sürümü `1.0.2` / `versionCode 3`. Yayın öncesi admin App Settings içindeki minimum sürümü `1.0.2` olarak ayarla; imzalama ve R8 release build ayrıca doğrulanmalı.
7. **Paket boyutu:** `app/src/main/res/drawable/video_icon.png` yaklaşık 6.6 MB; görsel bütünlüğü doğrulanarak optimize edilebilir.

## Değişiklik güvenliği
- Kullanıcı açıkça istemedikçe APK yükleme/mağazaya yayınlama yapma.
- Migration'ı canlı veritabanında kendiliğinden çalıştırma.
- Eski APK sürümleri yeni JSON API sözleşmesini tam desteklemeyebilir; yayın öncesi güncel APK ile uçtan uca test yap.
