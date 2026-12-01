<?php
declare(strict_types=1);

/** Versioned JSON envelope shared by the Android API. */
function app_api_json(array $payload, ?int $status = null): void {
    if ($status !== null) http_response_code($status);
    header('Content-Type: application/json; charset=utf-8');
    header('Cache-Control: no-store, private');
    header('Pragma: no-cache');
    header('X-Content-Type-Options: nosniff');
    header('Referrer-Policy: no-referrer');
    if (!isset($payload['api_version'])) $payload['api_version'] = 1;
    echo json_encode($payload, JSON_UNESCAPED_SLASHES | JSON_INVALID_UTF8_SUBSTITUTE);
}

function app_api_error(string $code, int $status, array $extra = []): void {
    app_api_json(array_merge(['status' => 'error', 'error' => $code], $extra), $status);
}
