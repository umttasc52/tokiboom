# Android Uygulaması — Açık İşler

Son güncelleme: 29.11.2026

Bu dosyada yalnızca henüz tamamlanmamış Android işleri tutulur. Genel proje bilgileri için `notes.md` dosyasına bak.

## APP-001 — Ödül sistemi veritabanı migration dosyasını ve canlı şemayı doğrula

- **Durum:** Kontrol bekliyor.
- **Mevcut backend uç noktaları:** `tokıboom/api/gameRewardStart.php`, `tokıboom/api/gameRewardClaim.php` ve `tokıboom/api/gameRewardCancel.php`.
- **Önemli bulgu:** Önceki notlarda belirtilen `DATABASE/upgrade-game-reward-security.sql` dosyası mevcut `main` dalında bulunamadı. Kullanıcının migration'ı daha önce uygulamış olabileceği bilgisi var; bu henüz doğrulanmadı.
- **Yapılacak:** Önce canlı veritabanında `game_reward_attempts` ve `game_reward_ledger` tablolarının, gerekli alan/indekslerin varlığını kontrol et. Eksikler varsa yedek alıp migration'ı güvenli biçimde uygula. Mevcut tablolar tam ise migration'ı tekrar çalıştırma.
- **Tamamlanma ölçütü:** Canlı veritabanı şeması ve uygulama sonucu kanıtla doğrulanmalı; gereksiz ikinci migration çalıştırılmamalı.

## APP-002 — Android derleme ve uçtan uca testleri tamamla

- **Durum:** Bekliyor.
- **Geliştirme ortamı:** Android telefondaki CodeAssist IDE.
- **Yapılacak:** Gradle senkronizasyonu ve debug APK derlemesi yap.
- **Test kapsamı:** Giriş, profil yenileme, oyun başlatma, kazanma/kaybetme, ödül talebi, aynı talebin tekrarı, geçersiz kimlik bilgileri, süresi dolan deneme, deneme iptali, bağlantı kesilmesi ve bakiye/seviye tutarlılığı.
- **Tamamlanma ölçütü:** Testler gerçek Android cihazında ve uygun test/canlı backend ortamında sonuçlarıyla kaydedilmeli.

## APP-003 — Release imzalama ve yayın hazırlığı

- **Durum:** Bekliyor.
- **Yapılacak:** Release APK/AAB ayarlarını, sürüm numarasını ve imzalama yöntemini belirle. İmzalama anahtarını güvenli ve yedekli sakla; Git deposuna koyma.
- **Tamamlanma ölçütü:** İmzalı release paketi üretilebilmeli ve kurulum/güncelleme testi yapılmalı.

## APP-004 — Oyun kazanma doğrulamasının güvenlik sınırını ele al

- **Durum:** Açık güvenlik riski.
- **Mevcut sınır:** Match-3 kazanma sonucu istemcide belirleniyor. Sunucu token'ı ve tek seferlik ödül talebi, tekrar kullanımını ve istemciden keyfî puan gönderilmesini sınırlar; ancak oyunun gerçekten kazanıldığını tek başına kanıtlamaz.
- **Karar/yapılacak:** Yayına çıkmadan önce sunucu tarafından doğrulanabilir oyun olayları tasarla veya bu riski bilerek kabul eden açık bir anti-hile politikası belirle.
- **Tamamlanma ölçütü:** Güvenlik yaklaşımı belirlenip uygulanmalı veya kabul edilen risk olarak belgelenmeli.

---

Yeni bir Android işi eklendiğinde yalnızca hâlâ açık olduğu doğrulanan maddeler burada tutulmalı. Tamamlanan madde, doğrulama kanıtı kaydedildikten sonra bu dosyadan tamamen silinmeli.
