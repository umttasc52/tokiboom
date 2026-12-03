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
$movesJson = (string)($_POST['moves_json'] ?? '');
if (!filter_var($email, FILTER_VALIDATE_EMAIL)
    || ($password === '' && !app_request_has_access_token())
    || !preg_match('/^[a-f0-9]{64}$/', $token) || $movesJson === ''
    || strlen($movesJson) > 65536) {
    http_response_code(400);
    app_game_reward_json(['error' => 'Invalid claim request']);
    exit;
}
$moves = json_decode($movesJson, true);
if (!is_array($moves) || json_last_error() !== JSON_ERROR_NONE) {
    http_response_code(400);
    app_game_reward_json(['error' => 'Invalid move history']);
    exit;
}

try {
    $dbh->beginTransaction();
    $user = app_auth_user($dbh, $email, $password, true, true);
    if (!$user) {
        $dbh->rollBack();
        http_response_code(401);
        app_game_reward_json(['error' => 'Authentication failed']);
        exit;
    }
    $tokenHash = hash('sha256', $token);
    $find = $dbh->prepare('SELECT id,level,reward_points,status,(expires_at > UTC_TIMESTAMP()) AS is_valid,TIMESTAMPDIFF(SECOND,started_at,UTC_TIMESTAMP()) AS elapsed FROM game_reward_attempts WHERE user_id=:uid AND token_hash=:token FOR UPDATE');
    $find->execute(['uid' => $user->id, 'token' => $tokenHash]);
    $attempt = $find->fetch(PDO::FETCH_OBJ);
    if (!$attempt) {
        $dbh->rollBack();
        http_response_code(409);
        app_game_reward_json(['error' => 'Reward attempt not found']);
        exit;
    }
    if ($attempt->status === 'claimed') {
        $prior = $dbh->prepare('SELECT points,balance_after,level FROM game_reward_ledger WHERE attempt_id=:attempt LIMIT 1');
        $prior->execute(['attempt' => $attempt->id]);
        $ledgerRow = $prior->fetch(PDO::FETCH_OBJ);
        if (!$ledgerRow) {
            $dbh->rollBack();
            http_response_code(409);
            app_game_reward_json(['error' => 'Claim audit record missing']);
            exit;
        }
        $dbh->commit();
        app_game_reward_json(['status' => 'success', 'level' => (int)$ledgerRow->level + 1, 'points' => (int)$ledgerRow->points, 'balance' => (int)$ledgerRow->balance_after, 'replayed' => true]);
        exit;
    }
    if ($attempt->status !== 'started') {
        $dbh->rollBack();
        http_response_code(409);
        app_game_reward_json(['error' => 'Reward attempt is not claimable']);
        exit;
    }
    if ((int)$attempt->is_valid !== 1) {
        $dbh->prepare("UPDATE game_reward_attempts SET status='expired' WHERE id=:id")->execute(['id' => $attempt->id]);
        $dbh->commit();
        http_response_code(410);
        app_game_reward_json(['error' => 'Reward attempt expired']);
        exit;
    }
    if ((int)$attempt->elapsed < 60) {
        $dbh->rollBack();
        http_response_code(409);
        app_game_reward_json(['error' => 'Attempt duration too short']);
        exit;
    }
    $level = (int)$attempt->level;
    if ((int)$user->level !== $level || $level < 1 || $level > 200) {
        $dbh->rollBack();
        http_response_code(409);
        app_game_reward_json(['error' => 'Level does not match current progression']);
        exit;
    }
    $points = (int)$attempt->reward_points;
    if ($points !== app_game_reward_get_or_create_points($dbh, (int)$user->id, $level)) {
        $dbh->rollBack();
        http_response_code(409);
        app_game_reward_json(['error' => 'Reward policy mismatch']);
        exit;
    }

    // Rebuild the board from the server-derived seed and replay every swipe.
    // The client-provided "won" flag or score is never accepted as evidence.
    $gameSeed = (int)hexdec(substr(hash('sha256', $token), 0, 12));
    $verification = app_game_reward_verify_moves($level, $gameSeed, $moves);
    if (empty($verification['won'])) {
        $dbh->rollBack();
        http_response_code(409);
        app_game_reward_json([
            'error' => $verification['error'] ?? 'Game was not won',
            'verified_score' => (int)($verification['score'] ?? 0),
            'verified_moves' => (int)($verification['moves'] ?? 0)
        ]);
        exit;
    }

    $balanceText = (string)$user->mocions;
    if (!preg_match('/^\d{1,18}$/', $balanceText)) {
        $dbh->rollBack();
        http_response_code(409);
        app_game_reward_json(['error' => 'Account balance requires review']);
        exit;
    }
    $balanceBefore = (int)$balanceText;
    if ($balanceBefore > PHP_INT_MAX - $points) {
        $dbh->rollBack();
        http_response_code(409);
        app_game_reward_json(['error' => 'Account balance limit reached']);
        exit;
    }
    $balanceAfter = $balanceBefore + $points;
    $updateUser = $dbh->prepare('UPDATE users SET level=:next_level,mocions=:balance WHERE id=:id AND level=:current_level');
    $updateUser->execute(['next_level' => (string)($level + 1), 'balance' => (string)$balanceAfter, 'id' => $user->id, 'current_level' => (string)$level]);
    if ($updateUser->rowCount() !== 1) {
        $dbh->rollBack();
        http_response_code(409);
        app_game_reward_json(['error' => 'Account progression changed; retry login']);
        exit;
    }
    $ledger = $dbh->prepare('INSERT INTO game_reward_ledger(user_id,attempt_id,level,points,balance_before,balance_after,created_at) VALUES(:uid,:attempt,:level,:points,:before,:after,UTC_TIMESTAMP())');
    $ledger->execute(['uid' => $user->id, 'attempt' => $attempt->id, 'level' => $level, 'points' => $points, 'before' => $balanceBefore, 'after' => $balanceAfter]);

    $accountLedger = $dbh->prepare("INSERT INTO account_ledger(
        user_id,event_type,direction,amount,balance_before,balance_after,
        reference_type,reference_id,idempotency_key,actor,reason
    ) VALUES(:uid,'game_reward','credit',:amount,:before,:after,
        'game_reward_attempt',:attempt,:key,'system','Game level reward')");
    $accountLedger->execute([
        'uid' => $user->id,
        'amount' => $points,
        'before' => $balanceBefore,
        'after' => $balanceAfter,
        'attempt' => $attempt->id,
        'key' => 'game-reward-attempt:' . $attempt->id
    ]);
    $mark = $dbh->prepare("UPDATE game_reward_attempts SET status='claimed',claimed_at=UTC_TIMESTAMP() WHERE id=:id AND status='started'");
    $mark->execute(['id' => $attempt->id]);
    if ($mark->rowCount() !== 1) {
        $dbh->rollBack();
        http_response_code(409);
        app_game_reward_json(['error' => 'Reward already claimed']);
        exit;
    }
    $dbh->commit();
    app_game_reward_json([
        'status' => 'success',
        'level' => $level + 1,
        'points' => $points,
        'balance' => $balanceAfter,
        'verified_score' => (int)$verification['score'],
        'verified_moves' => (int)$verification['moves']
    ]);
} catch (Throwable $e) {
    if ($dbh->inTransaction()) $dbh->rollBack();
    error_log('Game reward claim failed: ' . $e->getMessage());
    http_response_code(503);
    app_game_reward_json(['error' => 'Reward service unavailable; database migration may be required']);
}
