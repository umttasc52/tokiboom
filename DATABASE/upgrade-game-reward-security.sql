-- Apply manually in phpMyAdmin after a verified live database backup.
-- No foreign key is used because legacy users.id definitions can vary by install.
CREATE TABLE IF NOT EXISTS game_reward_attempts (
 id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
 user_id BIGINT UNSIGNED NOT NULL,
 level SMALLINT UNSIGNED NOT NULL,
 token_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 reward_points INT UNSIGNED NOT NULL,
 status ENUM('started','expired','claimed','cancelled') NOT NULL DEFAULT 'started',
 started_at DATETIME NOT NULL,
 expires_at DATETIME NOT NULL,
 claimed_at DATETIME NULL,
 PRIMARY KEY (id),
 UNIQUE KEY uq_game_reward_user_level (user_id, level),
 UNIQUE KEY uq_game_reward_token_hash (token_hash),
 KEY idx_game_reward_expiry (status, expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS game_reward_ledger (
 id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
 user_id BIGINT UNSIGNED NOT NULL,
 attempt_id BIGINT UNSIGNED NOT NULL,
 level SMALLINT UNSIGNED NOT NULL,
 points INT UNSIGNED NOT NULL,
 balance_before BIGINT UNSIGNED NOT NULL,
 balance_after BIGINT UNSIGNED NOT NULL,
 created_at DATETIME NOT NULL,
 PRIMARY KEY (id),
 UNIQUE KEY uq_game_reward_ledger_attempt (attempt_id),
 KEY idx_game_reward_ledger_user_created (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
