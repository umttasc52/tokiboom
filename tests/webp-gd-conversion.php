<?php
declare(strict_types=1);

if (
    !extension_loaded('gd')
    || !function_exists('imagecreatefrompng')
    || !function_exists('imagewebp')
    || !function_exists('imagecreatefromwebp')
) {
    fwrite(STDERR, "GD WebP functions are not available.\n");
    exit(1);
}

$base = rtrim(sys_get_temp_dir(), DIRECTORY_SEPARATOR)
    . DIRECTORY_SEPARATOR . 'tokiboom-webp-test-' . bin2hex(random_bytes(8));
$pngPath = $base . '.png';
$webpPath = $base . '.webp';

try {
    $source = imagecreatetruecolor(24, 16);
    if ($source === false) {
        throw new RuntimeException('Could not allocate test image.');
    }

    imagealphablending($source, false);
    imagesavealpha($source, true);
    $transparent = imagecolorallocatealpha($source, 20, 40, 60, 127);
    $opaque = imagecolorallocatealpha($source, 220, 80, 30, 0);
    imagefill($source, 0, 0, $transparent);
    imagefilledrectangle($source, 4, 4, 19, 11, $opaque);

    if (!imagepng($source, $pngPath)) {
        throw new RuntimeException('Could not write PNG test fixture.');
    }
    imagedestroy($source);

    $decodedPng = imagecreatefrompng($pngPath);
    if ($decodedPng === false || !imagewebp($decodedPng, $webpPath, 90)) {
        throw new RuntimeException('GD could not convert PNG into WebP.');
    }
    imagedestroy($decodedPng);

    $info = getimagesize($webpPath);
    if (
        !is_array($info)
        || ($info[2] ?? null) !== IMAGETYPE_WEBP
        || ($info[0] ?? 0) !== 24
        || ($info[1] ?? 0) !== 16
    ) {
        throw new RuntimeException('Generated WebP did not pass format/dimension checks.');
    }

    $decodedWebp = imagecreatefromwebp($webpPath);
    if ($decodedWebp === false) {
        throw new RuntimeException('Generated WebP could not be decoded.');
    }
    imagedestroy($decodedWebp);

    echo "PASS: GD PNG -> WebP -> WebP decode (24x16, quality 90).\n";
} catch (Throwable $exception) {
    fwrite(STDERR, "FAIL: " . $exception->getMessage() . "\n");
    exit(1);
} finally {
    if (is_file($pngPath)) @unlink($pngPath);
    if (is_file($webpPath)) @unlink($webpPath);
}
