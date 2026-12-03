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
    app_game_reward_json(['error' => 'Invalid rewarded life status request']);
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
    $query = $dbh->prepare(
        'SELECT id,day_date,status,expires_at,(expires_at<=UTC_TIMESTAMP()) AS is_expired
         FROM game_life_ad_attempts
         WHERE user_id=:uid AND token_hash=:token LIMIT 1 FOR UPDATE'
    );
    $query->execute(['uid' => $user->id, 'token' => hash('sha256', $token)]);
    $attempt = $query->fetch(PDO::FETCH_OBJ);
    if (!$attempt) {
        $dbh->rollBack();
        http_response_code(404);
        app_game_reward_json(['error' => 'Rewarded life request not found']);
        exit;
    }
    if ($attempt->status === 'pending' && (int)$attempt->is_expired === 1) {
        $dbh->prepare(
            "UPDATE game_life_ad_attempts SET status='expired'
             WHERE id=:id AND status='pending'"
        )->execute(['id' => $attempt->id]);
        $attempt->status = 'expired';
    }
    $dbh->commit();
    app_game_reward_json([
        'status' => $attempt->status === 'claimed' ? 'success' : $attempt->status
    ]);
} catch (Throwable $e) {
    if ($dbh->inTransaction()) $dbh->rollBack();
    error_log('Game life ad status failed: ' . $e->getMessage());
    http_response_code(503);
    app_game_reward_json(['error' => 'Reward verification status unavailable']);
}
