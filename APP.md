# Android Uygulaması — Açık İşler

Son güncelleme: 29.11.2026

Bu dosyada yalnızca henüz tamamlanmamış Android işleri tutulur. Tamamlanmış uygulama değişiklikleri, eski çalışma kayıtları ve kapanmış maddeler listeden çıkarılmıştır. Genel proje bilgileri için `notes.md` dosyasına bak.

## APP-001 — Android paket adını güncelle

- **Durum:** Bekliyor.
- **Onaylanan paket adı:** `com.app.tokiboom`
- **Mevcut değer:** `com.example.match3game2`
- **Kontrol edilen yerler:**
  - `app/build.gradle` — `namespace` ve `applicationId`
  - `app/src/main/AndroidManifest.xml` — manifest paket bildirimi
  - `app/src/main/java/com/example/match3game2/` — Java paket bildirimleri ve ilgili referanslar
- **Yapılacak:** Tüm paket bildirimlerini ve gerekli kaynak yollarını yeni adla tutarlı hâle getir.
- **Tamamlanma ölçütü:** CodeAssist IDE'de Gradle senkronizasyonu ve debug derlemesi hatasız tamamlanmalı; uygulama cihazda açılmalı.

## APP-002 — Gerçek API adresini doğrula ve yapılandır

- **Durum:** Bekliyor.
- **Bilinen alan adı:** `https://mobilprof.gt.tc`
- **Belirsiz olan:** API'nin canlı sunucudaki tam kök adresi ve varsa alt dizini henüz doğrulanmadı. Admin panel adresinden API yolu tahmin edilmemeli.
- **Yapılandırma:** `app/build.gradle`, `vopniraApiBaseUrl` Gradle özelliğini veya `VOPNIRA_API_BASE_URL` ortam değişkenini bekliyor ve HTTPS zorunlu tutuyor.
- **Yapılacak:** Canlı sunucudaki gerçek API konumunu doğrula; adresi yerel Gradle yapılandırmasından ver. Gizli veya ortama özel değerleri Git'e ekleme.
- **Tamamlanma ölçütü:** Uygulama doğru canlı API'ye bağlanmalı; yanlış adres ve HTTP adresiyle derleme engellenmeli.

## APP-003 — Ödül sistemi veritabanı migration dosyasını hazırla ve uygula

- **Durum:** Bekliyor.
- **Mevcut backend uç noktaları:** `tokıboom/api/gameRewardStart.php`, `tokıboom/api/gameRewardClaim.php` ve `tokıboom/api/gameRewardCancel.php`.
- **Önemli bulgu:** Önceki notlarda belirtilen `DATABASE/upgrade-game-reward-security.sql` dosyası mevcut `main` dalında bulunamadı. Migration dosyası varmış gibi davranılmamalı ve canlı veritabanına uygulanmış kabul edilmemeli.
- **Yapılacak:**
  1. Backend kodu ve mevcut canlı veritabanı şeması karşılaştırılarak gerekli tablolar/indeksler için migration SQL'i oluştur veya doğru kaynaktan geri getir.
  2. Canlı veritabanının yedeğini al ve yedeğin geri yüklenebilir olduğunu doğrula.
  3. Migration'ı önce güvenli bir test veritabanında dene; ardından onaylı canlı veritabanına uygula.
  4. Gerekli tabloları, alanları, indeksleri ve yetkileri doğrula.
- **Tamamlanma ölçütü:** Migration dosyası depoda bulunmalı, şemayla uyumlu olmalı ve canlı veritabanındaki gerekli yapı doğrulanmalı.
- **Dağıtım notu:** `DATABASE/**` FTP'ye gönderilmez. SQL dosyası web köküne kopyalanmamalı; veritabanı aracı üzerinden kontrollü uygulanmalı.

## APP-004 — Android derleme ve uçtan uca testleri tamamla

- **Durum:** Bekliyor.
- **Geliştirme ortamı:** Android telefondaki CodeAssist IDE.
- **Yapılacak:** Gerçek HTTPS API adresi yapılandırıldıktan ve veritabanı hazırlandıktan sonra Gradle senkronizasyonu ve debug APK derlemesi yap.
- **Test kapsamı:** Giriş, profil yenileme, oyun başlatma, kazanma/kaybetme, ödül talebi, aynı talebin tekrarı, geçersiz kimlik bilgileri, süresi dolan deneme, deneme iptali, bağlantı kesilmesi ve bakiye/seviye tutarlılığı.
- **Tamamlanma ölçütü:** Testler gerçek Android cihazında ve uygun test/canlı backend ortamında sonuçlarıyla kaydedilmeli. Yalnızca kaynak kodun mevcut olması test edildiği anlamına gelmez.

## APP-005 — Release imzalama ve yayın hazırlığı

- **Durum:** Bekliyor.
- **Yapılacak:** Release APK/AAB ayarlarını, sürüm numarasını ve imzalama yöntemini belirle. İmzalama anahtarını güvenli ve yedekli sakla; Git deposuna koyma.
- **Tamamlanma ölçütü:** İmzalı release paketi üretilebilmeli ve kurulum/güncelleme testi yapılmalı.

## APP-006 — Oyun kazanma doğrulamasının güvenlik sınırını ele al

- **Durum:** Açık güvenlik riski.
- **Mevcut sınır:** Match-3 kazanma sonucu istemcide belirleniyor. Sunucu token'ı ve tek seferlik ödül talebi, tekrar kullanımını ve istemciden keyfî puan gönderilmesini sınırlar; ancak oyunun gerçekten kazanıldığını tek başına kanıtlamaz.
- **Karar/yapılacak:** Yayına çıkmadan önce sunucu tarafından doğrulanabilir oyun olayları tasarla veya bu riski bilerek kabul eden açık bir anti-hile politikası belirle.
- **Tamamlanma ölçütü:** Güvenlik yaklaşımı belirlenip uygulanmalı veya kabul edilen risk olarak belgelenmeli.

---

Yeni bir Android işi eklendiğinde yalnızca hâlâ açık olduğu doğrulanan maddeler burada tutulmalı. Tamamlanan madde, doğrulama kanıtı kaydedildikten sonra bu dosyadan tamamen silinmeli.
