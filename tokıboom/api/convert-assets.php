<?php
declare(strict_types=1);

require_once __DIR__ . '/../includes/api-response.php';

if (($_SERVER['REQUEST_METHOD'] ?? '') !== 'POST') {
    header('Allow: POST');
    app_api_error('method_not_allowed', 405);
    exit;
}

$keyFile = __DIR__ . '/../includes/asset-convert-key.php';
if (!is_file($keyFile) || !is_readable($keyFile)) {
    app_api_error('not_found', 404);
    exit;
}

$keyHash = require $keyFile;
$providedKey = $_SERVER['HTTP_X_ASSET_MIGRATION_KEY'] ?? '';
if (
    !is_string($keyHash)
    || !preg_match('/^[a-f0-9]{64}$/', $keyHash)
    || !is_string($providedKey)
    || strlen($providedKey) < 64
    || !hash_equals($keyHash, hash('sha256', $providedKey))
) {
    app_api_error('unauthorized', 403);
    exit;
}

if (
    !extension_loaded('gd')
    || !function_exists('imagecreatefrompng')
    || !function_exists('imagewebp')
    || !function_exists('imagecreatefromwebp')
) {
    app_api_error('webp_not_supported', 501);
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
    'star_silver.webp'
];

$sourceDirectory = __DIR__ . '/../includes/asset-conversion-source/images';
$assetDirectory = __DIR__ . '/../assets/images';
$workDirectory = __DIR__ . '/../includes/asset-convert-work-' . bin2hex(random_bytes(12));
$newDirectory = $workDirectory . '/new';
$backupDirectory = $workDirectory . '/backup';
$backedUp = [];
$installed = [];
$verifiedAssets = [];

try {
    if (!is_dir($sourceDirectory) || !is_dir($assetDirectory)) {
        throw new RuntimeException('Required conversion directories are missing.');
    }

    if (!mkdir($newDirectory, 0700, true) || !mkdir($backupDirectory, 0700, true)) {
        throw new RuntimeException('Could not create private conversion workspace.');
    }

    foreach ($assetNames as $fileName) {
        $sourceName = substr($fileName, 0, -5) . '.png';
        $sourcePath = $sourceDirectory . DIRECTORY_SEPARATOR . $sourceName;
        $outputPath = $newDirectory . DIRECTORY_SEPARATOR . $fileName;

        if (!is_file($sourcePath) || !is_readable($sourcePath)) {
            throw new RuntimeException('A required PNG source is missing: ' . $sourceName);
        }

        $image = @imagecreatefrompng($sourcePath);
        if ($image === false) {
            throw new RuntimeException('A PNG source could not be decoded: ' . $sourceName);
        }

        $width = imagesx($image);
        $height = imagesy($image);
        imagealphablending($image, false);
        imagesavealpha($image, true);
        $written = @imagewebp($image, $outputPath, 90);
        imagedestroy($image);

        if (!$written || !is_file($outputPath)) {
            throw new RuntimeException('GD could not encode WebP: ' . $fileName);
        }

        $imageInfo = @getimagesize($outputPath);
        if (
            !is_array($imageInfo)
            || ($imageInfo[2] ?? null) !== IMAGETYPE_WEBP
            || ($imageInfo[0] ?? 0) !== $width
            || ($imageInfo[1] ?? 0) !== $height
        ) {
            throw new RuntimeException('WebP verification failed: ' . $fileName);
        }

        $decoded = @imagecreatefromwebp($outputPath);
        if ($decoded === false) {
            throw new RuntimeException('Generated WebP could not be decoded: ' . $fileName);
        }
        imagedestroy($decoded);

        clearstatcache(true, $outputPath);
        $size = filesize($outputPath);
        $hash = hash_file('sha256', $outputPath);
        if ($size === false || $size < 12 || $hash === false) {
            throw new RuntimeException('Generated WebP could not be hashed: ' . $fileName);
        }

        $verifiedAssets[] = [
            'file' => $fileName,
            'size' => (int) $size,
            'sha256' => $hash,
            'width' => (int) $width,
            'height' => (int) $height
        ];
    }

    // Move current files aside only after every replacement has passed verification.
    foreach ($assetNames as $fileName) {
        $currentPath = $assetDirectory . DIRECTORY_SEPARATOR . $fileName;
        if (is_file($currentPath)) {
            $backupPath = $backupDirectory . DIRECTORY_SEPARATOR . $fileName;
            if (!@rename($currentPath, $backupPath)) {
                throw new RuntimeException('Could not stage the previous asset: ' . $fileName);
            }
            $backedUp[] = $fileName;
        }
    }

    foreach ($assetNames as $fileName) {
        $newPath = $newDirectory . DIRECTORY_SEPARATOR . $fileName;
        $targetPath = $assetDirectory . DIRECTORY_SEPARATOR . $fileName;
        if (!@rename($newPath, $targetPath)) {
            throw new RuntimeException('Could not install converted asset: ' . $fileName);
        }
        $installed[] = $fileName;
    }

    app_api_json([
        'status' => 'success',
        'method' => 'php-gd-imagewebp',
        'quality' => 90,
        'converted' => count($installed),
        'verified' => count($verifiedAssets),
        'assets' => $verifiedAssets
    ]);
} catch (Throwable $exception) {
    foreach ($installed as $fileName) {
        $targetPath = $assetDirectory . DIRECTORY_SEPARATOR . $fileName;
        if (is_file($targetPath)) {
            @unlink($targetPath);
        }
    }

    foreach ($backedUp as $fileName) {
        $backupPath = $backupDirectory . DIRECTORY_SEPARATOR . $fileName;
        $targetPath = $assetDirectory . DIRECTORY_SEPARATOR . $fileName;
        if (is_file($backupPath)) {
            @rename($backupPath, $targetPath);
        }
    }

    error_log('TokıBoom server-side WebP conversion failed: ' . $exception->getMessage());
    app_api_error('asset_conversion_failed', 500);
} finally {
    $removeDirectory = static function ($directory) use (&$removeDirectory): void {
        if (!is_dir($directory)) {
            return;
        }
        $entries = @scandir($directory);
        if (!is_array($entries)) {
            return;
        }
        foreach ($entries as $entry) {
            if ($entry === '.' || $entry === '..') {
                continue;
            }
            $path = $directory . DIRECTORY_SEPARATOR . $entry;
            if (is_dir($path) && !is_link($path)) {
                $removeDirectory($path);
            } else {
                @unlink($path);
            }
        }
        @rmdir($directory);
    };
    $removeDirectory($workDirectory);
}
