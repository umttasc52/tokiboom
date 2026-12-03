# TokıBoom

## PROJE
1. GitHub: `umttasc52/tokiboom`
2. Tüm kodların dili İngilizce olacak.
3. Web sitesi, PHP API ve admin paneli: `tokıboom/` — klasör adındaki noktasız `ı` karakterini değiştirme.
4. Hosting: SevApp.
5. Admin hesabı korunacak; admin kullanıcı kaydı veya giriş bilgileri silinmeyecek/değiştirilmeyecek.

## ÇALIŞMA ŞEKLİ
1. Her zaman önce kodları kontrol et.
2. Bir sorunu düzeltirken admin tarafını ve uygulama tarafını birlikte kontrol et.
3. `tokıboom/includes/config.php`, sunucu sırları ve kimlik bilgileri değiştirilmez; repoya veya dağıtıma eklenmez.
4. `database/` klasöründe her zaman en güncel SQL dosyası saklanır. Eklenecek SQL özellikleri bu güncel SQL dosyasına göre hazırlanır. Gerekli değişiklikler kullanıcıya ayrı migration SQL dosyası olarak verilir; migration dosyaları `database/` klasörüne eklenmez. Migration, kullanıcının `database/` klasöründeki güncel SQL şemasına göre hazırlanır.
5. Kullanıcı genel sorun taraması istediğinde bulunan sorunları aşağıdaki `KOD SORUNLARI` bölümüne 1., 2., 3. şeklinde numaralandırarak yaz.
6. Kullanıcı `KOD SORUNLARI` bölümündeki bir sorunun düzeltilmesini istediğinde ve sorun gerçekten düzeltildiğinde, ilgili maddeyi bu bölümden tamamen sil.
7. Bir sorun veya kullanıcı isteği üzerinde çalışırken ilgili testleri yap; ardından değişiklikleri doğrudan `main` dalına deploy et.
8. APK veya benzeri çıktı üretmeye çalışma. Kullanıcı APK'yı Android CodeAssist IDE üzerinden kendisi alacak.
9. Gerçekten gerekli olmadıkça ve yüzeysel bir değişiklik söz konusu değilse kullanıcıdan canlı test isteme.
10. Deploy işlemini tamamla. Deploy hata vermeden başarılı olduğunda sonucu doğrula ve ancak bundan sonra işi tamamlanmış olarak bildir.
11. Emin olmadığın veya birbiriyle çelişen durumlarda kullanıcıya tek tek sor.
12. Kullanıcı Android telefon kullanıyor; bilgisayarı yok.
13. APK derlemesi Android CodeAssist uygulaması üzerinden yapılıyor.
14. Kullanıcı TürkTicaret hosting paketi kullanıyor.
15. Kullanıcı EX File Manager ile FTP üzerinden sunucu dosyalarını görüntüleyebiliyor.
16. TokıBoom'un sunucudaki yolu: `/home/sev1d0store/public_html/tokıboom`.
17. Site adresi: https://sevapp.store/tokıboom
18. Admin giriş adresi: https://sevapp.store/tokıboom/admin
19. Kullanıcı istemedikçe `notes.md` dosyasında `KOD SORUNLARI` bölümü dışında değişiklik yapma. Bu bölüm yalnızca 5. ve 6. kurallara göre güncellenebilir.
20. Kodlarda gereksiz dosya veya kod bırakma.
21. GPT, mümkün olduğunca kodları temiz, düzenli, sürdürülebilir ve ilgili dosyanın/projenin mimarisine uygun tutar; gereksiz tekrarları, kullanılmayan kodları ve gereksiz dosyaları bırakmaz. Mevcut işlevleri bozmadan, yalnızca gerekli ve güvenli temizlikleri yapar.
22. Bir işi yaparken o işten bağımsız başka bir sorun bulursan `KOD SORUNLARI` bölümüne ekle.
23. `notes.md` dosyasını ilk okuduğunda `PROJE`, `ÇALIŞMA ŞEKLİ` ve `ANDROID BUILD` bölümlerini oku; bu bölümlerdeki bilgileri ve kuralları çalışma boyunca belleğinde tutarak uygula.

## ANDROID BUILD
- Workflow: `.github/workflows/android-build.yml`
- Build ortamı: JDK 17, Android SDK 37, Gradle.
- CI komutu: `./gradlew --no-daemon :app:assembleDebug :app:testDebugUnitTest`
- CI, debug APK'yı `TokıBoom-debug-apk` artifact'i olarak yükler.
- Android kodu veya oyun kuralları değiştiğinde ilgili build ve unit testleri doğrula.
- APK'yı kullanıcı CodeAssist üzerinden alır; kullanıcı istemedikçe APK artifact'i üretme veya teslim etmeye çalışma.

## YAPILACAKLAR

### Oyun ve görsel geliştirmeleri
1. [ ] Görseller texture atlas yapısına dönüştürülecek.
2. [ ] Bölümlerin zorluk seviyesi artırılacak.
3. [ ] Bölümlerin hamle sayıları azaltılacak. Bu madde, 2. maddeyle birlikte dengelenerek yapılabilir.
4. [ ] Logo arka planı düzenlenecek.

### Giriş ve reklam sistemi
5. [ ] Google ile giriş/kayıt altyapısı eklenecek; özellik şimdilik pasif tutulacak.
6. [ ] Bölüm geçişlerindeki "Sonraki" butonuna bağlı zorunlu reklam kaldırılacak.
7. [ ] Rewarded Ads canlıya alınacak.

### Yayına hazırlık ve güvenlik
8. [ ] Privacy Policy kapsamlı ve detaylı şekilde hazırlanacak.
9. [ ] Play Console için Veri Güvenliği formu hazırlanıp doğru bilgilerle doldurulacak.
10. [ ] Keystore oluşturulacak ve release APK alınacak.
11. [ ] Uygulama `mobilprof.store/tokııboom` web adresi üzerinden canlı sürüme alınacak.

## KOD SORUNLARI

1. **[KRİTİK] Güncel SQL şemasında günlük can ve reklamlı can tabloları eksik.**  
   İlgili dosyalar: `database/tokiboom.sql`, `tokıboom/includes/game-lives.php`, `tokıboom/api/gameLifeAdStart.php`, `tokıboom/api/gameLifeAdStatus.php`, `tokıboom/api/gameLivesStatus.php`, `tokıboom/api/gameRewardStart.php`, `tokıboom/api/gameRewardSsv.php`.  
   Kod `game_daily_lives` ve `game_life_ad_attempts` tablolarını sorguluyor/yazıyor; ancak repodaki güncel SQL dosyasında bu tablolar tanımlı değil. Bu şemayla kurulum veya yeni veritabanı oluşturulursa can sistemi ve reklamdan can kazanma akışları SQL hatasıyla çalışmayabilir. Üretim veritabanı ayrıca kontrol edilmeli; eksik tablolar için mevcut üretim şemasına uygun migration hazırlanmalı ve SQL/endpoint entegrasyon testleri eklenmeli. `game_life_ad_attempts.transaction_id` için ayrıca UNIQUE kısıtı değerlendirilerek aynı AdMob işlem kimliğinin eşzamanlı farklı isteklerle birden fazla ödül vermesi engellenmeli.

2. **[YÜKSEK] Ana ekran oturum şifresini/Token'ı ana iş parçacığında çözüyor.**  
   İlgili dosya: `app/src/main/java/com/app/tokiboom/MainActivity.java` (`onCreate` içindeki `SecureUserStore.read(this)`).  
   Splash ekranında arka plana taşınan Keystore/AES-GCM okuma işlemi MainActivity açılırken tekrar senkron biçimde yapılıyor. Bu işlem disk ve Keystore erişimi içerdiğinden yavaş cihazlarda ilk ekranın takılmasına ve Looper gecikmesine katkı sağlayabilir. Oturum bilgisi tek noktada arka planda okunmalı ve Activity'ye güvenli biçimde aktarılmalı; lifecycle ve iptal davranışı test edilmeli.

3. **[YÜKSEK] Oyun ödül doğrulaması iki ayrı dilde aynı oyun motorunun kopyasını sürdürüyor.**  
   İlgili dosyalar: `app/src/main/java/com/app/tokiboom/game/GameRules.java`, `tokıboom/includes/game-reward.php`, `tests/java/com/app/tokiboom/game/GameRulesParityTest.java`, `tests/game-reward-simulation.php`.  
   Android ve PHP tarafında rastgele tahta üretimi, özel taşlar, zincirleme patlamalar, yerçekimi ve hamle tekrar oynatma kuralları ayrı ayrı uygulanıyor. Küçük bir kural değişikliği iki tarafı ayırırsa geçerli kazanımlar reddedilebilir veya istemci/sunucu davranışı farklılaşabilir. Ortak sabit tohum/hamle fixture setleriyle tüm özel taş kombinasyonları, eşzamanlı eşleşmeler, geçersiz hamleler ve sınır durumları CI'da zorunlu parity testi olmalı.

4. **[YÜKSEK] AdMob yaşam ödülünde işlem kimliği için veritabanı seviyesinde tekillik garantisi doğrulanamıyor.**  
   İlgili dosya: `tokıboom/api/gameRewardSsv.php`; eksik tablo tanımı: `database/tokiboom.sql`.  
   Yaşam ödülü callback'i önce `transaction_id` değerini sorgulayıp ardından ilgili isteği claimed olarak güncelliyor. Aynı transaction_id farklı pending token'lara eşzamanlı gönderilirse yalnızca uygulama seviyesindeki SELECT kontrolü yarış koşulunu kesin engellemez. `game_life_ad_attempts.transaction_id` üzerinde UNIQUE indeks (NULL değerler için uygun tasarımla) ve eşzamanlı callback testi gerekir.

5. **[ORTA] API istek yardımcı sınıfında yanıt gövdesi için boyut sınırı yok.**  
   İlgili dosya: `app/src/main/java/com/app/tokiboom/util/ApiRequestExecutor.java`.  
   `readBody()` yanıtı tamamen belleğe alıyor ve sınırsız StringBuilder ile birleştiriyor. Beklenmeyen/bozuk veya aşırı büyük sunucu yanıtı bellek tüketimini artırabilir. Endpoint'e göre makul maksimum yanıt boyutu, aşımda kontrollü hata ve bağlantı/stream temizliği eklenmeli.

6. **[ORTA] API istekleri için zaman aşımı sabit ve iptal yarışı yeterince ele alınmamış.**  
   İlgili dosya: `app/src/main/java/com/app/tokiboom/util/ApiRequestExecutor.java`.  
   Bağlantı ve okuma zaman aşımı 15 saniye olarak sabit; istek Future'ı atanırken görev çok hızlı tamamlanırsa veya iptal ile bağlantı kurulumu aynı anda olursa handle'ın bağlantı referansı/sonuç callback'i yarışabilir. İptal edilmiş isteğin callback'inin kesinlikle UI'ya ulaşmaması, handle durumunun atomik yönetimi ve endpoint bazlı timeout politikası test edilmeli.

7. **[ORTA] Hata raporlama mekanizmasının uygulama başlangıcı ve çökme akışındaki davranışı gözden geçirilmeli.**  
   İlgili dosya: `app/src/main/java/com/app/tokiboom/util/ErrorLogger.java`.  
   Logger kurulurken bekleyen raporları flush etme ve uncaught exception handler zinciri kuruluyor. Rapor gönderiminin ana thread'i bloke etmediği, rapor içeriğine e-posta/token/kişisel veri sızmadığı, log dosyası döndürme sırasında eski dosyanın güvenli biçimde korunduğu ve önceki exception handler yoksa sistemin varsayılan çökme davranışının kaybolmadığı doğrulanmalı. Bu başlıkta gerçek bir veri sızıntısı kanıtlanmış değildir; güvenlik/lifecycle incelemesi gereklidir.

8. **[ORTA] Para/puan çekim akışında istemci tarafı alan doğrulaması yetersiz.**  
   İlgili dosyalar: `app/src/main/java/com/app/tokiboom/activities/MyWalletActivity.java`, `tokıboom/api/withdrawal.php`.  
   İstemci yalnızca boş değer kontrolü yapıyor; sunucu 200 karakter sınırı uygulasa da ödeme yöntemi için türe özgü doğrulama/karakter politikası yok. Admin panelinde gösterilecek ödeme bilgileri için yönteme göre doğrulama, açık kullanıcı uyarısı ve hassas ödeme bilgisinin loglara yazılmadığının kontrolü eklenmeli. Sunucu doğrulaması asıl güvenlik sınırı olarak kalmalı.

9. **[ORTA] Kimlik doğrulama hız sınırlayıcı depolama hatasında fail-open çalışıyor.**  
   İlgili dosya: `tokıboom/includes/rate-limiter.php`.  
   Dosya/klasör açılamazsa veya kilit alınamazsa giriş ve kayıt isteklerine izin veriliyor. Bu davranış erişilebilirliği koruyor ancak depolama arızasında brute-force koruması devre dışı kalıyor. Üretimde yazılabilir ve web kökünden erişilemeyen kalıcı depolama, alarm/izleme ve kontrollü degrade politikası doğrulanmalı.

10. **[DÜŞÜK] Ana cüzdan ekranında geri butonu görseli ana thread üzerinde tekrar decode/scale ediliyor.**  
    İlgili dosya: `app/src/main/java/com/app/tokiboom/activities/MyWalletActivity.java` (`setBackButtonImage`).  
    AssetCache dosyasından alınan bitmap `BitmapFactory.decodeFile` ve `createScaledBitmap` ile UI thread üzerinde işleniyor. Küçük görsel olsa da ilk çizim maliyetini azaltmak için önbelleğe alınmış uygun boyutlu bitmap veya ortak UiAssetLoader kullanılmalı; bitmap yaşam döngüsü/geri dönüşümü güvenli tutulmalı.

11. **[ORTA] Android CI doğrulaması son değişiklikler için henüz kanıtlanmış değil.**  
    İlgili dosya: `.github/workflows/android-build.yml`.  
    Önceki Actions denemelerinde runner başlatılmadan başarısız sonuçlar görüldü; son AdMob debug test-cihazı commit'i için de henüz workflow run kaydı bulunmuyor. Bu nedenle derleme ve unit testlerin geçtiği doğrulanmış değil. CI runner sorunu çözülmeli ve ` :app:assembleDebug :app:testDebugUnitTest ` komutları başarılı olmadan Android değişiklikleri tamamlandı sayılmamalı.

