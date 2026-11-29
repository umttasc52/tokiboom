# TokıBoom — Devam Notları / Yeni Sohbet İçin

Bu notlar yeni sohbet açıldığında projeyi **tam kaldığımız yerden** devam ettirmek için güncellendi. Kullanıcı Türkçe, samimi ve doğrudan çalışma tarzını tercih ediyor.

## Repo ve çalışma kuralları
- GitHub: `umttasc52/tokiboom`, branch: `main`
- Android kaynakları: `app/`; package: `com.app.tokiboom`
- PHP website/API/admin: `tokıboom/` (dotless/dotted i karakterini dikkatle kullan)
- Admin paneli, admin hesabı ve veritabanı tablolarını silme/bozma. SQL'de admin kaydını koru.
- Kullanıcı Android kaynaklarını CodeAssist IDE'de düzenleyip/test ediyor.
- Kullanıcı doğrudan GitHub üzerinde uygulanmasını ve **PHP/web değişiklikleri için otomatik FTP deploy** istiyor.
- Android kodu değişince APK üretmeye çalışma, APK build/CI çalıştırma veya kullanıcı istemeden APK artifact üretme. Kullanıcı CodeAssist'te build/test yapacak. İleride açıkça APK/build doğrulaması isterse o zaman yap.
- FTP deploy sadece `tokıboom/**` değişikliklerinde tetiklenmeli; Android, notes veya diğer kök dosyaları değişince FTP çalışmamalı.
- Commit/deploy sonucu doğrulanmadan başarılı olduğunu söyleme. Admin veya DB için riskli değişiklikte yedek ve koruma öncelikli.

## Kaldırılan özellik
- Başarımlar özelliği Android menüsünden ve ekranından, Android oyun açılışındaki otomatik isteklerden, Manifest/Config/strings kaynaklarından, PHP API'dsinden ve ortak kullanıcı sorgusundan kaldırıldı.
- Admin sayfalarında başarımlar bağlantısı veya işlevi bulunmadı; admin kodu değişmedi.
- Başarımlara ait kullanılmayan rocket/medal/lightning görselleri kaldırıldı. `trophy_3d` oyun kazanma penceresinde kullanıldığı için korundu.
- Canlı veritabanındaki eski `achiev_1`, `achiev_2` ve `achiev_3` alanlarına dokunulmadı; SQL migration veya kullanıcı verisi silme yapılmadı.

## Mevcut durum: Game Over / Level Complete akışı uygulanıyor
Kullanıcının onayladığı tasarım ve iş mantığı:

### Game Over / Level tamamlandı ekranı
Oyunun mevcut görsel tasarımına uygun, mavi/metal çerçeveli oyun butonları ve mevcut font/stil kullanılmalı; sıradan Android button görünümü oluşturma. Mevcut layout, görseller, panel ve banner yerleşimini koruyup uygun düzenle:
1. **SONRAKİ LEVEL** — ana ve belirgin buton.
2. **2X PUANI AL — REKLAM İZLE** — ayrı bonus butonu, yalnız isteğe bağlı rewarded ad.
3. **MENÜ** — ikincil buton.
- Başarı/normal kazanılan puan ekranın mevcut üst bölümünde görünmeli.
- Banner mevcut uygun alt yerleşiminde kalmalı.

### Reklam ve puan davranışı
- **Next Level butonu:** Kullanıcı tıklayınca interstitial geçiş reklamını dene. Reklam hazırsa göster; kapanınca sonraki level'a geç. Reklam yüklenmemiş/ gösterilememişse bekletmeden sonraki level'a geç. Reklamın olmaması level ilerlemesini kilitlememeli.
- **2X puan butonu:** Kullanıcı isteğe bağlı rewarded reklamı izler. Reward callback doğrulanırsa puan iki katına çıkar (normal level puanı + aynı miktarda bonus). Reklam tamamlanmazsa bonus verme. Normal level ilerlemesi ve normal ödül rewarded reklama bağımlı olmamalı.
- Bu iki reklam türü/buton tamamen ayrı akışlar olacak.
- Puan/claim güvenliği backend/PHP tarafında doğrulanmalı; istemciden doğrudan puan yazılmasına güvenme. Bonus claim için sunucu tarafında idempotency/attempt ve ledger düzeni kullan; mevcut ödül/ledger tablolarını koru.
- Rewarded ad yüklenmedi diye oyuncu level/normal ödül akışında kilitlenmesin.
- Mevcut sorunlardan biri ödül attempt aktif/çakışma ve game start/claim akışında takılma; Android ve PHP'yi birlikte incele. Veritabanını topluca temizleme, admin/tablo silme veya canlı kayıtları sıfırlama yapma.

## Reklam ID'leri (kullanıcı sağladı, production)
- AdMob App ID: `ca-app-pub-2680848791349501~6193862544`
- Banner: `ca-app-pub-2680848791349501/6488268059`
- Interstitial: `ca-app-pub-2680848791349501/2325982561`
- Rewarded: `ca-app-pub-2680848791349501/3254378863`
- Bunlar daha önce Android string kaynaklarına eklenmişti; mevcut branch dosyalarını kontrol ederek doğrula.

## İlgili kaynak dosyalar
- `app/src/main/java/com/app/tokiboom/activities/GameOverActivity.java`
- `app/src/main/res/layout/activity_game_over.xml` (ve varsa ilişkili Game Over layout/drawable)
- `app/src/main/java/com/app/tokiboom/util/AdsManager.java`
- `app/src/main/java/com/app/tokiboom/activities/GameActivity.java`
- `tokıboom/api/gameRewardStart.php`
- `tokıboom/api/gameRewardClaim.php`
- `tokıboom/api/gameRewardCancel.php`
- `tokıboom/includes/game-reward.php` (ve ilgili reward/helper dosyaları)
- `tokıboom/` içindeki game/level/points API'leri ve DB schema
- `strings.xml`, layout/drawable ve ad wiring.

## URL / hosting
- Android Config API base URL yakın zamanda SevApp hosting'e güncellendi: `https://sevapp.store/tok%C4%B1boom`. Branch'teki gerçek `Config.java` dosyasını kontrol et, notu tek başına kaynak kabul etme.
- FTP deployment secrets GitHub Actions üzerinden yönetiliyor; secrets değerlerini kullanıcıdan chat'e isteme veya loga basma.
- Test endpoint geçmişte çalıştı, fakat her API/live deploy ayrı doğrulanmalı.
- Geçici test dosyaları varsa (root veya `tokıboom/` içindeki test.php/tests.php vb.) önce işlevsellik doğrulandıktan sonra temizle; admin, DB veya gerekli API dosyalarını silme.

## Önceki sorunlar / güvenli yaklaşım
- Signup sırasında hosting anti-bot/WAF challenge HTML'si JSON API cevabı yerine dönebiliyordu. Challenge kaynağı kesin belirlenmedi; genel güvenlik korumasını kapatma/bypass etme yerine hosting panelinde API'ye yönelik güvenli yapılandırma ve log incele.
- GameReward attempt takılma sorunu görüldü; attempt/claim/cancel lifecycle tutarlı olmalı, fail-safe normal level progression reklamdan bağımsız.
- Error logger Android'de cihazdaki `/storage/emulated/0/app` klasörüne log yazma için oluşturulmuştu; Scoped Storage/izin davranışını ayrıca test et.
- SQL temizleme/dump çalışmasında admin hesabı ve mevcut tablolar korunmalı. Canlı SQL'e destructive import önermeden önce yedek ve schema/işlem incelemesi.
- Privacy/KVKK kapsamlı incelemesi daha sonra; şu an game-over akışı öncelikli.

## Uygulama sonrası durum ve kalan adımlar
- 2026-11-30 tarihinde Game Over akışı `main` dalında düzenlendi: normal level ödülü ekran açılır açılmaz reklamdan bağımsız claim edilir; ana buton Sonraki Level, ayrı buton isteğe bağlı 2X bonus, üçüncü buton Menü.
- Başarılı Next Level tıklamasında interstitial denenir; reklam hazır değilse/gösterilemezse level geçişi beklemeden sürer.
- `AdsManager.showRewardsAs(token, ...)` AdMob SSV `custom_data` değerine oyun attempt token'ını ekler. İstemci callback'i tek başına bonus puan yazmaz.
- `tokıboom/api/gameRewardSsv.php` AdMob'un imzalı SSV isteğini ECDSA/OpenSSL ile doğrular; mevcut `game_reward_attempts`, `game_reward_ledger`, `users` ve `account_ledger` tablolarını kullanır. Bonus attempt başına idempotency anahtarıyla yalnızca bir kez yazılır. Yeni tablo/migration oluşturulmadı.
- `tokıboom/api/gameRewardBonusStatus.php` giriş yapmış oyuncunun bonus durumunu sorgulamak için eklendi. Android doğrulama tamamlanana kadar durumu sorgular; bonus geç gelirse butondan tekrar kontrol edilebilir.
- **AdMob panelinde SSV callback yapılandırması henüz kullanıcı tarafından yapılmalı:** Rewarded ad unit için callback URL olarak `https://sevapp.store/tok%C4%B1boom/api/gameRewardSsv.php` tanımlanıp AdMob'un doğrulama testiyle onaylanmalı. Bu yapılmadan SSV bonusu sunucuya ulaşmaz ve ekranda beklemede kalır.
- PHP dosyaları için yerel PHP 8.4 syntax lint yapıldı. FTP yayın tetikleyicisi `tokıboom/**` yollarıyla eşleşir; gerçek hosting deploy sonucunu ayrıca doğrula. Canlı API/SSV testi henüz yapılmış sayılmaz.
- Android build/APK oluşturulmadı; kullanıcı CodeAssist'te derleyip test edecek.
- Yeni sohbette önce bu dosyayı ve `main` dalındaki ilgili kaynakları tekrar oku; AdMob SSV ayarı ile canlı bonus testini tamamla. Admin/veritabanı/kullanıcı kayıtlarına dokunma; APK üretme.
