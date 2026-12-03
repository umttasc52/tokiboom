<?php
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__ . '/../includes/config.php';
require_once __DIR__ . '/../includes/user-auth.php';
require_once __DIR__ . '/../includes/game-reward.php';
require_once __DIR__ . '/../includes/game-lives.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    header('Allow: POST');
    app_game_reward_json(['error' => 'POST required']);
    exit;
}
$email = strtolower(trim((string)($_POST['email'] ?? '')));
$password = (string)($_POST['password'] ?? '');
if (!filter_var($email, FILTER_VALIDATE_EMAIL)
    || ($password === '' && !app_request_has_access_token())) {
    http_response_code(400);
    app_game_reward_json(['error' => 'Invalid credentials']);
    exit;
}

$token = bin2hex(random_bytes(32));
try {
    $dbh->beginTransaction();
    $user = app_auth_user($dbh, $email, $password, true, true);
    if (!$user) {
        $dbh->rollBack();
        http_response_code(401);
        app_game_reward_json(['error' => 'Authentication failed']);
        exit;
    }
    app_game_lives_ensure_daily($dbh, (int)$user->id);
    $dailyQuery = $dbh->prepare(
        'SELECT free_lives_used,ad_lives_granted,ad_lives_used
         FROM game_daily_lives WHERE user_id=:uid AND day_date=DATE(DATE_ADD(UTC_TIMESTAMP(),INTERVAL 3 HOUR)) FOR UPDATE'
    );
    $dailyQuery->execute(['uid' => $user->id]);
    $daily = $dailyQuery->fetch(PDO::FETCH_ASSOC);
    $pendingQuery = $dbh->prepare(
        "SELECT COUNT(*) FROM game_life_ad_attempts
         WHERE user_id=:uid AND day_date=DATE(DATE_ADD(UTC_TIMESTAMP(),INTERVAL 3 HOUR))
           AND status='pending' AND expires_at>UTC_TIMESTAMP()"
    );
    $pendingQuery->execute(['uid' => $user->id]);
    $snapshot = app_game_lives_snapshot($daily ?: [], (int)$pendingQuery->fetchColumn());

    if ($snapshot['free_remaining'] > 0 || $snapshot['ad_lives_available'] > 0) {
        $dbh->rollBack();
        http_response_code(409);
        app_game_reward_json(['error' => 'Use your available lives before watching another ad']);
        exit;
    }
    if ($snapshot['ad_slots_remaining'] < 1) {
        $dbh->rollBack();
        http_response_code(429);
        app_game_reward_json(['error' => 'Daily rewarded life limit reached']);
        exit;
    }

    $insert = $dbh->prepare(
        "INSERT INTO game_life_ad_attempts(user_id,day_date,token_hash,status,created_at,expires_at)
         VALUES(:uid,DATE(DATE_ADD(UTC_TIMESTAMP(),INTERVAL 3 HOUR)),:token,'pending',UTC_TIMESTAMP(),
                DATE_ADD(UTC_TIMESTAMP(),INTERVAL 10 MINUTE))"
    );
    $insert->execute(['uid' => $user->id, 'token' => hash('sha256', $token)]);
    $dbh->commit();
    app_game_reward_json([
        'status' => 'pending',
        'ad_token' => $token,
        'expires_in' => 600,
        'ad_slots_remaining' => $snapshot['ad_slots_remaining'] - 1
    ]);
} catch (Throwable $e) {
    if ($dbh->inTransaction()) $dbh->rollBack();
    error_log('Game life ad start failed: ' . $e->getMessage());
    http_response_code(503);
    app_game_reward_json(['error' => 'Rewarded ad service unavailable; database migration may be required']);
}
