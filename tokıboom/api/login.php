<?php
header('Content-Type: application/json; charset=utf-8');
header('Cache-Control: no-store');
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__ . '/../includes/config.php';
require_once __DIR__ . '/../includes/user-auth.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    header('Allow: POST');
    echo json_encode(['error' => 'method_not_allowed']);
    exit;
}

$email = strtolower(trim((string)($_POST['email'] ?? '')));
$password = (string)($_POST['password'] ?? '');
if (!filter_var($email, FILTER_VALIDATE_EMAIL) || $password === '') {
    http_response_code(400);
    echo json_encode(['error' => 'invalid_credentials']);
    exit;
}

try {
    $user = app_auth_user($dbh, $email, $password, true, false);
    if (!$user) {
        http_response_code(401);
        echo json_encode(['error' => 'authentication_failed']);
        exit;
    }

    $accessToken = app_issue_session($dbh, $user);
    echo json_encode([
        'status' => 'success',
        'access_token' => $accessToken,
        'token_type' => 'Bearer',
        'expires_in' => 2592000
    ]);
} catch (Throwable $e) {
    error_log('Login/session creation failed: ' . $e->getMessage());
    http_response_code(503);
    echo json_encode(['error' => 'session_service_unavailable']);
}
