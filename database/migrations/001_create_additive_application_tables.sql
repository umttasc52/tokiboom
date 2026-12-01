-- TokıBoom application schema migration
-- Target: MariaDB 10.11+
-- Safe for repeated imports on the schema represented by the supplied production dump.
-- Back up the database before applying. This migration does not modify user balances,
-- users, payments, settings, reward history, or existing ledger/audit rows.
--
-- CREATE TABLE IF NOT EXISTS creates missing tables but does not alter existing ones.
-- The explicit ALTER at the end widens the audit details field without changing its data.

CREATE TABLE IF NOT EXISTS app_sessions (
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS privacy_policy_content (
    id INT NOT NULL,
    content LONGTEXT NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS game_reward_attempts (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id INT NOT NULL,
    level INT UNSIGNED NOT NULL,
    token_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    reward_points INT UNSIGNED NOT NULL,
    status ENUM('started', 'claimed', 'expired', 'cancelled') NOT NULL DEFAULT 'started',
    started_at DATETIME NOT NULL,
    expires_at DATETIME NOT NULL,
    claimed_at DATETIME NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_game_reward_user_level (user_id, level),
    UNIQUE KEY uq_game_reward_token_hash (token_hash),
    KEY idx_game_reward_status_expiry (status, expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS game_reward_ledger (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id INT NOT NULL,
    attempt_id BIGINT UNSIGNED NOT NULL,
    level INT UNSIGNED NOT NULL,
    points INT UNSIGNED NOT NULL,
    balance_before BIGINT UNSIGNED NOT NULL,
    balance_after BIGINT UNSIGNED NOT NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_game_reward_ledger_attempt (attempt_id),
    KEY idx_game_reward_ledger_user_time (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS account_ledger (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id INT NULL,
    event_type ENUM(
        'game_reward',
        'withdrawal_request',
        'withdrawal_paid',
        'withdrawal_rejected',
        'admin_adjustment',
        'account_deletion'
    ) NOT NULL,
    direction ENUM('credit', 'debit', 'info') NOT NULL,
    amount BIGINT UNSIGNED NOT NULL DEFAULT 0,
    balance_before BIGINT UNSIGNED NULL,
    balance_after BIGINT UNSIGNED NULL,
    reference_type VARCHAR(32) NULL,
    reference_id BIGINT UNSIGNED NULL,
    idempotency_key VARCHAR(100) NOT NULL,
    actor VARCHAR(100) NULL,
    reason VARCHAR(500) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_account_ledger_idempotency (idempotency_key),
    KEY idx_account_ledger_user_time (user_id, created_at),
    KEY idx_account_ledger_reference (reference_type, reference_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS admin_audit_log (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    admin_username VARCHAR(50) NOT NULL,
    action VARCHAR(80) NOT NULL,
    entity_type VARCHAR(40) NOT NULL,
    entity_id BIGINT UNSIGNED NULL,
    details TEXT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_admin_audit_time (created_at),
    KEY idx_admin_audit_entity (entity_type, entity_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Existing installations have VARCHAR(500); widen it so longer admin audit
-- explanations are not truncated. NULL remains allowed and existing rows are preserved.
ALTER TABLE admin_audit_log
    MODIFY COLUMN details TEXT NULL;
