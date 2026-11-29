# TOKIBOOM — Proje Notları

Son güncelleme: 29.11.2026

## 1. Proje bilgileri

| Alan | Değer |
|---|---|
| Oyun adı | **TokıBoom** |
| Onaylanan Android paket adı | `com.app.tokiboom` |
| Mevcut Android paket adı | `com.example.match3game2` |
| Web sitesi | https://mobilprof.gt.tc |
| Admin paneli | https://mobilprof.gt.tc/tok%C4%B1boom/ |
| GitHub deposu | https://github.com/umttasc52/VOPNIRA-admin |
| Ana dal | `main` |
| Android proje dizini | Depo kökü |
| Android modülü | `app/` |
| Android geliştirme ortamı | Android telefonda CodeAssist IDE |

## 2. Çalışma kuralları

- Android projesi CodeAssist IDE ile telefonda açılır, düzenlenir ve derlenir.
- Değişiklik öncesinde ilgili Java/Kotlin, XML, manifest, Gradle ve backend dosyaları birlikte kontrol edilir.
- Gerçek API adresi doğrulanmadan tahminî veya eski demo adresi kullanılmaz.
- FTP, veritabanı ve imzalama sırları kaynak koda veya Git deposuna yazılmaz.
- Bir iş, yalnızca kodu yazıldığı için tamamlanmış sayılmaz; gereken derleme ve çalışma testleri de yapılmalıdır.
- Android'de bekleyen teknik işler ve test ölçütleri `APP.md` dosyasında tutulur. Bu dosyada tamamlanmış işler için geçmiş listesi tutulmaz.

## 3. Android yapılandırması

- Android Gradle projesi depo kökündedir; uygulama modülü `app/` klasöründedir.
- Mevcut `app/build.gradle` içinde `namespace` ve `applicationId` hâlâ `com.example.match3game2` değerindedir.
- Onaylanan yeni paket adı `com.app.tokiboom` değeridir; paket değişikliği henüz yapılmamıştır.
- `app/build.gradle`, API adresini `vopniraApiBaseUrl` Gradle özelliğinden veya `VOPNIRA_API_BASE_URL` ortam değişkeninden alır ve HTTPS ister.
- Canlı API'nin tam kök adresi/alt dizini henüz doğrulanmadığından sabit bir API adresi bu notlara yazılmamıştır.

## 4. Hosting ve FTP dağıtımı

- Dağıtım iş akışı: `.github/workflows/ftp-deploy.yml`
- `main` dalına push veya elle başlatma FTP dağıtımını tetikler.
- Dağıtımdan önce PHP syntax kontrolü ve admin JavaScript dosyaları için Node syntax kontrolü çalışır.
- Workflow `app/`, Gradle/Android geliştirme dosyaları, `DATABASE/**`, `.github/**`, Git metadata, `README*`, `includes/config.php` ve log dosyalarını FTP aktarımından hariç tutar.
- `notes.md` ve `APP.md` bu hariç tutma kurallarına takılmaz; kullanıcının hosting üzerinden okuyabilmesi için FTP aktarımına dahildir.
- `tokıboom/includes/config.php` sunucuda gizli yapılandırma olarak tutulur; Git'e eklenmemeli veya dağıtım sırasında üzerine yazılmamalıdır.
- Push yapılması tek başına dağıtımın başarılı olduğunu göstermez. GitHub Actions çalışmasının sonucu ayrıca kontrol edilmelidir.

## 5. Açık işler

Aşağıdaki işler henüz tamamlanmış kabul edilmemelidir:

- Android paket adının `com.app.tokiboom` olarak değiştirilmesi.
- Canlı API kök adresinin ve varsa alt dizinin doğrulanması.
- Ödül sistemi için gerekli SQL migration dosyasının hazırlanması/geri getirilmesi ve veritabanı şemasının doğrulanması. Önceki notlarda belirtilen `DATABASE/upgrade-game-reward-security.sql` dosyası mevcut `main` dalında bulunamadı.
- Android debug derlemesi ve gerçek cihaz testleri.
- Ödül akışının veritabanı hazırlandıktan sonra uçtan uca doğrulanması.
- Release imzalama ve yayın hazırlığı.
- İstemcide belirlenen oyun kazanma sonucuna karşı anti-hile yaklaşımının kararlaştırılması.

Açık işlerin ayrıntısı ve tamamlanma ölçütleri: [APP.md](APP.md).

