<?php
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__ . '/../includes/config.php';
require_once __DIR__ . '/../includes/user-auth.php';
require_once __DIR__ . '/../includes/api-response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    header('Allow: POST');
    app_api_error('method_not_allowed', 405);
    exit;
}

$email = strtolower(trim((string)($_POST['email'] ?? '')));
$password = (string)($_POST['password'] ?? '');
if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
    app_api_error('invalid_request', 400);
    exit;
}

try {
    // Probe rather than execute DDL inside an account transaction. If no token table
    // exists, password-authenticated legacy accounts simply have no bearer sessions to revoke.
    $sessionTableAvailable = false;
    try {
        $dbh->query('SELECT 1 FROM app_sessions LIMIT 0');
        $sessionTableAvailable = true;
    } catch (Throwable $ignored) {
        $sessionTableAvailable = false;
    }
    $dbh->beginTransaction();
    $user = app_auth_user($dbh, $email, $password, false, true);
    if (!$user) {
        $dbh->rollBack();
        app_api_error('authentication_failed', 401);
        exit;
    }

    $pending = $dbh->prepare('SELECT id FROM payments WHERE confirm=0 AND (user_id=:uid OR (user_id IS NULL AND sender=:email)) LIMIT 1 FOR UPDATE');
    $pending->execute(['uid' => $user->id, 'email' => $user->email]);
    if ($pending->fetch()) {
        $dbh->rollBack();
        app_api_error('pending_withdrawal', 409);
        exit;
    }

    $dbh->prepare('INSERT INTO deleteduser(email) VALUES(:email)')
        ->execute(['email' => $user->email]);
    $dbh->prepare("INSERT INTO account_ledger(
        user_id,event_type,direction,amount,reference_type,reference_id,
        idempotency_key,actor,reason
    ) VALUES(:uid,'account_deletion','info',0,'user',:uid2,:key,'user','User requested account deletion')")
        ->execute([
            'uid' => $user->id,
            'uid2' => $user->id,
            'key' => 'account-deletion-user:' . $user->id . ':' . bin2hex(random_bytes(8))
        ]);

    // Revoke access tokens before deleting the account row. Financial/audit rows remain intact.
    if ($sessionTableAvailable) app_revoke_user_sessions($dbh, (int)$user->id);
    $dbh->prepare('DELETE FROM users WHERE id=:id')->execute(['id' => $user->id]);
    $dbh->commit();
    app_api_json(['status' => 'success', 'message' => 'account_deleted']);
} catch (Throwable $e) {
    if ($dbh->inTransaction()) $dbh->rollBack();
    error_log('Account deletion failed: ' . $e->getMessage());
    app_api_error('account_deletion_failed', 500);
}
