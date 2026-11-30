<?php
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__ . '/../includes/config.php';
require_once __DIR__ . '/../includes/api-response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    header('Allow: POST');
    app_api_error('method_not_allowed', 405);
    exit;
}

$rawVersion = $_POST['versionName'] ?? '';
if (!is_string($rawVersion)) {
    http_response_code(400);
    app_api_error('invalid_version', 400);
    exit;
}
$appVersion = trim($rawVersion);
if ($appVersion === '' || strlen($appVersion) > 50 || !preg_match('/^[A-Za-z0-9][A-Za-z0-9._+-]{0,49}$/', $appVersion)) {
    http_response_code(400);
    app_api_error('invalid_version', 400);
    exit;
}

try {
    $query = $dbh->prepare('SELECT appVersion FROM settings WHERE id=1 LIMIT 1');
    $query->execute();
    $result = $query->fetch(PDO::FETCH_OBJ);
} catch (Throwable $e) {
    error_log('App update check failed: ' . $e->getMessage());
    app_api_error('update_service_unavailable', 503);
    exit;
}
if (!$result) {
    http_response_code(503);
    app_api_error('update_service_unavailable', 503);
    exit;
}

$requiredVersion = trim((string) $result->appVersion);
if ($requiredVersion === '' || !preg_match('/^[A-Za-z0-9][A-Za-z0-9._+-]{0,49}$/', $requiredVersion)) {
    http_response_code(503);
    app_api_error('invalid_update_configuration', 503);
    exit;
}

// Server setting is the minimum required version. Current or newer clients continue.
if (version_compare($appVersion, $requiredVersion, '>=')) {
    app_api_json(['status' => 'success', 'update_required' => false, 'minimum_version' => $requiredVersion]);
} else {
    app_api_json(['status' => 'success', 'update_required' => true, 'minimum_version' => $requiredVersion]);
}
