<?php
require_once __DIR__ . '/../includes/admin-security.php';
require_once __DIR__ . '/../includes/config.php';

$error = '';

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    admin_verify_csrf();
    $username = trim((string) ($_POST['username'] ?? ''));
    $password = (string) ($_POST['password'] ?? '');

    if ($username === '' || $password === '') {
        $error = 'Invalid username or password.';
    } else {
        $query = $dbh->prepare('SELECT id, username, password FROM admin WHERE username = :username LIMIT 1');
        $query->execute(['username' => $username]);
        $admin = $query->fetch(PDO::FETCH_OBJ);

        if (!$admin || (string) $admin->password === '') {
            $error = 'Invalid username or password.';
        } else {
            $storedPassword = (string) $admin->password;
            $passwordValid = password_verify($password, $storedPassword)
                || hash_equals($storedPassword, md5($password));

            if ($passwordValid) {
                if (!password_verify($password, $storedPassword)) {
                    $upgrade = $dbh->prepare('UPDATE admin SET password = :password WHERE id = :id');
                    $upgrade->execute([
                        'password' => password_hash($password, PASSWORD_DEFAULT),
                        'id' => $admin->id,
                    ]);
                }

                session_regenerate_id(true);
                $_SESSION['alogin'] = $admin->username;
                $_SESSION['admin_csrf'] = bin2hex(random_bytes(32));
                header('Location: dashboard.php');
                exit;
            }

            $error = 'Invalid username or password.';
        }
    }
}
?>
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Admin Login</title>
    <link rel="stylesheet" href="assets/bootstrap/css/bootstrap.min.css">
    <?php $loginCss = __DIR__.'/assets/css/Login-Form-Clean.css'; ?>
    <link rel="stylesheet" href="assets/css/Login-Form-Clean.css?v=<?php echo is_file($loginCss) ? (string)filemtime($loginCss) : '1'; ?>">
    <link rel="stylesheet" href="assets/css/admin-responsive.css?v=<?php echo is_file(__DIR__.'/assets/css/admin-responsive.css') ? (string)filemtime(__DIR__.'/assets/css/admin-responsive.css') : '4'; ?>">
    </head>
<body>
<section class="login-clean">
    <form method="post" autocomplete="off">
        <div class="illustration">
            <span class="admin-icon" aria-hidden="true">▣</span>
            <p class="login-title">Admin Login</p>
        </div>
        <?php if ($error): ?>
            <div class="alert alert-danger"><?php echo admin_h($error); ?></div>
        <?php endif; ?>
        <?php echo admin_csrf_field(); ?>
        <div class="mb-3">
            <input class="form-control" name="username" type="text" placeholder="Username" required maxlength="50" autocomplete="username" value="<?php echo admin_h($_POST['username'] ?? ''); ?>">
        </div>
        <div class="mb-3">
            <input class="form-control" name="password" type="password" placeholder="Password" required autocomplete="current-password">
        </div>
        <button class="btn btn-primary d-block w-100" type="submit">Log In</button>
    </form>
</section>
</body>
</html>
