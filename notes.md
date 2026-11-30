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


## Android uygulama kodu denetimi — 2026-12-01

### Bu denetim dalında yapılan uygulama düzeltmeleri
- `Tools.goToActivity()`: Activity içinden normal gezinmede artık her seferinde `FLAG_ACTIVITY_NEW_TASK` eklenmiyor; uygulama dışı Context kullanıldığında ekleniyor. Geri tuşu/yığın davranışı korunuyor.
- `MainActivity`: Çıkışta `System.exit(0)` kaldırıldı; Android'in Activity yaşam döngüsüne bırakıldı.
- `ErrorLogger`: Global uncaught-exception handler artık SplashActivity örneğini tutmuyor; application context kullanıyor.
- `LoginActivity`: E-posta/şifre alanları static olmaktan çıkarıldı.
- `SplashActivity`: Eski `getAllNetworkInfo()` kontrolü yerine `NetworkCapabilities` kullanılıyor; çevrimdışı ekrandaki tekrar dene işlemi uygulama sürüm kontrolünü atlamıyor; HTTP bağlantısı finally içinde kapatılıyor; gecikmiş callback'ler Activity kapanınca temizleniyor.
- Bu değişiklikler yalnızca `app/**` içindedir; PHP, API, veritabanı, hosting ve canlı kullanıcı/ödeme verilerine dokunulmadı.

### Kod incelemesinde bulunan açık teknik borçlar ve geliştirme önerileri
1. **Yüksek — Ağ istekleri Activity yaşam döngüsüne bağlı:** Login, kayıt, cüzdan ve Splash tarafında `AsyncTask` kullanımı devam ediyor. Ekran döndürme/Activity kapanması sırasında eski Activity'ye callback dönmesi, pencere sızıntısı ve iptal edilemeyen istek riski var. Tek bir API katmanı (Volley RequestQueue veya uygun Executor), lifecycle-aware durum yönetimi, istek iptali ve ortak timeout/error yönetimi uygulanmalı.
2. **Yüksek — Oturum süresi dolunca davranışlar tutarsız:** Ana ekran 401'i temizleyip girişe dönüyor; oyun başlatma, oyun ödül/bonus, cüzdan ve hesap silme akışlarında aynı merkezi oturum yönetimi her yerde uygulanmıyor. Tek bir SessionManager ile 401 yakalama, güvenli kimlik bilgisini temizleme ve giriş ekranına yönlendirme birleştirilmeli.
3. **Yüksek — Reklam yöneticisinin Activity referansları:** `AdsManager` içindeki static başlatma callback listesi Activity/AdsManager nesnelerini güçlü referansla tutabiliyor. Başlatma uzun sürerse kapanmış ekranlar bellekte kalabilir. Application seviyesinde tek seferlik SDK başlatma ve WeakReference/lifecycle kontrollü callback yapısına geçilmeli.
4. **Orta — WebView güvenliği:** Gizlilik ekranında JavaScript açık ve WebViewClient gezinmeyi alan adıyla sınırlandırmıyor. Gizlilik sayfası JavaScript gerektirmiyorsa kapatılmalı; gerekiyorsa yalnızca beklenen HTTPS alan adına izin verilmeli, dış bağlantılar tarayıcıda açılmalı.
5. **Orta — Oyun çizim performansı:** `GameView` her taş/efekt çiziminde tekrar tekrar `Paint` oluşturuyor. Boya nesneleri ve efekt kaynakları yeniden kullanılmalı; düşük bellekli cihazlarda GC/jank ölçülmeli.
6. **Orta — Surface yaşam döngüsü:** `GameView.surfaceDestroyed()` çizim thread'ini UI thread'inde join ederek bekliyor. Yavaş frame/Surface kapanışında arayüz takılabilir. Kontrollü durdurma, sınırlı bekleme ve yeniden oluşturma testleri eklenmeli.
7. **Orta — Oyun motoru test kapsamı:** Repoda Android `app/src/test` ve `app/src/androidTest` oyun testleri bulunmuyor. Başlangıç tahtası, geçersiz hamle, 3'lü eşleşme, 4/5'li özel taş, T/L, özel taş kombinasyonları, zincirleme, hamle sınırı, kazanma/kaybetme ve Java/PHP parity için otomatik testler eklenmeli.
8. **Orta — API yanıt sözleşmesi:** Bazı ekranlar `M1...M2`, `L1...L2` gibi metin işaretçilerini/regex'i, bazıları düz metin anahtar kelimelerini kullanıyor. Uzun vadede tüm uçlar sürümlenmiş JSON şeması, sabit hata kodları ve tek bir parse katmanına taşınmalı; geçiş PHP ile birlikte planlanmalı.
9. **Orta — Cüzdan işlemi UX'i:** Para çekme isteğinde yükleniyor durumu ve tekrar gönderimi engelleme akışı zayıf; ekran kapanması/istek sonucu ayrıca ele alınmalı. Tekrarlı tıklama engeli, işlem sürerken net durum göstergesi ve sunucu hata kodlarına göre kullanıcı mesajları eklenmeli. Payout adresi doğrulaması sunucu kuralıyla aynı olmalı.
10. **Orta — Kimlik bilgisi mimarisi:** Şifre Android Keystore ile şifrelenerek saklanıyor; ancak uygulama API çağrılarında tekrar kullanılmak üzere uzun süreli parola tutuyor. API tarafı desteklediğinde kısa ömürlü, iptal edilebilir oturum token'ına geçilmeli.
11. **Düşük — Yerelleştirme ve erişilebilirlik:** Ekranlarda Türkçe/İngilizce sabit metinler karışık ve bazı mesajlar doğrudan Java içinde. Metinler `strings.xml` kaynaklarına taşınmalı; erişilebilir etiketler, dokunma alanları, font ölçeklendirme ve TalkBack kontrol edilmeli.
12. **Düşük — Ekran ölçüleri ve modern Android:** Ekran boyutları global static alanlarda tutuluyor ve bazı ekranlar sabit piksel ölçülerine dayanıyor. dp/constraint tabanlı düzen, pencere inset/edge-to-edge ve farklı en-boy oranlarında test yapılmalı; hedef SDK 37 davranışları gerçek cihazlarda doğrulanmalı.
13. **Düşük — Paket boyutu:** `app/src/main/res/drawable/video_icon.png` yaklaşık 6.9 MB. Kullanım yeri ve kalite ihtiyacı kontrol edilip WebP/uygun çözünürlüklere dönüştürülerek APK boyutu azaltılmalı.
14. **Düşük — Sürümleme ve release kontrolü:** Gradle'da `versionCode=1` ve `versionName=1.0.0`. Gerçek dağıtım öncesi sürüm artırma, release imzalama, R8/minify doğrulaması ve geri dönüş planı tanımlanmalı.

### Bu denetimin doğrulama sınırı
- İnceleme GitHub `main` dalındaki Android kaynak kodu, manifest, Gradle ayarları ve kaynak dosyaları üzerinden statik yapıldı.
- Bu dalda Android build, APK üretimi, emülatör/cihaz testi veya performans profili çalıştırılmadı.
- Bu dalın CI kontrolü bekleniyor. Yukarıdaki teknik borç maddeleri öneri/açık iş olarak kalmalı; cihaz testi yapılmadan doğrulanmış sayılmamalı.
