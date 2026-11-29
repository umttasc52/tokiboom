<?php
require_once __DIR__ . '/../includes/admin-security.php';
require_once __DIR__ . '/../includes/config.php';

admin_require_login();

$limit = 30;
$rawPage = $_GET['page'] ?? 1;
$validatedPage = is_scalar($rawPage)
    ? filter_var((string) $rawPage, FILTER_VALIDATE_INT)
    : false;

$page = ($validatedPage !== false && $validatedPage !== null)
    ? (int) $validatedPage
    : 1;
$page = max(1, $page);

$total = (int) $dbh->query('SELECT COUNT(*) FROM deleteduser')->fetchColumn();
$totalPages = max(1, (int) ceil($total / $limit));
$page = min($page, $totalPages);
$offset = ($page - 1) * $limit;

$query = $dbh->prepare(
    'SELECT id, email, deltime
     FROM deleteduser
     ORDER BY id DESC
     LIMIT :offset, :limit'
);
$query->bindValue(':offset', $offset, PDO::PARAM_INT);
$query->bindValue(':limit', $limit, PDO::PARAM_INT);
$query->execute();
$rows = $query->fetchAll(PDO::FETCH_OBJ);
?>
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Deleted Users - <?php echo admin_h(admin_app_name($dbh)); ?></title>
    <link rel="stylesheet" href="assets/bootstrap/css/bootstrap.min.css">
    <link rel="stylesheet" href="assets/css/admin-responsive.css?v=<?php echo is_file(__DIR__ . '/assets/css/admin-responsive.css') ? (string) filemtime(__DIR__ . '/assets/css/admin-responsive.css') : '1'; ?>">
</head>
<body id="page-top">
<div id="wrapper">
    <?php include __DIR__ . '/../includes/leftbar.php'; ?>

    <main class="container-fluid">
        <h3 class="mb-4">Deleted Users · <?php echo $total; ?></h3>

        <div class="card">
            <div class="card-body">
                <div class="table-responsive">
                    <table class="table table-striped align-middle">
                        <thead>
                            <tr><th>ID</th><th>Email</th><th>Deleted at</th></tr>
                        </thead>
                        <tbody>
                        <?php if (!$rows): ?>
                            <tr><td colspan="3">No archived users.</td></tr>
                        <?php else: ?>
                            <?php foreach ($rows as $row): ?>
                                <tr>
                                    <td><?php echo (int) $row->id; ?></td>
                                    <td><?php echo admin_h($row->email); ?></td>
                                    <td><?php echo admin_h($row->deltime); ?></td>
                                </tr>
                            <?php endforeach; ?>
                        <?php endif; ?>
                        </tbody>
                    </table>
                </div>

                <nav aria-label="Deleted users pages">
                    <ul class="pagination">
                    <?php for ($number = max(1, $page - 3); $number <= min($totalPages, $page + 3); $number++): ?>
                        <li class="page-item <?php echo $number === $page ? 'active' : ''; ?>">
                            <a class="page-link" href="?page=<?php echo $number; ?>"><?php echo $number; ?></a>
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
