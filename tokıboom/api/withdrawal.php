<?php
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__ . '/../includes/config.php';
require_once __DIR__ . '/../includes/user-auth.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    header('Allow: POST');
    echo 'POST required';
    exit;
}

$email = strtolower(trim((string)($_POST['email'] ?? '')));
$password = (string)($_POST['password'] ?? '');
$method = trim((string)($_POST['method'] ?? ''));
if (!filter_var($email, FILTER_VALIDATE_EMAIL) || $password === '' || $method === '' || strlen($method) > 200) {
    http_response_code(400);
    echo 'Invalid withdrawal request';
    exit;
}

try {
    $dbh->beginTransaction();
    $user = app_auth_user($dbh, $email, $password, true, true);
    if (!$user) {
        $dbh->rollBack();
        http_response_code(401);
        echo 'Sorry, your email or password is incorrect';
        exit;
    }

    $balanceText = trim((string)$user->mocions);
    if (!preg_match('/^\d{1,18}$/', $balanceText)) {
        $dbh->rollBack();
        http_response_code(409);
        echo 'Account balance requires review';
        exit;
    }
    $balance = (int)$balanceText;
    $settings = $dbh->query('SELECT withMin FROM settings ORDER BY id LIMIT 1')->fetch(PDO::FETCH_OBJ);
    $minText = trim((string)($settings->withMin ?? ''));
    if (!preg_match('/^\d{1,18}$/', $minText) || (int)$minText < 1) {
        $dbh->rollBack();
        http_response_code(503);
        echo 'Withdrawal settings unavailable';
        exit;
    }
    $minimum = (int)$minText;
    if ($balance < $minimum) {
        $dbh->rollBack();
        echo 'You need more Points';
        exit;
    }

    $pending = $dbh->prepare('SELECT id FROM payments WHERE user_id=:uid AND confirm=0 LIMIT 1 FOR UPDATE');
    $pending->execute(['uid' => $user->id]);
    if ($pending->fetch()) {
        $dbh->rollBack();
        echo 'Request already pending';
        exit;
    }

    $newBalance = $balance - $minimum;
    $insert = $dbh->prepare('INSERT INTO payments(user_id,sender,method,mocions,confirm) VALUES(:uid,:email,:method,:points,0)');
    $insert->execute(['uid' => $user->id, 'email' => $email, 'method' => $method, 'points' => $minimum]);
    $paymentId = (int)$dbh->lastInsertId();

    $debit = $dbh->prepare('UPDATE users SET mocions=:after WHERE id=:id AND mocions=:before');
    $debit->execute(['after' => $newBalance, 'id' => $user->id, 'before' => $balance]);
    if ($debit->rowCount() !== 1) {
        throw new RuntimeException('Balance changed during withdrawal request');
    }

    $ledger = $dbh->prepare("INSERT INTO account_ledger(user_id,event_type,direction,amount,balance_before,balance_after,reference_type,reference_id,idempotency_key,actor,reason) VALUES(:uid,'withdrawal_request','debit',:amount,:before,:after,'payment',:payment_id,:key,'user','Withdrawal request')");
    $ledger->execute([
        'uid' => $user->id, 'amount' => $minimum, 'before' => $balance,
        'after' => $newBalance, 'payment_id' => $paymentId,
        'key' => 'withdrawal-request:' . $paymentId
    ]);

    $notice = $dbh->prepare("INSERT INTO notification(notiuser,notireciver,notitype) VALUES(:user,'Admin','Payment Request')");
    $notice->execute(['user' => $email]);

    $dbh->commit();
    echo 'Request Send';
} catch (Throwable $e) {
    if ($dbh->inTransaction()) $dbh->rollBack();
    error_log('Withdrawal request failed: ' . $e->getMessage());
    http_response_code(500);
    echo 'Server error';
}
