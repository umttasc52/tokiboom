# TokıBoom

## Proje
- GitHub: `umttasc52/tokiboom`
- Android uygulaması: `app/` — Java/XML, uygulama dili İngilizce kalacak.
- Web sitesi, PHP API ve admin paneli: `tokıboom/` — klasör adındaki noktasız `ı` karakterini değiştirme.
- Hosting: SevApp.
- Admin hesabı korunacak; admin kullanıcı kaydı veya giriş bilgileri silinmeyecek/değiştirilmeyecek.

## Çalışma şekli
- Değişiklikten önce `main` dalındaki güncel dosyayı ve SHA değerini kontrol et.
- Küçük ve kontrollü değişiklikler yap; aynı dosyaya paralel düzenleme yapma.
- Sorunu kök nedeninden çöz; ilgili Android ve PHP davranışlarını birlikte kontrol et.
- Uygulamanın görünen dili İngilizce kalacak.
- `tokıboom/includes/config.php`, sunucu sırları ve kimlik bilgileri değiştirilmez; repoya veya dağıtıma eklenmez.
- Canlı kullanıcı, admin, bakiye, oyun ödülü, ödeme ve çekim kayıtları korunur. Kullanıcı açıkça istemedikçe silme veya değiştirme.
- SQL migration'larını canlı veritabanında otomatik çalıştırma. Önce mevcut şemayla karşılaştır; gerekli değişikliği ayrı ve güvenli migration olarak hazırla.
- Düzeltilen ve test edilen sorunları bu dosyadan kaldır. Yalnızca gerçekten açık kalan işleri yaz; tamamlanan/tamamlanmayan iş listeleri veya uzun açıklamalar tutma.
- PHP/Android değişikliklerini birleştirmeden önce ilgili CI ve testleri çalıştır.
- Deploy başarılı demeden önce GitHub Actions dağıtım sonucunu doğrula.
- Kullanıcı açıkça main'e birleştirme veya deploy istediğinde gereksiz onay isteme; veri kaybı riski varsa önce dur ve açıkça belirt.

## Android Build
- Workflow: `.github/workflows/android-build.yml`
- Build ortamı: JDK 17, Android SDK 37, Gradle.
- CI komutu: `./gradlew --no-daemon :app:assembleDebug :app:testDebugUnitTest`
- CI, debug APK'yı `TokıBoom-debug-apk` artifact'i olarak yükler.
- Android kodu veya oyun kuralları değiştiğinde debug build ve unit testleri doğrula.
- Release imzalama ve mağaza yayını, kullanıcı açıkça istemedikçe yapılmaz.
