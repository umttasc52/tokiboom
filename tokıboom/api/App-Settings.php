<?php
header('Content-Type: text/plain; charset=utf-8');
header('Cache-Control: no-store');

require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__ . '/../includes/config.php';

// The Android client posts this request using form-urlencoded data.
if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    header('Allow: POST');
    echo 'POST required';
    exit;
}

try {
    $query = $dbh->query('SELECT withName, pointsConv, withMethod, withNote FROM settings ORDER BY id LIMIT 1');
    $result = $query->fetch(PDO::FETCH_OBJ);

    if (!$result) {
        http_response_code(503);
        echo 'Settings unavailable';
        exit;
    }

    echo 'N1' . (string)$result->withName . 'N2';
    echo 'M1' . (string)$result->pointsConv . 'M2';
    echo 'E1' . (string)$result->withMethod . 'E2';
    echo 'I1' . (string)$result->withNote . 'I2';
    echo 'T1' . date('Y-m-d') . 'T2';
} catch (Throwable $e) {
    error_log('App settings read failed: ' . $e->getMessage());
    http_response_code(503);
    echo 'Settings unavailable';
}
