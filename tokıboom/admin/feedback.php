<?php
require_once __DIR__.'/../includes/admin-security.php';
require_once __DIR__.'/../includes/config.php';
admin_require_login();

$receiver = 'Admin';
$perPage = 50;
$page = filter_input(INPUT_GET, 'page', FILTER_VALIDATE_INT);
$page = is_int($page) && $page > 0 ? $page : 1;
$count = $dbh->prepare('SELECT COUNT(*) FROM feedback WHERE receiver = :receiver');
$count->execute(['receiver' => $receiver]);
$total = (int)$count->fetchColumn();
$totalPages = max(1, (int)ceil($total / $perPage));
$page = min($page, $totalPages);
$offset = ($page - 1) * $perPage;
$stmt = $dbh->prepare('SELECT id, sender, title, feedbackdata FROM feedback WHERE receiver = :receiver ORDER BY id DESC LIMIT :offset, :limit');
$stmt->bindValue(':receiver', $receiver, PDO::PARAM_STR);
$stmt->bindValue(':offset', $offset, PDO::PARAM_INT);
$stmt->bindValue(':limit', $perPage, PDO::PARAM_INT);
$stmt->execute();
$rows = $stmt->fetchAll(PDO::FETCH_OBJ);
?>
<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Feedback - <?php echo admin_h(admin_app_name($dbh)); ?></title>
<link rel="stylesheet" href="assets/bootstrap/css/bootstrap.min.css">
    <link rel="stylesheet" href="assets/css/admin-responsive.css?v=<?php echo is_file(__DIR__ . '/assets/css/admin-responsive.css') ? (string) filemtime(__DIR__ . '/assets/css/admin-responsive.css') : '1'; ?>">
</head>
<body id="page-top">
<div id="wrapper">
<?php include __DIR__.'/../includes/leftbar.php'; ?>
<main class="container-fluid">
<h3 class="text-dark mb-4">User feedback</h3>
<div class="card shadow">
<div class="card-header"><strong>Feedback</strong></div>
<div class="card-body">
<div class="table-responsive">
<table class="table table-striped table-hover align-middle">
<thead><tr><th>#</th><th>Sender</th><th>Title</th><th>Message</th></tr></thead>
<tbody>
<?php if (!$rows): ?>
<tr><td colspan="4" class="text-center text-muted">No feedback received.</td></tr>
<?php else: foreach ($rows as $index => $row): ?>
<tr>
<td><?php echo (int)($offset + $index + 1); ?></td>
<td><?php echo admin_h($row->sender); ?></td>
<td><?php echo admin_h($row->title); ?></td>
<td class="text-break"><?php echo nl2br(admin_h($row->feedbackdata)); ?></td>
</tr>
<?php endforeach; endif; ?>
</tbody>
</table>
</div>
<nav aria-label="Feedback pages" class="d-flex justify-content-between align-items-center">
<a class="btn btn-outline-primary btn-sm <?php echo $page <= 1 ? 'disabled' : ''; ?>" href="?page=<?php echo max(1, $page - 1); ?>" <?php echo $page <= 1 ? 'aria-disabled="true" tabindex="-1"' : ''; ?>>Previous</a>
<span>Page <?php echo $page; ?> of <?php echo $totalPages; ?></span>
<a class="btn btn-outline-primary btn-sm <?php echo $page >= $totalPages ? 'disabled' : ''; ?>" href="?page=<?php echo min($totalPages, $page + 1); ?>" <?php echo $page >= $totalPages ? 'aria-disabled="true" tabindex="-1"' : ''; ?>>Next</a>
</nav>
</div></div>
</main>
</div><!-- close #content -->
<footer class="bg-white sticky-footer"><div class="container my-auto"><div class="text-center my-auto copyright">TokıBoom Admin</div></div></footer>
</div><!-- close #content-wrapper -->
</div><!-- close #wrapper -->
<?php $adminThemeJs = __DIR__.'/assets/js/theme.js'; ?>
<script src="assets/js/theme.js?v=<?php echo is_file($adminThemeJs) ? (string)filemtime($adminThemeJs) : '1'; ?>"></script>
</body></html>
