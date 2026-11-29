<?php
require_once __DIR__ . '/../includes/error-logger.php';

// A new authenticated start rotates the previous token, recovering abandoned sessions.
// FTP publishing uses a refreshed sync manifest to reconcile server-side file state.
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
if (!filter_var($email, FILTER_VALIDATE_EMAIL) || $password === '') {
    http_response_code(400);
    app_game_reward_json(['error' => 'Invalid credentials']);
    exit;
}

$token = bin2hex(random_bytes(32));
$tokenHash = hash('sha256', $token);
try {
    $dbh->beginTransaction();
    $user = app_auth_user($dbh, $email, $password, true, true);
    if (!$user) {
        $dbh->rollBack();
        http_response_code(401);
        app_game_reward_json(['error' => 'Authentication failed']);
        exit;
    }
    $level = max(1, (int)$user->level);
    if ($level > 70) {
        $dbh->rollBack();
        http_response_code(409);
        app_game_reward_json(['error' => 'All supported levels completed']);
        exit;
    }
    $points = app_game_reward_points($level);
    $find = $dbh->prepare('SELECT id,status,(expires_at > UTC_TIMESTAMP()) AS is_active FROM game_reward_attempts WHERE user_id=:uid AND level=:level FOR UPDATE');
    $find->execute(['uid' => $user->id, 'level' => $level]);
    $existing = $find->fetch(PDO::FETCH_OBJ);
    if ($existing && $existing->status === 'claimed') {
        $dbh->rollBack();
        http_response_code(409);
        app_game_reward_json(['error' => 'Level reward already claimed']);
        exit;
    }
    // A previous app process may have crashed or lost its network response.
    // Reuse the per-user/per-level row and rotate its secret token instead of
    // locking the player out until the old 20-minute expiry. The old token hash
    // is replaced atomically, so an older game session can no longer claim.
    $recovered = $existing
        && $existing->status === 'started'
        && (int)$existing->is_active === 1;

    if ($existing) {
        $update = $dbh->prepare("UPDATE game_reward_attempts SET token_hash=:token,reward_points=:points,status='started',started_at=UTC_TIMESTAMP(),expires_at=DATE_ADD(UTC_TIMESTAMP(),INTERVAL 20 MINUTE),claimed_at=NULL WHERE id=:id");
        $update->execute(['token' => $tokenHash, 'points' => $points, 'id' => $existing->id]);
    } else {
        $insert = $dbh->prepare("INSERT INTO game_reward_attempts(user_id,level,token_hash,reward_points,status,started_at,expires_at) VALUES(:uid,:level,:token,:points,'started',UTC_TIMESTAMP(),DATE_ADD(UTC_TIMESTAMP(),INTERVAL 20 MINUTE))");
        $insert->execute(['uid' => $user->id, 'level' => $level, 'token' => $tokenHash, 'points' => $points]);
    }
    $dbh->commit();
    app_game_reward_json([
        'attempt_token' => $token,
        'level' => $level,
        'points' => $points,
        'expires_in' => 1200,
        'recovered' => (bool)$recovered
    ]);
} catch (Throwable $e) {
    if ($dbh->inTransaction()) $dbh->rollBack();
    error_log('Game reward start failed: ' . $e->getMessage());
    http_response_code(503);
    app_game_reward_json(['error' => 'Reward service unavailable; database migration may be required']);
}
