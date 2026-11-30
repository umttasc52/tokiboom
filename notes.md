# TokıBoom - Proje Notları

## Proje yapısı
- Repo: `umttasc52/tokiboom`, dal: `main`.
- Android: `app/` (Java/XML); CodeAssist/cihaz testlerini kullanıcı yapar.
- Web, API ve admin paneli: `tokıboom/` (noktasız Türkçe `ı` karakterini koru).
- Hosting: SevApp FTP.

## Çalışma şekli ve kurallar
- Her işe başlamadan ilgili dosyanın `main` dalındaki güncel hâlini ve SHA değerini kontrol et.
- Küçük, kontrollü değişiklikler yap; güncel SHA ile kaydet.
- Kısa ve net iletişim kur. Gereksiz uzun açıklama, tekrar ve ayrıntılardan kaçın; yapılan işi ve önemli sonucu belirt.
- Android kaynaklarını düzenle. Açıkça istenmedikçe APK üretme veya Android build çalıştırma.
- Android değişiklikleri FTP deploy gerektirmez.
- `tokıboom/**` içindeki PHP değişiklikleri `main` dalına gönderilince FTP deploy başlar. Başarılı olduğunu söylemeden önce GitHub Actions sonucunu kontrol et.
- Kullanıcı açıkça doğrudan `main` dalına alma/deploy etme talimatı verdiğinde, ayrıca onay istemeden bu talimatı uygula; eski istemciler veya canlı sistem açısından önemli uyumluluk etkilerini önceden açıkça bildir.
- Canlı veritabanı, admin, kullanıcı ve ödeme kayıtlarına dokunma. Yıkıcı DB işlemleri için inceleme, yedek ve açık onay gerekir.
- `tokıboom/includes/config.php` dosyasını değiştirme veya üzerine yazma.
- FTP sırları yalnızca GitHub Actions secrets içinde tutulur: `FTP_SERVER`, `FTP_USERNAME`, `FTP_PASSWORD`.
- Eski veya giderilmiş sorunları güncel kanıt olmadan yeniden açma.
- **Sorun takibi kuralı:** Bir sorun kodda düzeltilip kontrol edildiğinde sorun maddesini doğrudan bu dosyadan sil. Tamamlananlar listesi tutma; yalnızca açık sorunlar ve bekleyen kullanıcı testleri kalsın.

## CI/CD
### Web/PHP deploy
- Workflow: `.github/workflows/ftp-deploy.yml`.
- `main` dalındaki `tokıboom/**` değişikliklerinde veya manuel tetiklemeyle çalışır.
- PHP 7.4 ve admin JavaScript kontrollerinden sonra `tokıboom/` içeriğini FTP ile sunucuya aktarır.
- `includes/config.php`, loglar ve Android/Gradle dosyaları aktarılmaz.

### PHP lint ve oyun doğrulaması
- Workflow: `.github/workflows/php-lint.yml`.
- Main dışındaki push ve PR'larda PHP 7.4 lint, deterministik oyun ödülü simülasyonu, Java/PHP oyun simülasyonu eşitliği ve admin JavaScript kontrollerini çalıştırır; deploy etmez.

### Android build
- Workflow: `.github/workflows/android-build.yml`.
- Manuel çalışır. Kullanıcı açıkça istemedikçe tetikleme veya APK üretme.

## Oyun özellikleri ve doğrulama durumu
- 4'lü yatay/dikey eşleşme roket, 5+ düz eşleşme renk bombası, T/L kesişimi alan bombası oluşturur.
- Özel taş kodlaması Android ve PHP'de aynıdır: normal taşlar 1–6, özel taşlar tür*10+renk.
- Tek özel taş + normal taş takası, yalnızca geçerli 3+ eşleşme oluşturursa tetiklenir; eşleşme yoksa hamle geri alınır. Özel taş + özel taş kombinasyonları doğrudan çalışır.
- Roket-roket çapraz çizgileri, bomba-bomba 5x5 alanı ve renk bombası kombinasyonları desteklenir; zincirlemeler sunucu simülasyonunda da doğrulanır.
- GameView; takas, eşleşen taşların kaybolması, düşme, yeni taşların girişi ve özel taş patlama görsellerini oynatır.
- Özel taşlar PR #6 ile `main` dalına alındı ve FTP deploy edildi. Tekli özel taş tetikleme kuralı PR #8 ile Android ve PHP tarafında eşitlendi.
- İlk sürüm kapsamı dışında bırakılan sonraki geliştirmeler: seviye bazlı güç yükseltme, engeller, özel güç barı ve bölüm hedefleri.

## Açık doğrulamalar
- **CodeAssist/cihaz testi bekliyor:** Güncel Android kaynaklarıyla kayıt, süresi dolmuş oturumdan girişe dönüş, hesap silme hata mesajı, hata kaydı ve oyun akışı cihazda kontrol edilmeli. Tam Android build veya cihaz testi bu çalışma sırasında yapılmayacak.
- **Oyun ödülü uyumluluğu:** Sunucu ödül talebinde `moves_json` ile hamle tekrar oynatımı bekler. Eski APK sürümleri normal oyun ödülü alamayabilir; oyun ödülü testinden önce güncel Android kaynaklarıyla yeni APK hazırlanmalı.

## Doğrulanan eşleşmeler
- Giriş, kayıt, profil, cüzdan ayarları, para çekme ve yeni oyun ödül isteklerinin temel alanları/yanıt biçimleri genel olarak eşleşiyor.
- Android'deki 1–70 seviye ödülleri PHP'deki `level + 9` hesabıyla birebir aynı.
- Rewarded reklam kimliği Android ayarındaki AdMob birimiyle SSV kontrolünde eşleşiyor; SSV ödül akışı değiştirilmedi.
- Oyun ödülü doğrulamasında PHP simülasyonu ve Java/PHP birebir simülasyon CI kontrolleri mevcut.
- Kod incelemeleri statik yapılır; canlı DB, kullanıcı, ödeme verileri üzerinde test veya değişiklik yapılmaz.
