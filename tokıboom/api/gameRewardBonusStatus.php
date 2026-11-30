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
$token = strtolower(trim((string)($_POST['attempt_token'] ?? '')));
if (!filter_var($email, FILTER_VALIDATE_EMAIL)
    || ($password === '' && !app_request_has_access_token())
    || !preg_match('/^[a-f0-9]{64}$/', $token)) {
    http_response_code(400);
    app_game_reward_json(['error' => 'Invalid bonus status request']);
    exit;
}

try {
    $user = app_auth_user($dbh, $email, $password, true, true);
    if (!$user) {
        http_response_code(401);
        app_game_reward_json(['error' => 'Authentication failed']);
        exit;
    }

    $attemptQuery = $dbh->prepare(
        'SELECT id,level,status FROM game_reward_attempts WHERE user_id=:uid AND token_hash=:token LIMIT 1'
    );
    $attemptQuery->execute([
        'uid' => $user->id,
        'token' => hash('sha256', $token)
    ]);
    $attempt = $attemptQuery->fetch(PDO::FETCH_OBJ);
    if (!$attempt || $attempt->status !== 'claimed') {
        http_response_code(409);
        app_game_reward_json(['error' => 'Base game reward is not claimed']);
        exit;
    }

    $baseQuery = $dbh->prepare(
        'SELECT points FROM game_reward_ledger WHERE user_id=:uid AND attempt_id=:attempt LIMIT 1'
    );
    $baseQuery->execute(['uid' => $user->id, 'attempt' => $attempt->id]);
    $base = $baseQuery->fetch(PDO::FETCH_OBJ);
    if (!$base) {
        http_response_code(409);
        app_game_reward_json(['error' => 'Base reward audit record missing']);
        exit;
    }

    $bonusQuery = $dbh->prepare(
        'SELECT amount,balance_after FROM account_ledger WHERE user_id=:uid AND idempotency_key=:key LIMIT 1'
    );
    $bonusQuery->execute([
        'uid' => $user->id,
        'key' => 'game-reward-bonus:' . (int)$attempt->id
    ]);
    $bonus = $bonusQuery->fetch(PDO::FETCH_OBJ);

    if (!$bonus) {
        app_game_reward_json([
            'status' => 'pending',
            'base_points' => (int)$base->points
        ]);
        exit;
    }

    app_game_reward_json([
        'status' => 'success',
        'base_points' => (int)$base->points,
        'bonus_points' => (int)$bonus->amount,
        'balance' => (int)$bonus->balance_after
    ]);
} catch (Throwable $e) {
    error_log('Game reward bonus status failed: ' . $e->getMessage());
    http_response_code(503);
    app_game_reward_json(['error' => 'Bonus status temporarily unavailable']);
}
