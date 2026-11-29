<?php
require_once __DIR__.'/../includes/admin-security.php';
require_once __DIR__.'/../includes/config.php';
admin_require_login();



$id = (int)($_GET['edit'] ?? $_POST['id'] ?? 0);
$message = '';
$error = '';
$form = [];

if ($id < 1) {
    http_response_code(400);
    exit('Invalid user');
}

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    admin_verify_csrf();
    foreach (['name','email','mocions','deviceinfo','reason'] as $field) {
        $raw = $_POST[$field] ?? '';
        $form[$field] = is_string($raw) ? trim($raw) : '';
    }
    $name = $form['name'];
    $email = strtolower($form['email']);
    $pointsText = $form['mocions'];
    $device = $form['deviceinfo'];
    $reason = $form['reason'];

    if ($name === '' || strlen($name) > 50 || !filter_var($email, FILTER_VALIDATE_EMAIL)
        || strlen($email) > 254 || !preg_match('/^\d{1,18}$/', $pointsText) || strlen($device) > 120
        || strlen($reason) > 500) {
        $error = 'Check the name, email, points, device and reason fields.';
    } else {
        try {
            $dbh->beginTransaction();
            $lock = $dbh->prepare('SELECT id,name,email,mocions,deviceinfo FROM users WHERE id=:id FOR UPDATE');
            $lock->execute(['id' => $id]);
            $current = $lock->fetch(PDO::FETCH_OBJ);
            if (!$current) {
                throw new RuntimeException('User not found');
            }
            $oldPointsText = trim((string)$current->mocions);
            if (!preg_match('/^\d{1,18}$/', $oldPointsText)) {
                throw new RuntimeException('Existing balance requires review');
            }
            $oldPoints = (int)$oldPointsText;
            $newPoints = (int)$pointsText;
            $changedBalance = $oldPoints !== $newPoints;
            if ($changedBalance && $reason === '') {
                throw new InvalidArgumentException('A reason is required when changing the user balance.');
            }
            $duplicate = $dbh->prepare('SELECT id FROM users WHERE email=:email AND id<>:id LIMIT 1');
            $duplicate->execute(['email' => $email, 'id' => $id]);
            if ($duplicate->fetch()) {
                throw new DomainException('That email address is already used by another account.');
            }

            $update = $dbh->prepare('UPDATE users SET name=:name,email=:email,mocions=:points,deviceinfo=:device WHERE id=:id');
            $update->execute(['name' => $name, 'email' => $email, 'points' => $newPoints, 'device' => $device, 'id' => $id]);

            if ($changedBalance) {
                $direction = $newPoints > $oldPoints ? 'credit' : 'debit';
                $amount = abs($newPoints - $oldPoints);
                $key = 'admin-adjustment:' . $id . ':' . bin2hex(random_bytes(16));
                $ledger = $dbh->prepare("INSERT INTO account_ledger(user_id,event_type,direction,amount,balance_before,balance_after,reference_type,reference_id,idempotency_key,actor,reason) VALUES(:uid,'admin_adjustment',:direction,:amount,:before,:after,'user',:uid2,:key,:actor,:reason)");
                $ledger->execute([
                    'uid' => $id, 'direction' => $direction, 'amount' => $amount,
                    'before' => $oldPoints, 'after' => $newPoints, 'uid2' => $id,
                    'key' => $key, 'actor' => (string)$_SESSION['alogin'], 'reason' => $reason
                ]);
            }

            $audit = $dbh->prepare("INSERT INTO admin_audit_log(admin_username,action,entity_type,entity_id,details) VALUES(:admin,'user_updated','user',:id,:details)");
            $audit->execute([
                'admin' => (string)$_SESSION['alogin'],
                'id' => $id,
                'details' => $changedBalance ? 'Profile updated; balance adjustment: ' . $reason : 'Profile fields updated'
            ]);
            $dbh->commit();
            $message = 'User updated.';
            $form = [];
        } catch (DomainException $e) {
            if ($dbh->inTransaction()) $dbh->rollBack();
            $error = $e->getMessage();
        } catch (InvalidArgumentException $e) {
            if ($dbh->inTransaction()) $dbh->rollBack();
            $error = $e->getMessage();
        } catch (Throwable $e) {
            if ($dbh->inTransaction()) $dbh->rollBack();
            if ($e instanceof PDOException && (int)($e->errorInfo[1] ?? 0) === 1062) {
                $error = 'That email address is already used by another account.';
            } else {
                error_log('Admin user update failed: ' . $e->getMessage());
                $error = 'User could not be updated. Please check the data and try again.';
            }
        }
    }
}

$query = $dbh->prepare('SELECT id,name,email,mocions,deviceinfo FROM users WHERE id=:id LIMIT 1');
$query->execute(['id' => $id]);
$user = $query->fetch(PDO::FETCH_OBJ);
if (!$user) {
    http_response_code(404);
    exit('User not found');
}
$value = function($field) use ($user, $form) {
    return admin_h($form[$field] ?? ($user->$field ?? ''));
};
?>
<!doctype html>
<html lang="en">
<head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Edit User - <?php echo admin_h(admin_app_name($dbh)); ?></title>
<link rel="stylesheet" href="assets/bootstrap/css/bootstrap.min.css">
    <link rel="stylesheet" href="assets/css/admin-responsive.css?v=<?php echo is_file(__DIR__ . '/assets/css/admin-responsive.css') ? (string) filemtime(__DIR__ . '/assets/css/admin-responsive.css') : '1'; ?>">
</head>
<body><div id="wrapper"><?php include('../includes/leftbar.php'); ?>
<div class="container-fluid"><h3 class="mb-4">Edit User #<?php echo (int)$user->id; ?></h3>
<?php if ($message): ?><div class="alert alert-success"><?php echo admin_h($message); ?></div><?php endif; ?>
<?php if ($error): ?><div class="alert alert-danger"><?php echo admin_h($error); ?></div><?php endif; ?>
<div class="card"><div class="card-body"><form method="post">
<?php echo admin_csrf_field(); ?><input type="hidden" name="id" value="<?php echo (int)$user->id; ?>">
<div class="mb-3"><label>Name</label><input class="form-control" name="name" value="<?php echo $value('name'); ?>" required maxlength="50"></div>
<div class="mb-3"><label>Email</label><input class="form-control" type="email" name="email" value="<?php echo $value('email'); ?>" required maxlength="254"></div>
<div class="mb-3"><label>Points (whole number)</label><input class="form-control" type="number" min="0" max="999999999999999999" step="1" name="mocions" value="<?php echo $value('mocions'); ?>" required></div>
<div class="mb-3"><label>Device info</label><input class="form-control" name="deviceinfo" value="<?php echo $value('deviceinfo'); ?>" maxlength="120"></div>
<div class="mb-3"><label>Balance change reason (required if points change)</label><textarea class="form-control" name="reason" maxlength="500" rows="3"><?php echo $value('reason'); ?></textarea></div>
<button class="btn btn-primary" type="submit">Save user</button> <a class="btn btn-outline-secondary" href="users-list.php">Back</a>
</form></div></div></div></div></div>
</div>
</body></html>
