<?php
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__ . '/../includes/config.php';
require_once __DIR__ . '/../includes/game-reward.php';
require_once __DIR__ . '/../includes/game-lives.php';

/**
 * AdMob Server-Side Verification callback.
 * The callback's signed query string is verified before any account data is read
 * or credited. One bonus is allowed per completed game attempt.
 */
function app_admob_ssv_error(int $status, string $message): void {
    http_response_code($status);
    app_game_reward_json(['error' => $message]);
}

function app_admob_fetch_verification_keys(): ?array {
    $url = 'https://www.gstatic.com/admob/reward/verifier-keys.json';
    $body = false;

    if (function_exists('curl_init')) {
        $curl = curl_init($url);
        curl_setopt_array($curl, [
            CURLOPT_RETURNTRANSFER => true,
            CURLOPT_FOLLOWLOCATION => true,
            CURLOPT_CONNECTTIMEOUT => 5,
            CURLOPT_TIMEOUT => 10,
            CURLOPT_SSL_VERIFYPEER => true,
            CURLOPT_SSL_VERIFYHOST => 2,
            CURLOPT_USERAGENT => 'TokıBoom-AdMob-SSV/1.0'
        ]);
        $body = curl_exec($curl);
        $status = (int)curl_getinfo($curl, CURLINFO_HTTP_CODE);
        curl_close($curl);
        if ($status !== 200 || !is_string($body)) {
            return null;
        }
    } else {
        $context = stream_context_create([
            'http' => ['timeout' => 10, 'ignore_errors' => false],
            'ssl' => ['verify_peer' => true, 'verify_peer_name' => true]
        ]);
        $body = @file_get_contents($url, false, $context);
    }

    if (!is_string($body) || $body === '') {
        return null;
    }
    $decoded = json_decode($body, true);
    return is_array($decoded) && isset($decoded['keys']) && is_array($decoded['keys'])
        ? $decoded['keys'] : null;
}

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    header('Allow: GET');
    app_admob_ssv_error(405, 'GET required');
    exit;
}

$queryString = (string)($_SERVER['QUERY_STRING'] ?? '');

/*
 * AdMob's URL verification tool sends a validation request that may not
 * include a real signed reward callback. Respond successfully to this probe,
 * but never credit a reward from it. Actual SSV reward callbacks must still
 * contain and pass signature/key_id verification below.
 */
$probeParams = [];
parse_str($queryString, $probeParams);

/*
 * AdMob's URL validation probe is not a reward callback. Only continue into
 * signature verification/crediting when all reward callback metadata is
 * present. Incomplete probes get HTTP 200 and can never grant a reward.
 */
if ($queryString === ''
    || strpos($queryString, 'signature=') === false
    || strpos($queryString, 'key_id=') === false
    || empty($probeParams['transaction_id'])
    || empty($probeParams['custom_data'])
    || empty($probeParams['ad_unit'])) {
    app_game_reward_json(['status' => 'ok', 'message' => 'SSV callback endpoint reachable']);
    exit;
}

if (!preg_match('/(?:^|&)signature=([^&]+)&key_id=([0-9]+)$/', $queryString, $signatureMatch)) {
    app_admob_ssv_error(400, 'Malformed AdMob SSV callback');
    exit;
}

$signatureMarker = strrpos($queryString, '&signature=');
if ($signatureMarker === false) {
    app_admob_ssv_error(400, 'Missing signed callback content');
    exit;
}
$signedContent = substr($queryString, 0, $signatureMarker);
$signatureBase64 = strtr(rawurldecode($signatureMatch[1]), '-_', '+/');
$signatureBase64 .= str_repeat('=', (4 - (strlen($signatureBase64) % 4)) % 4);
$signature = base64_decode($signatureBase64, true);
$keyId = (string)$signatureMatch[2];

if ($signedContent === '' || $signature === false) {
    app_admob_ssv_error(400, 'Invalid callback signature encoding');
    exit;
}

$verificationKeys = app_admob_fetch_verification_keys();
if ($verificationKeys === null) {
    error_log('AdMob SSV: unable to download verification keys');
    app_admob_ssv_error(503, 'Verification keys temporarily unavailable');
    exit;
}

$publicKeyBase64 = null;
foreach ($verificationKeys as $verificationKey) {
    if (isset($verificationKey['keyId'], $verificationKey['base64'])
        && (string)$verificationKey['keyId'] === $keyId) {
        $publicKeyBase64 = (string)$verificationKey['base64'];
        break;
    }
}
if ($publicKeyBase64 === null) {
    app_admob_ssv_error(400, 'Unknown AdMob signing key');
    exit;
}

$pem = "-----BEGIN PUBLIC KEY-----\n"
    . chunk_split($publicKeyBase64, 64, "\n")
    . "-----END PUBLIC KEY-----\n";
$publicKey = openssl_pkey_get_public($pem);
if ($publicKey === false) {
    error_log('AdMob SSV: invalid public key format');
    app_admob_ssv_error(503, 'Could not prepare verification key');
    exit;
}
$verified = openssl_verify($signedContent, $signature, $publicKey, OPENSSL_ALGO_SHA256);
if (is_resource($publicKey) || $publicKey instanceof OpenSSLAsymmetricKey) {
    openssl_free_key($publicKey);
}
if ($verified !== 1) {
    app_admob_ssv_error(400, 'AdMob callback signature is invalid');
    exit;
}

// Parse values only after the exact, original query string has been verified.
$params = [];
parse_str($queryString, $params);
$token = strtolower(trim((string)($params['custom_data'] ?? '')));
$adUnit = trim((string)($params['ad_unit'] ?? ''));
$transactionId = trim((string)($params['transaction_id'] ?? ''));
$adUnitSuffix = substr($adUnit, strrpos($adUnit, '/') === false ? 0 : strrpos($adUnit, '/') + 1);

if (!preg_match('/^[a-f0-9]{64}$/', $token)
    || $adUnitSuffix !== '3254378863'
    || $transactionId === ''
    || strlen($transactionId) > 128) {
    app_admob_ssv_error(400, 'Invalid rewarded ad metadata');
    exit;
}

try {
    $dbh->beginTransaction();

    $attemptQuery = $dbh->prepare(
        'SELECT id,user_id,level,status FROM game_reward_attempts WHERE token_hash=:token FOR UPDATE'
    );
    $attemptQuery->execute(['token' => hash('sha256', $token)]);
    $attempt = $attemptQuery->fetch(PDO::FETCH_OBJ);

    // Life-ad tokens are separate from level-reward tokens but use the same
    // cryptographically verified AdMob SSV callback and rewarded ad unit.
    if (!$attempt) {
        $lifeQuery = $dbh->prepare(
            'SELECT id,user_id,day_date,status,expires_at,transaction_id,(expires_at<=UTC_TIMESTAMP()) AS is_expired
             FROM game_life_ad_attempts WHERE token_hash=:token FOR UPDATE'
        );
        $lifeQuery->execute(['token' => hash('sha256', $token)]);
        $lifeAttempt = $lifeQuery->fetch(PDO::FETCH_OBJ);

        if (!$lifeAttempt) {
            $dbh->rollBack();
            app_admob_ssv_error(404, 'Rewarded life request was not found');
            exit;
        }
        if ($lifeAttempt->status === 'claimed') {
            if (hash_equals((string)$lifeAttempt->transaction_id, $transactionId)) {
                $dbh->commit();
                app_game_reward_json(['status' => 'success', 'duplicate' => true, 'reward' => 'life']);
                exit;
            }
            $dbh->rollBack();
            app_admob_ssv_error(409, 'Rewarded life was already claimed');
            exit;
        }
        if ($lifeAttempt->status !== 'pending' || (int)$lifeAttempt->is_expired === 1) {
            if ($lifeAttempt->status === 'pending') {
                $dbh->prepare(
                    "UPDATE game_life_ad_attempts SET status='expired' WHERE id=:id AND status='pending'"
                )->execute(['id' => $lifeAttempt->id]);
                $dbh->commit();
            } else {
                $dbh->rollBack();
            }
            app_admob_ssv_error(410, 'Rewarded life request expired');
            exit;
        }

        $usedTransaction = $dbh->prepare(
            'SELECT id FROM game_life_ad_attempts WHERE transaction_id=:transaction LIMIT 1'
        );
        $usedTransaction->execute(['transaction' => $transactionId]);
        if ($usedTransaction->fetch()) {
            $dbh->rollBack();
            app_admob_ssv_error(409, 'AdMob transaction was already used');
            exit;
        }

        $dailyQuery = $dbh->prepare(
            'SELECT ad_lives_granted FROM game_daily_lives
             WHERE user_id=:uid AND day_date=:day FOR UPDATE'
        );
        $dailyQuery->execute(['uid' => $lifeAttempt->user_id, 'day' => $lifeAttempt->day_date]);
        $daily = $dailyQuery->fetch(PDO::FETCH_OBJ);
        if (!$daily || (int)$daily->ad_lives_granted >= APP_DAILY_AD_LIVES) {
            $dbh->rollBack();
            app_admob_ssv_error(409, 'Daily rewarded life limit reached');
            exit;
        }

        $markLife = $dbh->prepare(
            "UPDATE game_life_ad_attempts
             SET status='claimed',transaction_id=:transaction,claimed_at=UTC_TIMESTAMP()
             WHERE id=:id AND status='pending' AND expires_at>UTC_TIMESTAMP()"
        );
        $markLife->execute(['transaction' => $transactionId, 'id' => $lifeAttempt->id]);
        if ($markLife->rowCount() !== 1) {
            $dbh->rollBack();
            app_admob_ssv_error(409, 'Rewarded life request was already processed');
            exit;
        }
        $grantLife = $dbh->prepare(
            'UPDATE game_daily_lives
             SET ad_lives_granted=ad_lives_granted+1,updated_at=UTC_TIMESTAMP()
             WHERE user_id=:uid AND day_date=:day AND ad_lives_granted<:limit'
        );
        $grantLife->execute([
            'uid' => $lifeAttempt->user_id,
            'day' => $lifeAttempt->day_date,
            'limit' => APP_DAILY_AD_LIVES
        ]);
        if ($grantLife->rowCount() !== 1) {
            $dbh->rollBack();
            app_admob_ssv_error(409, 'Daily rewarded life limit reached');
            exit;
        }
        $dbh->commit();
        app_game_reward_json(['status' => 'success', 'duplicate' => false, 'reward' => 'life']);
        exit;
    }

    if ($attempt->status !== 'claimed') {
        $dbh->rollBack();
        app_admob_ssv_error(409, 'Completed game reward was not found');
        exit;
    }

    $baseRewardQuery = $dbh->prepare(
        'SELECT points FROM game_reward_ledger WHERE user_id=:uid AND attempt_id=:attempt LIMIT 1'
    );
    $baseRewardQuery->execute(['uid' => $attempt->user_id, 'attempt' => $attempt->id]);
    $baseReward = $baseRewardQuery->fetch(PDO::FETCH_OBJ);
    if (!$baseReward) {
        $dbh->rollBack();
        app_admob_ssv_error(409, 'Base game reward record was not found');
        exit;
    }

    $bonusPoints = (int)$baseReward->points;
    if ($bonusPoints <= 0 || $bonusPoints !== app_game_reward_points((int)$attempt->level)) {
        $dbh->rollBack();
        app_admob_ssv_error(409, 'Reward policy mismatch');
        exit;
    }

    // The attempt-scoped idempotency key prevents duplicate bonus credits,
    // even if AdMob retries this callback or another rewarded view is attempted.
    $idempotencyKey = 'game-reward-bonus:' . (int)$attempt->id;
    $existingBonusQuery = $dbh->prepare(
        'SELECT amount,balance_after FROM account_ledger WHERE user_id=:uid AND idempotency_key=:key LIMIT 1'
    );
    $existingBonusQuery->execute(['uid' => $attempt->user_id, 'key' => $idempotencyKey]);
    $existingBonus = $existingBonusQuery->fetch(PDO::FETCH_OBJ);

    if ($existingBonus) {
        $dbh->commit();
        app_game_reward_json([
            'status' => 'success',
            'duplicate' => true,
            'bonus_points' => (int)$existingBonus->amount,
            'balance' => (int)$existingBonus->balance_after
        ]);
        exit;
    }

    $userQuery = $dbh->prepare('SELECT mocions FROM users WHERE id=:id FOR UPDATE');
    $userQuery->execute(['id' => $attempt->user_id]);
    $user = $userQuery->fetch(PDO::FETCH_OBJ);
    $balanceText = $user ? (string)$user->mocions : '';
    if (!preg_match('/^\d{1,18}$/', $balanceText)) {
        $dbh->rollBack();
        app_admob_ssv_error(409, 'Account balance requires review');
        exit;
    }

    $balanceBefore = (int)$balanceText;
    if ($balanceBefore > PHP_INT_MAX - $bonusPoints) {
        $dbh->rollBack();
        app_admob_ssv_error(409, 'Account balance limit reached');
        exit;
    }
    $balanceAfter = $balanceBefore + $bonusPoints;

    $updateUser = $dbh->prepare('UPDATE users SET mocions=:balance WHERE id=:id');
    $updateUser->execute(['balance' => (string)$balanceAfter, 'id' => $attempt->user_id]);

    $insertBonus = $dbh->prepare(
        "INSERT INTO account_ledger(
            user_id,event_type,direction,amount,balance_before,balance_after,
            reference_type,reference_id,idempotency_key,actor,reason
        ) VALUES(:uid,'game_reward','credit',:amount,:before,:after,
            'game_reward_attempt',:attempt,:key,'system','AdMob rewarded level bonus')"
    );
    $insertBonus->execute([
        'uid' => $attempt->user_id,
        'amount' => $bonusPoints,
        'before' => $balanceBefore,
        'after' => $balanceAfter,
        'attempt' => $attempt->id,
        'key' => $idempotencyKey
    ]);

    $dbh->commit();
    app_game_reward_json([
        'status' => 'success',
        'duplicate' => false,
        'bonus_points' => $bonusPoints,
        'balance' => $balanceAfter
    ]);
} catch (Throwable $e) {
    if ($dbh->inTransaction()) {
        $dbh->rollBack();
    }
    error_log('AdMob SSV reward credit failed: ' . $e->getMessage());
    http_response_code(500);
    app_game_reward_json(['error' => 'Reward credit temporarily unavailable']);
}
