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
$method = trim((string)($_POST['method'] ?? ''));
$methodLength = function_exists('mb_strlen') ? mb_strlen($method, 'UTF-8') : strlen($method);
if (!filter_var($email, FILTER_VALIDATE_EMAIL)
    || $methodLength < 3
    || $methodLength > 200
    || preg_match('/[\\x00-\\x1F\\x7F]/', $method) === 1
    || !preg_match('//u', $method)) {
    app_api_error('invalid_withdrawal_request', 400);
    exit;
}

try {
    $dbh->beginTransaction();
    $user = app_auth_user($dbh, $email, $password, true, true);
    if (!$user) {
        $dbh->rollBack();
        app_api_error('authentication_failed', 401);
        exit;
    }

    // Always use the email bound to the authenticated user record, never the client-supplied value.
    $accountEmail = (string)$user->email;
    $balanceText = trim((string)$user->mocions);
    if (!preg_match('/^\d{1,18}$/', $balanceText)) {
        $dbh->rollBack();
        app_api_error('account_balance_requires_review', 409);
        exit;
    }
    $balance = (int)$balanceText;
    $settings = $dbh->query('SELECT withMin FROM settings WHERE id=1 LIMIT 1')->fetch(PDO::FETCH_OBJ);
    $minText = trim((string)($settings->withMin ?? ''));
    if (!preg_match('/^\d{1,18}$/', $minText) || (int)$minText < 1) {
        $dbh->rollBack();
        app_api_error('withdrawal_settings_unavailable', 503);
        exit;
    }
    $minimum = (int)$minText;
    if ($balance < $minimum) {
        $dbh->rollBack();
        app_api_error('insufficient_points', 409, ['required_points' => $minimum, 'current_points' => $balance]);
        exit;
    }

    $pending = $dbh->prepare('SELECT id FROM payments WHERE user_id=:uid AND confirm=0 LIMIT 1 FOR UPDATE');
    $pending->execute(['uid' => $user->id]);
    if ($pending->fetch()) {
        $dbh->rollBack();
        app_api_error('withdrawal_pending', 409);
        exit;
    }

    $newBalance = $balance - $minimum;
    $insert = $dbh->prepare('INSERT INTO payments(user_id,sender,method,mocions,confirm) VALUES(:uid,:email,:method,:points,0)');
    $insert->execute(['uid' => $user->id, 'email' => $accountEmail, 'method' => $method, 'points' => $minimum]);
    $paymentId = (int)$dbh->lastInsertId();

    $debit = $dbh->prepare('UPDATE users SET mocions=:after WHERE id=:id AND mocions=:before');
    $debit->execute(['after' => $newBalance, 'id' => $user->id, 'before' => $balance]);
    if ($debit->rowCount() !== 1) {
        throw new RuntimeException('Balance changed during withdrawal request');
    }

    $ledger = $dbh->prepare("INSERT INTO account_ledger(
        user_id,event_type,direction,amount,balance_before,balance_after,
        reference_type,reference_id,idempotency_key,actor,reason
    ) VALUES(:uid,'withdrawal_request','debit',:amount,:before,:after,
        'payment',:payment_id,:key,'user','Withdrawal request')");
    $ledger->execute([
        'uid' => $user->id, 'amount' => $minimum, 'before' => $balance,
        'after' => $newBalance, 'payment_id' => $paymentId,
        'key' => 'withdrawal-request:' . $paymentId
    ]);

    $notice = $dbh->prepare("INSERT INTO notification(notiuser,notireciver,notitype) VALUES(:user,'Admin','Payment Request')");
    $notice->execute(['user' => $accountEmail]);

    $dbh->commit();
    app_api_json([
        'status' => 'success',
        'payment_id' => $paymentId,
        'points_debited' => $minimum,
        'balance_after' => $newBalance
    ]);
} catch (Throwable $e) {
    if ($dbh->inTransaction()) $dbh->rollBack();
    error_log('Withdrawal request failed: ' . $e->getMessage());
    app_api_error('withdrawal_failed', 500);
}
