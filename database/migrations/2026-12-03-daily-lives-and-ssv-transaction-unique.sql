-- TokıBoom production-safe migration: daily lives and rewarded life attempts.
-- Target: MariaDB 10.11. Safe to run repeatedly; preserves all existing rows.
-- The canonical fresh-install definitions are kept in database/tokiboom.sql.

CREATE TABLE IF NOT EXISTS `game_daily_lives` (
  `user_id` int(11) NOT NULL,
  `day_date` date NOT NULL,
  `free_lives_used` tinyint(3) UNSIGNED NOT NULL DEFAULT 0,
  `ad_lives_granted` tinyint(3) UNSIGNED NOT NULL DEFAULT 0,
  `ad_lives_used` tinyint(3) UNSIGNED NOT NULL DEFAULT 0,
  `admin_lives_remaining` tinyint(3) UNSIGNED NOT NULL DEFAULT 0,
  `created_at` datetime NOT NULL,
  `updated_at` datetime NOT NULL,
  PRIMARY KEY (`user_id`,`day_date`),
  KEY `idx_game_daily_lives_day` (`day_date`),
  CONSTRAINT `fk_game_daily_lives_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `game_life_ad_attempts` (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` int(11) NOT NULL,
  `day_date` date NOT NULL,
  `token_hash` char(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  `status` enum('pending','claimed','expired') NOT NULL DEFAULT 'pending',
  `transaction_id` varchar(128) DEFAULT NULL,
  `created_at` datetime NOT NULL,
  `expires_at` datetime NOT NULL,
  `claimed_at` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_game_life_ad_token_hash` (`token_hash`),
  KEY `idx_game_life_ad_user_day_status` (`user_id`,`day_date`,`status`,`expires_at`),
  CONSTRAINT `fk_game_life_ad_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Add the transaction uniqueness constraint only when it is not already present.
SET @has_transaction_unique := (
  SELECT COUNT(*) FROM information_schema.statistics
  WHERE table_schema = DATABASE()
    AND table_name = 'game_life_ad_attempts'
    AND index_name = 'uq_game_life_ad_transaction'
);
SET @duplicate_transactions := (
  SELECT COUNT(*) FROM (
    SELECT transaction_id FROM game_life_ad_attempts
    WHERE transaction_id IS NOT NULL
    GROUP BY transaction_id HAVING COUNT(*) > 1
  ) AS duplicate_rows
);
SET @migration_sql := IF(
  @has_transaction_unique = 0 AND @duplicate_transactions = 0,
  'ALTER TABLE game_life_ad_attempts ADD UNIQUE KEY uq_game_life_ad_transaction (transaction_id)',
  'SELECT 1'
);
PREPARE migration_stmt FROM @migration_sql;
EXECUTE migration_stmt;
DEALLOCATE PREPARE migration_stmt;

-- If duplicate non-NULL transaction IDs exist, no rows are modified.
-- Resolve those duplicates manually, then rerun this migration.
