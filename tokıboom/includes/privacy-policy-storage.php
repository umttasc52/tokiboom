<?php
declare(strict_types=1);

/**
 * Shared privacy-policy storage and fallback content.
 * The database table is created lazily so existing installations need no
 * manual migration. The public page and admin editor use the same source.
 */
function privacy_policy_default_content(): string
{
    return <<<'POLICY'
MOBİLPROF / TokıBoom Gizlilik Politikası

Bu metin TokıBoom mobil uygulaması ve ilgili web hizmetlerinde kişisel verilerin nasıl işlenebileceğini açıklar.

1. İşlenen bilgiler
Hesap bilgileri: kayıt sırasında ad, e-posta adresi ve parola. Parolalar sunucuda güvenli parola özeti olarak saklanır.
Cihaz bilgisi: kayıt isteğiyle gönderilen cihaz üreticisi ve model bilgisi.
Oyun ve hesap hareketleri: seviye, puan bakiyesi, ödül denemeleri ve işlem kayıtları.
Ödeme/çekim talepleri: talep edilen yöntem, hesap bilgisi, puan tutarı ve talep durumu. Hassas bilgileri bu alanlara yazmamanızı öneririz.
Reklam ve teknik veriler: Google Mobile Ads (AdMob) reklam sunumu, ölçüm, dolandırıcılığın önlenmesi ve ilgili hizmetler için cihaz/reklam tanımlayıcıları veya teknik/kullanım verileri işleyebilir.

2. Kullanım amaçları
Hesap oluşturmak, oturum açmayı ve hesap güvenliğini sağlamak; oyun ilerlemesini, puanları ve ödül işlemlerini yürütmek; çekim taleplerini değerlendirmek ve kötüye kullanımı önlemek; destek taleplerini yanıtlamak; reklamları göstermek ve ölçmek; yasal yükümlülükleri yerine getirmek.

3. Verilerin paylaşılması
Hesap ve oyun verileri hizmetin barındırıldığı sunucu ve veritabanında işlenir. Reklam hizmetleri için Google, AdMob SDK'sı aracılığıyla veri işleyebilir. Teknik altyapı veya yasal zorunluluklar nedeniyle yetkili hizmet sağlayıcılarla veya yetkili kamu kurumlarıyla gerekli ölçüde paylaşım yapılabilir. Kişisel verileri satmayı amaçlamıyoruz.

4. Saklama ve güvenlik
Veriler, hizmeti sunmak için gerekli olduğu süre boyunca ve ilgili yasal yükümlülükler kapsamında tutulur. Parolalar sunucuda güvenli parola hash mekanizmasıyla saklanır. HTTPS kullanılması hedeflenir. Hiçbir elektronik aktarım veya saklama yöntemi mutlak güvenlik garantisi vermez.

5. Hesap silme ve haklar
Uygulamadaki Hakkında → Hesabı Sil bölümünü kullanarak hesabınızın silinmesini isteyebilirsiniz. Ayrıca erişim, düzeltme veya silme talepleri için umttasc@gmail.com adresine yazabilirsiniz. Yasal olarak saklanması gereken veriler silme talebinden etkilenmeyebilir.

6. Çocukların gizliliği
Uygulama özellikle çocuklara yönelik tasarlanmamıştır. Ebeveyn veya yasal temsilci, çocuğuna ait bilgilerin izinsiz işlendiğini düşünüyorsa iletişime geçebilir.

7. Üçüncü taraf bağlantıları ve reklam sağlayıcıları
Reklam ve üçüncü taraf hizmet sağlayıcılarının veri işleme uygulamaları kendi politikalarına tabidir. Google için https://policies.google.com/privacy adresini inceleyebilirsiniz.

8. Politika değişiklikleri
Uygulama, hizmetler veya yasal gereklilikler değiştiğinde bu politika güncellenebilir. Güncel metin bu sayfada yayımlanır.

9. İletişim
Gizlilik ve kişisel verilerle ilgili sorular: umttasc@gmail.com
POLICY;
}

function privacy_policy_ensure_table(PDO $dbh): void
{
    static $ready = false;
    if ($ready) {
        return;
    }

    $dbh->exec(
        'CREATE TABLE IF NOT EXISTS privacy_policy_content (
            id INT NOT NULL PRIMARY KEY,
            content LONGTEXT NOT NULL,
            updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                ON UPDATE CURRENT_TIMESTAMP
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4'
    );

    $ready = true;
}

function privacy_policy_get_record(PDO $dbh, bool $createIfMissing = true): ?object
{
    if ($createIfMissing) {
        privacy_policy_ensure_table($dbh);
    }

    $query = $dbh->prepare(
        'SELECT content, updated_at
         FROM privacy_policy_content
         WHERE id = 1
         LIMIT 1'
    );
    $query->execute();
    $record = $query->fetch(PDO::FETCH_OBJ);

    return $record ?: null;
}

function privacy_policy_save(PDO $dbh, string $content): void
{
    privacy_policy_ensure_table($dbh);

    $query = $dbh->prepare(
        'INSERT INTO privacy_policy_content (id, content)
         VALUES (1, :content)
         ON DUPLICATE KEY UPDATE content = VALUES(content)'
    );
    $query->execute(['content' => $content]);
}
