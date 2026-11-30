# TokıBoom - Yeni Sohbet Devam Notları

## Proje ve çalışma şekli
- Repo: `umttasc52/tokiboom`, ana dal: `main`.
- Android kaynakları: `app/` (Java/XML), CodeAssist üzerinden kullanıcı test ediyor.
- Web/PHP yönetim sistemi: `tokıboom/` (admin, API, includes, privacy policy).
- Hosting: SevApp FTP.
- Android tarafında kaynak kod değişiklikleri yapılır; kullanıcı istemedikçe APK/build üretilmez.
- PHP değişikliklerinde GitHub FTP deploy çalışır; deploy sonucunu Actions loglarından doğrulamadan “deploy oldu” denmemeli.
- Canlı veritabanı/admin/kullanıcı verilerine dokunma, tabloları veya admin kaydını silme. SQL migration gerekiyorsa önce incele, yedek ve açık onay olmadan çalıştırma.
- Kullanıcı değişiklikleri CodeAssist’te test ediyor; Android değişikliklerinde FTP deploy gerekmez.

## GitHub ve deploy nasıl çalışıyor?
### FTP deploy workflow
Dosya: `.github/workflows/ftp-deploy.yml`

- Workflow adı: Deploy TokıBoom Website via FTP.
- `main` dalına push yapıldığında yalnızca `tokıboom/**` altında değişiklik varsa otomatik tetiklenir.
- GitHub Actions'tan manuel `workflow_dispatch` ile de çalıştırılabilir.
- PHP 7.4 ortamında repo içindeki PHP dosyaları `php -l` ile syntax kontrolünden geçirilir.
- Admin JavaScript dosyaları `node --check` ile kontrol edilir.
- Kontrollerden sonra `SamKirkland/FTP-Deploy-Action@v4.3.5` kullanılır.
- FTP secrets: `FTP_SERVER`, `FTP_USERNAME`, `FTP_PASSWORD` (GitHub Actions secrets; değerlerini koda yazma).
- Workflow `local-dir: ./tokıboom/`, `server-dir: /` ile tokıboom içeriğini FTP hedef dizinine aktarır.
- Deploy action state dosyası: `.ftp-deploy-sync-state-root-v3.json`. Concurrency grup adı `tokiboom-ftp-deploy`; aynı anda deploylar çakışmasın diye sıralanır.
- FTP exclude listesinde `includes/config.php`, loglar, DATABASE klasörü, README/notes/app.md/test benzeri dosyalar ve Android/Gradle dosyaları gibi öğeler aktarım dışında bırakılır. Özellikle `includes/config.php` canlı sunucudaki bağlantı ayarlarını korumak için hariçtir.
- FTP deploy workflow'u APK oluşturmaz, Android kaynaklarını sunucuya deploy etmez.
- Bir PHP commit'i deploy workflow'unu tetikleyebilir; Android-only commit tetiklemez.

### PHP lint workflow
Dosya: `.github/workflows/php-lint.yml`
- Main dışındaki pushlar ve pull requestlerde PHP 7.4 syntax kontrolü ve admin JS kontrolü çalışır.
- FTP deploy yapmaz.

### Android workflow
Dosya: `.github/workflows/android-build.yml`
- Repo içinde mevcut; kullanıcı özellikle APK/build istemedikçe bu workflow'a müdahale etme veya APK üretme.
- Android kaynak düzenlemesi yaparken yalnızca kaynak dosyalarını değiştir; kullanıcı CodeAssist'te derleyip test edecek.

## Mevcut son temizlik
- `notes.md` daha önce repo temizliği sırasında silinmişti; bu dosya şimdi yeni sohbet için yeniden oluşturuluyor.
- Geçici `tokıboom/test.php` silindi.
- Eski `.github/TOKIBOOM_AUDIT.md` silindi.
- Gereksiz `.deploy-trigger` dosyaları silindi.
- Başarımlar özelliği kaldırıldı: Android menu button/Activity/layout, game-start achievement çağrıları, Config referansı ve strings, PHP `api/achievements.php` kaldırıldı; ortak auth sorgusunda kullanılmayan achiev kolonları kaldırıldı. Başarıma özel rocket/medal/lightning görselleri silindi.
- Admin panelde başarımlar işlevi olmadığı için admin koduna gereksiz değişiklik yapılmadı.
- Veritabanındaki eski achievement kolonları silinmedi; DB üzerinde destructive işlem yapılmadı.
- `trophy_3d.png` oyun kazanma ekranı için kullanıldığı için korundu.

## Şu an çözülmesi gereken sorun: My Wallet yüklenmiyor
Kullanıcı ekran görüntüsünde My Wallet sayfasında aşağıdaki alanlar sürekli `Loading..` kalıyor:
- Withdrawal Name / üstteki isim
- Points conversion
- Method
- Withdrawal note (görselde method bilgisi)

### İncelenen Android dosyası
`app/src/main/java/com/app/tokiboom/activities/MyWalletActivity.java`
- `SendRequest1` AsyncTask `APP_SETTINGS_URL` adresine POST gönderiyor.
- POST gövdesinde email alanı gönderiliyor.
- HTTP 200 olursa cevap tek satır okunup döndürülüyor.
- `onPostExecute` şu marker formatını regex ile bekliyor:
  - `N1...N2` withdrawal name
  - `M1...M2` points conversion
  - `E1...E2` withdrawal method
  - `I1...I2` note
- Dört marker bulunursa TextView'lar set ediliyor; marker eksik/HTTP hata/boş cevap durumunda ekrana hata gösterilmiyor ve varsayılan Loading.. metinleri kalıyor.
- Dolayısıyla hata yönetimi eksik; kullanıcıya yükleme sonsuza kadar sürüyor gibi görünüyor.
- Dosya ayrıca SendRequest adlı withdrawal AsyncTask içeriyor. Para çekme talebi akışını, doğrulamayı ve butonları koruyarak düzelt.
- MyWalletActivity'de bazı eski/unused imports ve bir regex parse edilen ama kullanılmayan değişken bulunuyor; düzeltme sırasında güvenle temizlenebilir ancak ana akış korunmalı.

### İncelenen PHP endpoint
`tokıboom/api/App-Settings.php`
- `POST` dışı isteğe 405 döndürüyor.
- `includes/config.php` ve error logger include ediliyor.
- `settings` tablosundan `withName, pointsConv, withMethod, withNote` alanları okunuyor.
- Başarılı cevap marker protokolü ile yazdırılıyor: `N1...N2 M1...M2 E1...E2 I1...I2 T1...T2`.
- Settings satırı bulunmazsa veya DB hatasında 503 döndürüyor.
- `tokıboom/includes/config.php` repository tree'de bulunamadı; FTP deploy exclude listesi bu dosyayı hariç tuttuğu için sunucuda özel yapılandırma dosyası olabilir. İçeriğini/DB bağlantısını kullanıcıdan istemeden değiştirme veya dosyayı oluşturup overwrite etme.

### My Wallet için sonraki yapılacaklar
1. Endpoint ve Android parse protokolünü karşılıklı doğrula.
2. HTTP response code, timeout, boş cevap ve parse failure için açık hata UI/Toast veya retry durumu ekle; sonsuz Loading.. bırakma.
3. POST verisini, HTTP response handling ve stream okuma biçimini kontrol et.
4. PHP endpoint'teki query/schema isimlerini ve settings row varlığını repo kodundan doğrula. DB şeması bilinmeden varsayım yapma.
5. Settings değerleri yüklenince buton/withdrawal flow düzgün çalışıyor mu kontrol et.
6. Android-only değişiklik: FTP deploy yok, APK build yok; kullanıcı CodeAssist'te test eder.
7. PHP değişikliği varsa commit/push ile FTP workflow'u tetikle ve Actions sonucunu kontrol et.

## AdMob Rewarded SSV - önceki konu (başarılı yapılandırma)
- Rewarded reklam birimi server-side verification URL ekranında yaşanan 404/400 sorunları sonunda kullanıcı ekran görüntüsünde URL ayarı doğru şekilde kabul edildi.
- Endpoint URL: `https://sevapp.store/tokıboom/api/gameRewardSsv.php` (Türkçe dotted/dotless-i URL encoding kaynaklı sorunlar yaşanmıştı; final ekran görüntüsünde URL `https://sevapp.store/tokiboom/api/gameRewardSsv.php` olarak görünüyordu).
- SSV endpoint, gerçek PHP kaynak ve hosting path doğrulaması gerekmeden tekrar değiştirilmemeli; kullanıcı “oldu” demişti.
- GameOver ödül ve reklam akışında normal level ilerlemesi rewarded reklam callback'ine bağımlı olmamalı; bonus yalnızca earned callback/server doğrulama ile verilmeli.

## Devam ederken
- Önce güncel repo dosyalarını main'den tekrar fetch et; notes eskiyebilir.
- Öncelikli iş My Wallet loading sorunu.
- GitHub write işlemlerini tek dosya bazında güncel SHA ile yap; silme/değişiklik sonrası tree ve Actions doğrula.
- Gereksiz dosya silme konusunda ihtiyatlı ol; test olduğu kesin olmayan kaynakları silme.
- Kullanıcı istemedikçe APK/build, DB migration, admin/user data silme işlemi yapma.

## Feature removal - Feedback
- Feedback feature was removed from Android and the website admin as requested.
- Android: removed the home-screen Feedback button/navigation, manifest activity registration, FeedbackActivity.java, activity_feedback.xml, USER_FEEDBACK endpoint constant, and Feedback-only strings.
- Website: removed the admin sidebar link, dashboard Feedback card/query, admin/feedback.php page, and api/feedback.php submission endpoint.
- Do not restore Feedback unless explicitly requested.
- The database feedback table and historical rows were intentionally left untouched; no database migration or destructive data operation was performed.
## Database cleanup review (2026-11-30)
- Removed the repository's `tokıboom/DATABASE` SQL artifact/folder.
- Reviewed the user-provided SQL dump against current PHP admin/API/include code.
- `feedback` was the only unused table in the supplied schema; it was removed from the clean SQL output (not committed to repository).
- Removed the orphaned `Sent Feedback` notification sample from the clean SQL output.
- Kept `admin` and its existing row; kept `admin_audit_log`, `account_ledger`, `deleteduser`, `frontend`, `game_reward_attempts`, `game_reward_ledger`, `notification`, `payments`, `settings`, and `users` because current admin/backend code references them.
- The cleaned SQL is provided outside the repository as a downloadable file; no database data was deployed or altered.
## Admin panel redesign (2026-11-30)
- Rebuilt the shared admin shell with a modern responsive dark sidebar, topbar, admin account menu, and mobile navigation.
- Replaced Bootstrap styling with a self-contained stylesheet at `tokıboom/admin/assets/css/admin.css`.
- Removed Bootstrap CSS/JS assets and the old `admin-responsive.css` file from the repository and FTP deployment.
- Replaced Bootstrap-dependent theme interactions with vanilla JS in `tokıboom/admin/assets/js/theme.js`.
- Renamed the small dashboard chart initializer to `charts.js`; kept Chart.js itself because the dashboard charts still use it.
- Updated all admin pages to use the custom stylesheet; modernized dashboard heading/cards, login screen, and status chips.
- Updated FTP and non-deploy PHP lint workflows to syntax-check `theme.js` and `charts.js`.
- PHP authentication, CSRF handling, admin profile/password updates, settings save behavior, user status/edit/delete operations, and withdrawal paid/refund transactions were preserved.
- No admin, user, payment, or settings data was changed; no database migrations were performed.
- Latest FTP deploy run `46320573134` completed successfully; PHP 7.4 lint and both Node syntax checks passed. FTP logs confirmed deletion of the old Bootstrap asset folder and old stylesheet.
## Privacy policy editor (2026-11-30)
- Redesigned `privacy_policy.php` as a standalone, button-free privacy page with a centered, readable layout.
- Added `admin/privacy.php` for admin-only editing of the public privacy text.
- Added a Privacy Policy navigation entry in the shared admin sidebar.
- The admin editor and public page use a `privacy_policy_content` table created with `CREATE TABLE IF NOT EXISTS`; content is stored as plain text and escaped when rendered (no HTML/script execution).
- Admin edit requests use the existing admin login and CSRF protection. The page is independent of app API response formats and Android app settings.
## Admin source audit and cleanup (2026-11-30)
- Reviewed all 22 PHP/JS/CSS admin/shared-include source files in the current repository tree, plus the FTP/PHP lint workflows.
- Replaced leftover Bootstrap navigation class names with `admin-nav`, `admin-nav-item`, and `admin-nav-link`; shared CSS now styles both Workspace and Configuration menu groups, including collapsed state.
- Removed unused legacy admin CSS helpers and stale grid rules; kept styles used by dynamic PHP status/alert classes and responsive overrides.
- Simplified the App Settings form markup to one responsive `form-grid`; preserved field names, limits, points-conversion validation, settings-row checks, and Android settings fields.
- Dashboard: removed redundant temporary SQL variables, clarified count variables, made all five metric cards consistent, aligned chart colors with the legend, and removed old data-binding naming.
- Notifications: both count and list queries now filter `notireciver = 'Admin'` and exclude the retired Feedback notification type, matching the API writers and dashboard count.
- Withdrawals: preserved paid/refund transactions and ledger writes; added flash feedback for success, stale requests, and failures.
- Admin login: verifies the stored password hash once per login attempt; legacy MD5 upgrade remains supported and is only attempted for 32-character legacy hashes.
- Privacy page/editor: moved default text and table access into `includes/privacy-policy-storage.php`, removed duplicated DDL/default text, and made public page reads read-only (admin editor creates the table if needed). Removed outdated achievement references from the fallback text.
- Removed the unused privacy textarea class, unused large-grid CSS helper, and renamed chart config attribute away from Bootstrap Studio's `data-bss-chart`.
- FTP workflow: retained exactly one exclusion each for live `includes/config.php` and logs; removed duplicate and obsolete DATABASE exclusion lines.
- Kept the existing `admin-security.php`, CSRF/session protections, user edit/delete/status logic, balance ledger/audit writes, withdrawal transactions, Chart.js dependency, API endpoints, and app/auth code.
- Validation: static HTML container/tag count balanced for every admin page after shared include expansion; CSS brace balance passed; all PHP files passed PHP 7.4 lint; both admin JS files passed Node syntax checks.
- FTP deploy run `46326002205` completed successfully. No DB data, admin account, user records, Android source, or Android APK was changed.
## Withdrawal response fix and Latest Payments removal (2026-11-30)
- Android withdrawal response handling now reads the full body for success and error HTTP codes, uses UTF-8, and handles the server's success token with trimming/substring tolerance so incidental whitespace/output after a committed request does not cause a false failure message.
- Removed the Android home-screen Latest Payments button, navigation, Activity, adapter, model, layouts, manifest declaration, string resources, and endpoint constant.
- Removed the public `api/latestWithdrawal.json` endpoint as it served only the retired Latest Payments feature.
- Kept the admin withdrawal request queue, paid/reject-refund workflow, ledger/audit records, and dashboard withdrawal statistics/chart; these are operational/admin features rather than the public latest-payments list.
- Android build workflow is manual-only, so an APK was not built in this change.
