<?php
declare(strict_types=1);

require_once __DIR__ . '/../includes/admin-security.php';
admin_require_login();

$isPost = $_SERVER['REQUEST_METHOD'] === 'POST';
if ($isPost) {
    admin_verify_csrf();

    $logFile = dirname(__DIR__) . '/logs/error.log';
    $marker = 'LOGGER_SELF_TEST_' . bin2hex(random_bytes(8));

    trigger_error($marker, E_USER_WARNING);

    clearstatcache(true, $logFile);
    $logExists = is_file($logFile) && is_readable($logFile);
    $logWritable = is_file($logFile) && is_writable($logFile);
    $logSize = $logExists ? filesize($logFile) : false;
    $containsMarker = false;

    if ($logExists) {
        $contents = @file_get_contents($logFile);
        $containsMarker = is_string($contents) && strpos($contents, $marker) !== false;
    }
}

header('Content-Type: text/html; charset=utf-8');
?>
<!doctype html>
<html lang="tr">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Logger self-test</title>
<style>
body{font:16px system-ui,sans-serif;max-width:680px;margin:40px auto;padding:0 16px;line-height:1.5}
.result{padding:16px;border:1px solid #ccc;border-radius:10px}
.ok{color:#176b35}.fail{color:#a32121}
button{padding:12px 18px;font-size:16px;cursor:pointer}
a{display:inline-block;margin-top:16px}
</style>
</head>
<body>
<h1>PHP hata kayıt testi</h1>
<?php if (!$isPost): ?>
<p>Bu test yalnızca bir zararsız PHP uyarısı oluşturur ve <code>logs/error.log</code> dosyasına yazılıp yazılmadığını kontrol eder. Veritabanına veya kullanıcı/ödeme verilerine dokunmaz.</p>
<form method="post">
<?php echo admin_csrf_field(); ?>
<button type="submit">Hata kaydını test et</button>
</form>
<?php else: ?>
<div class="result">
<?php if ($containsMarker): ?>
<p class="ok"><strong>Başarılı:</strong> PHP test uyarısı logs/error.log dosyasına yazıldı ve doğrulandı.</p>
<?php else: ?>
<p class="fail"><strong>Başarısız:</strong> Test kaydı dosyada bulunamadı.</p>
<p>Dosya mevcut ve okunabilir: <?php echo $logExists ? 'Evet' : 'Hayır'; ?></p>
<p>Dosya yazılabilir: <?php echo $logWritable ? 'Evet' : 'Hayır'; ?></p>
<p>Dosya boyutu: <?php echo $logSize === false ? 'Okunamadı' : (int)$logSize . ' byte'; ?></p>
<?php endif; ?>
</div>
<?php endif; ?>
<p>Test tamamlanınca bu geçici sayfa kaldırılacaktır.</p>
<a href="dashboard.php">Admin paneline dön</a>
</body>
</html>
