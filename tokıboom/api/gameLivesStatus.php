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

try {
    $user = app_auth_user($dbh, $email, $password, true, false);
    if (!$user) {
        http_response_code(401);
        app_game_reward_json(['error' => 'Authentication failed']);
        exit;
    }
    $dbh->beginTransaction();
    app_game_lives_ensure_daily($dbh, (int)$user->id);
    $dailyQuery = $dbh->prepare(
        'SELECT free_lives_used,ad_lives_granted,ad_lives_used,admin_lives_remaining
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
    $dbh->commit();
    app_game_reward_json(['status' => 'success'] + $snapshot);
} catch (Throwable $e) {
    if ($dbh->inTransaction()) $dbh->rollBack();
    error_log('Game lives status failed: ' . $e->getMessage());
    http_response_code(503);
    app_game_reward_json(['error' => 'Lives service unavailable; database migration may be required']);
}
