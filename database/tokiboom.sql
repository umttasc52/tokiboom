-- TokıBoom canonical database schema (structure only).
-- Based on the production schema export supplied on 2026-12-03.
-- No production rows, credentials, password hashes, session tokens, or personal data are included.
-- Compatible with MariaDB 10.11.

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
SET time_zone = "+00:00";
SET NAMES utf8mb4;

CREATE TABLE `account_ledger` (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` int(11) DEFAULT NULL,
  `event_type` enum('game_reward','withdrawal_request','withdrawal_paid','withdrawal_rejected','admin_adjustment','account_deletion') NOT NULL,
  `direction` enum('credit','debit','info') NOT NULL,
  `amount` bigint(20) UNSIGNED NOT NULL DEFAULT 0,
  `balance_before` bigint(20) UNSIGNED DEFAULT NULL,
  `balance_after` bigint(20) UNSIGNED DEFAULT NULL,
  `reference_type` varchar(32) DEFAULT NULL,
  `reference_id` bigint(20) UNSIGNED DEFAULT NULL,
  `idempotency_key` varchar(100) NOT NULL,
  `actor` varchar(100) DEFAULT NULL,
  `reason` varchar(500) DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_account_ledger_idempotency` (`idempotency_key`),
  KEY `idx_account_ledger_user_time` (`user_id`,`created_at`),
  KEY `idx_account_ledger_reference` (`reference_type`,`reference_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `admin` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL,
  `email` varchar(254) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL,
  `password` varchar(255) NOT NULL,
  `app_url` varchar(200) DEFAULT NULL,
  `purchaseCode` varchar(200) DEFAULT NULL,
  `api_key` varchar(300) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_admin_username` (`username`),
  UNIQUE KEY `uq_admin_email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `admin_audit_log` (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT,
  `admin_username` varchar(50) NOT NULL,
  `action` varchar(80) NOT NULL,
  `entity_type` varchar(40) NOT NULL,
  `entity_id` bigint(20) UNSIGNED DEFAULT NULL,
  `details` text DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`id`),
  KEY `idx_admin_audit_time` (`created_at`),
  KEY `idx_admin_audit_entity` (`entity_type`,`entity_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `app_sessions` (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` bigint(20) UNSIGNED NOT NULL,
  `token_hash` char(64) NOT NULL,
  `password_hash_snapshot` varchar(255) NOT NULL,
  `created_at` datetime NOT NULL,
  `expires_at` datetime NOT NULL,
  `last_used_at` datetime DEFAULT NULL,
  `revoked_at` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_app_sessions_token_hash` (`token_hash`),
  KEY `idx_app_sessions_user_expiry` (`user_id`,`expires_at`),
  KEY `idx_app_sessions_expiry` (`expires_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE `google_auth_token_uses` (
  `token_hash` char(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  `used_at` datetime NOT NULL,
  PRIMARY KEY (`token_hash`),
  KEY `idx_google_auth_token_used_at` (`used_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `deleteduser` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `email` varchar(254) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL,
  `deltime` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `frontend` (
  `id` int(10) NOT NULL AUTO_INCREMENT,
  `name` varchar(80) NOT NULL,
  `email` varchar(254) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL,
  `playStore` varchar(2048) NOT NULL,
  `youtubeLink` varchar(100) NOT NULL,
  `about` varchar(500) NOT NULL,
  `facebook` varchar(100) NOT NULL,
  `instagram` varchar(100) NOT NULL,
  `twitter` varchar(100) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `game_reward_attempts` (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` int(11) NOT NULL,
  `level` int(10) UNSIGNED NOT NULL,
  `token_hash` char(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  `reward_points` int(10) UNSIGNED NOT NULL,
  `status` enum('started','claimed','expired','cancelled') NOT NULL DEFAULT 'started',
  `started_at` datetime NOT NULL,
  `expires_at` datetime NOT NULL,
  `claimed_at` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_game_reward_user_level` (`user_id`,`level`),
  UNIQUE KEY `uq_game_reward_token_hash` (`token_hash`),
  KEY `idx_game_reward_status_expiry` (`status`,`expires_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `game_reward_ledger` (
  `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` int(11) NOT NULL,
  `attempt_id` bigint(20) UNSIGNED NOT NULL,
  `level` int(10) UNSIGNED NOT NULL,
  `points` int(10) UNSIGNED NOT NULL,
  `balance_before` bigint(20) UNSIGNED NOT NULL,
  `balance_after` bigint(20) UNSIGNED NOT NULL,
  `created_at` datetime NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_game_reward_ledger_attempt` (`attempt_id`),
  KEY `idx_game_reward_ledger_user_time` (`user_id`,`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `notification` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `notiuser` varchar(254) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL,
  `notireciver` varchar(50) NOT NULL,
  `notitype` varchar(50) NOT NULL,
  `time` timestamp NOT NULL DEFAULT current_timestamp(),
  PRIMARY KEY (`id`),
  KEY `idx_notification_receiver_time` (`notireciver`,`time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `payments` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `user_id` int(11) DEFAULT NULL,
  `sender` varchar(254) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL,
  `method` varchar(200) NOT NULL,
  `mocions` bigint(20) UNSIGNED NOT NULL,
  `confirm` tinyint(3) UNSIGNED NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_payments_user_status` (`user_id`,`confirm`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `privacy_policy_content` (
  `id` int(11) NOT NULL,
  `content` longtext NOT NULL,
  `updated_at` timestamp NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE `settings` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `withName` varchar(150) NOT NULL,
  `withMethod` varchar(200) NOT NULL,
  `withNote` varchar(500) NOT NULL,
  `pointsConv` varchar(300) DEFAULT NULL,
  `withMin` bigint(20) UNSIGNED DEFAULT NULL,
  `appVersion` varchar(50) DEFAULT NULL,
  `supportEmail` varchar(254) NOT NULL DEFAULT 'support@mobilprof.store',
  `websiteUrl` varchar(2048) NOT NULL DEFAULT 'https://sevapp.store/tok%C4%B1boom',
  `playStoreUrl` varchar(2048) NOT NULL DEFAULT 'https://play.google.com/store/apps/details?id=com.app.tokiboom',
  `admobBannerId` varchar(80) NOT NULL DEFAULT 'ca-app-pub-2680848791349501/6488268059',
  `admobInterstitialId` varchar(80) NOT NULL DEFAULT 'ca-app-pub-2680848791349501/2325982561',
  `admobRewardId` varchar(80) NOT NULL DEFAULT 'ca-app-pub-2680848791349501/3254378863',
  `interstitialEvery` smallint(5) UNSIGNED NOT NULL DEFAULT 3,
  `interstitialCooldown` smallint(5) UNSIGNED NOT NULL DEFAULT 120,
  `giftPoints` int(10) UNSIGNED NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `users` (
  `id` int(11) NOT NULL AUTO_INCREMENT,
  `name` varchar(50) NOT NULL,
  `email` varchar(254) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL,
  `password` varchar(255) NOT NULL,
  `mocions` bigint(20) UNSIGNED NOT NULL DEFAULT 0,
  `deviceinfo` varchar(120) NOT NULL,
  `status` tinyint(3) UNSIGNED NOT NULL DEFAULT 1,
  `level` int(10) UNSIGNED NOT NULL DEFAULT 1,
  `achiev_1` varchar(1) DEFAULT NULL,
  `achiev_2` varchar(1) DEFAULT NULL,
  `achiev_3` varchar(1) DEFAULT NULL,
  `google_sub` varchar(255) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL,
  `email_verified` tinyint(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_users_email` (`email`),
  UNIQUE KEY `uq_users_google_sub` (`google_sub`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `game_daily_lives` (
  `user_id` int(11) NOT NULL,
  `day_date` date NOT NULL,
  `free_lives_used` tinyint(3) UNSIGNED NOT NULL DEFAULT 0,
  `ad_lives_granted` tinyint(3) UNSIGNED NOT NULL DEFAULT 0,
  `ad_lives_used` tinyint(3) UNSIGNED NOT NULL DEFAULT 0,
  `admin_lives_remaining` tinyint(3) UNSIGNED NOT NULL DEFAULT 0,
  `created_at` datetime NOT NULL,
  `updated_at` datetime NOT NULL,
  PRIMARY KEY (`user_id`,`day_date`),
  KEY `idx_game_daily_lives_day` (`day_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `game_life_ad_attempts` (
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
  UNIQUE KEY `uq_game_life_ad_transaction` (`transaction_id`),
  KEY `idx_game_life_ad_user_day_status` (`user_id`,`day_date`,`status`,`expires_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE `game_daily_lives`
  ADD CONSTRAINT `fk_game_daily_lives_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE;

ALTER TABLE `game_life_ad_attempts`
  ADD CONSTRAINT `fk_game_life_ad_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE;

