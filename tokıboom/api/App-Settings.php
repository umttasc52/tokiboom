<?php
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__ . '/../includes/config.php';
require_once __DIR__ . '/../includes/api-response.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    header('Allow: POST');
    app_api_error('method_not_allowed', 405);
    exit;
}

try {
    $query = $dbh->query('SELECT withName, pointsConv, withMethod, withNote, withMin, supportEmail, websiteUrl, playStoreUrl, admobBannerId, admobInterstitialId, admobRewardId, interstitialEvery, interstitialCooldown FROM settings WHERE id=1 LIMIT 1');
    $result = $query->fetch(PDO::FETCH_OBJ);
    if (!$result) {
        app_api_error('settings_unavailable', 503);
        exit;
    }
    $minimumText = trim((string)$result->withMin);
    if (!preg_match('/^\\d{1,15}$/', $minimumText) || (int)$minimumText < 1) {
        app_api_error('settings_unavailable', 503);
        exit;
    }
    app_api_json([
        'status' => 'success',
        'settings' => [
            'withdrawal_name' => (string)$result->withName,
            'points_conversion' => (string)$result->pointsConv,
            'withdrawal_method' => (string)$result->withMethod,
            'withdrawal_note' => (string)$result->withNote,
            'minimum_withdrawal_points' => $minimumText,
            'support_email' => (string)$result->supportEmail,
            'website_url' => (string)$result->websiteUrl,
            'play_store_url' => (string)$result->playStoreUrl,
            'ads' => [
                'banner_id' => (string)$result->admobBannerId,
                'interstitial_id' => (string)$result->admobInterstitialId,
                'rewarded_id' => (string)$result->admobRewardId,
                'interstitial_every' => max(0, min(3600, (int)$result->interstitialEvery)),
                'interstitial_cooldown_seconds' => max(0, min(3600, (int)$result->interstitialCooldown))
            ]
        ],
        'server_date' => gmdate('Y-m-d')
    ]);
} catch (Throwable $e) {
    error_log('App settings read failed: ' . $e->getMessage());
    app_api_error('settings_unavailable', 503);
}
