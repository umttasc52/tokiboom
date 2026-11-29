# TokıBoom — Devam Notları (29 Kasım 2026)

Bu dosya yeni sohbet/oturumda projeyi kaldığı yerden sürdürmek için hazırlanmıştır. Kullanıcı Türkçe ve samimi ("kanka") iletişim tercih ediyor. İşi mümkün olduğunca doğrudan GitHub üzerinde yap; değişiklikleri açıkça doğrulamadan tamamlandı deme. Kullanıcı token/şifre gibi sırları sohbet içinde paylaşmamalı.

## Repo ve ortam
- Repo: `umttasc52/tokiboom`, ana dal `main`
- PHP yönetim paneli ve API: `tokıboom/` (dizin adında dotless/dotted i karakterine dikkat)
- Android kaynakları repo kökünde, `app/` modülü.
- Web/hosting adresi: `https://mobilprof.gt.tc/tok%C4%B1boom`
- Android API base URL bu köke yöneliyor.
- Kullanıcı Android kaynak kodunu CodeAssist IDE ile derleyip telefonda test ediyor.
- Admin hesabını/administrasyon işlevlerini silme veya bozma.
- Android paket kimliği `com.app.tokiboom` korunmalı.

## Önceki temizlik / değişiklikler
- AppLovin ve Unity mediation kaldırıldı; AdMob test reklamları kullanılıyor.
- Reward reklam ödülü yalnız ödül callback'i geldiğinde talep ediliyor.
- `SecureUserStore.java`: Android Keystore + AES-GCM ile credential saklama; eski plaintext SharedPreferences verisini migrate etme.
- Android manifest backup kapatıldı.
- Oyun ödül claim işlemi `account_ledger` kaydı da yazıyor (transaction).
- Branding TokıBoom olarak temizlendi; eski Candy Match 3 / VOPNIRA / Ibrahim Odeh referansları temizlenmişti.
- `tokıboom/DATABASE/2026-11-29_tokiboom_brand_update.sql` manuel migration: frontend id=1 ad/email güncellemesi; FTP ile otomatik çalışmaz. Admin silinmedi.
- Privacy policy/index düzenlendi; kapsamlı KVKK incelemesi daha sonra yapılacak.
- PHP lint, admin JS syntax ve FTP workflow geçmişte başarılı. Canlı site bağımsız olarak teyit edilmemiş, Android APK build/test henüz yapılmamıştı.

## Yakın geçmişte Android build sorunları
Önce CodeAssist build ekranında:
- `LoginActivity.java` ve `SignUpActivity.java`: `SecureUserStore.save(Context,String,String)` çağrısına `SendRequest` context verilmesi hatası.
- `BuildConfig.java`: API URL string literal bozuk.
Bunlar daha sonra başka değişikliklerle ilerletilmiş olabilir; mevcut repo durumunu yeniden kontrol et.

## Hata loglama (cihazda dosya)
Kullanıcı uygulamanın sorun loglarını cihazın `/storage/emulated/0/app` dizinine yazmasını istedi.
Log kaydı ekleme işlemi sırasında kaynaklara yanlışlıkla literal `\\n` escape dizileri (Java kodu içinde) yerleştirilmiş ve CodeAssist derleme hataları oluşmuştu. LoginActivity, SignUpActivity ve SplashActivity'de ilgili eklemeler temizlenmiş; son ekranda SplashActivity'deki iki syntax hatası için doğrudan GitHub main üzerinde commit yapıldı:
- Commit: `645564be42e70c53dc5c3c5dcd37c8ddb83ddedb`
- SplashActivity satırında literal `\\n` kaldırılıp gerçek satır sonlarıyla:
  `com.app.tokiboom.util.ErrorLogger.install(this);`
  `requestLogFolderAccess();`
  yazıldı.
- Bu commit henüz cihaz build'i ile doğrulanmadı.
- Kullanıcı CodeAssist'te repo güncellemesi çekip yeniden build yapmalı. Yeni hatalar varsa görüntü/log ile paylaşabilir veya GitHub üzerinden doğrudan inceleme yapılabilir.
- Android 11+ harici depolama erişim izinleri/Scoped Storage ve MANAGE_EXTERNAL_STORAGE gereksinimleri ayrıca doğrulanmalı. Log dosyasında parola, token, hassas kullanıcı verisi yazılmamalı.

## Son teşhis: kayıt (signup) HTTP yanıtı (önemli)
Kullanıcı uygulamayı yükledi, kayıt denemesi başarısız oldu. Ekran mesajı önce `false : 403`, sonra log dosyasında HTML/Javascript yanıtı.

Log örneği, [SIGNUP] Registration request failed:
- Yanıt JSON/PHP API cevabı değil.
- HTML içinde JavaScript challenge scripti (`aes.js`, cookie oluşturma), `This site requires Javascript to work, please enable Javascript...` ve redirect olarak `https://mobilprof.gt.tc/tok%C4%B1boom/api/register.php?i=1` yer alıyor.
- Bu bulgu, PHP register endpoint'in Android istemcisine normal API yanıtı vermek yerine hosting/CDN/anti-bot veya WAF challenge HTML'si döndürdüğünü kuvvetle düşündürüyor.
- Kesin olarak hangi koruma/servis (hosting WAF, Cloudflare, Imunify vb.) olduğunu henüz belirlemedik; log yalnız challenge gösteriyor.

### Kayıt sorunu için sonraki adımlar
1. Hosting/WAF/anti-bot güvenlik ayarlarını ve server loglarını kontrol et. API URL'leri (register.php, login.php, oyun/ödül endpointleri) JSON/API trafiği için uygun allowlist/istisna/koruma kuralıyla challenge'a takılmadan erişebilmeli; tüm site korumasını kapatmak yerine API endpointlerine özel güvenli ayar yap.
2. PHP API'lerinin Android isteklerinde gerçekten JSON döndürdüğünü doğrula (Content-Type, HTTP status, body); uygulama endpointlerini tarayıcı challenge HTML'sine yönlendirmemeli.
3. PHP'de gerekli auth, validation, rate-limit ve abuse korumasını koru. Anti-bot engelini genel olarak kaldırma; sadece uygun API trafiği için yapılandır.
4. API'de `register.php` ile başla, ardından `login.php` ve diğer API endpointlerini kontrol et.
5. Android tarafında response HTML veya beklenmeyen Content-Type geldiğinde HTML'yi kullanıcı toast'ına basmak yerine kısa anlaşılır mesaj göster ve ErrorLogger'a güvenli şekilde kaydet (hassas verileri redact et).
6. Backend düzeltilince signup, login, ödül, wallet ve game API'lerini cihazdan test et.

## Kullanıcının ertelenmiş işleri
- Android build/test ve hata loglama dosyası doğrulaması (son aşama/şimdi test sırasında).
- kapsamlı privacy/KVKK review (en son).
- SQL migration gerekirse phpMyAdmin üzerinden manuel uygulanmalı.
- AdMob test ID'leri gerçek reklam ID'lerine geçişten önce test.

## Çalışma yaklaşımı
- Önce GitHub main'deki gerçek dosyaları fetch edip mevcut durumlarını kontrol et; bu notları tek kaynak gibi varsayma.
- Kullanıcı açıkça deploy istediğinde PHP değişiklikleri için deploy workflow'unu doğrula; Android Java değişiklikleri FTP deployment değildir, APK build gerekir.
- GitHub'a commit atınca SHA belirt; build/deploy başarılarını workflow'da gerçekten kontrol et.
- Kullanıcı token'ını chat'e yapıştırmasını isteme.
