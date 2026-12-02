<?php
// This manifest publishes the WebP files managed directly in the hosting server's assets directory.
// File size and SHA-256 values are calculated at request time for client-side verification.
require_once __DIR__ . '/../includes/api-response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    header('Allow: GET');
    app_api_error('method_not_allowed', 405);
    exit;
}

$assetNames = [
    'back_button.webp',
    'bomb_blue.webp',
    'bomb_green.webp',
    'bomb_orange.webp',
    'bomb_purple.webp',
    'bomb_red.webp',
    'bomb_yellow.webp',
    'color_bomb.webp',
    'gem_amethyst.webp',
    'gem_citrine.webp',
    'gem_emerald.webp',
    'gem_ruby.webp',
    'gem_sapphire.webp',
    'gem_topaz.webp',
    'level_stars_frame.webp',
    'play_button.webp',
    'rocket_h_blue.webp',
    'rocket_h_green.webp',
    'rocket_h_orange.webp',
    'rocket_h_purple.webp',
    'rocket_h_red.webp',
    'rocket_h_yellow.webp',
    'rocket_v_blue.webp',
    'rocket_v_green.webp',
    'rocket_v_orange.webp',
    'rocket_v_purple.webp',
    'rocket_v_red.webp',
    'rocket_v_yellow.webp',
    'settings.webp',
    'star_gold.webp',
    'star_silver.webp',
    'health_bar_frame.webp',
    'heart_empty.webp',
    'heart_full.webp',
    'shop.webp',
    'tokiboom_logo.webp',
    'tokiboom_world_background.webp'
];

$assetDirectory = __DIR__ . '/../assets/images';
$assets = [];

try {
    foreach ($assetNames as $fileName) {
        $filePath = $assetDirectory . DIRECTORY_SEPARATOR . $fileName;
        if (!is_file($filePath) || !is_readable($filePath)) {
            throw new RuntimeException('A required game resource is unavailable.');
        }

        $fileSize = filesize($filePath);
        $fileHash = hash_file('sha256', $filePath);
        if ($fileSize === false || $fileHash === false || $fileSize < 12) {
            throw new RuntimeException('A required game resource could not be verified.');
        }

        $assets[] = [
            'file' => $fileName,
            'size' => (int) $fileSize,
            'sha256' => $fileHash
        ];
    }
} catch (Throwable $exception) {
    error_log('TokıBoom asset manifest failed: ' . $exception->getMessage());
    app_api_error('assets_unavailable', 503);
    exit;
}

$manifestJson = json_encode($assets, JSON_UNESCAPED_SLASHES | JSON_INVALID_UTF8_SUBSTITUTE);
if ($manifestJson === false) {
    app_api_error('assets_unavailable', 503);
    exit;
}

app_api_json([
    'status' => 'success',
    'version' => hash('sha256', $manifestJson),
    'assets' => $assets
]);
