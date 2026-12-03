<?php
declare(strict_types=1);
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__ . '/../includes/config.php';
require_once __DIR__ . '/../includes/user-auth.php';
require_once __DIR__ . '/../includes/rate-limiter.php';
require_once __DIR__ . '/../includes/api-response.php';
require_once __DIR__ . '/../includes/google-auth.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    header('Allow: POST');
    app_api_error('method_not_allowed', 405);
    exit;
}
if (!app_google_auth_enabled()) {
    app_api_error('google_sign_in_disabled', 503);
    exit;
}
try {
    $dbh->query('SELECT google_sub FROM users LIMIT 0');
    $dbh->query('SELECT token_hash FROM google_auth_token_uses LIMIT 0');
} catch (Throwable $schemaError) {
    app_api_error('google_auth_migration_required', 503);
    exit;
}

$idToken = trim((string)($_POST['id_token'] ?? ''));
$nonce = trim((string)($_POST['nonce'] ?? ''));
$device = trim((string)($_POST['deviceinfo'] ?? ''));
if ($idToken === '' || strlen($idToken) > 12000
    || !preg_match('/^[A-Za-z0-9_-]{32,128}$/', $nonce) || strlen($device) > 120) {
    app_api_error('invalid_google_credentials', 400);
    exit;
}
$identity = app_rate_limit_identity('google-login');
$rate = app_rate_limit_check('user-google-login', $identity, 10, 900);
if (!$rate['allowed']) {
    app_api_error('too_many_attempts', 429, ['retry_after' => $rate['retry_after']]);
    exit;
}
$claims = app_google_verify_id_token($idToken, $nonce, trim((string)getenv('TOKIBOOM_GOOGLE_CLIENT_ID')));
if (!$claims) {
    app_api_error('invalid_google_credentials', 401);
    exit;
}

$email = $claims['email'];
$emailDomain = substr($email, strrpos($email, '@') + 1);
if (strtolower($emailDomain) !== 'gmail.com' && empty($claims['hd'])) {
    app_api_error('google_email_not_authoritative', 403);
    exit;
}
$sub = $claims['sub'];
$name = trim((string)($claims['name'] ?? ''));
if ($name === '') $name = strstr($email, '@', true) ?: 'TokıBoom Player';
$name = function_exists('mb_substr') ? mb_substr($name, 0, 50, 'UTF-8') : substr($name, 0, 50);
if ($name === '') $name = 'TokıBoom Player';

try {
    $dbh->beginTransaction();
    $dbh->exec("DELETE FROM google_auth_token_uses WHERE used_at < DATE_SUB(UTC_TIMESTAMP(), INTERVAL 1 DAY)");
    try {
        $tokenUse = $dbh->prepare('INSERT INTO google_auth_token_uses(token_hash,used_at) VALUES(:hash,UTC_TIMESTAMP())');
        $tokenUse->execute(['hash' => hash('sha256', $idToken)]);
    } catch (PDOException $tokenError) {
        if ((int)($tokenError->errorInfo[1] ?? 0) === 1062) {
            $dbh->rollBack();
            app_api_error('google_token_replayed', 401);
            exit;
        }
        throw $tokenError;
    }
    $query = $dbh->prepare('SELECT id,name,email,password,status,google_sub FROM users WHERE google_sub=:sub LIMIT 1 FOR UPDATE');
    $query->execute(['sub' => $sub]);
    $user = $query->fetch(PDO::FETCH_OBJ);

    if (!$user) {
        $query = $dbh->prepare('SELECT id,name,email,password,status,google_sub FROM users WHERE email=:email LIMIT 1 FOR UPDATE');
        $query->execute(['email' => $email]);
        $user = $query->fetch(PDO::FETCH_OBJ);
        if ($user) {
            if (!empty($user->google_sub) && !hash_equals((string)$user->google_sub, $sub)) {
                $dbh->rollBack();
                app_api_error('google_account_conflict', 409);
                exit;
            }
            $dbh->prepare('UPDATE users SET google_sub=:sub,email_verified=1 WHERE id=:id AND google_sub IS NULL')
                ->execute(['sub' => $sub, 'id' => (int)$user->id]);
            $user->google_sub = $sub;
        } else {
            $randomPassword = password_hash(bin2hex(random_bytes(32)), PASSWORD_DEFAULT);
            $insert = $dbh->prepare(
                'INSERT INTO users(name,email,password,mocions,deviceinfo,status,level,google_sub,email_verified)
                 VALUES(:name,:email,:password,0,:device,1,1,:sub,1)'
            );
            $insert->execute([
                'name' => $name, 'email' => $email, 'password' => $randomPassword,
                'device' => $device, 'sub' => $sub
            ]);
            $user = (object)[
                'id' => (int)$dbh->lastInsertId(), 'name' => $name, 'email' => $email,
                'password' => $randomPassword, 'status' => 1, 'google_sub' => $sub
            ];
            $dbh->prepare("INSERT INTO notification(notiuser,notireciver,notitype)
                VALUES(:email,'Admin','Create Account')")->execute(['email' => $email]);
        }
    }
    if ((int)$user->status !== 1) {
        $dbh->rollBack();
        app_api_error('account_disabled', 403);
        exit;
    }
    $dbh->commit();

    $accessToken = app_issue_session($dbh, $user);
    app_rate_limit_clear('user-google-login', $identity);
    app_api_json([
        'status' => 'success', 'access_token' => $accessToken,
        'token_type' => 'Bearer', 'expires_in' => 2592000,
        'email' => (string)$user->email, 'name' => (string)$user->name
    ]);
} catch (Throwable $exception) {
    if ($dbh->inTransaction()) $dbh->rollBack();
    error_log('Google sign-in failed: ' . $exception->getMessage());
    app_api_error('google_auth_service_unavailable', 503);
}
