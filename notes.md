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
- Kullanıcı açıkça doğrudan `main` dalına alma/deploy etme talimatı verdiğinde, ayrıca onay istemeden bu talimatı uygula; eski istemciler veya canlı sistem açısından önemli uyumluluk etkilerini önceden açıkça bildir.
- Canlı veritabanı, admin, kullanıcı ve ödeme kayıtlarına dokunma. Yıkıcı DB işlemleri için inceleme, yedek ve açık onay gerekir.
- `tokıboom/includes/config.php` dosyasını değiştirme veya üzerine yazma.
- FTP sırları yalnızca GitHub Actions secrets içinde tutulur: `FTP_SERVER`, `FTP_USERNAME`, `FTP_PASSWORD`.
- Eski veya giderilmiş sorunları güncel kanıt olmadan yeniden açma.
- **Sorun takibi kuralı:** Bu dosyada listelenen bir sorun giderildiğinde, düzeltme ilgili kodda tamamlanıp kontrol edildikten sonra o sorun maddesini doğrudan `notes.md` dosyasından sil. Giderilmiş sorunları tamamlananlar listesinde tutma; yalnızca hâlâ açık olan sorunlar burada kalsın. Kullanıcı testi gerekiyorsa doğrulanana kadar açık olarak işaretle.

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

## Android–PHP inceleme bulguları
- **Yüksek – Ödül suistimali (kod düzeltildi, cihaz testi bekliyor):** `gameRewardClaim.php` artık oyun hamlelerini sunucuda tekrar oynatarak kazanımı doğruluyor. Android CodeAssist/cihaz testi tamamlanana kadar açık takip edilecek. Yeni API `moves_json` beklediğinden eski Android sürümleri normal oyun ödülü talep edemeyebilir; Android güncellemesiyle backend dağıtımı koordine edilmeli.
- **Orta – Kayıt adı:** Android `name.length()` ile karakter sayıyor; PHP `strlen()` ile UTF-8 bayt sayıyor. Türkçe/çok baytlı karakter içeren 50 karakter altı adlar sunucuda reddedilebilir.
- **Orta – Profil oturumu:** `profile.php` hatalı kimlik bilgilerini HTTP 200 ile metin olarak döndürüyor. `MainActivity` profil işaretini bulamazsa yalnızca tam `0` yanıtında engelli hesabı ele alıyor; oturum hatasında kullanıcıyı giriş ekranına yönlendirmiyor.
- **Düşük – Hesap silme:** Bekleyen para çekme varsa PHP 409 ile açıklama döndürüyor; Android `Tools.deleteUserAccount()` hata gövdesini kullanıcıya göstermiyor.
- **Orta – Depolama izni:** Hata kaydı için Android 11+ cihazlarda tüm dosyalara erişim izni isteniyor. Loglar uygulamaya özel depolamaya yazılarak bu geniş izinden kaçınılabilir.

## Gelişmiş özel taşlar (geliştirme dalı)
- `feature/advanced-special-candies` dalında özel taş mekaniği geliştiriliyor; henüz `main` dalına alınmadı ve FTP deploy yapılmadı.
- 4'lü yatay/dikey eşleşme roket, 5+ eşleşme renk bombası, T/L kesişimi alan bombası oluşturur.
- Özel taşlar eşleşmeyle tetiklenir; roket, 3x3 bomba, renk temizleme ve özel taş kombinasyonları zincirleme çalışır. Roket-roket çizgisel çapraz temizler; bomba-bomba 5x5 alanları patlatır; renk bombası kombinasyonları hedef renge göre çalışır.
- Android GameRules ve PHP ödül doğrulayıcı aynı taş kodlamasını ve çözümleme sırasını kullanır: normal taşlar 1–6, özel taşlar tür*10+renk.
- GameView özel taşları görsel işaretlerle çizer; patlama/yerçekimi animasyon kareleri üretilir.
- Java/PHP özel eşleşme testleri, PHP 7.4 lint, deterministik simülasyon ve Java/PHP parity CI kontrolleri başarılı (run `46509623540`). CodeAssist/cihaz testi bekliyor; tam Android build çalıştırılmadı. PR #6 açık; `main` ve canlı FTP henüz değişmedi.
- İlk sürümde seviye bazlı güç yükseltme, engeller, özel güç barı ve bölüm hedefleri henüz uygulanmadı; sonraki aşamalara bırakıldı.

## Doğrulanan eşleşmeler
- Giriş, kayıt, profil, cüzdan ayarları, para çekme ve yeni oyun ödül isteklerinin alanları/yanıt biçimleri genel olarak eşleşiyor.
- Android'deki 1–70 seviye ödülleri PHP'deki `level + 9` hesabıyla birebir aynı.
- Rewarded reklam kimliği Android ayarındaki AdMob birimiyle SSV kontrolünde eşleşiyor.
- Yeni oyun ödülü doğrulamasında PHP simülasyon testleri ve Java/PHP birebir simülasyon CI kontrolü başarılı oldu. Tam Android derlemesi ve CodeAssist/cihaz testi yapılmadı.
- Oyun animasyonları Android tarafında geri eklendi: taş takası, eşleşen taşların küçülerek kaybolması, taşların yerçekimiyle düşmesi ve yeni taşların üstten girişi. Animasyon yalnızca GameRules tarafından üretilen görsel kareleri oynatır; hamle sırası, skor, rastgelelik ve sunucu doğrulama mantığı değiştirilmedi. CodeAssist/cihaz testi bekliyor.
- İnceleme kaynak kod üzerinden statik yapıldı; canlı ortam testi yapılmadı.
