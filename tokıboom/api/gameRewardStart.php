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
$tokenHash = hash('sha256', $token);
$gameSeed = (int)hexdec(substr(hash('sha256', $token), 0, 12));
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
    if ($level > 200) {
        $dbh->rollBack();
        http_response_code(409);
        app_game_reward_json(['error' => 'All supported levels completed']);
        exit;
    }

    app_game_lives_ensure_daily($dbh, (int)$user->id);
    $dailyQuery = $dbh->prepare(
        'SELECT free_lives_used,ad_lives_granted,ad_lives_used,admin_lives_remaining
         FROM game_daily_lives WHERE user_id=:uid AND day_date=DATE(DATE_ADD(UTC_TIMESTAMP(),INTERVAL 3 HOUR)) FOR UPDATE'
    );
    $dailyQuery->execute(['uid' => $user->id]);
    $daily = $dailyQuery->fetch(PDO::FETCH_ASSOC);
    if (!$daily) throw new RuntimeException('Daily lives row could not be locked');

    $find = $dbh->prepare(
        'SELECT id,status,reward_points,(expires_at > UTC_TIMESTAMP()) AS is_active
         FROM game_reward_attempts WHERE user_id=:uid AND level=:level FOR UPDATE'
    );
    $find->execute(['uid' => $user->id, 'level' => $level]);
    $existing = $find->fetch(PDO::FETCH_OBJ);
    if ($existing && $existing->status === 'claimed') {
        $dbh->rollBack();
        http_response_code(409);
        app_game_reward_json(['error' => 'Level reward already claimed']);
        exit;
    }

    $recovered = $existing
        && $existing->status === 'started'
        && (int)$existing->is_active === 1;

    $pendingQuery = $dbh->prepare(
        "SELECT COUNT(*) FROM game_life_ad_attempts
         WHERE user_id=:uid AND day_date=DATE(DATE_ADD(UTC_TIMESTAMP(),INTERVAL 3 HOUR))
           AND status='pending' AND expires_at>UTC_TIMESTAMP()"
    );
    $pendingQuery->execute(['uid' => $user->id]);
    $lives = app_game_lives_snapshot($daily, (int)$pendingQuery->fetchColumn());

    if (!$recovered) {
        if ($lives['admin_lives_remaining'] > 0) {
            $dbh->prepare(
                'UPDATE game_daily_lives SET admin_lives_remaining=admin_lives_remaining-1,updated_at=UTC_TIMESTAMP()
                 WHERE user_id=:uid AND day_date=DATE(DATE_ADD(UTC_TIMESTAMP(),INTERVAL 3 HOUR)) AND admin_lives_remaining>0'
            )->execute(['uid' => $user->id]);
        } elseif ($lives['free_remaining'] > 0) {
            $dbh->prepare(
                'UPDATE game_daily_lives SET free_lives_used=free_lives_used+1,updated_at=UTC_TIMESTAMP()
                 WHERE user_id=:uid AND day_date=DATE(DATE_ADD(UTC_TIMESTAMP(),INTERVAL 3 HOUR)) AND free_lives_used<:limit'
            )->execute(['uid' => $user->id, 'limit' => APP_DAILY_FREE_LIVES]);
        } elseif ($lives['ad_lives_available'] > 0) {
            $dbh->prepare(
                'UPDATE game_daily_lives SET ad_lives_used=ad_lives_used+1,updated_at=UTC_TIMESTAMP()
                 WHERE user_id=:uid AND day_date=DATE(DATE_ADD(UTC_TIMESTAMP(),INTERVAL 3 HOUR)) AND ad_lives_used<ad_lives_granted'
            )->execute(['uid' => $user->id]);
        } else {
            $dbh->rollBack();
            http_response_code(402);
            app_game_reward_json([
                'error' => 'No lives remaining',
                'free_remaining' => $lives['free_remaining'],
                'lives_available' => $lives['lives_available'],
                'ad_slots_remaining' => $lives['ad_slots_remaining']
            ]);
            exit;
        }
    }

    // The unique user/level attempt row is the persistent reward schedule; never reroll a valid assignment.
    $points = $existing && (int)$existing->reward_points >= 1 && (int)$existing->reward_points <= 50
        ? (int)$existing->reward_points
        : app_game_reward_points($level);
    if ($existing) {
        $update = $dbh->prepare(
            "UPDATE game_reward_attempts
             SET token_hash=:token,reward_points=:points,status='started',
                 started_at=UTC_TIMESTAMP(),
                 expires_at=DATE_ADD(UTC_TIMESTAMP(),INTERVAL 20 MINUTE),claimed_at=NULL
             WHERE id=:id"
        );
        $update->execute(['token' => $tokenHash, 'points' => $points, 'id' => $existing->id]);
    } else {
        $insert = $dbh->prepare(
            "INSERT INTO game_reward_attempts(user_id,level,token_hash,reward_points,status,started_at,expires_at)
             VALUES(:uid,:level,:token,:points,'started',UTC_TIMESTAMP(),
                    DATE_ADD(UTC_TIMESTAMP(),INTERVAL 20 MINUTE))"
        );
        $insert->execute(['uid' => $user->id, 'level' => $level, 'token' => $tokenHash, 'points' => $points]);
    }

    $dailyQuery->execute(['uid' => $user->id]);
    $daily = $dailyQuery->fetch(PDO::FETCH_ASSOC);
    $lives = app_game_lives_snapshot($daily ?: []);
    $dbh->commit();
    app_game_reward_json([
        'attempt_token' => $token,
        'game_seed' => (string)$gameSeed,
        'level' => $level,
        'points' => $points,
        'expires_in' => 1200,
        'recovered' => (bool)$recovered,
        'lives' => $lives
    ]);
} catch (Throwable $e) {
    if ($dbh->inTransaction()) $dbh->rollBack();
    error_log('Game reward start failed: ' . $e->getMessage());
    http_response_code(503);
    app_game_reward_json(['error' => 'Reward service unavailable; database migration may be required']);
}
