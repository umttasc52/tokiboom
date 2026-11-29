<?php
require_once __DIR__.'/../includes/admin-security.php';
require_once __DIR__.'/../includes/config.php';
admin_require_login();

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    admin_verify_csrf();
    $id = filter_input(INPUT_POST, 'id', FILTER_VALIDATE_INT);
    $action = (string)($_POST['action'] ?? '');

    if ($id && in_array($action, ['paid', 'reject'], true)) {
        try {
            $dbh->beginTransaction();
            $find = $dbh->prepare('SELECT id,user_id,sender,mocions,confirm FROM payments WHERE id=:id FOR UPDATE');
            $find->execute(['id' => $id]);
            $payment = $find->fetch(PDO::FETCH_OBJ);

            if (!$payment || (int) $payment->confirm !== 0) {
                $dbh->rollBack();
                $_SESSION['admin_notice'] = 'This request is no longer pending or does not exist.';
                $_SESSION['admin_notice_type'] = 'warning';
            } elseif ($action === 'paid') {
                $mark = $dbh->prepare('UPDATE payments SET confirm=1 WHERE id=:id AND confirm=0');
                $mark->execute(['id' => $id]);
                if ($mark->rowCount() !== 1) {
                    throw new RuntimeException('Payment status changed before paid mark');
                }
                $dbh->prepare("INSERT INTO account_ledger(user_id,event_type,direction,amount,reference_type,reference_id,idempotency_key,actor,reason) VALUES(:uid,'withdrawal_paid','info',:amount,'payment',:pid,:key,:actor,'Admin marked withdrawal paid')")
                    ->execute([
                        'uid' => $payment->user_id,
                        'amount' => max(0, (int)$payment->mocions),
                        'pid' => $id,
                        'key' => 'withdrawal-paid:' . $id,
                        'actor' => (string)$_SESSION['alogin']
                    ]);
                $dbh->prepare("INSERT INTO admin_audit_log(admin_username,action,entity_type,entity_id,details) VALUES(:admin,'withdrawal_paid','payment',:id,:details)")
                    ->execute(['admin' => (string)$_SESSION['alogin'], 'id' => $id, 'details' => 'Withdrawal marked paid']);
                $dbh->commit();
                $_SESSION['admin_notice'] = 'Withdrawal marked as paid.';
                $_SESSION['admin_notice_type'] = 'success';
            } else {
                $userQuery = $payment->user_id
                    ? $dbh->prepare('SELECT id,mocions FROM users WHERE id=:uid FOR UPDATE')
                    : $dbh->prepare('SELECT id,mocions FROM users WHERE email=:email LIMIT 1 FOR UPDATE');
                $userQuery->execute($payment->user_id ? ['uid' => $payment->user_id] : ['email' => $payment->sender]);
                $user = $userQuery->fetch(PDO::FETCH_OBJ);
                if (!$user) {
                    throw new RuntimeException('Cannot refund withdrawal: account not found');
                }
                $beforeText = trim((string)$user->mocions);
                $amountText = trim((string)$payment->mocions);
                if (!preg_match('/^\d{1,18}$/', $beforeText) || !preg_match('/^\d{1,18}$/', $amountText)) {
                    throw new RuntimeException('Cannot refund withdrawal: invalid numeric balance/amount');
                }
                $before = (int)$beforeText;
                $amount = (int)$amountText;
                if ($before > PHP_INT_MAX - $amount) {
                    throw new RuntimeException('Cannot refund withdrawal: balance overflow');
                }
                $after = $before + $amount;
                $credit = $dbh->prepare('UPDATE users SET mocions=:after WHERE id=:id AND mocions=:before');
                $credit->execute(['after' => $after, 'id' => $user->id, 'before' => $before]);
                if ($credit->rowCount() !== 1) {
                    throw new RuntimeException('Cannot refund withdrawal: balance changed');
                }
                $mark = $dbh->prepare('UPDATE payments SET confirm=2 WHERE id=:id AND confirm=0');
                $mark->execute(['id' => $id]);
                if ($mark->rowCount() !== 1) {
                    throw new RuntimeException('Payment status changed before rejection');
                }
                $dbh->prepare("INSERT INTO account_ledger(user_id,event_type,direction,amount,balance_before,balance_after,reference_type,reference_id,idempotency_key,actor,reason) VALUES(:uid,'withdrawal_rejected','credit',:amount,:before,:after,'payment',:pid,:key,:actor,'Withdrawal rejected and points refunded')")
                    ->execute([
                        'uid' => $user->id, 'amount' => $amount, 'before' => $before,
                        'after' => $after, 'pid' => $id, 'key' => 'withdrawal-rejected:' . $id,
                        'actor' => (string)$_SESSION['alogin']
                    ]);
                $dbh->prepare("INSERT INTO admin_audit_log(admin_username,action,entity_type,entity_id,details) VALUES(:admin,'withdrawal_rejected','payment',:id,:details)")
                    ->execute(['admin' => (string)$_SESSION['alogin'], 'id' => $id, 'details' => 'Withdrawal rejected; points refunded']);
                $dbh->commit();
                $_SESSION['admin_notice'] = 'Withdrawal rejected and points refunded.';
                $_SESSION['admin_notice_type'] = 'success';
            }
        } catch (Throwable $e) {
            if ($dbh->inTransaction()) $dbh->rollBack();
            error_log('Withdrawal status update failed: ' . $e->getMessage());
            $_SESSION['admin_notice'] = 'The withdrawal could not be updated. No changes were saved.';
            $_SESSION['admin_notice_type'] = 'danger';
        }
    }
    header('Location: withdrawal-requests.php');
    exit;
}

$notice = (string) ($_SESSION['admin_notice'] ?? '');
$noticeType = (string) ($_SESSION['admin_notice_type'] ?? 'info');
unset($_SESSION['admin_notice'], $_SESSION['admin_notice_type']);

$limit = 30;
$rawPage = $_GET['page'] ?? 1;
$validatedPage = is_scalar($rawPage) ? filter_var((string)$rawPage, FILTER_VALIDATE_INT) : false;
$page = ($validatedPage !== false && $validatedPage !== null) ? (int)$validatedPage : 1;
if ($page < 1) $page = 1;
$total = (int)$dbh->query('SELECT COUNT(*) FROM payments')->fetchColumn();
$pages = max(1, (int)ceil($total / $limit));
$page = min($page, $pages);
$offset = (int)(($page - 1) * $limit);
$query = $dbh->prepare('SELECT id,user_id,sender,method,mocions,confirm FROM payments ORDER BY id DESC LIMIT :offset,:limit');
$query->bindValue(':offset', $offset, PDO::PARAM_INT);
$query->bindValue(':limit', $limit, PDO::PARAM_INT);
$query->execute();
$rows = $query->fetchAll(PDO::FETCH_OBJ);
?>
<!doctype html>
<html lang="tr">
<head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Withdrawals - <?php echo admin_h(admin_app_name($dbh)); ?></title>
<link rel="stylesheet" href="assets/css/admin.css?v=<?php echo is_file(__DIR__ . '/assets/css/admin.css') ? (string) filemtime(__DIR__ . '/assets/css/admin.css') : '1'; ?>">
</head>
<body>
<div id="wrapper">
<?php include('../includes/leftbar.php'); ?>
<main class="container-fluid">
<div class="page-heading">
    <div>
        <h1>Withdrawal Requests</h1>
        <p><?php echo $total; ?> requests · Mark paid or reject with an automatic point refund.</p>
    </div>
</div>
<?php if ($notice !== ''): ?>
<div class="alert alert-<?php echo admin_h($noticeType); ?>" role="alert"><?php echo admin_h($notice); ?></div>
<?php endif; ?>
<div class="card"><div class="card-body">
<p class="text-muted">Pay the requested amount through the listed wallet/method, then mark it paid. Rejecting a request refunds the points and keeps the history.</p>
<div class="table-responsive"><table class="table table-striped align-middle">
<thead><tr><th>ID</th><th>User</th><th>Wallet / Method</th><th>Points</th><th>Status</th><th>Actions</th></tr></thead><tbody>
<?php foreach ($rows as $row): ?>
<tr>
<td><?php echo (int)$row->id; ?></td>
<td><?php echo admin_h($row->sender); ?></td>
<td class="text-break"><?php echo admin_h($row->method); ?></td>
<td><?php echo admin_h($row->mocions); ?></td>
<td><?php echo (int)$row->confirm === 1 ? '<span class="status-pill status-paid">Paid</span>' : ((int)$row->confirm === 2 ? '<span class="status-pill status-rejected">Rejected / refunded</span>' : '<span class="status-pill status-pending">Pending</span>'); ?></td>
<td>
<?php if ((int)$row->confirm === 0): ?>
<form method="post" class="d-inline"><?php echo admin_csrf_field(); ?><input type="hidden" name="id" value="<?php echo (int)$row->id; ?>"><input type="hidden" name="action" value="paid"><button class="btn btn-sm btn-outline-primary mb-1">Mark paid</button></form>
<form method="post" class="d-inline" data-confirm="Reject this request and refund the points?"><?php echo admin_csrf_field(); ?><input type="hidden" name="id" value="<?php echo (int)$row->id; ?>"><input type="hidden" name="action" value="reject"><button class="btn btn-sm btn-outline-danger mb-1">Reject & refund</button></form>
<?php endif; ?>
</td>
</tr>
<?php endforeach; ?>
<?php if (!$rows): ?><tr><td colspan="6" class="text-center">No requests.</td></tr><?php endif; ?>
</tbody></table></div>
<ul class="pagination"><?php for ($p=max(1,$page-3); $p<=min($pages,$page+3); $p++): ?><li class="page-item <?php echo $p===$page?'active':''; ?>"><a class="page-link" href="?page=<?php echo $p; ?>"><?php echo $p; ?></a></li><?php endfor; ?></ul>
</div></div>
</main>
</div><!-- #content -->
<footer class="sticky-footer">
    <div class="container my-auto">
        <div class="text-center my-auto copyright">TokıBoom Admin</div>
    </div>
</footer>
</div><!-- #content-wrapper -->
</div><!-- #wrapper -->
</body></html>
