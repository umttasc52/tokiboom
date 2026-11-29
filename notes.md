# TOKIBOOM — Proje Notları

Son güncelleme: 29.11.2026

## 1. Proje bilgileri

| Alan | Değer |
|---|---|
| Oyun adı | **TokıBoom** |
| Android paket adı | `com.app.tokiboom` |
| Web sitesi | https://mobilprof.gt.tc |
| Admin paneli | https://mobilprof.gt.tc/tok%C4%B1boom/ |
| Android API kök adresi (yapılandırılmış) | `https://mobilprof.gt.tc/tok%C4%B1boom` |
| GitHub deposu | https://github.com/umttasc52/VOPNIRA-admin |
| Ana dal | `main` |
| Android proje dizini | Depo kökü |
| Android modülü | `app/` |
| Android geliştirme ortamı | Android telefonda CodeAssist IDE |

## 2. Çalışma kuralları

- Android projesi CodeAssist IDE ile telefonda açılır, düzenlenir ve derlenir.
- Değişiklik öncesinde ilgili Java/Kotlin, XML, manifest, Gradle ve backend dosyaları birlikte kontrol edilir.
- FTP, veritabanı ve imzalama sırları kaynak koda veya Git deposuna yazılmaz.
- Bir iş, yalnızca kodu yazıldığı için tamamlanmış sayılmaz; gereken derleme ve çalışma testleri de yapılmalıdır.
- Android'de bekleyen teknik işler ve test ölçütleri `APP.md` dosyasında tutulur. Bu dosyada tamamlanmış işler için geçmiş listesi tutulmaz.

## 3. Android yapılandırması

- Android Gradle projesi depo kökündedir; uygulama modülü `app/` klasöründedir.
- `app/build.gradle` içindeki `namespace` ve `applicationId`, Android manifestindeki paket bildirimi ve Java paket bildirimleri `com.app.tokiboom` olarak güncellendi.
- Java kaynak dosyaları henüz eski klasör yolunda (`app/src/main/java/com/example/match3game2/`) duruyor olabilir; kaynak kod paket bildirimleri yeni paket adını kullanır. Derleme öncesi/sonrası dosya yolları da yeni paket yapısına taşınıp doğrulanmalı.
- API adresi için varsayılan değer `https://mobilprof.gt.tc/tok%C4%B1boom` olarak yapılandırıldı. Gradle `vopniraApiBaseUrl` özelliği veya `VOPNIRA_API_BASE_URL` ortam değişkeniyle farklı HTTPS adresi verilebilir.
- Bu yol, bilinen admin paneli yolu ve depodaki `tokıboom/` backend dizinine göre yapılandırıldı. Web aracıyla canlı hosting'e erişim doğrulanamadı; gerçek cihazdan API bağlantısı testi hâlâ gerekli.

## 4. Hosting ve FTP dağıtımı

- Dağıtım iş akışı: `.github/workflows/ftp-deploy.yml`
- `main` dalına push veya elle başlatma FTP dağıtımını tetikler.
- Dağıtımdan önce PHP syntax kontrolü ve admin JavaScript dosyaları için Node syntax kontrolü çalışır.
- Workflow `app/`, Gradle/Android geliştirme dosyaları, `DATABASE/**`, `.github/**`, Git metadata, `README*`, `includes/config.php` ve log dosyalarını FTP aktarımından hariç tutar.
- `notes.md` ve `APP.md` kullanıcının hosting üzerinden okuyabilmesi için FTP aktarımına dahildir.
- `tokıboom/includes/config.php` sunucuda gizli yapılandırma olarak tutulur; Git'e eklenmemeli veya dağıtım sırasında üzerine yazılmamalıdır.
- Push yapılması tek başına dağıtımın başarılı olduğunu göstermez. GitHub Actions çalışmasının sonucu ayrıca kontrol edilmelidir.

## 5. Açık işler

- Ödül sistemi veritabanı migration'ının ve canlı tabloların durumunu kontrol et. Kullanıcı migration'ın daha önce yapıldığını hatırlıyor; mevcut depoda SQL dosyası bulunmadığından canlı şema üzerinden doğrulama gerekli.
- Android debug derlemesi ve gerçek cihaz testleri.
- Ödül akışının canlı/test backend ile uçtan uca doğrulanması.
- Release imzalama ve yayın hazırlığı.
- İstemcide belirlenen oyun kazanma sonucuna karşı anti-hile yaklaşımının kararlaştırılması.

Açık işlerin ayrıntısı ve tamamlanma ölçütleri: [APP.md](APP.md).
