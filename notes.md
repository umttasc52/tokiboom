# TokıBoom - Proje Notları

## Proje yapısı
- Repo: `umttasc52/tokiboom`, dal: `main`.
- Android: `app/` (Java/XML); testleri kullanıcı CodeAssist ile yapar.
- Web, API ve admin paneli: `tokıboom/` (noktasız Türkçe `ı` karakterini koru).
- Hosting: SevApp FTP.

## Çalışma şekli ve kurallar
- Her işe başlamadan ilgili dosyanın `main` dalındaki güncel hâlini ve SHA değerini kontrol et.
- Küçük, kontrollü değişiklikler yap; güncel SHA ile kaydet.
- Kısa ve net iletişim kur. Gereksiz uzun açıklama, tekrar ve ayrıntılardan kaçın; yapılan işi ve önemli sonucu belirt.
- Android kaynaklarını düzenle. Açıkça istenmedikçe APK üretme veya Android build çalıştırma.
- Android değişiklikleri FTP deploy gerektirmez.
- `tokıboom/**` içindeki PHP değişiklikleri `main` dalına gönderilince FTP deploy başlar. Başarılı olduğunu söylemeden önce GitHub Actions sonucunu kontrol et.
- Canlı veritabanı, admin, kullanıcı ve ödeme kayıtlarına dokunma. Yıkıcı DB işlemleri için inceleme, yedek ve açık onay gerekir.
- `tokıboom/includes/config.php` dosyasını değiştirme veya üzerine yazma.
- FTP sırları yalnızca GitHub Actions secrets içinde tutulur: `FTP_SERVER`, `FTP_USERNAME`, `FTP_PASSWORD`.
- Eski veya giderilmiş sorunları güncel kanıt olmadan yeniden açma.

## CI/CD
### Web/PHP deploy
- Workflow: `.github/workflows/ftp-deploy.yml`.
- `main` dalındaki `tokıboom/**` değişikliklerinde veya manuel tetiklemeyle çalışır.
- PHP 7.4 ve admin JavaScript kontrollerinden sonra `tokıboom/` içeriğini FTP ile sunucuya aktarır.
- `includes/config.php`, loglar ve Android/Gradle dosyaları aktarılmaz.

### PHP lint
- Workflow: `.github/workflows/php-lint.yml`.
- Main dışındaki push ve PR'larda PHP/JavaScript kontrolleri yapar; deploy etmez.

### Android build
- Workflow: `.github/workflows/android-build.yml`.
- Manuel çalışır. Kullanıcı açıkça istemedikçe tetikleme veya APK üretme.
