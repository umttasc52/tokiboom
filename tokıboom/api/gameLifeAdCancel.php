<?php
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__ . '/../includes/config.php';
require_once __DIR__ . '/../includes/user-auth.php';
require_once __DIR__ . '/../includes/game-reward.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    header('Allow: POST');
    app_game_reward_json(['error' => 'POST required']);
    exit;
}

$email = strtolower(trim((string)($_POST['email'] ?? '')));
$password = (string)($_POST['password'] ?? '');
$token = strtolower(trim((string)($_POST['ad_token'] ?? '')));
if (!filter_var($email, FILTER_VALIDATE_EMAIL)
    || ($password === '' && !app_request_has_access_token())
    || !preg_match('/^[a-f0-9]{64}$/', $token)) {
    http_response_code(400);
    app_game_reward_json(['error' => 'Invalid rewarded life cancellation request']);
    exit;
}

try {
    $user = app_auth_user($dbh, $email, $password, true, false);
    if (!$user) {
        http_response_code(401);
        app_game_reward_json(['error' => 'Authentication failed']);
        exit;
    }

    $cancel = $dbh->prepare(
        "UPDATE game_life_ad_attempts
         SET status='expired'
         WHERE user_id=:uid AND token_hash=:token AND status='pending'
           AND expires_at>UTC_TIMESTAMP()"
    );
    $cancel->execute([
        'uid' => $user->id,
        'token' => hash('sha256', $token)
    ]);

    app_game_reward_json([
        'status' => 'success',
        'released' => $cancel->rowCount() === 1
    ]);
} catch (Throwable $e) {
    error_log('Game life ad cancel failed: ' . $e->getMessage());
    http_response_code(503);
    app_game_reward_json(['error' => 'Rewarded life reservation could not be released']);
}
