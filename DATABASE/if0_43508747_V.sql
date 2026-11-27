-- phpMyAdmin SQL Dump
-- version 4.9.0.1
-- https://www.phpmyadmin.net/
--
-- Anamakine: sql309.byetcluster.com
-- Üretim Zamanı: 27 Kas 2026, 18:45:19
-- Sunucu sürümü: 11.4.14-MariaDB
-- PHP Sürümü: 7.2.22

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
SET AUTOCOMMIT = 0;
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Veritabanı: `if0_43508747_V`
--

-- --------------------------------------------------------

--
-- Tablo için tablo yapısı `admin`
--

CREATE TABLE `admin` (
  `id` int(11) NOT NULL,
  `username` varchar(50) NOT NULL,
  `email` varchar(50) NOT NULL,
  `password` varchar(255) NOT NULL,
  `app_url` varchar(200) DEFAULT NULL,
  `purchaseCode` varchar(200) DEFAULT NULL,
  `api_key` varchar(300) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Tablo döküm verisi `admin`
--

INSERT INTO `admin` (`id`, `username`, `email`, `password`, `app_url`, `purchaseCode`, `api_key`) VALUES
(1, 'admin', 'umttasc@gmail.com', '$2y$12$v9kYEeawxos189Yw.6irwOY5e3K0SkscLdzPCqlV3xsUtAWVhhjPC', 'https://play.google.com/store/apps/details?id=', '', '');

-- --------------------------------------------------------

--
-- Tablo için tablo yapısı `deleteduser`
--

CREATE TABLE `deleteduser` (
  `id` int(11) NOT NULL,
  `email` varchar(50) NOT NULL,
  `deltime` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Tablo için tablo yapısı `feedback`
--

CREATE TABLE `feedback` (
  `id` int(11) NOT NULL,
  `sender` varchar(50) NOT NULL,
  `reciver` varchar(50) NOT NULL,
  `title` varchar(100) NOT NULL,
  `feedbackdata` varchar(500) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Tablo için tablo yapısı `frontend`
--

CREATE TABLE `frontend` (
  `id` int(10) NOT NULL,
  `name` varchar(50) NOT NULL,
  `email` varchar(100) NOT NULL,
  `playStore` varchar(100) NOT NULL,
  `youtubeLink` varchar(100) NOT NULL,
  `about` varchar(100) NOT NULL,
  `facebook` varchar(100) NOT NULL,
  `instagram` varchar(100) NOT NULL,
  `twitter` varchar(100) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Tablo döküm verisi `frontend`
--

INSERT INTO `frontend` (`id`, `name`, `email`, `playStore`, `youtubeLink`, `about`, `facebook`, `instagram`, `twitter`) VALUES
(1, 'VOPNIRA', 'example@domain.com', 'https://play.google.com/store/apps/details?id=', 'https://youtube.com', 'VOPNIRA Game is for making you earn money from your mobile phone from Playing this Amazing Gam', 'https://facebook.com', 'https://instagram.com', 'https://twitter.com');

-- --------------------------------------------------------

--
-- Tablo için tablo yapısı `game_reward_attempts`
--

CREATE TABLE `game_reward_attempts` (
  `id` bigint(20) UNSIGNED NOT NULL,
  `user_id` int(11) NOT NULL,
  `level` int(10) UNSIGNED NOT NULL,
  `token_hash` char(64) NOT NULL,
  `reward_points` int(10) UNSIGNED NOT NULL,
  `status` enum('started','claimed','expired') NOT NULL DEFAULT 'started',
  `started_at` datetime NOT NULL,
  `expires_at` datetime NOT NULL,
  `claimed_at` datetime DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Tablo için tablo yapısı `game_reward_ledger`
--

CREATE TABLE `game_reward_ledger` (
  `id` bigint(20) UNSIGNED NOT NULL,
  `user_id` int(11) NOT NULL,
  `attempt_id` bigint(20) UNSIGNED NOT NULL,
  `level` int(10) UNSIGNED NOT NULL,
  `points` int(10) UNSIGNED NOT NULL,
  `balance_before` bigint(20) UNSIGNED NOT NULL,
  `balance_after` bigint(20) UNSIGNED NOT NULL,
  `created_at` datetime NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Tablo için tablo yapısı `notification`
--

CREATE TABLE `notification` (
  `id` int(11) NOT NULL,
  `notiuser` varchar(50) NOT NULL,
  `notireciver` varchar(50) NOT NULL,
  `notitype` varchar(50) NOT NULL,
  `time` timestamp NOT NULL DEFAULT current_timestamp()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Tablo için tablo yapısı `payments`
--

CREATE TABLE `payments` (
  `id` int(11) NOT NULL,
  `sender` varchar(50) NOT NULL,
  `method` varchar(200) NOT NULL,
  `mocions` varchar(50) NOT NULL,
  `confirm` varchar(10) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Tablo için tablo yapısı `settings`
--

CREATE TABLE `settings` (
  `id` int(11) NOT NULL,
  `withName` varchar(150) NOT NULL,
  `withMethod` varchar(200) NOT NULL,
  `withNote` varchar(500) NOT NULL,
  `pointsConv` varchar(300) DEFAULT NULL,
  `withMin` varchar(100) DEFAULT NULL,
  `appVersion` varchar(50) DEFAULT NULL,
  `giftPoints` varchar(10) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Tablo döküm verisi `settings`
--

INSERT INTO `settings` (`id`, `withName`, `withMethod`, `withNote`, `pointsConv`, `withMin`, `appVersion`, `giftPoints`) VALUES
(1, 'PayPal', 'PayPal', '* You need to have account in PayPal to use it.', '10000 points = $1.00', '10000', '1.0.0', '15');

-- --------------------------------------------------------

--
-- Tablo için tablo yapısı `users`
--

CREATE TABLE `users` (
  `id` int(11) NOT NULL,
  `name` varchar(50) NOT NULL,
  `email` varchar(50) NOT NULL,
  `password` varchar(255) NOT NULL,
  `mocions` varchar(50) NOT NULL,
  `deviceinfo` varchar(120) NOT NULL,
  `status` int(10) NOT NULL,
  `level` varchar(100) DEFAULT NULL,
  `achiev_1` varchar(1) DEFAULT NULL,
  `achiev_2` varchar(1) DEFAULT NULL,
  `achiev_3` varchar(1) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Dökümü yapılmış tablolar için indeksler
--

--
-- Tablo için indeksler `admin`
--
ALTER TABLE `admin`
  ADD PRIMARY KEY (`id`);

--
-- Tablo için indeksler `deleteduser`
--
ALTER TABLE `deleteduser`
  ADD PRIMARY KEY (`id`);

--
-- Tablo için indeksler `feedback`
--
ALTER TABLE `feedback`
  ADD PRIMARY KEY (`id`),
  ADD KEY `idx_feedback_reciver` (`reciver`);

--
-- Tablo için indeksler `frontend`
--
ALTER TABLE `frontend`
  ADD PRIMARY KEY (`id`);

--
-- Tablo için indeksler `game_reward_attempts`
--
ALTER TABLE `game_reward_attempts`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uq_game_reward_user_level` (`user_id`,`level`),
  ADD UNIQUE KEY `uq_game_reward_token_hash` (`token_hash`),
  ADD KEY `idx_game_reward_status_expiry` (`status`,`expires_at`),
  ADD KEY `idx_game_reward_user_status` (`user_id`,`status`);

--
-- Tablo için indeksler `game_reward_ledger`
--
ALTER TABLE `game_reward_ledger`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uq_game_reward_ledger_attempt` (`attempt_id`),
  ADD KEY `idx_game_reward_ledger_user_time` (`user_id`,`created_at`);

--
-- Tablo için indeksler `notification`
--
ALTER TABLE `notification`
  ADD PRIMARY KEY (`id`),
  ADD KEY `idx_notification_receiver_time` (`notireciver`,`time`);

--
-- Tablo için indeksler `payments`
--
ALTER TABLE `payments`
  ADD PRIMARY KEY (`id`) USING BTREE,
  ADD KEY `idx_payments_sender_confirm` (`sender`,`confirm`);

--
-- Tablo için indeksler `settings`
--
ALTER TABLE `settings`
  ADD PRIMARY KEY (`id`);

--
-- Tablo için indeksler `users`
--
ALTER TABLE `users`
  ADD PRIMARY KEY (`id`),
  ADD KEY `idx_users_email` (`email`);

--
-- Dökümü yapılmış tablolar için AUTO_INCREMENT değeri
--

--
-- Tablo için AUTO_INCREMENT değeri `admin`
--
ALTER TABLE `admin`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=3;

--
-- Tablo için AUTO_INCREMENT değeri `deleteduser`
--
ALTER TABLE `deleteduser`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT;

--
-- Tablo için AUTO_INCREMENT değeri `feedback`
--
ALTER TABLE `feedback`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT;

--
-- Tablo için AUTO_INCREMENT değeri `frontend`
--
ALTER TABLE `frontend`
  MODIFY `id` int(10) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=2;

--
-- Tablo için AUTO_INCREMENT değeri `game_reward_attempts`
--
ALTER TABLE `game_reward_attempts`
  MODIFY `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT;

--
-- Tablo için AUTO_INCREMENT değeri `game_reward_ledger`
--
ALTER TABLE `game_reward_ledger`
  MODIFY `id` bigint(20) UNSIGNED NOT NULL AUTO_INCREMENT;

--
-- Tablo için AUTO_INCREMENT değeri `notification`
--
ALTER TABLE `notification`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT;

--
-- Tablo için AUTO_INCREMENT değeri `payments`
--
ALTER TABLE `payments`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT;

--
-- Tablo için AUTO_INCREMENT değeri `settings`
--
ALTER TABLE `settings`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=2;

--
-- Tablo için AUTO_INCREMENT değeri `users`
--
ALTER TABLE `users`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
