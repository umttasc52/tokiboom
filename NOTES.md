# KALICI ÇALIŞMA TALİMATLARI — SİLME / ÜZERİNE YAZMA

> **Bu bölüm proje çalışma sözleşmesidir.** Yeni not eklerken bu bölümü aynen koru. Kullanıcı açıkça değiştirmedikçe silme, kısaltma, yeniden yazma veya başka içerikle üzerine yazma. NOTES.md güncellenirken mevcut notlar korunmalı; yeni bilgiler eklenmeli veya ilgili madde dikkatlice güncellenmeli. Tam dosya yeniden oluşturulacaksa bu bölüm mutlaka başta tutulmalıdır.

## Proje ve canlı site
- Canlı web sitesi: https://mobilprof.gt.tc
- Admin/backend kaynak deposu: https://github.com/umttasc52/VOPNIRA-admin
- Android kaynak deposu: https://github.com/umttasc52/VOPNIRA
- Admin/backend çalışmaları ve dağıtım değişiklikleri `VOPNIRA-admin` deposunda, `main` dalında yapılır.
- Android kaynak kodu ayrı depodadır. Kullanıcı açıkça istemedikçe Android kaynak dosyalarını değiştirme. Android'e yönelik yapılacakları ve uyumluluk notlarını `APP.md` dosyasına yaz.
- Admin/backend'de açık kalan işler, hata kayıtları, teknik kararlar ve çalışma kuralları `NOTES.md` içinde tutulur.

## Şu anki çalışma şeklimiz
1. Kullanıcı bir işi tarif eder; önce ilgili kodu ve mevcut davranışı incele, sonra en az riskli çözümü uygula.
2. Kullanıcı doğrudan repo düzenleme ve commit yetkisi verdi: admin/backend değişikliklerini `main` dalında yapabilirsin.
3. Repo push/commit ile GitHub Actions üzerinden FTP dağıtımı tetiklenir. Her dağıtımın başarıyla tamamlandığını workflow sonucundan doğrula; kuyrukta veya çalışıyor durumdaysa tamamlandı deme.
4. Dağıtım başarılı olsa bile canlı siteyi ve gerçek kullanıcı akışlarını test etmiş gibi davranma. Gerçek test yapılmadıysa açıkça belirt.
5. Android ile backend arasında API sözleşmesi varsa, Android tarafını bozmamak için mevcut yanıt formatını ve endpoint davranışını incele; uyumluluk gerektiren değişiklikleri `APP.md` içine not et.
6. Gereksiz dosya, kod, görsel ve bağlantıları temizlerken önce kullanım referanslarını ara. Kullanılan dosyaları veya canlı verileri tahminle silme.
7. Kullanıcı tarafından özellikle belirtilen dosya yolları, isimler ve kısıtlamalar aynen uygulanır. Secret, parola, API anahtarı veya canlı veritabanı bilgisi Git'e eklenmez.
8. Hata oluşursa ayrıntıyı güvenli şekilde `logs/error.log` içine kaydet; ziyaretçiye hassas teknik detay gösterme. Sunucu/PHP dışında oluşan 502/504 hataları için hosting error loglarını da kontrol et.
9. Yapılan işin sonunda kısa şekilde ne değiştiğini, hangi commit/dağıtımın oluştuğunu ve test edilip edilmediğini bildir. Başarısız veya doğrulanmamış işleri başarı gibi sunma.
10. Kullanıcı yeni bir çalışma kuralı verdiğinde bu bölüme ekle; mevcut kuralları sessizce kaldırma.
11. **Şu an site de uygulama da aktif kullanımda değil.** Gerçek kullanıcı yok; yalnızca proje sahibinin kendisi ve test hesabı bulunuyor. Bu nedenle canlı kullanıcı/gerçek işlem varmış gibi varsayım yapma; gerçek kullanıcı verisi veya aktif kullanıcı akışı üzerinden test edildiğini söyleme. Admin/backend düzeltmelerine bu test hesabıyla devam et. Android tarafında yapılması gerekenleri adım adım `APP.md` içine kaydet. Kullanıcı uygulama tarafına geçtiğini söyleyince APP.md listesinden sırayla uygula; bu admin aşamasında Android kaynak kodunu değiştirme veya APK yayımlandığını/aktif olduğunu söyleme.

---

# VOPNIRA Admin — Proje Durumu

> Bu dosya admin/backend için güncel ve kısa durum kaydıdır. Tamamlanmış kod görevleri tekrar açık iş olarak listelenmez. Canlıda kullanıcı hesabı gerektiren kontrollerin yapılmadığı açıkça belirtilir.

Son kapsamlı NOTES kod denetimi ve dağıtım: 2026-11-28

## 1. Proje durumu
- Admin/backend deposu: `umttasc52/VOPNIRA-admin`, `main` dalı.
- Canlı site: https://mobilprof.gt.tc
- Android deposu: https://github.com/umttasc52/VOPNIRA
- Site ve uygulama aktif kullanımda değil. Gerçek kullanıcı yok; yalnızca proje sahibi ve test hesabı var. APK aktif/yayımlanmış değil.
- Admin/backend kod bakımı bu depoda yapılır. Android kaynak kodu kullanıcı açıkça uygulama aşamasına geçmediği sürece değiştirilmez; Android işleri `APP.md` içinde tutulur.

## 2. Veritabanı — tamamlanan durum
- Kullanıcı `DATABASE/migrate-db-safety-complete.sql` dosyasını canlı phpMyAdmin'de çalıştırdı; ekran görüntüsünde **106 sorgu başarılı** olarak bildirildi.
- Son SQL export'un şema snapshot'ı `DATABASE/latest-schema-2026-11-28.sql` olarak saklanır. Admin parola hash'i içeren satır ve sunucu/veritabanı tanımlayıcıları repo kopyasından çıkarıldı.
- `DATABASE/if0_43508747_V.sql` yeni boş veritabanı için temiz kurulum şemasıdır.
- `DATABASE/latest-schema-2026-11-28.sql` canlı DB'ye tekrar import edilmemelidir; bu bir şema snapshot'ıdır.
- Migration sonrasında export'ta 254 karakter ASCII e-posta alanları, kullanıcı/admin unique indeksleri, genişletilmiş frontend alanları, numeric bakiye/ödeme alanları, `payments.user_id` indeksi, `account_ledger` ve `admin_audit_log` görüldü.
- Admin restore SQL'i hassas parola hash'i içerir; private tutulmalı ve gerçek DB yedekleri Git dışında saklanmalıdır.

## 3. Tamamlanan backend ve admin kod işleri
- Finansal hareketler için unified `account_ledger`, idempotency kayıtları ve admin audit log eklendi.
- Çekim talebi `payments.user_id` ile kullanıcıya bağlandı; e-posta yalnızca snapshot olarak tutulur.
- Paid ve reject/refund işlemleri transaction içinde; reddedilen ödeme kaydı korunur ve iade ledger kaydı oluşturulur.
- Admin bakiye düzenlemesinde gerekçe gerekir; credit/debit ledger ve audit kaydı yazılır.
- Bekleyen çekim varken admin/API hesap silme engellenir; ödeme ve ledger geçmişi korunur.
- Eski kullanıcı bakiyeleri opening-balance snapshot olarak kaydedilir; geçmiş hareketler uydurulmaz. Eski withdrawal bakiyeleri geri oluşturulamaz; bunlar bilgi amaçlı geçmiş olarak kalır.
- Ödül claim sunucu kontrollü attempt kullanır ve unified ledger kaydı oluşturur. Eski doğrudan puan/seviye yazma endpoint'leri 410 ile kapalıdır.
- Feedback ve Notifications sayfaları geçerli responsive tablo/empty-state yapısına alındı.
- Logout POST + CSRF ile korunur; login kullanıcı adı varsayılan olarak boş.
- Ortak `admin_app_name()` helper'ı kullanılır; tekrarlanan auth kontrolleri ve notice suppression kaldırıldı.
- Font Awesome yükleri birleştirildi; sidebar overlay, ESC kapatma, focus return ve ARIA durumları eklendi.
- Responsive tablo, chart JS hata koruması, CSS/JS filemtime cache-busting ve admin HTML markup düzeltmeleri yapıldı.
- Admin sayfalarında inline `style` ve `onclick` kaldırıldı; site-settings doğrulama mesajları İngilizceye standardize edildi.
- Admin panelde 12 ekranın ortak sidebar ile statik HTML tag dengesi kontrol edildi; açık/misnested tag bulunmadı. Kontrol edilen admin ekranlarında Türkçe karakterli UI metni kalmadığı doğrulandı.

## 4. Test ve dağıtım kayıtları
- Admin giriş/çıkış, ayarlar, geçersiz minimum çekim/boş alan kontrolleri, çekim listesi, kullanıcı listesi, profil/parola işlemleri proje sahibi tarafından daha önce doğrulandı.
- PHP 7.4 lint ve admin JavaScript syntax check başarılı.
- PR #3 ve PR #4 `main` dalına birleştirildi.
- FTP workflow #181, #182 ve #183 başarılı tamamlandı; son kod ve NOTES güncellemesi canlıya dağıtıldı.
- FTP workflow başarısı, gerçek finansal/reward akışlarının canlı tarayıcıda test edildiği anlamına gelmez.

## 5. Doğrulama sınırları / bilinen riskler
Bu bölüm tamamlanmış kod görevi listesi değildir; yalnızca repo/CI ile doğrulanamayan canlı ortam sınırlarını kaydeder:
- Para çekme, paid, reject/refund, ödül, admin bakiye ayarlama ve hesap silme engeli akışları gerçek test hesabıyla uçtan uca çalıştırılmadı. Gerçek kullanıcı/aktif uygulama olmadığı için bu işlemler bu denetimde tetiklenmedi.
- Hosting error logları, kontrollü log yazma izni ve 502/504 kaynakları bu kod denetiminden doğrulanamaz. Log dizinine `777` verme.
- Admin ekranlarının gerçek mobil/desktop görsel ve klavye davranışı statik kontrol edildi; fiziksel tarayıcı testi yapılmadı.
- Önceki SQL dump içindeki hassas blob Git geçmişinde kalmış olabilir. Çalışma ağacındaki dosyayı sanitize etmek eski commitleri temizlemez. History rewrite tüm klonları/Actions'ı etkiler; ayrı, kontrollü güvenlik işlemi olarak değerlendirilmelidir. Parola/hash/secret notlara veya commit mesajlarına eklenmemelidir.
- Android reward entegrasyonu `APP.md` kapsamındadır; Android kaynak kodu bu admin denetiminde değiştirilmedi.

## 6. Son dağıtım kaydı — 2026-11-28
- NOTES/admin audit PR #3 ve follow-up PR #4 birleştirildi.
- Son PHP lint, JavaScript syntax check ve FTP deploy başarılı.
- `DATABASE/` içindeki SQL dosyaları FTP ile siteye yüklenmez; veritabanına otomatik uygulanmaz.
