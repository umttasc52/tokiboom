<?php
require_once __DIR__.'/../includes/admin-security.php';
require_once __DIR__.'/../includes/config.php';
require_once __DIR__.'/../includes/game-lives.php';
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
    if ((string)($_POST['action'] ?? '') === 'adjust_lives') {
        $amountText = trim((string)($_POST['life_amount'] ?? ''));
        $lifeDirection = (string)($_POST['life_direction'] ?? '');
        $lifeReason = trim((string)($_POST['life_reason'] ?? ''));
        if (!preg_match('/^\d{1,2}$/', $amountText) || (int)$amountText < 1
            || (int)$amountText > 99 || !in_array($lifeDirection, ['add', 'remove'], true)
            || $lifeReason === '' || strlen($lifeReason) > 500) {
            $error = 'Choose Add or Remove, enter 1 to 99 lives, and provide a reason.';
        } else {
            try {
                $dbh->beginTransaction();
                $userLock = $dbh->prepare('SELECT id FROM users WHERE id=:id FOR UPDATE');
                $userLock->execute(['id' => $id]);
                if (!$userLock->fetch()) throw new RuntimeException('User not found');
                app_game_lives_ensure_daily($dbh, $id);
                $lifeQuery = $dbh->prepare(
                    'SELECT free_lives_used,ad_lives_granted,ad_lives_used,admin_lives_remaining
                     FROM game_daily_lives
                     WHERE user_id=:uid AND day_date=DATE(DATE_ADD(UTC_TIMESTAMP(),INTERVAL 3 HOUR))
                     FOR UPDATE'
                );
                $lifeQuery->execute(['uid' => $id]);
                $daily = $lifeQuery->fetch(PDO::FETCH_ASSOC);
                if (!$daily) throw new RuntimeException('Daily lives record not found');
                $before = app_game_lives_snapshot($daily)['lives_available'];
                $amount = (int)$amountText * ($lifeDirection === 'add' ? 1 : -1);
                if ($lifeDirection === 'add') {
                    $update = $dbh->prepare(
                        'UPDATE game_daily_lives
                         SET admin_lives_remaining=admin_lives_remaining+:amount,updated_at=UTC_TIMESTAMP()
                         WHERE user_id=:uid AND day_date=DATE(DATE_ADD(UTC_TIMESTAMP(),INTERVAL 3 HOUR))
                           AND admin_lives_remaining<=255-:amount_limit'
                    );
                    $update->execute(['amount' => $amount, 'amount_limit' => $amount, 'uid' => $id]);
                    if ($update->rowCount() !== 1) throw new RuntimeException('Daily admin life limit reached');
                } else {
                    $remainingToRemove = abs($amount);
                    $take = min($remainingToRemove, max(0, (int)$daily['admin_lives_remaining']));
                    if ($take > 0) {
                        $dbh->prepare(
                            'UPDATE game_daily_lives SET admin_lives_remaining=admin_lives_remaining-:take,
                             updated_at=UTC_TIMESTAMP() WHERE user_id=:uid
                             AND day_date=DATE(DATE_ADD(UTC_TIMESTAMP(),INTERVAL 3 HOUR))'
                        )->execute(['take' => $take, 'uid' => $id]);
                        $remainingToRemove -= $take;
                    }
                    $take = min($remainingToRemove, max(0, (int)$daily['ad_lives_granted'] - (int)$daily['ad_lives_used']));
                    if ($take > 0) {
                        $dbh->prepare(
                            'UPDATE game_daily_lives SET ad_lives_used=ad_lives_used+:take,
                             updated_at=UTC_TIMESTAMP() WHERE user_id=:uid
                             AND day_date=DATE(DATE_ADD(UTC_TIMESTAMP(),INTERVAL 3 HOUR))'
                        )->execute(['take' => $take, 'uid' => $id]);
                        $remainingToRemove -= $take;
                    }
                    $take = min($remainingToRemove, max(0, APP_DAILY_FREE_LIVES - (int)$daily['free_lives_used']));
                    if ($take > 0) {
                        $dbh->prepare(
                            'UPDATE game_daily_lives SET free_lives_used=free_lives_used+:take,
                             updated_at=UTC_TIMESTAMP() WHERE user_id=:uid
                             AND day_date=DATE(DATE_ADD(UTC_TIMESTAMP(),INTERVAL 3 HOUR))'
                        )->execute(['take' => $take, 'uid' => $id]);
                        $remainingToRemove -= $take;
                    }
                    if ($remainingToRemove > 0) throw new InvalidArgumentException('User does not have enough lives to remove.');
                }
                $lifeQuery->execute(['uid' => $id]);
                $after = app_game_lives_snapshot($lifeQuery->fetch(PDO::FETCH_ASSOC) ?: [])['lives_available'];
                $audit = $dbh->prepare(
                    "INSERT INTO admin_audit_log(admin_username,action,entity_type,entity_id,details)
                     VALUES(:admin,'user_lives_adjusted','user',:id,:details)"
                );
                $audit->execute([
                    'admin' => (string)$_SESSION['alogin'],
                    'id' => $id,
                    'details' => 'Daily lives changed from '.$before.' to '.$after.'. Adjustment: '.$amount.'. Reason: '.$lifeReason
                ]);
                $dbh->commit();
                $_SESSION['admin_notice'] = 'User lives updated: '.$before.' -> '.$after.'.';
                header('Location: edit-user.php?edit='.$id);
                exit;
            } catch (InvalidArgumentException $exception) {
                if ($dbh->inTransaction()) $dbh->rollBack();
                $error = $exception->getMessage();
            } catch (Throwable $exception) {
                if ($dbh->inTransaction()) $dbh->rollBack();
                error_log('Admin life adjustment failed: '.$exception->getMessage());
                $error = 'User lives could not be updated. Apply the daily lives migration and try again.';
            }
        }
    } else {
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
}

$googleAuthColumnAvailable = false;
try {
    $dbh->query('SELECT google_sub FROM users LIMIT 0');
    $googleAuthColumnAvailable = true;
} catch (Throwable $schemaError) {
    // Keep the account editor usable before the additive migration is applied.
}
$providerColumn = $googleAuthColumnAvailable ? 'google_sub' : 'NULL AS google_sub';
$query = $dbh->prepare('SELECT id,name,email,mocions,deviceinfo,' . $providerColumn . ' FROM users WHERE id=:id LIMIT 1');
$query->execute(['id' => $id]);
$user = $query->fetch(PDO::FETCH_OBJ);
if (!$user) {
    http_response_code(404);
    exit('User not found');
}
$dailyLives = null;
try {
    app_game_lives_ensure_daily($dbh, $id);
    $lifeQuery = $dbh->prepare(
        'SELECT free_lives_used,ad_lives_granted,ad_lives_used,admin_lives_remaining
         FROM game_daily_lives
         WHERE user_id=:uid AND day_date=DATE(DATE_ADD(UTC_TIMESTAMP(),INTERVAL 3 HOUR))'
    );
    $lifeQuery->execute(['uid' => $id]);
    $dailyLives = app_game_lives_snapshot($lifeQuery->fetch(PDO::FETCH_ASSOC) ?: []);
} catch (Throwable $exception) {
    error_log('Admin user lives load failed: '.$exception->getMessage());
    $error = 'Daily lives unavailable. Apply the daily lives migration first.';
}
$notice = (string)($_SESSION['admin_notice'] ?? '');
unset($_SESSION['admin_notice']);
$value = function($field) use ($user, $form) {
    return admin_h($form[$field] ?? ($user->$field ?? ''));
};
?>
<!doctype html>
<html lang="en">
<head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Edit User - <?php echo admin_h(admin_app_name($dbh)); ?></title>
<link rel="stylesheet" href="assets/css/admin.css?v=<?php echo is_file(__DIR__ . '/assets/css/admin.css') ? (string) filemtime(__DIR__ . '/assets/css/admin.css') : '1'; ?>">
</head>
<body><div id="wrapper"><?php include('../includes/leftbar.php'); ?>
<div class="container-fluid"><h3 class="mb-4">Edit User #<?php echo (int)$user->id; ?></h3>
<?php if ($message): ?><div class="alert alert-success"><?php echo admin_h($message); ?></div><?php endif; ?>
<?php if ($notice): ?><div class="alert alert-success"><?php echo admin_h($notice); ?></div><?php endif; ?>
<?php if ($error): ?><div class="alert alert-danger"><?php echo admin_h($error); ?></div><?php endif; ?>
<div class="card mb-4"><div class="card-body">
<h4>Daily lives</h4>
<?php if ($dailyLives !== null): ?>
<p>Available: <strong><?php echo (int)$dailyLives['lives_available']; ?></strong>
(Free: <?php echo (int)$dailyLives['free_remaining']; ?>,
Rewarded: <?php echo (int)$dailyLives['ad_lives_available']; ?>,
Admin: <?php echo (int)$dailyLives['admin_lives_remaining']; ?>)</p>
<form method="post" class="row g-2">
<?php echo admin_csrf_field(); ?>
<input type="hidden" name="id" value="<?php echo (int)$user->id; ?>">
<input type="hidden" name="action" value="adjust_lives">
<div class="col-md-4"><label>Amount of lives</label>
<input class="form-control" type="number" name="life_amount" min="1" max="99" step="1" inputmode="numeric" placeholder="e.g. 5" required></div>
<div class="col-md-8"><label>Reason</label>
<input class="form-control" name="life_reason" maxlength="500" required></div>
<div class="col-12 d-flex flex-wrap gap-2 mt-3">
<button class="btn btn-success" type="submit" name="life_direction" value="add">＋ Add lives</button>
<button class="btn btn-danger" type="submit" name="life_direction" value="remove">－ Remove lives</button>
</div>
</form>
<?php endif; ?>
</div></div>
<div class="card"><div class="card-body"><form method="post">
<?php echo admin_csrf_field(); ?><input type="hidden" name="id" value="<?php echo (int)$user->id; ?>">
<div class="mb-3"><label>Name</label><input class="form-control" name="name" value="<?php echo $value('name'); ?>" required maxlength="50"></div>
<div class="mb-3"><label>Email</label><input class="form-control" type="email" name="email" value="<?php echo $value('email'); ?>" required maxlength="254"></div>
<div class="mb-3"><label>Points (whole number)</label><input class="form-control" type="number" min="0" max="999999999999999999" step="1" name="mocions" value="<?php echo $value('mocions'); ?>" required></div>
<div class="mb-3"><label>Device info</label><input class="form-control" name="deviceinfo" value="<?php echo $value('deviceinfo'); ?>" maxlength="120"></div>
<div class="mb-3"><label>Sign-in method</label><input class="form-control" value="<?php echo !empty($user->google_sub) ? 'Google' : 'Email and password'; ?>" readonly></div>
<div class="mb-3"><label>Balance change reason (required if points change)</label><textarea class="form-control" name="reason" maxlength="500" rows="3"><?php echo $value('reason'); ?></textarea></div>
<button class="btn btn-primary" type="submit">Save user</button> <a class="btn btn-outline-secondary" href="users-list.php">Back</a>
</form></div></div></div></div></div>
</div>
</body></html>
