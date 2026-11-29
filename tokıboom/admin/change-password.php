<?php
require_once __DIR__.'/../includes/admin-security.php';
require_once __DIR__.'/../includes/config.php';
admin_require_login();

$message = '';
$error = '';
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    admin_verify_csrf();
    $currentPassword = (string)($_POST['password'] ?? '');
    $newPassword = (string)($_POST['new_password'] ?? '');
    $confirmation = (string)($_POST['confirmpassword'] ?? '');

    if ($newPassword !== $confirmation) {
        $error = 'New passwords do not match.';
    } elseif (strlen($newPassword) < 12 || strlen($newPassword) > 200) {
        $error = 'New password must be 12 to 200 characters.';
    } else {
        try {
            $dbh->beginTransaction();
            $query = $dbh->prepare('SELECT id,password FROM admin WHERE username=:username LIMIT 1 FOR UPDATE');
            $query->execute(['username' => (string)$_SESSION['alogin']]);
            $admin = $query->fetch(PDO::FETCH_OBJ);
            $storedHash = $admin ? (string)$admin->password : '';
            $valid = $storedHash !== '' && (password_verify($currentPassword, $storedHash)
                || (strlen($storedHash) === 32 && hash_equals($storedHash, md5($currentPassword))));
            if (!$valid) {
                $dbh->rollBack();
                $error = 'Current password is incorrect.';
            } else {
                $update = $dbh->prepare('UPDATE admin SET password=:password WHERE id=:id');
                $update->execute(['password' => password_hash($newPassword, PASSWORD_DEFAULT), 'id' => $admin->id]);
                $dbh->prepare("INSERT INTO admin_audit_log(admin_username,action,entity_type,entity_id,details) VALUES(:admin,'admin_password_changed','admin',:id,'Admin password changed')")
                    ->execute(['admin' => (string)$_SESSION['alogin'], 'id' => $admin->id]);
                $dbh->commit();
                session_regenerate_id(true);
                $_SESSION['admin_csrf'] = bin2hex(random_bytes(32));
                $message = 'Password updated.';
            }
        } catch (Throwable $e) {
            if ($dbh->inTransaction()) $dbh->rollBack();
            error_log('Admin password update failed: ' . $e->getMessage());
            $error = 'Password could not be updated.';
        }
    }
}
?>
<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Change Password</title><link rel="stylesheet" href="assets/bootstrap/css/bootstrap.min.css">    <link rel="stylesheet" href="assets/css/admin-responsive.css?v=<?php echo is_file(__DIR__ . '/assets/css/admin-responsive.css') ? (string) filemtime(__DIR__ . '/assets/css/admin-responsive.css') : '1'; ?>">
</head>
<body><div id="wrapper"><?php include('../includes/leftbar.php'); ?><div class="container-fluid"><h3 class="mb-4">Change Password</h3>
<?php if ($message): ?><div class="alert alert-success"><?php echo admin_h($message); ?></div><?php endif; ?>
<?php if ($error): ?><div class="alert alert-danger"><?php echo admin_h($error); ?></div><?php endif; ?>
<div class="card"><div class="card-body"><form method="post"><?php echo admin_csrf_field(); ?>
<div class="mb-3"><label>Current password</label><input class="form-control" type="password" name="password" required autocomplete="current-password"></div>
<div class="mb-3"><label>New password (12+ characters)</label><input class="form-control" type="password" name="new_password" minlength="12" maxlength="200" required autocomplete="new-password"></div>
<div class="mb-3"><label>Confirm new password</label><input class="form-control" type="password" name="confirmpassword" minlength="12" maxlength="200" required autocomplete="new-password"></div>
<button class="btn btn-primary" type="submit">Update password</button></form></div></div></div></div></div>
</div>
</body></html>
