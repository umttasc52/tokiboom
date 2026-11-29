<?php
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__ . '/../includes/config.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    header('Allow: POST');
    echo 'POST required';
    exit;
}

$rawVersion = $_POST['versionName'] ?? '';
if (!is_string($rawVersion)) {
    http_response_code(400);
    echo 'Invalid version';
    exit;
}
$appVersion = trim($rawVersion);
if ($appVersion === '' || strlen($appVersion) > 50 || !preg_match('/^[A-Za-z0-9][A-Za-z0-9._+-]{0,49}$/', $appVersion)) {
    http_response_code(400);
    echo 'Invalid version';
    exit;
}

$query = $dbh->prepare('SELECT appVersion FROM settings WHERE id=1 LIMIT 1');
$query->execute();
$result = $query->fetch(PDO::FETCH_OBJ);
if (!$result) {
    http_response_code(503);
    echo 'Update service unavailable';
    exit;
}

$requiredVersion = trim((string) $result->appVersion);
if ($requiredVersion === '' || !preg_match('/^[A-Za-z0-9][A-Za-z0-9._+-]{0,49}$/', $requiredVersion)) {
    http_response_code(503);
    echo 'Invalid update configuration';
    exit;
}

// Server setting is the minimum required version. Current or newer clients continue.
if (version_compare($appVersion, $requiredVersion, '>=')) {
    echo 'No Update';
} else {
    echo 'Update required: ' . $requiredVersion;
}
