<?php
header('Content-Type: application/json; charset=utf-8');
header('Cache-Control: no-store, no-cache, must-revalidate, max-age=0');
echo json_encode([
    'php_version' => PHP_VERSION,
    'gd_loaded' => extension_loaded('gd'),
    'webp_encode' => function_exists('imagewebp'),
    'webp_decode' => function_exists('imagecreatefromwebp'),
    'imagick_loaded' => extension_loaded('imagick'),
], JSON_PRETTY_PRINT | JSON_UNESCAPED_SLASHES);
