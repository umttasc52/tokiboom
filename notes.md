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
21. Bir işi yaparken o işten bağımsız başka bir sorun bulursan `KOD SORUNLARI` bölümüne ekle.
22. `notes.md` dosyasını ilk okuduğunda `PROJE`, `ÇALIŞMA ŞEKLİ` ve `ANDROID BUILD` bölümlerini oku; bu bölümlerdeki bilgileri ve kuralları çalışma boyunca belleğinde tutarak uygula.

## ANDROID BUILD
- Workflow: `.github/workflows/android-build.yml`
- Build ortamı: JDK 17, Android SDK 37, Gradle.
- CI komutu: `./gradlew --no-daemon :app:assembleDebug :app:testDebugUnitTest`
- CI, debug APK'yı `TokıBoom-debug-apk` artifact'i olarak yükler.
- Android kodu veya oyun kuralları değiştiğinde ilgili build ve unit testleri doğrula.
- APK'yı kullanıcı CodeAssist üzerinden alır; kullanıcı istemedikçe APK artifact'i üretme veya teslim etmeye çalışma.

## YAPILACAKLAR

### Oyun ve görsel geliştirmeleri
1. [ ] Can sistemi eklenecek.
2. [ ] Görseller texture atlas yapısına dönüştürülecek.
3. [ ] Loading çerçevesi hazırlanacak ve uygulamaya eklenecek.
4. [ ] Bölümlerin zorluk seviyesi artırılacak.
5. [ ] Bölümlerin hamle sayıları azaltılacak. Bu madde, 4. maddeyle birlikte dengelenerek yapılabilir.
6. [ ] Logo arka planı düzenlenecek.

### Giriş ve reklam sistemi
7. [ ] Google ile giriş/kayıt altyapısı eklenecek; özellik şimdilik pasif tutulacak.
8. [ ] Bölüm geçişlerindeki "Sonraki" butonuna bağlı zorunlu reklam kaldırılacak.
9. [ ] Rewarded Ads canlıya alınacak.

### Yayına hazırlık ve güvenlik
10. [ ] Privacy Policy kapsamlı ve detaylı şekilde hazırlanacak.
11. [ ] Play Console için Veri Güvenliği formu hazırlanıp doğru bilgilerle doldurulacak.
12. [ ] Keystore oluşturulacak ve release APK alınacak.
13. [ ] Uygulama `mobilprof.store/tokııboom` web adresi üzerinden canlı sürüme alınacak.

## KOD SORUNLARI
1. The repository does not contain the current canonical SQL schema under `database/`, so database changes cannot be safely prepared or verified against the project schema.
