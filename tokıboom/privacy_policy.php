<?php
declare(strict_types=1);
require_once __DIR__ . '/includes/config.php';
try {
    $dbh->exec("CREATE TABLE IF NOT EXISTS privacy_policy_content (
        id INT NOT NULL PRIMARY KEY,
        content LONGTEXT NOT NULL,
        updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
    $stmt=$dbh->prepare('SELECT content,updated_at FROM privacy_policy_content WHERE id=1 LIMIT 1');
    $stmt->execute();
    $policy=$stmt->fetch(PDO::FETCH_OBJ);
} catch (Throwable $e) {
    error_log('Privacy policy read failed: '.$e->getMessage());
    $policy=null;
}
$defaultPolicy="MOBİLPROF / TokıBoom Gizlilik Politikası\n\nBu metin TokıBoom mobil uygulaması ve ilgili web hizmetlerinde kişisel verilerin nasıl işlenebileceğini açıklar.\n\n1. İşlenen bilgiler\nHesap bilgileri: kayıt sırasında ad, e-posta adresi ve parola. Parolalar sunucuda güvenli parola özeti olarak saklanır.\nCihaz bilgisi: kayıt isteğiyle gönderilen cihaz üreticisi ve model bilgisi.\nOyun ve hesap hareketleri: seviye, puan bakiyesi, başarımlar, ödül denemeleri ve işlem kayıtları.\nÖdeme/çekim talepleri: talep edilen yöntem, hesap bilgisi, puan tutarı ve talep durumu. Hassas bilgileri bu alanlara yazmamanızı öneririz.\nReklam ve teknik veriler: Google Mobile Ads (AdMob) reklam sunumu, ölçüm, dolandırıcılığın önlenmesi ve ilgili hizmetler için cihaz/reklam tanımlayıcıları veya teknik/kullanım verileri işleyebilir.\n\n2. Kullanım amaçları\nHesap oluşturmak, oturum açmayı ve hesap güvenliğini sağlamak; oyun ilerlemesini, puanları, başarımları ve ödül işlemlerini yürütmek; çekim taleplerini değerlendirmek ve kötüye kullanımı önlemek; destek taleplerini yanıtlamak; reklamları göstermek ve ölçmek; yasal yükümlülükleri yerine getirmek.\n\n3. Verilerin paylaşılması\nHesap ve oyun verileri hizmetin barındırıldığı sunucu ve veritabanında işlenir. Reklam hizmetleri için Google, AdMob SDK'sı aracılığıyla veri işleyebilir. Teknik altyapı veya yasal zorunluluklar nedeniyle yetkili hizmet sağlayıcılarla veya yetkili kamu kurumlarıyla gerekli ölçüde paylaşım yapılabilir. Kişisel verileri satmayı amaçlamıyoruz.\n\n4. Saklama ve güvenlik\nVeriler, hizmeti sunmak için gerekli olduğu süre boyunca ve ilgili yasal yükümlülükler kapsamında tutulur. Parolalar sunucuda güvenli parola hash mekanizmasıyla saklanır. HTTPS kullanılması hedeflenir. Hiçbir elektronik aktarım veya saklama yöntemi mutlak güvenlik garantisi vermez.\n\n5. Hesap silme ve haklar\nUygulamadaki Hakkında → Hesabı Sil bölümünü kullanarak hesabınızın silinmesini isteyebilirsiniz. Ayrıca erişim, düzeltme veya silme talepleri için umttasc@gmail.com adresine yazabilirsiniz. Yasal olarak saklanması gereken veriler silme talebinden etkilenmeyebilir.\n\n6. Çocukların gizliliği\nUygulama özellikle çocuklara yönelik tasarlanmamıştır. Ebeveyn veya yasal temsilci, çocuğuna ait bilgilerin izinsiz işlendiğini düşünüyorsa iletişime geçebilir.\n\n7. Üçüncü taraf bağlantıları ve reklam sağlayıcıları\nReklam ve üçüncü taraf hizmet sağlayıcılarının veri işleme uygulamaları kendi politikalarına tabidir. Google için https://policies.google.com/privacy adresini inceleyebilirsiniz.\n\n8. Politika değişiklikleri\nUygulama, hizmetler veya yasal gereklilikler değiştiğinde bu politika güncellenebilir. Güncel metin bu sayfada yayımlanır.\n\n9. İletişim\nGizlilik ve kişisel verilerle ilgili sorular: umttasc@gmail.com";
$content=isset($policy->content) && trim((string)$policy->content)!=='' ? (string)$policy->content : $defaultPolicy;
$updatedAt=isset($policy->updated_at) ? (string)$policy->updated_at : '';
function privacy_h($value): string { return htmlspecialchars((string)$value, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8'); }
?>
<!doctype html>
<html lang="tr"><head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="theme-color" content="#0b1020"><meta name="description" content="MOBİLPROF gizlilik politikası">
<title>Gizlilik Politikası | MOBİLPROF</title>
<style>
*{box-sizing:border-box}body{margin:0;background:#0b1020;color:#e8eef9;font:16px/1.8 system-ui,-apple-system,"Segoe UI",Roboto,Arial,sans-serif;padding:clamp(16px,4vw,48px)}main{max-width:880px;margin:0 auto;padding:clamp(22px,5vw,58px);background:linear-gradient(155deg,#172238,#121a2d);border:1px solid #ffffff16;border-radius:28px;box-shadow:0 25px 70px #0004}h1{margin:0;color:#fff;font-size:clamp(28px,5vw,44px);letter-spacing:-.04em;line-height:1.2}h1 span{display:block;margin-top:8px;color:#9d8aff;font-size:.42em;letter-spacing:.15em;text-transform:uppercase}p{white-space:pre-wrap;overflow-wrap:anywhere;color:#cbd6e8;margin:0} .updated{margin:16px 0 30px;color:#8696b3;font-size:13px}a{color:#b8a4ff}section{white-space:pre-wrap;overflow-wrap:anywhere}
</style></head><body><main>
<h1>Gizlilik Politikası<span>MOBİLPROF</span></h1>
<?php if($updatedAt!==''): ?><div class="updated">Son güncelleme: <?php echo privacy_h($updatedAt); ?></div><?php endif; ?>
<section><?php echo privacy_h($content); ?></section>
</main></body></html>