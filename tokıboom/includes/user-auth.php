<?php
declare(strict_types=1);

/**
 * Password authentication remains as a migration fallback. Current Android clients
 * use random, revocable bearer tokens stored only as SHA-256 hashes.
 */
function app_ensure_session_table(PDO $dbh): void {
    static $ready = false;
    if ($ready) return;

    // Existing tables can be used without requiring CREATE privilege on every login.
    try {
        $dbh->query('SELECT 1 FROM app_sessions LIMIT 0');
        $ready = true;
        return;
    } catch (Throwable $missingTable) {
        // Create only when the table is actually absent.
    }

    $dbh->exec("CREATE TABLE IF NOT EXISTS app_sessions (
        id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
        user_id BIGINT UNSIGNED NOT NULL,
        token_hash CHAR(64) NOT NULL,
        password_hash_snapshot VARCHAR(255) NOT NULL,
        created_at DATETIME NOT NULL,
        expires_at DATETIME NOT NULL,
        last_used_at DATETIME NULL,
        revoked_at DATETIME NULL,
        PRIMARY KEY (id),
        UNIQUE KEY uq_app_sessions_token_hash (token_hash),
        KEY idx_app_sessions_user_expiry (user_id, expires_at),
        KEY idx_app_sessions_expiry (expires_at)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
    $ready = true;
}

/** Create a 256-bit random bearer token; only its digest is persisted. */
function app_issue_session(PDO $dbh, object $user): string {
    app_ensure_session_table($dbh);
    try {
        $dbh->exec("DELETE FROM app_sessions WHERE expires_at < UTC_TIMESTAMP() OR (revoked_at IS NOT NULL AND revoked_at < DATE_SUB(UTC_TIMESTAMP(), INTERVAL 30 DAY))");
    } catch (Throwable $cleanupError) {
        // Token issuance must not depend on optional housekeeping privileges.
        error_log('Expired session cleanup skipped: ' . $cleanupError->getMessage());
    }
    $token = bin2hex(random_bytes(32));
    $insert = $dbh->prepare("INSERT INTO app_sessions
        (user_id,token_hash,password_hash_snapshot,created_at,expires_at)
        VALUES(:uid,:token,:password,UTC_TIMESTAMP(),DATE_ADD(UTC_TIMESTAMP(),INTERVAL 30 DAY))");
    $insert->execute([
        'uid' => (int)$user->id,
        'token' => hash('sha256', $token),
        'password' => (string)$user->password
    ]);
    return $token;
}

/** Revoke every active session for an account. */
function app_revoke_user_sessions(PDO $dbh, int $userId): void {
    $stmt = $dbh->prepare("UPDATE app_sessions SET revoked_at=UTC_TIMESTAMP()
        WHERE user_id=:uid AND revoked_at IS NULL");
    $stmt->execute(['uid' => $userId]);
}

/** Whether this request carries a syntactically valid bearer token. */
function app_request_has_access_token(): bool {
    $token = trim((string)($_POST['access_token'] ?? ''));
    if ($token === '') {
        $authorization = (string)($_SERVER['HTTP_AUTHORIZATION'] ?? '');
        if (preg_match('/^Bearer\\s+([a-f0-9]{64})$/i', $authorization, $match)) {
            $token = strtolower($match[1]);
        }
    }
    return (bool)preg_match('/^[a-f0-9]{64}$/i', $token);
}

/**
 * Authenticate with access_token when supplied, otherwise use the legacy email/password.
 * Password snapshot matching automatically invalidates sessions after password changes.
 */
function app_auth_user(PDO $dbh, string $email, string $password, bool $activeOnly = false, bool $forUpdate = false): ?object {
    $token = trim((string)($_POST['access_token'] ?? ''));
    if ($token === '') {
        $authorization = (string)($_SERVER['HTTP_AUTHORIZATION'] ?? '');
        if (preg_match('/^Bearer\\s+([a-f0-9]{64})$/i', $authorization, $match)) {
            $token = strtolower($match[1]);
        }
    }

    if ($token !== '') {
        if (!preg_match('/^[a-f0-9]{64}$/i', $token)) return null;
        $sql = "SELECT u.id,u.name,u.email,u.password,u.mocions,u.deviceinfo,u.status,u.level
            FROM app_sessions s INNER JOIN users u ON u.id=s.user_id
            WHERE s.token_hash=:token AND s.revoked_at IS NULL
              AND s.expires_at>UTC_TIMESTAMP()
              AND BINARY s.password_hash_snapshot = BINARY u.password
            LIMIT 1";
        if ($forUpdate) $sql .= " FOR UPDATE";
        $stmt = $dbh->prepare($sql);
        $stmt->execute(['token' => hash('sha256', strtolower($token))]);
        $user = $stmt->fetch(PDO::FETCH_OBJ);
        if (!$user || ($activeOnly && (int)$user->status !== 1)) return null;
        $touch = $dbh->prepare("UPDATE app_sessions SET last_used_at=UTC_TIMESTAMP()
            WHERE token_hash=:token AND revoked_at IS NULL");
        $touch->execute(['token' => hash('sha256', strtolower($token))]);
        return $user;
    }

    // Legacy password flow is retained until every API caller has migrated.
    $sql = 'SELECT id,name,email,password,mocions,deviceinfo,status,level FROM users WHERE email=:email LIMIT 1';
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
