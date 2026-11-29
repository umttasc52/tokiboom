<?php
require_once __DIR__ . '/../includes/admin-security.php';
require_once __DIR__ . '/../includes/config.php';
require_once __DIR__ . '/../includes/privacy-policy-storage.php';

admin_require_login();

$message = '';
$error = '';
$policy = privacy_policy_default_content();

try {
    $record = privacy_policy_get_record($dbh);
    if ($record && trim((string) $record->content) !== '') {
        $policy = (string) $record->content;
    }

    if ($_SERVER['REQUEST_METHOD'] === 'POST') {
        admin_verify_csrf();

        $submittedPolicy = $_POST['policy_content'] ?? '';
        $submittedPolicy = is_string($submittedPolicy) ? trim($submittedPolicy) : '';

        if ($submittedPolicy === '' || strlen($submittedPolicy) > 200000) {
            $error = 'Metin boş olamaz ve 200 KB sınırını aşamaz.';
            $policy = $submittedPolicy;
        } else {
            privacy_policy_save($dbh, $submittedPolicy);
            $policy = $submittedPolicy;
            $message = 'Gizlilik politikası kaydedildi.';
        }
    }
} catch (Throwable $exception) {
    error_log('Privacy policy admin error: ' . $exception->getMessage());
    $error = 'Gizlilik politikası yüklenirken veya kaydedilirken hata oluştu. Veritabanı yetkilerini kontrol edin.';
}
?>
<!doctype html>
<html lang="tr">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Privacy Policy - <?php echo admin_h(admin_app_name($dbh)); ?></title>
    <link rel="stylesheet" href="assets/css/admin.css?v=<?php echo is_file(__DIR__ . '/assets/css/admin.css') ? (string) filemtime(__DIR__ . '/assets/css/admin.css') : '1'; ?>">
</head>
<body>
<div id="wrapper">
    <?php include __DIR__ . '/../includes/leftbar.php'; ?>
    <main class="container-fluid">
        <div class="page-heading">
            <div>
                <h1>Privacy Policy</h1>
                <p>Public privacy policy text editor</p>
            </div>
            <div class="page-heading-actions">
                <a class="btn btn-outline-secondary" href="../privacy_policy.php" target="_blank" rel="noopener">View public page</a>
            </div>
        </div>

        <?php if ($message !== ''): ?>
            <div class="alert alert-success" role="alert"><?php echo admin_h($message); ?></div>
        <?php endif; ?>
        <?php if ($error !== ''): ?>
            <div class="alert alert-danger" role="alert"><?php echo admin_h($error); ?></div>
        <?php endif; ?>

        <section class="card">
            <div class="card-header">Privacy policy content</div>
            <div class="card-body">
                <form method="post">
                    <?php echo admin_csrf_field(); ?>
                    <label for="policy_content">Page text</label>
                    <textarea id="policy_content" name="policy_content" rows="28" maxlength="200000" class="form-control privacy-editor" required><?php echo admin_h($policy); ?></textarea>
                    <p class="form-help">Düz metin ve satır boşlukları korunur. HTML ve script çalıştırılmaz.</p>
                    <div class="mb-3">
                        <button class="btn btn-primary" type="submit">Save privacy policy</button>
                    </div>
                </form>
            </div>
        </section>
    </main>
</div><!-- #content -->
<footer class="sticky-footer">
    <div class="container my-auto">
        <div class="text-center my-auto copyright">TokıBoom Admin</div>
    </div>
</footer>
</div><!-- #content-wrapper -->
</div><!-- #wrapper -->
</body>
</html>
