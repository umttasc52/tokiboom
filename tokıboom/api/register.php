<?php
header('Content-Type: application/json; charset=utf-8');
header('Cache-Control: no-store');
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__ . '/../includes/config.php';
require_once __DIR__ . '/../includes/user-auth.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    header('Allow: POST');
    echo json_encode(['error' => 'method_not_allowed']);
    exit;
}

$name = trim((string)($_POST['name'] ?? ''));
$email = strtolower(trim((string)($_POST['email'] ?? '')));
$password = (string)($_POST['password'] ?? '');
$device = trim((string)($_POST['deviceinfo'] ?? ''));
$nameCharacterCount = preg_match_all('/./us', $name);
if ($name === '' || $nameCharacterCount === false || $nameCharacterCount > 50
    || !filter_var($email, FILTER_VALIDATE_EMAIL) || strlen($email) > 254
    || strlen($password) < 6 || strlen($device) > 120) {
    http_response_code(400);
    echo json_encode(['error' => 'invalid_registration_details']);
    exit;
}

try {
    // Create the non-destructive session table before starting the account transaction.
    app_ensure_session_table($dbh);
    $q = $dbh->prepare('SELECT id FROM users WHERE email=:e LIMIT 1');
    $q->execute(['e' => $email]);
    if ($q->fetch()) {
        http_response_code(409);
        echo json_encode(['error' => 'email_already_used']);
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
    $user = (object)[
        'id' => (int)$dbh->lastInsertId(),
        'password' => (string)$dbh->query('SELECT password FROM users WHERE id=' . (int)$dbh->lastInsertId())->fetchColumn()
    ];
    $dbh->prepare("INSERT INTO notification(notiuser,notireciver,notitype)
        VALUES(:u,'Admin','Create Account')")->execute(['u' => $email]);

    $accessToken = app_issue_session($dbh, $user);
    $dbh->commit();
    echo json_encode([
        'status' => 'success',
        'access_token' => $accessToken,
        'token_type' => 'Bearer',
        'expires_in' => 2592000
    ]);
} catch (Throwable $e) {
    if ($dbh->inTransaction()) $dbh->rollBack();
    if ($e instanceof PDOException && (int)($e->errorInfo[1] ?? 0) === 1062) {
        http_response_code(409);
        echo json_encode(['error' => 'email_already_used']);
        exit;
    }
    error_log('Registration failed: ' . $e->getMessage());
    http_response_code(500);
    echo json_encode(['error' => 'registration_failed']);
}
