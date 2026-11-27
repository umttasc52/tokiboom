<?php
declare(strict_types=1);

require_once __DIR__ . '/../includes/admin-security.php';
admin_require_login();

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    header('Allow: POST');
    exit('Use the test button from this page.');
}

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
a{display:inline-block;margin-top:16px}
</style>
</head>
<body>
<h1>PHP hata kayıt testi</h1>
<div class="result">
<?php if ($containsMarker): ?>
<p class="ok"><strong>Başarılı:</strong> PHP test uyarısı logs/error.log dosyasına yazıldı ve doğrulandı.</p>
<?php else: ?>
<p class="fail"><strong>Başarısız:</strong> Test kaydı dosyada bulunamadı.</p>
<p>Dosya mevcut/okunabilir: <?php echo $logExists ? 'Evet' : 'Hayır'; ?></p>
<p>Dosya yazılabilir: <?php echo $logWritable ? 'Evet' : 'Hayır'; ?></p>
<p>Dosya boyutu: <?php echo $logSize === false ? 'Okunamadı' : (int)$logSize . ' byte'; ?></p>
<?php endif; ?>
</div>
<p>Bu test yalnızca güvenli bir PHP uyarısı oluşturur; kullanıcı, ödeme veya veritabanı verisini değiştirmez.</p>
<a href="dashboard.php">Admin paneline dön</a>
</body>
</html>
