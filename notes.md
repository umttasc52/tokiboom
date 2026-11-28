# TOKIBOOM — Proje Notları

Son güncelleme: 29.11.2026

## 1. Proje kimliği

| Alan | Değer |
|---|---|
| Oyun adı | **TokıBoom** |
| Android paket adı (onaylanan) | `com.app.tokiboom` |
| İlk talep edilen paket adı | `com.app.tokıboom` |
| Web sitesi | https://mobilprof.gt.tc |
| Admin paneli | https://mobilprof.gt.tc/admin |
| Android geliştirme ortamı | Android telefonda **CodeAssist IDE** |
| Kaynak kod deposu | https://github.com/umttasc52/VOPNIRA-admin |
| Android kaynak klasörü | `uygulama/` |

### Paket adı kararı

Kullanıcı, Android uyumluluğu için önerilen `com.app.tokiboom` paket adını onayladı. İlk yazılan `com.app.tokıboom` adındaki Türkçe noktasız `ı` karakteri yerine ASCII `i` kullanılacak. Bundan sonraki Android geliştirme ve yapılandırma çalışmalarında esas paket adı `com.app.tokiboom` olacaktır. Projedeki mevcut `applicationId`, manifest ve ilgili paket bildirimleri henüz bu karara göre güncellenmiş sayılmaz; kod tarafındaki değişiklik ayrıca yapılmalı ve derleme ile doğrulanmalıdır.

## 2. Yönetim ve geliştirme şekli

- Android uygulaması Android telefon üzerinden CodeAssist IDE ile açılacak, düzenlenecek ve derlenecek.
- Bilgisayar zorunlu geliştirme ortamı olarak kabul edilmeyecek.
- Kod değişikliklerinde mevcut proje yapısı korunacak; dosyalar ve Gradle ayarları CodeAssist IDE'nin desteklediği Android/Gradle sürümleriyle uyumlu tutulacak.
- Her değişiklikten önce ilgili Java/Kotlin, XML, manifest, Gradle ve backend dosyaları birlikte incelenecek.
- Bir özellik tamamlandı denmeden önce CodeAssist üzerinde derleme ve mümkünse gerçek cihaz testi yapılacak.
- Gizli anahtarlar, FTP parolaları, veritabanı parolaları ve imzalama anahtarları Git deposuna eklenmeyecek.

## 3. Web sitesi ve API

- Ana web sitesi: `https://mobilprof.gt.tc`
- Yönetim paneli: `https://mobilprof.gt.tc/admin`
- Android uygulamasının API adresi bu alan adının gerçek yayın dizinine göre yapılandırılmalı.
- API kök adresi tahmin edilerek veya eski demo sunucusu kullanılarak sabitlenmemeli.
- Android Gradle yapılandırması `vopniraApiBaseUrl` veya `VOPNIRA_API_BASE_URL` üzerinden HTTPS adresi bekler.
- Örnek derleme parametresi (gerekli alt dizin doğrulandıktan sonra):
  `./gradlew assembleDebug -PvopniraApiBaseUrl=https://mobilprof.gt.tc`
- API uç noktaları kullanılmadan önce alan adında gerçekten mevcut oldukları ve doğru veritabanına bağlandıkları test edilmeli.

## 4. Android uygulama ve ödül sistemi — mevcut teknik notlar

Android kaynakları depoda `uygulama/` klasöründe bulunur. Önceki entegrasyon çalışmasında:

- Uygulama içindeki eski CodeCanyon Verify Purchase kontrolü kaldırıldı.
- Başarım kaydetme isteği, backend'in mevcut e-posta/şifre doğrulama sözleşmesine göre düzeltildi.
- Ödül akışı sunucu tarafında başlatma ve talep etme uç noktalarına taşındı.
- Oyun denemesi token'ı, sunucu tarafından hesaplanan puan ve seviye ilerlemesi kullanılıyor.
- Deneme iptali için `api/gameRewardCancel.php` eklendi.
- Eski `api/points.php` ve `api/userLevel.php` ödül değişikliği yapan güvenli olmayan akış olarak kullanılmamalı; mevcut backend sürümünde devre dışı bırakılmıştır.
- Ödül sistemi için gereken SQL migration dosyası `DATABASE/upgrade-game-reward-security.sql` konumundadır.

**Canlıya geçiş ön koşulu:** SQL migration, doğru canlı veritabanının yedeği alındıktan ve şema uyumluluğu kontrol edildikten sonra veritabanına uygulanmalıdır. Bu işlem FTP ile otomatik yapılmaz. Migration uygulanmadan ödül API'lerinin çalıştığı varsayılmamalıdır.

**Güvenlik sınırı:** Oyun kazanma sonucu hâlâ istemci tarafında belirlenmektedir. Token ve tek seferlik talep tekrar ödül/puan gönderimini zorlaştırır; ancak çevrimdışı oyunun gerçekten kazanıldığını tek başına kanıtlamaz.

## 5. GitHub ve FTP dağıtımı

- Ana dal: `main`
- Depo: `umttasc52/VOPNIRA-admin`
- `.github/workflows/ftp-deploy.yml`, `main` dalına push yapıldığında FTP dağıtımı başlatır.
- Workflow, PHP dosyalarını dağıtımdan önce syntax kontrolünden geçirir.
- Workflow kök dizini FTP'ye aktarır; `DATABASE/**`, `.github/**`, Git metadata ve bazı dokümantasyon dosyaları hariç tutulur.
- `uygulama/` klasörü mevcut workflow dışlama listesinde değildir. Bu nedenle Android kaynak klasörünün hosting FTP alanına aktarılması beklenir. Hostingin web kökünde kaynak kodun doğrudan ziyaretçilere açılmaması için FTP hedefi ve web sunucusu erişim kuralları ayrıca kontrol edilmelidir.
- Bir push işlemi, deploy'un başarılı olduğu anlamına gelmez. GitHub Actions çalışmasının yeşil başarı sonucu doğrulanmalıdır.

## 6. CodeAssist IDE ile çalışma kontrol listesi

1. GitHub deposunun güncel `main` dalını CodeAssist IDE'ye al.
2. Android proje kökü olarak `uygulama/` klasörünü aç.
3. CodeAssist'in Android SDK ve Gradle gereksinimlerini kontrol et.
4. **Onaylanan paket adı:** `com.app.tokiboom`. Mevcut `applicationId`, manifest ve paket bildirimlerini bu adla eşleştir.
5. Canlı HTTPS API adresini yerel Gradle yapılandırmasına ekle; gizli değerleri kaynak koda yazma.
6. Gradle senkronizasyonu yap ve önce debug APK derle.
7. Giriş, kayıt, profil, oyun başlatma, kazanma/kaybetme, ödül talebi, tekrar talep, iptal ve bağlantı hatalarını gerçek cihazda test et.
8. Başarılı testlerden sonra değişiklikleri Git'e kaydet ve `main` dalına gönder.
9. FTP deploy sonucunu GitHub Actions'tan doğrula.
10. Release APK/AAB üretilecekse imzalama anahtarını güvenli ve yedekli şekilde sakla; depoya yükleme.

## 7. Henüz doğrulanması gerekenler

- [x] Android paket adı kararı kullanıcı tarafından onaylandı: `com.app.tokiboom`.
- [ ] Android kaynak kodundaki `applicationId`, manifest ve paket bildirimleri yeni adla güncellenecek ve derlemeyle doğrulanacak.
- [ ] CodeAssist IDE üzerinde mevcut Android projesinin Gradle senkronizasyonu ve debug APK derlemesi yapılacak.
- [ ] Gerçek API kök adresi ve varsa alt dizin doğrulanacak.
- [ ] Canlı veritabanı yedeği alınacak ve ödül SQL migration uygulanıp tablolar doğrulanacak.
- [ ] Giriş/kayıt ve ödül akışları gerçek cihaz ve canlı/staging backend ile test edilecek.
- [ ] Hosting FTP hedefinde Android kaynak dosyalarının web üzerinden herkese açık olup olmadığı kontrol edilecek.
- [ ] Release imzalama ve mağaza yayın ayarları belirlenecek.

## 8. Değişiklik geçmişi

- **29.11.2026:** TokıBoom proje adı, ilk talep edilen paket adı, web sitesi, admin paneli ve Android geliştirme ortamı bilgileri kaydedildi. CodeAssist IDE'nin Android telefondan kullanılacağı çalışma kuralı eklendi.
- **29.11.2026:** Kullanıcının onayıyla Android paket adı `com.app.tokiboom` olarak netleştirildi. Kod tabanındaki paket adı değişikliği ayrı bir yapılacak iş olarak kaydedildi.
