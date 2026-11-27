-- VOPNIRA game reward security tables
-- Back up the live database before applying.
-- Apply before using api/gameRewardStart.php and api/gameRewardClaim.php.

CREATE TABLE IF NOT EXISTS game_reward_attempts (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id INT(11) NOT NULL,
  level INT UNSIGNED NOT NULL,
  token_hash CHAR(64) NOT NULL,
  reward_points INT UNSIGNED NOT NULL,
  status ENUM('started','claimed','expired') NOT NULL DEFAULT 'started',
  started_at DATETIME NOT NULL,
  expires_at DATETIME NOT NULL,
  claimed_at DATETIME DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_game_reward_user_level (user_id, level),
  UNIQUE KEY uq_game_reward_token_hash (token_hash),
  KEY idx_game_reward_status_expiry (status, expires_at),
  KEY idx_game_reward_user_status (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS game_reward_ledger (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id INT(11) NOT NULL,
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

-- No foreign keys: existing account deletion/retention policy is not yet standardized.
