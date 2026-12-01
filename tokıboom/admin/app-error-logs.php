<?php
require_once __DIR__ . '/../includes/admin-security.php';
require_once __DIR__ . '/../includes/config.php';
admin_require_login();

$path = dirname(__DIR__) . '/logs/android-errors.log';
$notice = '';
$noticeType = 'success';

if ($_SERVER['REQUEST_METHOD'] === 'POST' && ($_POST['action'] ?? '') === 'clear_reports') {
    admin_verify_csrf();

    if (!is_file($path)) {
        $notice = 'There are no stored Android error reports to clear.';
    } else {
        $handle = @fopen($path, 'c+');
        if ($handle === false) {
            $notice = 'Could not open the Android error log. Check server file permissions.';
            $noticeType = 'danger';
        } elseif (!flock($handle, LOCK_EX)) {
            fclose($handle);
            $notice = 'Could not lock the Android error log. Please retry.';
            $noticeType = 'danger';
        } else {
            $cleared = ftruncate($handle, 0);
            fflush($handle);
            flock($handle, LOCK_UN);
            fclose($handle);

            if ($cleared) {
                $notice = 'All previous Android error reports were cleared. New reports will appear here.';
            } else {
                $notice = 'Could not clear the Android error log. Check server file permissions.';
                $noticeType = 'danger';
            }
        }
    }
}
$rows = [];
if (is_file($path) && is_readable($path)) {
    $lines = file($path, FILE_IGNORE_NEW_LINES | FILE_SKIP_EMPTY_LINES);
    if (is_array($lines)) foreach (array_slice(array_reverse($lines), 0, 200) as $line) {
        $item = json_decode($line, true); if (is_array($item)) $rows[] = $item;
    }
}
?>
<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Android errors - <?php echo admin_h(admin_app_name($dbh)); ?></title>
<link rel="stylesheet" href="assets/css/admin.css?v=<?php echo is_file(__DIR__ . '/assets/css/admin.css') ? (string) filemtime(__DIR__ . '/assets/css/admin.css') : '1'; ?>"></head>
<body id="page-top"><div id="wrapper"><?php include __DIR__ . '/../includes/leftbar.php'; ?>
<main class="container-fluid"><div class="page-heading"><div><h1>Android errors</h1><p>Latest diagnostic reports received from Android devices</p></div>
<form method="post" onsubmit="return confirm('Permanently clear all currently stored Android error reports? New reports received afterwards will be kept.');">
<input type="hidden" name="action" value="clear_reports">
<?php echo admin_csrf_field(); ?>
<button class="btn btn-danger" type="submit">Clear all reports</button>
</form></div>
<?php if ($notice !== ''): ?><div class="alert alert-<?php echo admin_h($noticeType); ?>" role="alert"><?php echo admin_h($notice); ?></div><?php endif; ?>
<div class="card shadow"><div class="card-header"><strong>Recent reports (latest 200)</strong></div><div class="card-body"><div class="table-responsive">
<table class="table table-striped table-hover"><thead><tr><th>Received</th><th>Area</th><th>HTTP</th><th>Error</th><th>Endpoint</th><th>Android / App</th><th>Stack</th></tr></thead><tbody>
<?php if (!$rows): ?><tr><td colspan="7" class="text-center text-muted">No Android error reports received yet.</td></tr>
<?php else: foreach ($rows as $row): ?><tr>
<td><?php echo admin_h($row['received_at'] ?? ''); ?></td><td><?php echo admin_h($row['area'] ?? ''); ?></td><td><?php echo admin_h($row['http_status'] ?? ''); ?></td>
<td><?php echo admin_h($row['exception'] ?? $row['message'] ?? ''); ?><br><?php echo admin_h($row['message'] ?? ''); ?></td>
<td><?php echo admin_h($row['endpoint'] ?? ''); ?></td><td><?php echo admin_h(($row['android'] ?? '') . ' / ' . ($row['app_version'] ?? '')); ?></td>
<td><details><summary>View</summary><pre style="white-space:pre-wrap;max-width:520px"><?php echo admin_h($row['stack'] ?? ''); ?></pre></details></td>
</tr><?php endforeach; endif; ?></tbody></table></div></div></div></main></div></body></html>
