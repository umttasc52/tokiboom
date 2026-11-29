<?php
require_once __DIR__.'/../includes/admin-security.php';
require_once __DIR__.'/../includes/config.php';
admin_require_login();



$message = '';
$error = '';
$currentName = (string)$_SESSION['alogin'];

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    admin_verify_csrf();
    $name = trim((string)($_POST['name'] ?? ''));
    $email = strtolower(trim((string)($_POST['email'] ?? '')));

    if ($name === '' || strlen($name) > 50 || !filter_var($email, FILTER_VALIDATE_EMAIL) || strlen($email) > 254) {
        $error = 'Enter a valid username and email (email up to 254 characters).';
    } else {
        try {
            $dbh->beginTransaction();
            $lock = $dbh->prepare('SELECT id,username,email FROM admin WHERE username=:current LIMIT 1 FOR UPDATE');
            $lock->execute(['current' => $currentName]);
            $admin = $lock->fetch(PDO::FETCH_OBJ);
            if (!$admin) {
                throw new RuntimeException('Current admin record not found');
            }

            $duplicate = $dbh->prepare('SELECT id FROM admin WHERE (username=:username OR email=:email) AND id<>:id LIMIT 1');
            $duplicate->execute(['username' => $name, 'email' => $email, 'id' => $admin->id]);
            if ($duplicate->fetch()) {
                throw new DomainException('That admin username or email is already in use.');
            }

            $update = $dbh->prepare('UPDATE admin SET username=:username,email=:email WHERE id=:id');
            $update->execute(['username' => $name, 'email' => $email, 'id' => $admin->id]);
            $dbh->prepare("INSERT INTO admin_audit_log(admin_username,action,entity_type,entity_id,details) VALUES(:admin,'admin_profile_updated','admin',:id,'Admin username/email updated')")
                ->execute(['admin' => $currentName, 'id' => $admin->id]);
            $dbh->commit();

            $_SESSION['alogin'] = $name;
            $currentName = $name;
            $message = 'Profile updated.';
        } catch (DomainException $e) {
            if ($dbh->inTransaction()) $dbh->rollBack();
            $error = $e->getMessage();
        } catch (Throwable $e) {
            if ($dbh->inTransaction()) $dbh->rollBack();
            if ($e instanceof PDOException && (int)($e->errorInfo[1] ?? 0) === 1062) {
                $error = 'That admin username or email is already in use.';
            } else {
                error_log('Admin profile update failed: ' . $e->getMessage());
                $error = 'Profile could not be updated.';
            }
        }
    }
}

$query = $dbh->prepare('SELECT username,email FROM admin WHERE username=:username LIMIT 1');
$query->execute(['username' => $currentName]);
$admin = $query->fetch(PDO::FETCH_OBJ);
if (!$admin) {
    http_response_code(404);
    exit('Admin profile not found');
}
?>
<!doctype html>
<html lang="en">
<head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Admin Profile - <?php echo admin_h(admin_app_name($dbh)); ?></title>
<link rel="stylesheet" href="assets/bootstrap/css/bootstrap.min.css">
    <link rel="stylesheet" href="assets/css/admin-responsive.css?v=<?php echo is_file(__DIR__ . '/assets/css/admin-responsive.css') ? (string) filemtime(__DIR__ . '/assets/css/admin-responsive.css') : '1'; ?>">
</head>
<body><div id="wrapper"><?php include('../includes/leftbar.php'); ?>
<div class="container-fluid"><h3 class="mb-4">Profile Settings</h3>
<?php if ($message): ?><div class="alert alert-success"><?php echo admin_h($message); ?></div><?php endif; ?>
<?php if ($error): ?><div class="alert alert-danger"><?php echo admin_h($error); ?></div><?php endif; ?>
<div class="card"><div class="card-body"><form method="post"><?php echo admin_csrf_field(); ?>
<div class="mb-3"><label>Username</label><input class="form-control" name="name" value="<?php echo admin_h($admin->username); ?>" required maxlength="50"></div>
<div class="mb-3"><label>Email</label><input class="form-control" type="email" name="email" value="<?php echo admin_h($admin->email); ?>" required maxlength="254"></div>
<button class="btn btn-primary" type="submit">Save profile</button>
</form></div></div></div></div></div>
</div>
</body></html>
