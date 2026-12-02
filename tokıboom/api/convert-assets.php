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
if (!is_string($keyHash)
    || !preg_match('/^[a-f0-9]{64}$/', $keyHash)
    || !is_string($providedKey)
    || strlen($providedKey) !== 64
    || !hash_equals($keyHash, hash('sha256', $providedKey))) {
    app_api_error('unauthorized', 403);
    exit;
}

if (!extension_loaded('gd')
    || !function_exists('imagecreatefrompng')
    || !function_exists('imagewebp')
    || !function_exists('imagecreatefromwebp')) {
    app_api_error('webp_not_supported', 501);
    exit;
}

$sourceDirectory = __DIR__ . '/../assets/orijinal';
$assetDirectory = __DIR__ . '/../assets/images';
$converted = [];
$copied = [];
$skipped = [];
$failed = [];
$removed = [];
$maxBytes = 20 * 1024 * 1024;

try {
    if (!is_dir($sourceDirectory) || !is_dir($assetDirectory)
        || !is_readable($sourceDirectory) || !is_writable($assetDirectory)) {
        throw new RuntimeException('Asset directories are unavailable.');
    }

    $pngSources = glob($sourceDirectory . DIRECTORY_SEPARATOR . '*.png');
    $webpSources = glob($sourceDirectory . DIRECTORY_SEPARATOR . '*.webp');
    if (!is_array($pngSources) || !is_array($webpSources)) {
        throw new RuntimeException('Could not scan original asset directory.');
    }
    sort($pngSources, SORT_STRING);
    sort($webpSources, SORT_STRING);

    foreach ($pngSources as $sourcePath) {
        $sourceName = basename($sourcePath);
        if ($sourceName === 'ic_launcher-playstore.png') {
            $skipped[] = $sourceName;
            continue;
        }
        if (!preg_match('/^[a-z0-9_-]+\.png$/', $sourceName) || !is_file($sourcePath)) {
            $failed[] = $sourceName;
            continue;
        }

        $fileSize = filesize($sourcePath);
        $imageInfo = @getimagesize($sourcePath);
        if ($fileSize === false || $fileSize > $maxBytes
            || !is_array($imageInfo) || ($imageInfo[2] ?? null) !== IMAGETYPE_PNG
            || ($imageInfo[0] ?? 0) < 1 || ($imageInfo[1] ?? 0) < 1
            || $imageInfo[0] > 8192 || $imageInfo[1] > 8192) {
            $failed[] = $sourceName;
            continue;
        }

        $fileName = substr($sourceName, 0, -4) . '.webp';
        $targetPath = $assetDirectory . DIRECTORY_SEPARATOR . $fileName;
        clearstatcache(true, $sourcePath);
        clearstatcache(true, $targetPath);
        $targetInfo = is_file($targetPath) ? @getimagesize($targetPath) : false;
        if (is_file($targetPath) && filemtime($targetPath) >= filemtime($sourcePath)
            && is_array($targetInfo) && ($targetInfo[2] ?? null) === IMAGETYPE_WEBP
            && filesize($targetPath) >= 12) {
            $skipped[] = $fileName;
            continue;
        }

        $image = @imagecreatefrompng($sourcePath);
        if ($image === false) {
            $failed[] = $sourceName;
            continue;
        }
        imagealphablending($image, false);
        imagesavealpha($image, true);

        $temporaryPath = $targetPath . '.tmp-' . bin2hex(random_bytes(8));
        $written = @imagewebp($image, $temporaryPath, 90);
        imagedestroy($image);
        if (!$written || !is_file($temporaryPath)) {
            @unlink($temporaryPath);
            $failed[] = $sourceName;
            continue;
        }

        $outputInfo = @getimagesize($temporaryPath);
        $outputHash = @hash_file('sha256', $temporaryPath);
        if (!is_array($outputInfo) || ($outputInfo[2] ?? null) !== IMAGETYPE_WEBP
            || ($outputInfo[0] ?? 0) !== $imageInfo[0]
            || ($outputInfo[1] ?? 0) !== $imageInfo[1]
            || !is_string($outputHash) || filesize($temporaryPath) < 12) {
            @unlink($temporaryPath);
            $failed[] = $sourceName;
            continue;
        }

        if (!@rename($temporaryPath, $targetPath)) {
            @unlink($temporaryPath);
            $failed[] = $sourceName;
            continue;
        }
        @touch($targetPath, filemtime($sourcePath));
        $converted[] = [
            'file' => $fileName,
            'size' => (int) filesize($targetPath),
            'sha256' => $outputHash,
            'width' => (int) $imageInfo[0],
            'height' => (int) $imageInfo[1]
        ];
    }

    foreach ($webpSources as $sourcePath) {
        $sourceName = basename($sourcePath);
        if (!preg_match('/^[a-z0-9_-]+\.webp$/', $sourceName) || !is_file($sourcePath)) {
            $failed[] = $sourceName;
            continue;
        }

        $fileSize = filesize($sourcePath);
        $imageInfo = @getimagesize($sourcePath);
        if ($fileSize === false || $fileSize < 12 || $fileSize > $maxBytes
            || !is_array($imageInfo) || ($imageInfo[2] ?? null) !== IMAGETYPE_WEBP
            || ($imageInfo[0] ?? 0) < 1 || ($imageInfo[1] ?? 0) < 1
            || $imageInfo[0] > 8192 || $imageInfo[1] > 8192) {
            $failed[] = $sourceName;
            continue;
        }

        $targetPath = $assetDirectory . DIRECTORY_SEPARATOR . $sourceName;
        clearstatcache(true, $sourcePath);
        clearstatcache(true, $targetPath);
        $targetInfo = is_file($targetPath) ? @getimagesize($targetPath) : false;
        if (is_file($targetPath) && filemtime($targetPath) >= filemtime($sourcePath)
            && is_array($targetInfo) && ($targetInfo[2] ?? null) === IMAGETYPE_WEBP
            && filesize($targetPath) === $fileSize) {
            $skipped[] = $sourceName;
            continue;
        }

        $temporaryPath = $targetPath . '.tmp-' . bin2hex(random_bytes(8));
        if (!@copy($sourcePath, $temporaryPath)) {
            @unlink($temporaryPath);
            $failed[] = $sourceName;
            continue;
        }

        $outputInfo = @getimagesize($temporaryPath);
        $outputHash = @hash_file('sha256', $temporaryPath);
        if (!is_array($outputInfo) || ($outputInfo[2] ?? null) !== IMAGETYPE_WEBP
            || ($outputInfo[0] ?? 0) !== $imageInfo[0]
            || ($outputInfo[1] ?? 0) !== $imageInfo[1]
            || !is_string($outputHash) || filesize($temporaryPath) !== $fileSize) {
            @unlink($temporaryPath);
            $failed[] = $sourceName;
            continue;
        }

        if (!@rename($temporaryPath, $targetPath)) {
            @unlink($temporaryPath);
            $failed[] = $sourceName;
            continue;
        }
        @touch($targetPath, filemtime($sourcePath));
        $copied[] = [
            'file' => $sourceName,
            'size' => (int) filesize($targetPath),
            'sha256' => $outputHash,
            'width' => (int) $imageInfo[0],
            'height' => (int) $imageInfo[1]
        ];
    }

    // Remove only the four retired files that were explicitly removed from the manifest.
    foreach (['health_bar_frame.webp', 'heart_empty.webp', 'heart_full.webp', 'shop.webp'] as $retiredName) {
        $retiredPath = $assetDirectory . DIRECTORY_SEPARATOR . $retiredName;
        if ((is_file($retiredPath) || is_link($retiredPath)) && !@unlink($retiredPath)) {
            $failed[] = $retiredName . ' (retired asset cleanup)';
            continue;
        }
        if (!is_file($retiredPath) && !is_link($retiredPath)) {
            $removed[] = $retiredName;
        }
    }

    if ($failed) {
        throw new RuntimeException('Asset processing failed: ' . implode(', ', $failed));
    }

    app_api_json([
        'status' => 'success',
        'method' => 'php-gd-imagewebp-webp-copy',
        'quality' => 90,
        'converted' => count($converted),
        'copied' => count($copied),
        'skipped' => count($skipped),
        'removed' => $removed,
        'assets' => array_merge($converted, $copied)
    ]);
} catch (Throwable $exception) {
    error_log('TokıBoom original asset processing failed: ' . $exception->getMessage());
    app_api_error('asset_conversion_failed', 500);
}
