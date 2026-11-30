<?php
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__ . '/../includes/config.php';
require_once __DIR__ . '/../includes/api-response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    header('Allow: POST');
    app_api_error('method_not_allowed', 405);
    exit;
}

try {
    $query = $dbh->query('SELECT withName, pointsConv, withMethod, withNote FROM settings ORDER BY id LIMIT 1');
    $result = $query->fetch(PDO::FETCH_OBJ);
    if (!$result) {
        app_api_error('settings_unavailable', 503);
        exit;
    }
    app_api_json([
        'status' => 'success',
        'settings' => [
            'withdrawal_name' => (string)$result->withName,
            'points_conversion' => (string)$result->pointsConv,
            'withdrawal_method' => (string)$result->withMethod,
            'withdrawal_note' => (string)$result->withNote
        ],
        'server_date' => gmdate('Y-m-d')
    ]);
} catch (Throwable $e) {
    error_log('App settings read failed: ' . $e->getMessage());
    app_api_error('settings_unavailable', 503);
}
