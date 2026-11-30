<?php
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__ . '/../includes/config.php';
require_once __DIR__ . '/../includes/user-auth.php';
require_once __DIR__ . '/../includes/api-response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    header('Allow: POST');
    app_api_error('method_not_allowed', 405);
    exit;
}

$email = strtolower(trim((string)($_POST['email'] ?? '')));
$password = (string)($_POST['password'] ?? '');
$user = app_auth_user($dbh, $email, $password, false, false);
if (!$user) {
    app_api_error('authentication_failed', 401);
    exit;
}
if ((int)$user->status !== 1) {
    app_api_error('account_blocked', 403);
    exit;
}

app_api_json([
    'status' => 'success',
    'user' => [
        'id' => (int)$user->id,
        'name' => (string)$user->name,
        'email' => (string)$user->email,
        'points' => (string)$user->mocions,
        'level' => (int)$user->level
    ]
]);
