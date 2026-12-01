<?php
require_once __DIR__ . '/../includes/admin-security.php';
require_once __DIR__ . '/../includes/config.php';
require_once __DIR__ . '/../includes/rate-limiter.php';

$error = '';

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    admin_verify_csrf();
    $username = trim((string) ($_POST['username'] ?? ''));
    $password = (string) ($_POST['password'] ?? '');
    $ipIdentity = app_rate_limit_identity();
    $accountIdentity = hash('sha256', strtolower($username));
    $ipRateLimit = app_rate_limit_check('admin-login-ip', $ipIdentity, 30, 900);
    $accountRateLimit = app_rate_limit_check('admin-login-account', $accountIdentity, 8, 900);

    if (!$ipRateLimit['allowed'] || !$accountRateLimit['allowed']) {
        $retryAfter = max($ipRateLimit['retry_after'], $accountRateLimit['retry_after']);
        $minutes = max(1, (int) ceil($retryAfter / 60));
        $error = 'Too many sign-in attempts. Try again in ' . $minutes . ' minute(s).';
    } elseif ($username === '' || $password === '') {
        $error = 'Invalid username or password.';
    } else {
        $query = $dbh->prepare('SELECT id, username, password FROM admin WHERE username = :username LIMIT 1');
        $query->execute(['username' => $username]);
        $admin = $query->fetch(PDO::FETCH_OBJ);

        if (!$admin || (string) $admin->password === '') {
            $error = 'Invalid username or password.';
        } else {
            $storedPassword = (string) $admin->password;
            $passwordHashValid = password_verify($password, $storedPassword);
            $legacyMd5Valid = !$passwordHashValid
                && strlen($storedPassword) === 32
                && hash_equals($storedPassword, md5($password));

            if ($passwordHashValid || $legacyMd5Valid) {
                if ($legacyMd5Valid) {
                    $upgrade = $dbh->prepare('UPDATE admin SET password = :password WHERE id = :id');
                    $upgrade->execute([
                        'password' => password_hash($password, PASSWORD_DEFAULT),
                        'id' => $admin->id,
                    ]);
                }

                app_rate_limit_clear('admin-login-account', $accountIdentity);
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
    <link rel="stylesheet" href="assets/css/admin.css?v=<?php echo is_file(__DIR__.'/assets/css/admin.css') ? (string)filemtime(__DIR__.'/assets/css/admin.css') : '4'; ?>">
    </head>
<body>
<section class="login-clean">
    <form method="post" autocomplete="off">
        <div class="illustration">
            <span class="admin-icon" aria-hidden="true">TB</span>
            <p class="login-title">Welcome back</p>
            <p class="login-subtitle">Sign in to manage your TokıBoom app.</p>
        </div>
        <?php if ($error): ?>
            <div class="alert alert-danger"><?php echo admin_h($error); ?></div>
        <?php endif; ?>
        <?php echo admin_csrf_field(); ?>
        <div class="mb-3">
            <label for="admin-username">Username</label>
            <input id="admin-username" class="form-control" name="username" type="text" placeholder="Enter your username" required maxlength="50" autocomplete="username" value="<?php echo admin_h($_POST['username'] ?? ''); ?>">
        </div>
        <div class="mb-3">
            <label for="admin-password">Password</label>
            <input id="admin-password" class="form-control" name="password" type="password" placeholder="Enter your password" required autocomplete="current-password">
        </div>
        <button class="btn btn-primary d-block w-100" type="submit">Sign in</button>
        <div class="login-footnote">Protected administrator access · TokıBoom</div>
    </form>
</section>
</body>
</html>
