<?php
require_once __DIR__ . '/../includes/admin-security.php';
require_once __DIR__ . '/../includes/config.php';

admin_require_login();

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    admin_verify_csrf();

    $id = filter_input(INPUT_POST, 'id', FILTER_VALIDATE_INT);
    $action = (string) ($_POST['action'] ?? '');

    if ($id && $action === 'delete') {
        try {
            $dbh->beginTransaction();

            $userQuery = $dbh->prepare(
                'SELECT id, email, mocions FROM users WHERE id = :id FOR UPDATE'
            );
            $userQuery->execute(['id' => $id]);
            $user = $userQuery->fetch(PDO::FETCH_OBJ);

            if ($user) {
                $pendingQuery = $dbh->prepare(
                    'SELECT id
                     FROM payments
                     WHERE confirm = 0
                       AND (user_id = :user_id OR (user_id IS NULL AND sender = :email))
                     LIMIT 1
                     FOR UPDATE'
                );
                $pendingQuery->execute([
                    'user_id' => $id,
                    'email' => $user->email,
                ]);

                if ($pendingQuery->fetch()) {
                    $dbh->commit();
                    $_SESSION['admin_notice'] =
                        'User cannot be deleted while a withdrawal request is pending. '
                        . 'Reject/refund or mark it paid first.';
                } else {
                    $dbh->prepare('INSERT INTO deleteduser(email) VALUES(:email)')
                        ->execute(['email' => $user->email]);

                    $dbh->prepare(
                        "INSERT INTO account_ledger(
                            user_id, event_type, direction, amount, reference_type,
                            reference_id, idempotency_key, actor, reason
                         ) VALUES(
                            :user_id, 'account_deletion', 'info', 0, 'user',
                            :reference_id, :idempotency_key, :actor, 'Admin deleted account'
                         )"
                    )->execute([
                        'user_id' => $id,
                        'reference_id' => $id,
                        'idempotency_key' => 'account-deletion:' . $id . ':' . bin2hex(random_bytes(8)),
                        'actor' => (string) $_SESSION['alogin'],
                    ]);

                    $dbh->prepare(
                        "INSERT INTO admin_audit_log(
                            admin_username, action, entity_type, entity_id, details
                         ) VALUES(
                            :admin, 'user_deleted', 'user', :id,
                            'Account deleted; payment/ledger history retained'
                         )"
                    )->execute([
                        'admin' => (string) $_SESSION['alogin'],
                        'id' => $id,
                    ]);

                    $dbh->prepare('DELETE FROM users WHERE id = :id')->execute(['id' => $id]);
                    $dbh->commit();

                    $_SESSION['admin_notice'] =
                        'User deleted. Payment and balance history were retained.';
                }
            } else {
                $dbh->commit();
            }
        } catch (Throwable $exception) {
            if ($dbh->inTransaction()) {
                $dbh->rollBack();
            }

            error_log('User delete failed: ' . $exception->getMessage());
            $_SESSION['admin_notice'] = 'User could not be deleted.';
        }
    } elseif ($id && $action === 'status') {
        $status = filter_input(INPUT_POST, 'status', FILTER_VALIDATE_INT);

        if ($status === 0 || $status === 1) {
            try {
                $dbh->beginTransaction();

                $dbh->prepare('UPDATE users SET status = :status WHERE id = :id')
                    ->execute(['status' => $status, 'id' => $id]);

                $dbh->prepare(
                    "INSERT INTO admin_audit_log(
                        admin_username, action, entity_type, entity_id, details
                     ) VALUES(
                        :admin, 'user_status_changed', 'user', :id, :details
                     )"
                )->execute([
                    'admin' => (string) $_SESSION['alogin'],
                    'id' => $id,
                    'details' => $status === 1 ? 'User enabled' : 'User disabled',
                ]);

                $dbh->commit();
            } catch (Throwable $exception) {
                if ($dbh->inTransaction()) {
                    $dbh->rollBack();
                }

                error_log('User status update failed: ' . $exception->getMessage());
                $_SESSION['admin_notice'] = 'User status could not be updated.';
            }
        }
    }

    header('Location: users-list.php');
    exit;
}

$notice = (string) ($_SESSION['admin_notice'] ?? '');
unset($_SESSION['admin_notice']);

$limit = 30;
$rawPage = $_GET['page'] ?? 1;
$validatedPage = is_scalar($rawPage)
    ? filter_var((string) $rawPage, FILTER_VALIDATE_INT)
    : false;
$page = ($validatedPage !== false && $validatedPage !== null)
    ? max(1, (int) $validatedPage)
    : 1;

$rawSearch = $_GET['q'] ?? '';
$search = is_string($rawSearch) ? trim($rawSearch) : '';

$where = '';
$params = [];

if ($search !== '') {
    $where = ' WHERE name LIKE :name OR email LIKE :email';
    $params = [
        'name' => '%' . $search . '%',
        'email' => '%' . $search . '%',
    ];
}

$countQuery = $dbh->prepare('SELECT COUNT(*) FROM users' . $where);
$countQuery->execute($params);
$total = (int) $countQuery->fetchColumn();

$totalPages = max(1, (int) ceil($total / $limit));
$page = min($page, $totalPages);
$offset = ($page - 1) * $limit;

$googleAuthColumnAvailable = false;
try {
    $dbh->query('SELECT google_sub FROM users LIMIT 0');
    $googleAuthColumnAvailable = true;
} catch (Throwable $schemaError) {
    // Keep user management available until the additive Google-auth migration is applied.
}
$providerColumn = $googleAuthColumnAvailable ? 'google_sub' : 'NULL AS google_sub';
$listQuery = $dbh->prepare(
    'SELECT id, name, email, mocions, level, deviceinfo, status, ' . $providerColumn . '
     FROM users' . $where . '
     ORDER BY id DESC
     LIMIT :offset, :limit'
);

foreach ($params as $name => $value) {
    $listQuery->bindValue(':' . $name, $value, PDO::PARAM_STR);
}
$listQuery->bindValue(':offset', $offset, PDO::PARAM_INT);
$listQuery->bindValue(':limit', $limit, PDO::PARAM_INT);
$listQuery->execute();
$users = $listQuery->fetchAll(PDO::FETCH_OBJ);
?>
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Users - <?php echo admin_h(admin_app_name($dbh)); ?></title>
    <link rel="stylesheet" href="assets/css/admin.css?v=<?php echo is_file(__DIR__ . '/assets/css/admin.css') ? (string) filemtime(__DIR__ . '/assets/css/admin.css') : '1'; ?>">
</head>
<body id="page-top">
<div id="wrapper">
    <?php include __DIR__ . '/../includes/leftbar.php'; ?>

    <main class="container-fluid">
        <h3 class="mb-4">Users · <?php echo $total; ?></h3>

        <?php if ($notice !== ''): ?>
            <div class="alert alert-info"><?php echo admin_h($notice); ?></div>
        <?php endif; ?>

        <div class="card">
            <div class="card-body">
                <form class="row g-2 mb-3" method="get">
                    <div class="col-md-8">
                        <input
                            class="form-control"
                            name="q"
                            value="<?php echo admin_h($search); ?>"
                            placeholder="Search name or email"
                        >
                    </div>
                    <div class="col-md-4">
                        <button class="btn btn-primary" type="submit">Search</button>
                        <a class="btn btn-outline-secondary" href="users-list.php">Reset</a>
                    </div>
                </form>

                <div class="table-responsive">
                    <table class="table table-striped align-middle">
                        <thead>
                            <tr>
                                <th>ID</th><th>Name</th><th>Email</th><th>Points</th>
                                <th>Level</th><th>Device</th><th>Sign-in</th><th>Status</th><th>Actions</th>
                            </tr>
                        </thead>
                        <tbody>
                        <?php if (!$users): ?>
                            <tr><td colspan="9" class="text-center">No users found.</td></tr>
                        <?php else: ?>
                            <?php foreach ($users as $user): ?>
                                <tr>
                                    <td><?php echo (int) $user->id; ?></td>
                                    <td><?php echo admin_h($user->name); ?></td>
                                    <td><?php echo admin_h($user->email); ?></td>
                                    <td><?php echo admin_h($user->mocions); ?></td>
                                    <td><?php echo admin_h($user->level); ?></td>
                                    <td class="device-cell"><?php echo admin_h($user->deviceinfo); ?></td>
                                    <td><?php echo !empty($user->google_sub) ? 'Google' : 'Email'; ?></td>
                                    <td><?php echo (int) $user->status === 1 ? '<span class="status-pill status-active">Active</span>' : '<span class="status-pill status-disabled">Disabled</span>'; ?></td>
                                    <td>
                                        <a class="btn btn-sm btn-outline-primary mb-1" href="edit-user.php?edit=<?php echo (int) $user->id; ?>">Edit</a>

                                        <form method="post" class="d-inline">
                                            <?php echo admin_csrf_field(); ?>
                                            <input type="hidden" name="id" value="<?php echo (int) $user->id; ?>">
                                            <input type="hidden" name="action" value="status">
                                            <input type="hidden" name="status" value="<?php echo (int) $user->status === 1 ? 0 : 1; ?>">
                                            <button class="btn btn-sm btn-outline-warning mb-1" type="submit">
                                                <?php echo (int) $user->status === 1 ? 'Disable' : 'Enable'; ?>
                                            </button>
                                        </form>

                                        <form method="post" class="d-inline" data-confirm="Delete this user?">
                                            <?php echo admin_csrf_field(); ?>
                                            <input type="hidden" name="id" value="<?php echo (int) $user->id; ?>">
                                            <input type="hidden" name="action" value="delete">
                                            <button class="btn btn-sm btn-outline-danger mb-1" type="submit">Delete</button>
                                        </form>
                                    </td>
                                </tr>
                            <?php endforeach; ?>
                        <?php endif; ?>
                        </tbody>
                    </table>
                </div>

                <nav aria-label="User pages">
                    <ul class="pagination">
                    <?php for ($number = max(1, $page - 3); $number <= min($totalPages, $page + 3); $number++): ?>
                        <li class="page-item <?php echo $number === $page ? 'active' : ''; ?>">
                            <a class="page-link" href="?page=<?php echo $number; ?>&amp;q=<?php echo rawurlencode($search); ?>">
                                <?php echo $number; ?>
                            </a>
                        </li>
                    <?php endfor; ?>
                    </ul>
                </nav>
            </div>
        </div>
    </main>
</div><!-- #content -->

<footer class="bg-white sticky-footer">
    <div class="container my-auto">
        <div class="text-center my-auto copyright">TokıBoom Admin</div>
    </div>
</footer>
</div><!-- #content-wrapper -->
</div><!-- #wrapper -->
</body>
</html>
