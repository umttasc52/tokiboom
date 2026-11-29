<?php
require_once __DIR__.'/../includes/admin-security.php';
require_once __DIR__.'/../includes/config.php';
admin_require_login();

$defaultPolicy="MOBİLPROF / TokıBoom Gizlilik Politikası\n\nBu metin TokıBoom mobil uygulaması ve ilgili web hizmetlerinde kişisel verilerin nasıl işlenebileceğini açıklar.\n\n1. İşlenen bilgiler\nHesap bilgileri: kayıt sırasında ad, e-posta adresi ve parola. Parolalar sunucuda güvenli parola özeti olarak saklanır.\nCihaz bilgisi: kayıt isteğiyle gönderilen cihaz üreticisi ve model bilgisi.\nOyun ve hesap hareketleri: seviye, puan bakiyesi, başarımlar, ödül denemeleri ve işlem kayıtları.\nÖdeme/çekim talepleri: talep edilen yöntem, hesap bilgisi, puan tutarı ve talep durumu. Hassas bilgileri bu alanlara yazmamanızı öneririz.\nReklam ve teknik veriler: Google Mobile Ads (AdMob) reklam sunumu, ölçüm, dolandırıcılığın önlenmesi ve ilgili hizmetler için cihaz/reklam tanımlayıcıları veya teknik/kullanım verileri işleyebilir.\n\n2. Kullanım amaçları\nHesap oluşturmak, oturum açmayı ve hesap güvenliğini sağlamak; oyun ilerlemesini, puanları, başarımları ve ödül işlemlerini yürütmek; çekim taleplerini değerlendirmek ve kötüye kullanımı önlemek; destek taleplerini yanıtlamak; reklamları göstermek ve ölçmek; yasal yükümlülükleri yerine getirmek.\n\n3. Verilerin paylaşılması\nHesap ve oyun verileri hizmetin barındırıldığı sunucu ve veritabanında işlenir. Reklam hizmetleri için Google, AdMob SDK'sı aracılığıyla veri işleyebilir. Teknik altyapı veya yasal zorunluluklar nedeniyle yetkili hizmet sağlayıcılarla veya yetkili kamu kurumlarıyla gerekli ölçüde paylaşım yapılabilir. Kişisel verileri satmayı amaçlamıyoruz.\n\n4. Saklama ve güvenlik\nVeriler, hizmeti sunmak için gerekli olduğu süre boyunca ve ilgili yasal yükümlülükler kapsamında tutulur. Parolalar sunucuda güvenli parola hash mekanizmasıyla saklanır. HTTPS kullanılması hedeflenir. Hiçbir elektronik aktarım veya saklama yöntemi mutlak güvenlik garantisi vermez.\n\n5. Hesap silme ve haklar\nUygulamadaki Hakkında → Hesabı Sil bölümünü kullanarak hesabınızın silinmesini isteyebilirsiniz. Ayrıca erişim, düzeltme veya silme talepleri için umttasc@gmail.com adresine yazabilirsiniz. Yasal olarak saklanması gereken veriler silme talebinden etkilenmeyebilir.\n\n6. Çocukların gizliliği\nUygulama özellikle çocuklara yönelik tasarlanmamıştır. Ebeveyn veya yasal temsilci, çocuğuna ait bilgilerin izinsiz işlendiğini düşünüyorsa iletişime geçebilir.\n\n7. Üçüncü taraf bağlantıları ve reklam sağlayıcıları\nReklam ve üçüncü taraf hizmet sağlayıcılarının veri işleme uygulamaları kendi politikalarına tabidir. Google için https://policies.google.com/privacy adresini inceleyebilirsiniz.\n\n8. Politika değişiklikleri\nUygulama, hizmetler veya yasal gereklilikler değiştiğinde bu politika güncellenebilir. Güncel metin bu sayfada yayımlanır.\n\n9. İletişim\nGizlilik ve kişisel verilerle ilgili sorular: umttasc@gmail.com";
$message='';
$error='';
try {
    $dbh->exec("CREATE TABLE IF NOT EXISTS privacy_policy_content (
        id INT NOT NULL PRIMARY KEY,
        content LONGTEXT NOT NULL,
        updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
    $stmt=$dbh->prepare('SELECT content FROM privacy_policy_content WHERE id=1 LIMIT 1');
    $stmt->execute();
    $stored=$stmt->fetchColumn();
    $policy=is_string($stored) && trim($stored)!=='' ? $stored : $defaultPolicy;
    if ($_SERVER['REQUEST_METHOD']==='POST') {
        admin_verify_csrf();
        $policyRaw=$_POST['policy_content']??'';
        if(!is_string($policyRaw)) $policyRaw='';
        $policy=trim($policyRaw);
        if($policy==='' || strlen($policy)>200000) {
            $error='Metin boş olamaz ve 200 KB sınırını aşamaz.';
        } else {
            $save=$dbh->prepare('INSERT INTO privacy_policy_content(id,content) VALUES(1,:content) ON DUPLICATE KEY UPDATE content=VALUES(content)');
            $save->execute(['content'=>$policy]);
            $message='Gizlilik politikası kaydedildi.';
        }
    }
} catch(Throwable $e) {
    error_log('Privacy policy admin error: '.$e->getMessage());
    $error='Gizlilik politikası yüklenirken veya kaydedilirken hata oluştu. Veritabanı yetkilerini kontrol edin.';
    if(!isset($policy)) $policy=$defaultPolicy;
}
?>
<!doctype html><html lang="tr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Privacy Policy - <?php echo admin_h(admin_app_name($dbh)); ?></title>
<link rel="stylesheet" href="assets/css/admin.css?v=<?php echo is_file(__DIR__.'/assets/css/admin.css')?(string)filemtime(__DIR__.'/assets/css/admin.css'):'1'; ?>"></head>
<body><div id="wrapper"><?php include('../includes/leftbar.php'); ?>
<div class="container-fluid"><div class="page-heading"><div><h1>Privacy Policy</h1><p>Public privacy policy text editor</p></div><div class="page-heading-actions"><a class="btn btn-outline-secondary" target="_blank" rel="noopener" href="../privacy_policy.php">View public page</a></div></div>
<?php if($message):?><div class="alert alert-success" role="alert"><?php echo admin_h($message);?></div><?php endif;?>
<?php if($error):?><div class="alert alert-danger" role="alert"><?php echo admin_h($error);?></div><?php endif;?>
<div class="card"><div class="card-header">Privacy policy content</div><div class="card-body">
<form method="post"><?php echo admin_csrf_field();?>
<label for="policy_content">Page text</label>
<textarea id="policy_content" name="policy_content" rows="28" maxlength="200000" class="form-control privacy-editor" required><?php echo admin_h($policy);?></textarea>
<p class="form-help">Düz metin ve satır boşlukları korunur. HTML/script çalıştırılmaz.</p>
<div class="mb-3"><button class="btn btn-primary" type="submit">Save privacy policy</button></div>
</form></div></div></div></div></body></html>