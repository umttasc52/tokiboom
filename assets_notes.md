# Tokiboom — Görsel Kullanım ve Assets Notları

> Bu dosya TokıBoom arayüzü için görsel yol haritasıdır. Listelenen yeni dosyaların tamamı henüz üretilmiş veya uygulamaya bağlanmış değildir. Teknik uygulama durumunda güncel kod ve `README.md` esas alınmalıdır.

---

## 1. Genel değerlendirme

Tokiboom'un görsel dili mor/lacivert fantastik dünya, parlak kristaller, altın detaylar ve cam/panel yüzeyleri üzerine kurulu. Yeni görseller bu çizgiyi sürdürmeli; mevcut kristal ve özel taş görsellerinin yerine farklı bir sanat stili getirilmemeli.

Görsel geliştirmede öncelik, oyuncunun sık gördüğü ekranlar olmalı:

1. Ana menü ve coin göstergesi
2. Oyun ekranı (HUD ve oyun tahtası)
3. Oyun sonucu / ödül ekranı
4. Cüzdanım ve çekim talebi ekranı
5. Giriş, kayıt ve açılış ekranları

Yeni görseller mümkün olduğunca şeffaf arka planlı hazırlanmalı. Ekran arka planları ve büyük paneller içinse hedef ekran oranı ve ölçekleri ayrıca belirlenmeli.

## 2. Ana menü

**İlgili dosyalar**
- `MainActivity.java`
- `activity_main.xml`

**Mevcut durum**
- Dünya arka planı ve oyun logosu kullanılıyor.
- Oyna butonu `play_button.webp` ile yükleniyor.
- Sağ üstteki ayar görseli `settings.webp` ile yükleniyor.
- Coin/puan sayacı XML üzerinde metin olarak gösteriliyor.
- Cüzdanım butonu ayrı bir tıklama alanı olarak `MyWalletActivity` ekranını açıyor.

**Önerilen asset'ler**

| Dosya adı | Kullanım | Not |
|---|---|---|
| `wallet_icon.webp` | Cüzdanım butonundaki ikon | Mevcut çanta ikonunun yerine düşünülebilir. |
| `wallet_coin_frame.webp` | Sağ üst coin/puan sayacı çerçevesi | Rakam görselin içine gömülmemeli; miktar dinamik metin olarak kalmalı. |
| `player_level_badge.webp` | Oyuncu seviyesi rozeti | Seviye numarası koddan yazdırılmalı. |
| `level_progress_frame.webp` | Seviye ilerleme alanı | Doluluk oranı dinamik kalmalı. |
| `menu_crystal_decor.webp` | Menüde küçük dekoratif kristaller | Metin ve butonların okunurluğunu kapatmamalı. |

**Uygulama notu:** Coin miktarı ve seviye bilgisi dinamik veridir. Bu nedenle her sayı için ayrı görsel hazırlamak yerine tek bir çerçeve/rozet görseli kullanıp sayıyı Android TextView ile üzerine yazdırmak gerekir.

**Kod/ürün notu:** `settings.webp` şu anda `AboutActivity` ekranını açan tıklama alanında kullanılıyor. Görsel ayar simgesi olarak kalacaksa ileride gerçek ayarlar ekranı eklenmeli; aksi durumda ikonun anlamı Hakkında ekranına uygun hale getirilmeli.

## 3. Cüzdanım ve ödeme talebi

**İlgili dosyalar**
- `MyWalletActivity.java`
- `activity_my_wallet.xml`
- `dialog_redeem.xml`

**Önemli işlev ayrımı:** Mevcut Cüzdanım ekranı bir coin satın alma mağazası değildir. Sunucudan ödeme/çekim ayarlarını alır ve kullanıcının ödeme talebi göndermesini sağlar. Ekranda ödeme yöntemi, puan dönüşüm oranı, minimum çekim puanı ve bilgilendirme notu gösterilir.

**Önerilen asset'ler**

| Dosya adı | Kullanım |
|---|---|
| `wallet_overview_banner.webp` | Ödeme özeti kartının üst alanı veya dekoru |
| `wallet_conversion_icon.webp` | Puan dönüşüm bilgisi |
| `wallet_method_icon.webp` | Ödeme yöntemi satırı |
| `wallet_minimum_icon.webp` | Minimum çekim puanı |
| `wallet_info_icon.webp` | Bilgilendirme notu |
| `wallet_dialog_frame.webp` | Çekim talebi penceresi dekoru |

**Uygulama notu:** `crystal_panel_bg` ve `crystal_button_primary` gibi mevcut paneller korunabilir. Yeni ikonlar bilgi satırlarına eklenerek ekranın görsel kalitesi artırılabilir. Ödeme yöntemi ve tutarlar sunucudan geldiği için bunlar görselin içine gömülmemelidir.

## 4. Oyun ekranı ve HUD

**İlgili dosyalar**
- `GameActivity.java`
- `activity_game.xml`
- `GameView.java`
- `SpriteSheet.java`

**Mevcut durum**
- Oyun tahtası `GameView` içinde Canvas ile çiziliyor.
- Skor, seviye, hamle sayısı ve hedef puan ekranın HUD alanlarında gösteriliyor.
- Hedef kristali şu anda `FantasyGemRenderer` ile kod üzerinden oluşturuluyor.
- Normal taşlar ve özel taşlar `SpriteSheet.java` tarafından uzak asset manifestinden WebP olarak indirilip `AssetCache` içinde önbelleğe alınıyor. Bu görseller APK içindeki `assets/images` klasöründen yüklenmiyor.
- Taş eşleştirme, düşme, roket, bomba ve renk bombası efektlerinin çizimi `GameView.java` içinde yapılıyor.

**Önerilen HUD asset'leri**

| Dosya adı | Kullanım |
|---|---|
| `hud_score_icon.webp` | Skor göstergesi |
| `hud_level_icon.webp` | Seviye göstergesi |
| `hud_moves_icon.webp` | Kalan hamle göstergesi |
| `goal_target_icon.webp` | Hedef puan/kristal alanı |
| `combo_badge.webp` | Kombo metninin arka plakası veya rozeti |

**Oyun tahtası için**

| Dosya adı | Kullanım | Not |
|---|---|---|
| `game_board_frame.webp` | 9x9 oyun alanının dış çerçevesi | Ortası şeffaf olmalı; taşların ve animasyonların üzerini kapatmamalı. |

**Uygulama notu:** Mevcut oyun tahtasında her hücre için ayrı arka plan plakası çizilmiyor; sade ve açık bir taş alanı tercih edilmiş. Bu nedenle ilk aşamada 81 hücre görseli üretmek yerine tek bir dış çerçeve kullanmak daha doğru. Çerçeve, taşların çizim koordinatlarıyla uyumlu olmalı ve Canvas çizim sırasına dikkat edilerek eklenmeli.

**Performans notu:** Oyun tahtasında kullanılacak görseller bitmap olarak önceden yüklenip önbelleğe alınmalı. Her karede dosya okunmamalı veya yeni bitmap oluşturulmamalı.

## 5. Seviye başlangıç penceresi

**İlgili dosyalar**
- `GameActivity.java`
- `dialog_game_level.xml`

**Mevcut durum**
- Seviye kristali `FantasyGemRenderer` ile kod üzerinden üretiliyor.
- `level_stars_frame.webp` yıldız çerçevesi olarak bağlanmış.
- Başlık şeridi ve istatistik alanları drawable XML panelleriyle hazırlanmış.
- Hedef puan ve hamle hakkı metin olarak gösteriliyor.

**Önerilen asset'ler**

| Dosya adı | Kullanım |
|---|---|
| `target_score_icon.webp` | Hedef puan satırı |
| `moves_allowance_icon.webp` | Hamle hakkı satırı |

Bu pencere zaten görsel olarak yapılandırılmış. Baştan tasarlamak yerine küçük ikonlarla iyileştirmek yeterli.

## 6. Oyun sonucu ve ödül ekranı

**İlgili dosyalar**
- `GameOverActivity.java`
- `activity_game_over.xml`
- `GameView.java`

**Mevcut durum**
- Kazanma/kaybetme durumu ayrı metinlerle gösteriliyor.
- Yıldız çerçevesi ve altın/gümüş yıldız görselleri bağlanmış.
- Sonuç kristali şu anda `FantasyGemRenderer` ile kod üzerinden üretiliyor.
- Ödül talebi, sonraki seviye, tekrar deneme ve ana menü akışları bulunuyor.
- Ödül ikiye katlama butonu yalnızca uygun durumda gösteriliyor.

**Önerilen asset'ler**

| Dosya adı | Kullanım |
|---|---|
| `result_win_banner.webp` | Kazanma başlığı/dekoru |
| `result_lose_banner.webp` | Kaybetme başlığı/dekoru |
| `reward_coin_icon.webp` | Kazanılan puan/ödül simgesi |
| `double_reward_icon.webp` | Ödülü ikiye katlama butonu |
| `result_decoration.webp` | Sonuç panelinde küçük dekor |

**Uygulama notu:** Kazanılan puan ve ödül miktarı dinamik veri olarak kalmalı. Görsel yalnızca simge veya çerçeve sağlamalı; sayılar kodla yazdırılmalı.

## 7. Giriş, kayıt ve hoş geldin ekranları

**İlgili dosyalar**
- `LoginActivity.java`
- `SignUpActivity.java`
- `WelcomeActivity.java`
- `activity_login.xml`
- `activity_sign_up.xml`
- `activity_welcome.xml`

**Mevcut durum**
- Dünya arka planı ve kristal temalı paneller kullanılıyor.
- E-posta, kullanıcı adı ve parola alanlarında ikonlar zaten bulunuyor.
- Giriş/kayıt butonları mevcut kristal buton stillerini kullanıyor.
- Hoş geldin ekranında uygulama logosu gösteriliyor.

**Önerilen asset'ler**

| Dosya adı | Kullanım |
|---|---|
| `welcome_hero.webp` | Hoş geldin ekranında ana dekor/karakter |
| `login_crystal_decor.webp` | Giriş ekranında kenar dekoru |
| `signup_crystal_decor.webp` | Kayıt ekranında kenar dekoru |

Mevcut form ikonlarını yeniden üretmeye gerek yok. Yeni dekorlar metin alanlarını ve giriş kutularını kapatmamalı.

## 8. Açılış ve çevrimdışı ekranı

**İlgili dosyalar**
- `SplashActivity.java`
- `activity_splash.xml`
- `no_internet.xml`

**Mevcut durum**
- Açılışta logo, dünya arka planı ve yükleme göstergesi bulunuyor.
- Bağlantı hatası için ayrı bir overlay layout mevcut.

**Önerilen asset'ler**

| Dosya adı | Kullanım |
|---|---|
| `loading_crystal.webp` | İleride animasyonlu yükleme göstergesi |
| `offline_illustration.webp` | İnternet bağlantısı yok ekranı |
| `retry_button.webp` | Tekrar deneme butonu için görsel |

Yükleme görseli animasyonlu yapılacaksa küçük boyutlu ve düşük bellek tüketimli olmalı.

## 9. Mevcut görseller ve tekrar kullanılacak kaynaklar

Aşağıdaki dosyalar oyun taşları ve özel taşlar için mevcut sistemde kullanılıyor:

- `gem_amethyst.webp`
- `gem_citrine.webp`
- `gem_emerald.webp`
- `gem_ruby.webp`
- `gem_sapphire.webp`
- `gem_topaz.webp`
- `rocket_h_*.webp`
- `rocket_v_*.webp`
- `bomb_*.webp`
- `color_bomb.webp`

Arayüzde bağlanmış olan görseller:

- `play_button.webp`
- `settings.webp`
- `back_button.webp`
- `level_stars_frame.webp`
- `star_gold.webp`
- `star_silver.webp`

Bunlar yeniden üretilmemeli; mevcut tasarımlar korunarak kullanılmalı.

### Kaldırılan kullanılmayan görseller

Android Java kaynakları, oyun ekranları ve mevcut arayüzlerde bu dosyalara referans bulunmadı. Oyun akışı hamle sayısını kullanıyor ve ayrı bir can/mağaza ekranı içermiyor. Bu nedenle gereksiz indirme ve depolama yükünü önlemek için aşağıdaki kaynaklar ve WebP manifest girişleri kaldırıldı:

- `health_bar_frame.png`: Kullanılan bir can/sağlık çubuğu bulunmuyor.
- `heart_empty.png` ve `heart_full.png`: Mevcut oyunda can sistemi bulunmuyor.
- `shop.png`: Mevcut uygulamada mağaza ekranı bulunmuyor.
- `back.webp`: Aktif manifestte bulunmuyor; yeni bir bağlantı yapılmadan eklenmemeli.

## 10. Önerilen üretim ve entegrasyon sırası

1. **Cüzdan ve coin göstergesi:** `wallet_icon.webp`, `wallet_coin_frame.webp`
2. **Oyun HUD ikonları:** skor, seviye, hamle ve hedef ikonları
3. **Oyun tahtası dış çerçevesi:** `game_board_frame.webp`
4. **Oyun sonucu/ödül görselleri:** kazanma, kaybetme ve ödül ikonları
5. **Cüzdanım ekranı:** ödeme bilgisi ve çekim penceresi ikonları
6. **Giriş ve açılış ekranları:** dekoratif kristaller ve çevrimdışı illüstrasyonu

Her grup ayrı ayrı eklenmeli; her entegrasyondan sonra Android derlemesi ve ilgili ekran kontrolü yapılmalı.

## 11. Asset hazırlama standartları

- Şeffaf arka plan gereken ikon ve dekorlarda alfa kanallı, tercihen kayıpsız WebP kullanılmalı.
- Ekran arka planları ve büyük panellerin boyutu hedef ekran oranına göre hazırlanmalı.
- Coin, skor, seviye, hedef ve ödül gibi değişken sayılar görsele yazılmamalı; uygulama metni olarak kalmalı.
- Buton görsellerinde yazı kullanmak yerine mümkünse yazıyı Android tarafında tutmak, farklı dil ve erişilebilirlik açısından daha esnek olur.
- Dosya adları küçük harf ve snake_case biçiminde olmalı.
- Uzak asset olarak indirilecek oyun/UI görselleri sunucudaki `tokıboom/assets/images/` klasöründe yalnızca WebP biçiminde tutulmalı ve manifest üzerinden yayımlanmalı. PNG kaynak dosyası veya sunucu tarafında dönüştürme adımı kullanılmamalı. Yeni bir görsel ekleneceğinde optimize edilmiş WebP doğrudan bu klasöre yüklenmeli ve dosya adı `tokıboom/api/assets.php` içindeki `assetNames` listesine eklenmeli. Yerel Android ikonları ve layout görselleri `app/src/main/res/` altında, Android resource adlandırma kurallarına uygun tutulmalı. Uzak asset'ler APK içindeki `app/src/main/assets/images/` klasörüne kopyalanmamalı.
- Oyun döngüsünde kullanılan bitmap'ler önceden yüklenmeli ve önbelleğe alınmalı.
- Mevcut kristal setiyle aynı ışık yönü, malzeme hissi, kenar parlaklığı ve mor/altın renk dili korunmalı.

---

## 12. Kısa karar özeti

İlk etapta en fazla fayda sağlayacak işler:

- Coin sayacına görsel çerçeve eklemek, rakamı dinamik bırakmak.
- Cüzdanım butonunu mevcut oyun sanatına uygun bir ikonla yenilemek.
- Oyun HUD'ındaki metriklere tutarlı ikonlar eklemek.
- Oyun tahtasına yalnızca dış çerçeve ekleyerek taş alanını sade tutmak.
- Sonuç ekranında kazanma/kaybetme ve ödül alanlarını görsel olarak ayırmak.

**Not:** Bu doküman görsel planıdır. Yeni asset üretimi, kod entegrasyonu ve GitHub Actions derlemesi ayrı işlerdir.


## Server-side original artwork workflow

- Original image sources belong in `tokıboom/assets/orijinal/`; this folder may contain PNG source artwork and already-WebP images.
- The server deploys these files to `assets/orijinal/`, where direct HTTP access is denied by `.htaccess`.
- The protected conversion endpoint converts PNG sources to WebP with PHP GD and validates/copies already-WebP sources into `assets/images/` using temporary files and atomic replacement.
- The Android app downloads allow-listed WebP files from `api/assets.php`, verifies each file's size and SHA-256, and stores them in app-private cache.
- Only the Android launcher artwork remains bundled locally; tiny form and delete icons are Android vector drawables. Large background and logo artwork is loaded from the verified remote cache.
