<?php
declare(strict_types=1);

/**
 * Authenticate an app account and transparently upgrade legacy MD5 hashes.
 * The app still submits its password over HTTPS; passwords are stored using password_hash().
 */
function app_auth_user(PDO $dbh, string $email, string $password, bool $activeOnly = false, bool $forUpdate = false): ?object {
    $sql = 'SELECT id,name,email,password,mocions,deviceinfo,status,level,achiev_1,achiev_2,achiev_3 FROM users WHERE email=:email LIMIT 1';
    if ($forUpdate) $sql .= ' FOR UPDATE';
    $stmt = $dbh->prepare($sql);
    $stmt->execute(['email' => $email]);
    $user = $stmt->fetch(PDO::FETCH_OBJ);
    if (!$user) return null;

    $stored = (string)$user->password;
    $valid = password_verify($password, $stored);
    if (!$valid && strlen($stored) === 32 && hash_equals($stored, md5($password))) {
        $valid = true;
        $newHash = password_hash($password, PASSWORD_DEFAULT);
        $upgrade = $dbh->prepare('UPDATE users SET password=:password WHERE id=:id');
        $upgrade->execute(['password' => $newHash, 'id' => $user->id]);
        $user->password = $newHash;
    }
    if (!$valid || ($activeOnly && (int)$user->status !== 1)) return null;
    return $user;
}
