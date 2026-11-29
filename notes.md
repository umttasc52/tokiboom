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

## Otomasyonlar (şu anki workflow durumu)
- `.github/workflows/ftp-deploy.yml`: push trigger `main` + `tokıboom/**` path filter. PHP lint ve admin JS check yapıp FTP deploy ediyor. Android/`app/**`, notes ve test dosyaları FTP exclude listesinde.
- `.github/workflows/android-build.yml`: mevcut dosyada app kaynaklarına push/PR olunca otomatik APK debug build ve artifact üretiyor. Kullanıcı gereksiz APK build istemiyor: **bu workflow'u push/PR otomatik triggerlarından çıkarıp yalnız manuel `workflow_dispatch` bırak** (workflow dosyasına değişiklik yapıldığında da otomatik build olmasın). Yeni sohbetin ilk işlerinden biri bu ayarı GitHub'da uygulamak.
- `.github/workflows/php-lint.yml`: mevcut durumunu incele; PHP lint işlemi deploy workflow'undan bağımsız şekilde gereksiz/çakışan tetikleme yapıyorsa koruyarak gözden geçir.

## Şu anda yapılacak iş: Game Over / Level Complete akışını düzeltmek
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

## İlk incelemede açılacak dosyalar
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

## Yeni sohbet için görev sırası
1. Bu notes.md'yi oku; mevcut main branch dosyalarını fetch ederek güncelliğini doğrula.
2. Android build workflow'un push/PR otomatik triggerlarını kapat; sadece manuel workflow_dispatch bırak. Kullanıcının istemediği APK build/artifact oluşturma.
3. GameOver ekranı, AdsManager ve PHP reward lifecycle'ını ayrıntılı incele.
4. Mevcut oyun tasarımına uygun Next Level + 2X reward + Menu butonlarını ve bağımsız reklam akışlarını uygula; backend güvenli bonus ödülünü tasarla/uygula.
5. PHP/API dosyalarında değişiklik varsa commit push sonrası FTP deploy workflow'unu izle ve gerçekten başarılı olduğunu doğrula. Android-only değişiklikler FTP deploy tetiklememeli.
6. Android kaynak değişikliklerini commit et, fakat build/APK üretme. Kullanıcı CodeAssist'te test edecek.
7. Test sonuçlarına göre devam et; admin, SQL ve canlı kullanıcı verilerini koru.
