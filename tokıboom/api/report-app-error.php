<?php
declare(strict_types=1);
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__ . '/../includes/rate-limiter.php';
header('Content-Type: application/json; charset=utf-8');
header('Cache-Control: no-store');
if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405); header('Allow: POST');
    echo json_encode(['status'=>'error','error'=>'method_not_allowed']); exit;
}
$raw = file_get_contents('php://input');
if (!is_string($raw) || strlen($raw) > 12288) {
    http_response_code(413); echo json_encode(['status'=>'error','error'=>'payload_too_large']); exit;
}
$identity = hash('sha256', (string)($_SERVER['REMOTE_ADDR'] ?? 'unknown'));
$rate = app_rate_limit_check('android-error-report', $identity, 20, 900);
if (!$rate['allowed']) {
    http_response_code(429); echo json_encode(['status'=>'error','error'=>'rate_limited']); exit;
}
$data = json_decode($raw, true);
if (!is_array($data)) {
    http_response_code(400); echo json_encode(['status'=>'error','error'=>'invalid_json']); exit;
}
$fields = ['area'=>40,'message'=>180,'endpoint'=>180,'http_status'=>8,'exception'=>500,'stack'=>5000,'android'=>30,'app_version'=>30];
$entry = ['received_at'=>gmdate('c'),'source'=>'android'];
foreach ($fields as $key=>$max) {
    if (isset($data[$key]) && is_scalar($data[$key])) {
        $entry[$key] = substr(str_replace(["\r","\n","\0"], ' ', (string)$data[$key]), 0, $max);
    }
}
$dir = dirname(__DIR__) . '/logs';
if (!is_dir($dir) && !@mkdir($dir, 0750, true) && !is_dir($dir)) {
    http_response_code(503); echo json_encode(['status'=>'error','error'=>'storage_unavailable']); exit;
}
$line = json_encode($entry, JSON_UNESCAPED_SLASHES | JSON_INVALID_UTF8_SUBSTITUTE);
if (!is_string($line) || file_put_contents($dir . '/android-errors.log', $line . PHP_EOL, FILE_APPEND | LOCK_EX) === false) {
    http_response_code(503); echo json_encode(['status'=>'error','error'=>'write_failed']); exit;
}
echo json_encode(['status'=>'success']);
