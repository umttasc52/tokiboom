-- TokıBoom additive application schema
-- Safe to run on an existing installation: every statement is CREATE TABLE IF NOT EXISTS.
-- This migration does not update, delete, or rewrite users, payments, settings, or balances.
-- Back up the database before applying any schema change and compare existing table
-- definitions first. IF NOT EXISTS does not repair a pre-existing table with a different schema.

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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS privacy_policy_content (
    id INT NOT NULL PRIMARY KEY,
    content LONGTEXT NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS game_reward_attempts (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id BIGINT UNSIGNED NOT NULL,
    level INT UNSIGNED NOT NULL,
    token_hash CHAR(64) NOT NULL,
    reward_points INT UNSIGNED NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'started',
    started_at DATETIME NOT NULL,
    expires_at DATETIME NOT NULL,
    claimed_at DATETIME NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_game_reward_user_level (user_id, level),
    UNIQUE KEY uq_game_reward_token_hash (token_hash),
    KEY idx_game_reward_status_expiry (status, expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS game_reward_ledger (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id BIGINT UNSIGNED NOT NULL,
    attempt_id BIGINT UNSIGNED NOT NULL,
    level INT UNSIGNED NOT NULL,
    points INT UNSIGNED NOT NULL,
    balance_before BIGINT UNSIGNED NOT NULL,
    balance_after BIGINT UNSIGNED NOT NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_game_reward_ledger_attempt (attempt_id),
    KEY idx_game_reward_ledger_user_created (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS account_ledger (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id BIGINT UNSIGNED NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    direction VARCHAR(16) NOT NULL,
    amount BIGINT UNSIGNED NOT NULL DEFAULT 0,
    balance_before BIGINT UNSIGNED NULL,
    balance_after BIGINT UNSIGNED NULL,
    reference_type VARCHAR(64) NULL,
    reference_id BIGINT UNSIGNED NULL,
    idempotency_key VARCHAR(191) NOT NULL,
    actor VARCHAR(100) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_account_ledger_user_key (user_id, idempotency_key),
    KEY idx_account_ledger_user_created (user_id, created_at),
    KEY idx_account_ledger_reference (reference_type, reference_id),
    KEY idx_account_ledger_event (event_type, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS admin_audit_log (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    admin_username VARCHAR(100) NOT NULL,
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(64) NOT NULL,
    entity_id BIGINT UNSIGNED NULL,
    details TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_admin_audit_created (created_at),
    KEY idx_admin_audit_entity (entity_type, entity_id),
    KEY idx_admin_audit_admin (admin_username, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
