<?php
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__.'/../includes/config.php';
require_once __DIR__.'/../includes/user-auth.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    header('Allow: POST');
    echo 'POST required';
    exit;
}

$email = strtolower(trim((string)($_POST['email'] ?? '')));
$password = (string)($_POST['password'] ?? '');
if (!filter_var($email, FILTER_VALIDATE_EMAIL) || $password === '') {
    http_response_code(400);
    echo 'Invalid request';
    exit;
}

try {
    $dbh->beginTransaction();
    $user = app_auth_user($dbh, $email, $password, false, true);
    if (!$user) {
        $dbh->rollBack();
        http_response_code(401);
        echo 'Sorry, your email or password is incorrect';
        exit;
    }

    $pending = $dbh->prepare('SELECT id FROM payments WHERE confirm=0 AND (user_id=:uid OR (user_id IS NULL AND sender=:email)) LIMIT 1 FOR UPDATE');
    $pending->execute(['uid' => $user->id, 'email' => $user->email]);
    if ($pending->fetch()) {
        $dbh->rollBack();
        http_response_code(409);
        echo 'Please resolve your pending withdrawal before deleting your account.';
        exit;
    }

    $dbh->prepare('INSERT INTO deleteduser(email) VALUES(:email)')->execute(['email' => $user->email]);
    $dbh->prepare("INSERT INTO account_ledger(user_id,event_type,direction,amount,reference_type,reference_id,idempotency_key,actor,reason) VALUES(:uid,'account_deletion','info',0,'user',:uid2,:key,'user','User requested account deletion')")
        ->execute([
            'uid' => $user->id,
            'uid2' => $user->id,
            'key' => 'account-deletion-user:' . $user->id . ':' . bin2hex(random_bytes(8))
        ]);
    $dbh->prepare('DELETE FROM users WHERE id=:id')->execute(['id' => $user->id]);
    $dbh->commit();
    echo 'Account Deleted Successfully';
} catch (Throwable $e) {
    if ($dbh->inTransaction()) $dbh->rollBack();
    error_log('Account deletion failed: ' . $e->getMessage());
    http_response_code(500);
    echo 'Error deleting account.';
}
