<?php
declare(strict_types=1);

/** Google authentication is opt-in and disabled unless the host explicitly enables it. */
function app_google_auth_enabled(): bool {
    return getenv('TOKIBOOM_GOOGLE_AUTH_ENABLED') === '1'
        && trim((string)getenv('TOKIBOOM_GOOGLE_CLIENT_ID')) !== '';
}

function app_google_base64url_decode(string $value) {
    $padding = (4 - (strlen($value) % 4)) % 4;
    return base64_decode(strtr($value, '-_', '+/') . str_repeat('=', $padding), true);
}

/** Verify Google's RS256 signature and the identity claims required by TokıBoom. */
function app_google_verify_id_token(string $token, string $nonce, string $clientId): ?array {
    if (!function_exists('openssl_verify') || strlen($token) > 12000) return null;
    $parts = explode('.', $token);
    if (count($parts) !== 3) return null;
    $headerJson = app_google_base64url_decode($parts[0]);
    $claimsJson = app_google_base64url_decode($parts[1]);
    $signature = app_google_base64url_decode($parts[2]);
    if ($headerJson === false || $claimsJson === false || $signature === false) return null;
    $header = json_decode($headerJson, true);
    $claims = json_decode($claimsJson, true);
    if (!is_array($header) || !is_array($claims) || ($header['alg'] ?? '') !== 'RS256'
        || !is_string($header['kid'] ?? null) || !is_string($claims['sub'] ?? null)
        || !is_string($claims['email'] ?? null)) return null;

    $context = stream_context_create([
        'http' => ['timeout' => 6, 'header' => "Accept: application/json\r\n"],
        'ssl' => ['verify_peer' => true, 'verify_peer_name' => true]
    ]);
    $response = @file_get_contents('https://www.googleapis.com/oauth2/v3/certs', false, $context);
    if (!is_string($response) || $response === '') return null;
    $data = json_decode($response, true);
    $keys = is_array($data) ? ($data['keys'] ?? null) : null;
    if (!is_array($keys)) return null;

    $publicKey = null;
    foreach ($keys as $key) {
        if (!is_array($key) || ($key['kid'] ?? '') !== $header['kid']) continue;
        $x5c = $key['x5c'][0] ?? '';
        if (!is_string($x5c) || $x5c === '') return null;
        $pem = "-----BEGIN CERTIFICATE-----\n" . chunk_split($x5c, 64, "\n") . "-----END CERTIFICATE-----\n";
        $certificate = @openssl_x509_read($pem);
        if ($certificate === false) return null;
        $publicKey = @openssl_pkey_get_public($certificate);
        break;
    }
    if ($publicKey === false || $publicKey === null) return null;
    if (openssl_verify($parts[0] . '.' . $parts[1], $signature, $publicKey, OPENSSL_ALGO_SHA256) !== 1) return null;

    $aud = $claims['aud'] ?? null;
    $audienceMatches = is_string($aud) ? hash_equals($clientId, $aud)
        : (is_array($aud) && in_array($clientId, $aud, true));
    $now = time();
    $verifiedEmail = ($claims['email_verified'] ?? false) === true
        || ($claims['email_verified'] ?? '') === 'true';
    if (!$audienceMatches
        || !in_array($claims['iss'] ?? '', ['accounts.google.com', 'https://accounts.google.com'], true)
        || (int)($claims['exp'] ?? 0) <= $now
        || (int)($claims['iat'] ?? 0) > $now + 60
        || !$verifiedEmail
        || !hash_equals((string)($claims['nonce'] ?? ''), $nonce)
        || !filter_var($claims['email'], FILTER_VALIDATE_EMAIL)
        || strlen($claims['email']) > 254
        || strlen($claims['sub']) < 10 || strlen($claims['sub']) > 255) return null;
    $claims['email'] = strtolower($claims['email']);
    return $claims;
}
