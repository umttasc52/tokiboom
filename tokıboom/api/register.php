<?php
header('Content-Type: application/json; charset=utf-8');
header('Cache-Control: no-store');
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__ . '/../includes/config.php';
require_once __DIR__ . '/../includes/user-auth.php';
require_once __DIR__ . '/../includes/api-response.php';
require_once __DIR__ . '/../includes/rate-limiter.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    header('Allow: POST');
    app_api_error('method_not_allowed', 405);
    exit;
}

$registrationIdentity = app_rate_limit_identity('registration');
$registrationRate = app_rate_limit_check('user-registration', $registrationIdentity, 8, 3600);
if (!$registrationRate['allowed']) {
    app_api_error('registration_rate_limited', 429, ['retry_after' => $registrationRate['retry_after']]);
    exit;
}

$name = trim((string)($_POST['name'] ?? ''));
$email = strtolower(trim((string)($_POST['email'] ?? '')));
$password = (string)($_POST['password'] ?? '');
$device = trim((string)($_POST['deviceinfo'] ?? ''));
$nameCharacterCount = preg_match_all('/./us', $name);
if ($name === '' || $nameCharacterCount === false || $nameCharacterCount > 50
    || !filter_var($email, FILTER_VALIDATE_EMAIL) || strlen($email) > 254
    || strlen($password) < 10 || strlen($device) > 120) {
    app_api_error('invalid_registration_details', 400);
    exit;
}

try {
    $q = $dbh->prepare('SELECT id FROM users WHERE email=:e LIMIT 1');
    $q->execute(['e' => $email]);
    if ($q->fetch()) {
        app_api_error('email_already_used', 409);
        exit;
    }

    $dbh->beginTransaction();
    $dbh->prepare("INSERT INTO users(name,email,password,mocions,deviceinfo,level,status)
        VALUES(:n,:e,:p,'0',:d,'1',1)")
        ->execute([
            'n' => $name,
            'e' => $email,
            'p' => password_hash($password, PASSWORD_DEFAULT),
            'd' => $device
        ]);
    $userId = (int)$dbh->lastInsertId();
    $userPassword = (string)$dbh->query(
        'SELECT password FROM users WHERE id=' . $userId
    )->fetchColumn();
    $dbh->prepare("INSERT INTO notification(notiuser,notireciver,notitype)
        VALUES(:u,'Admin','Create Account')")->execute(['u' => $email]);
    $dbh->commit();

    $user = (object)['id' => $userId, 'password' => $userPassword];
    try {
        $accessToken = app_issue_session($dbh, $user);
        app_api_json([
            'status' => 'success',
            'access_token' => $accessToken,
            'token_type' => 'Bearer',
            'expires_in' => 2592000
        ]);
    } catch (Throwable $sessionError) {
        // Account creation must not be rolled back just because the host disallows session-table DDL.
        error_log('Registration completed without bearer session: ' . $sessionError->getMessage());
        app_api_json([
            'status' => 'success',
            'session_mode' => 'password_fallback'
        ]);
    }
} catch (Throwable $e) {
    if ($dbh->inTransaction()) $dbh->rollBack();
    if ($e instanceof PDOException && (int)($e->errorInfo[1] ?? 0) === 1062) {
        app_api_error('email_already_used', 409);
        exit;
    }
    error_log('Registration failed: ' . $e->getMessage());
    app_api_error('registration_failed', 500);
}
