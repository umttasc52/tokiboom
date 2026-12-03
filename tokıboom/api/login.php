<?php
header('Content-Type: application/json; charset=utf-8');
header('Cache-Control: no-store');
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__ . '/../includes/config.php';
require_once __DIR__ . '/../includes/user-auth.php';
require_once __DIR__ . '/../includes/rate-limiter.php';
require_once __DIR__ . '/../includes/api-response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    header('Allow: POST');
    app_api_error('method_not_allowed', 405);
    exit;
}

$email = strtolower(trim((string)($_POST['email'] ?? '')));
$password = (string)($_POST['password'] ?? '');
if (!filter_var($email, FILTER_VALIDATE_EMAIL) || $password === '') {
    app_api_error('invalid_credentials', 400);
    exit;
}

$ipIdentity = app_rate_limit_identity();
$accountIdentity = hash('sha256', $email);
$ipRateLimit = app_rate_limit_check('user-login-ip', $ipIdentity, 60, 900);
$accountRateLimit = app_rate_limit_check('user-login-account', $accountIdentity, 10, 900);
if (!$ipRateLimit['allowed'] || !$accountRateLimit['allowed']) {
    $retryAfter = max($ipRateLimit['retry_after'], $accountRateLimit['retry_after']);
    app_api_error('too_many_attempts', 429, ['retry_after' => $retryAfter]);
    exit;
}

try {
    $user = app_auth_user($dbh, $email, $password, true, false);
    if (!$user) {
        http_response_code(401);
        app_api_error('authentication_failed', 401);
        exit;
    }

    $verified = $dbh->prepare('SELECT email_verified FROM users WHERE id=:id LIMIT 1');
    $verified->execute(['id' => (int)$user->id]);
    if ((int)$verified->fetchColumn() !== 1) {
        app_api_error('email_not_verified', 403);
        exit;
    }

    app_rate_limit_clear('user-login-account', $accountIdentity);

    try {
        $accessToken = app_issue_session($dbh, $user);
        app_api_json([
            'status' => 'success',
            'access_token' => $accessToken,
            'token_type' => 'Bearer',
            'expires_in' => 2592000
        ]);
    } catch (Throwable $sessionError) {
        // Keep login usable on hosts where the DB account cannot create the additive session table.
        error_log('Bearer session unavailable; using encrypted password fallback: ' . $sessionError->getMessage());
        app_api_json([
            'status' => 'success',
            'session_mode' => 'password_fallback'
        ]);
    }
} catch (Throwable $e) {
    error_log('Login authentication failed: ' . $e->getMessage());
    http_response_code(503);
    app_api_error('authentication_service_unavailable', 503);
}
