<?php
declare(strict_types=1);

const APP_DAILY_FREE_LIVES = 5;
const APP_DAILY_AD_LIVES = 5;

/** Create today's Turkey-local date bucket using the database clock (UTC+3). */
function app_game_lives_ensure_daily(PDO $dbh, int $userId): void {
    $stmt = $dbh->prepare(
        'INSERT INTO game_daily_lives(user_id,day_date,free_lives_used,ad_lives_granted,ad_lives_used,created_at,updated_at)
         VALUES(:uid,DATE(DATE_ADD(UTC_TIMESTAMP(),INTERVAL 3 HOUR)),0,0,0,UTC_TIMESTAMP(),UTC_TIMESTAMP())
         ON DUPLICATE KEY UPDATE user_id=VALUES(user_id)'
    );
    $stmt->execute(['uid' => $userId]);
}

/** Derive all client-facing counters from the locked server-side daily row. */
function app_game_lives_snapshot(array $row, int $pendingAds = 0): array {
    $freeUsed = max(0, min(APP_DAILY_FREE_LIVES, (int)($row['free_lives_used'] ?? 0)));
    $adGranted = max(0, min(APP_DAILY_AD_LIVES, (int)($row['ad_lives_granted'] ?? 0)));
    $adUsed = max(0, min($adGranted, (int)($row['ad_lives_used'] ?? 0)));
    $pendingAds = max(0, $pendingAds);
    $adminRemaining = max(0, (int)($row['admin_lives_remaining'] ?? 0));
    $freeRemaining = APP_DAILY_FREE_LIVES - $freeUsed;
    $adAvailable = $adGranted - $adUsed;
    $adSlotsRemaining = max(0, APP_DAILY_AD_LIVES - $adGranted - $pendingAds);

    return [
        'free_remaining' => $freeRemaining,
        'ad_lives_available' => $adAvailable,
        'admin_lives_remaining' => $adminRemaining,
        'lives_available' => $freeRemaining + $adAvailable + $adminRemaining,
        'ad_slots_remaining' => $adSlotsRemaining,
        'can_watch_ad' => $freeRemaining === 0 && $adAvailable === 0 && $adSlotsRemaining > 0
    ];
}
