<?php
require_once __DIR__ . '/../tokıboom/includes/game-lives.php';

function game_lives_assert(bool $condition, string $message): void {
    if (!$condition) {
        fwrite(STDERR, "FAIL: " . $message . PHP_EOL);
        exit(1);
    }
}

$initial = app_game_lives_snapshot([
    'free_lives_used' => 0,
    'ad_lives_granted' => 0,
    'ad_lives_used' => 0,
    'admin_lives_remaining' => 0
]);
game_lives_assert($initial['lives_available'] === 5, 'new day starts with five free lives');
game_lives_assert($initial['free_remaining'] === 5, 'all five free lives are available');
game_lives_assert($initial['ad_slots_remaining'] === 5, 'five rewarded lives may be claimed');
game_lives_assert($initial['admin_lives_remaining'] === 0, 'admin adjustment starts at zero');

$spentFree = app_game_lives_snapshot([
    'free_lives_used' => 5,
    'ad_lives_granted' => 0,
    'ad_lives_used' => 0
]);
game_lives_assert($spentFree['lives_available'] === 0, 'five used free lives leave no game attempts');
game_lives_assert($spentFree['can_watch_ad'] === true, 'rewarded ad becomes available after free lives run out');

$oneAd = app_game_lives_snapshot([
    'free_lives_used' => 5,
    'ad_lives_granted' => 1,
    'ad_lives_used' => 0
], 1);
game_lives_assert($oneAd['lives_available'] === 1, 'a verified ad grants one usable life');
game_lives_assert($oneAd['ad_slots_remaining'] === 3, 'pending ads reserve slots against concurrent over-claiming');
game_lives_assert($oneAd['can_watch_ad'] === false, 'another ad is not offered while a granted life remains');

$allAdsUsed = app_game_lives_snapshot([
    'free_lives_used' => 5,
    'ad_lives_granted' => 5,
    'ad_lives_used' => 5
]);
game_lives_assert($allAdsUsed['lives_available'] === 0, 'all ten daily attempts can be consumed');
game_lives_assert($allAdsUsed['ad_slots_remaining'] === 0, 'daily rewarded life cap is five');
game_lives_assert($allAdsUsed['can_watch_ad'] === false, 'no sixth rewarded life is allowed');

echo "Daily lives policy tests passed." . PHP_EOL;
