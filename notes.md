# TokıBoom - Proje Devam Notları

## Proje yapısı
- Repo: `umttasc52/tokiboom`, ana dal: `main`.
- Android uygulaması: `app/` (Java/XML). Kullanıcı CodeAssist ile derleyip test eder.
- Web sitesi, API ve yönetim paneli: `tokıboom/` (klasör adındaki Türkçe noktasız `ı` karakterini koru).
- Hosting: SevApp FTP.

## Çalışma kuralları
- Her işe başlamadan önce ilgili dosyaların `main` dalındaki güncel hâlini ve SHA değerlerini al.
- Küçük ve kontrollü değişiklikler yap; her dosya güncellemesinde güncel SHA kullan.
- Android kaynaklarını düzenle; kullanıcı açıkça istemedikçe APK/build üretme veya Android workflow'unu çalıştırma.
- Android değişiklikleri FTP deploy gerektirmez.
- PHP dosyalarında `tokıboom/**` değişikliği `main` dalına gönderilince FTP deploy otomatik tetiklenir. Deploy başarılı demeden önce ilgili GitHub Actions çalışmasını ve loglarını doğrula.
- Canlı veritabanına, admin hesabına, kullanıcı/ödeme kayıtlarına müdahale etme. Yıkıcı SQL veya migration işlemi için önce inceleme, yedek ve kullanıcının açık onayı gerekir.
- `tokıboom/includes/config.php` canlı sunucu yapılandırmasıdır; oluşturma, üzerine yazma veya içeriğini değiştirme. FTP workflow bu dosyayı hariç tutar.
- FTP bilgileri yalnızca GitHub Actions secrets olarak kalmalı: `FTP_SERVER`, `FTP_USERNAME`, `FTP_PASSWORD`. Bunları kaynak koda yazma.
- Eski notlarda veya geçmiş konuşmalarda geçen sorunları güncel kanıt olmadan açık iş sayma; kullanıcı daha önce giderildiğini belirttiği sorunları yeniden açma.

## CI/CD bilgisi
### Web/PHP FTP deploy
- Dosya: `.github/workflows/ftp-deploy.yml`.
- `main` dalında `tokıboom/**` değişince çalışır; ayrıca manuel `workflow_dispatch` desteği vardır.
- PHP 7.4 lint ve admin JavaScript için `node --check` adımları deploy öncesi çalışır.
- FTP aktarım kaynağı `./tokıboom/`, hedef dizin `/`.
- `includes/config.php`, loglar ve Android/Gradle dosyaları aktarım dışında tutulur.
- Deploy concurrency grubu: `tokiboom-ftp-deploy`.

### PHP lint
- Dosya: `.github/workflows/php-lint.yml`.
- Main dışındaki push ve pull requestlerde PHP 7.4 ve admin JavaScript kontrollerini yapar; FTP deploy yapmaz.

### Android build
- Dosya: `.github/workflows/android-build.yml`.
- Manuel tetiklemelidir. Kullanıcı özellikle istemedikçe çalıştırma veya APK üretme.
