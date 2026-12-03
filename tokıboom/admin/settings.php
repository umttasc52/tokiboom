<?php
require_once __DIR__.'/../includes/admin-security.php';
require_once __DIR__.'/../includes/config.php';
admin_require_login();
$msg = ''; // Initialize feedback before rendering.
$msgType = 'success';
$formValues = [];

if (isset($_POST['submit'])) {
    admin_verify_csrf();

    $fieldLimits = [
        'withdrawalName' => 150,
        'withdrawalMethod' => 200,
        'pointsConvert' => 300,
        'note' => 500,
        'minPoints' => 100,
        'appVersion' => 50,
        'supportEmail' => 254,
        'websiteUrl' => 2048,
        'playStoreUrl' => 2048,
        'admobBannerId' => 80,
        'admobInterstitialId' => 80,
        'admobRewardId' => 80,
        'interstitialEvery' => 3,
        'interstitialCooldown' => 120,
    ];
    $formValues = [];
    $errors = [];

    foreach ($fieldLimits as $field => $maxLength) {
        $raw = $_POST[$field] ?? '';
        if (!is_string($raw)) {
            $errors[] = 'Invalid settings value.';
            $raw = '';
        }
        $formValues[$field] = trim($raw);
        if ((($formValues[$field] === '') && !in_array($field, ['admobBannerId', 'admobInterstitialId', 'admobRewardId'], true)) || strlen($formValues[$field]) > $maxLength) {
            $errors[] = 'All fields are required and must be within their allowed length.';
        }
    }

    $minPoints = $formValues['minPoints'] ?? '';
    if (!preg_match('/^\\d{1,15}$/', $minPoints) || (int) $minPoints < 1) {
        $errors[] = 'Minimum withdrawal must be a positive whole number.';
    }

    $playStoreUrl = $formValues['playStoreUrl'] ?? '';
    if (!filter_var($playStoreUrl, FILTER_VALIDATE_URL)
        || !in_array(strtolower((string)parse_url($playStoreUrl, PHP_URL_SCHEME)), ['https'], true)) {
        $errors[] = 'Enter a valid Google Play Store URL starting with https://.';
    }

    $websiteUrl = $formValues['websiteUrl'] ?? '';
    if (!filter_var($websiteUrl, FILTER_VALIDATE_URL)
        || !in_array(strtolower((string)parse_url($websiteUrl, PHP_URL_SCHEME)), ['http', 'https'], true)) {
        $errors[] = 'Enter a valid website URL starting with https:// or http://.';
    }

    $supportEmail = $formValues['supportEmail'] ?? '';
    if (!filter_var($supportEmail, FILTER_VALIDATE_EMAIL)) {
        $errors[] = 'Enter a valid support email address.';
    }

    foreach (['admobBannerId', 'admobInterstitialId', 'admobRewardId'] as $adIdField) {
        $adId = $formValues[$adIdField] ?? '';
        if ($adId !== '' && !preg_match('/^ca-app-pub-[0-9]{16}\\/[0-9]{10}$/', $adId)) {
            $errors[] = 'Enter a valid AdMob ad unit ID or leave it empty to disable that format.';
        }
    }
    foreach (['interstitialEvery', 'interstitialCooldown'] as $frequencyField) {
        $value = $formValues[$frequencyField] ?? '';
        if (!preg_match('/^\\d{1,4}$/', $value) || (int)$value < 0 || (int)$value > 3600) {
            $errors[] = 'Ad frequency values must be between 0 and 3600.';
        }
    }

    $appVersion = $formValues['appVersion'] ?? '';
    if ($appVersion !== '' && !preg_match('/^[A-Za-z0-9][A-Za-z0-9._+-]{0,49}$/', $appVersion)) {
        $errors[] = 'App version may contain letters, numbers, dots, underscores, plus signs and hyphens only.';
    }

    // Android receives this setting as a legacy text protocol; keep its exact
    // "10000 points = $1.0" shape while validating both numeric sides.
    $conversionParts = [];
    if (!preg_match('/^([1-9][0-9]{0,14})\s*points\s*=\s*\$([1-9][0-9]*(?:\.[0-9]{1,4})?)$/i', $formValues['pointsConvert'] ?? '', $conversionParts)
        || (float)($conversionParts[2] ?? 0) <= 0) {
        $errors[] = 'Points Convert must use a format like 10000 points = $1.0.';
    }

    if ($errors) {
        $msgType = 'danger';
        $msg = implode(' ', array_unique($errors));
    } else {
        try {
            $dbh->beginTransaction();
            $exists = $dbh->prepare('SELECT id FROM settings WHERE id=1 FOR UPDATE');
            $exists->execute();
            if (!$exists->fetch()) {
                throw new RuntimeException('Required settings row id=1 is missing.');
            }
            $sql = 'UPDATE settings SET withName=:withdrawalName, withMethod=:withdrawalMethod,
                    withNote=:note, pointsConv=:pointsConvert, appVersion=:appVersion, withMin=:minPoints,
                    supportEmail=:supportEmail, websiteUrl=:websiteUrl, playStoreUrl=:playStoreUrl, admobBannerId=:admobBannerId,
                    admobInterstitialId=:admobInterstitialId, admobRewardId=:admobRewardId,
                    interstitialEvery=:interstitialEvery, interstitialCooldown=:interstitialCooldown
                    WHERE id=1';
            $query = $dbh->prepare($sql);
            $query->execute([
                'withdrawalName' => $formValues['withdrawalName'],
                'withdrawalMethod' => $formValues['withdrawalMethod'],
                'note' => $formValues['note'],
                'pointsConvert' => $formValues['pointsConvert'],
                'appVersion' => $formValues['appVersion'],
                'minPoints' => $formValues['minPoints'],
                'supportEmail' => $formValues['supportEmail'],
                'websiteUrl' => $formValues['websiteUrl'],
                'playStoreUrl' => $formValues['playStoreUrl'],
                'admobBannerId' => $formValues['admobBannerId'],
                'admobInterstitialId' => $formValues['admobInterstitialId'],
                'admobRewardId' => $formValues['admobRewardId'],
                'interstitialEvery' => $formValues['interstitialEvery'],
                'interstitialCooldown' => $formValues['interstitialCooldown'],
            ]);
            $dbh->commit();
            $msg = 'Settings updated successfully.';
        } catch (Throwable $e) {
            if ($dbh->inTransaction()) $dbh->rollBack();
            error_log('App settings update failed: ' . $e->getMessage());
            $msgType = 'danger';
            $msg = 'Settings could not be saved. Required database settings row may be missing.';
        }
    }
}

$settingsQuery = $dbh->prepare(
    'SELECT withName, withMethod, pointsConv, withNote, withMin, appVersion, supportEmail, websiteUrl, playStoreUrl,
     admobBannerId, admobInterstitialId, admobRewardId, interstitialEvery, interstitialCooldown
     FROM settings WHERE id = 1 LIMIT 1'
);
$settingsQuery->execute();
$result = $settingsQuery->fetch(PDO::FETCH_OBJ);
if (!$result) {
    $result = (object) [
        'withName' => '',
        'withMethod' => '',
        'pointsConv' => '',
        'withNote' => '',
        'withMin' => '',
        'appVersion' => '',
        'supportEmail' => 'support@mobilprof.store',
        'websiteUrl' => 'https://sevapp.store/tok%C4%B1boom',
        'playStoreUrl' => 'https://play.google.com/store/apps/details?id=com.app.tokiboom',
        'admobBannerId' => 'ca-app-pub-2680848791349501/6488268059',
        'admobInterstitialId' => 'ca-app-pub-2680848791349501/2325982561',
        'admobRewardId' => 'ca-app-pub-2680848791349501/3254378863',
        'interstitialEvery' => '3',
        'interstitialCooldown' => '120',
    ];
}
?>
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>App Settings - <?php echo admin_h(admin_app_name($dbh)); ?></title>
    <link rel="stylesheet" href="assets/css/admin.css?v=<?php echo is_file(__DIR__ . '/assets/css/admin.css') ? (string) filemtime(__DIR__ . '/assets/css/admin.css') : '1'; ?>">
</head>
<body>
<div id="wrapper">
    <?php include __DIR__ . '/../includes/leftbar.php'; ?>
    <main class="container-fluid">
        <div class="page-heading">
            <div>
                <h1>App Settings</h1>
                <p>Manage the values used by the TokıBoom Android app.</p>
            </div>
        </div>

        <?php if ($msg !== ''): ?>
            <div id="succWrap" class="alert alert-<?php echo admin_h($msgType); ?>" role="alert">
                <?php echo admin_h($msg); ?>
            </div>
        <?php endif; ?>

        <section class="card">
            <div class="card-header">Withdrawal and app settings</div>
            <div class="card-body">
                <form method="post">
                    <?php echo admin_csrf_field(); ?>
                    <div class="form-grid">
                        <div>
                            <label for="withdrawalName">Withdrawal name</label>
                            <input id="withdrawalName" class="form-control" type="text" name="withdrawalName" required maxlength="150" value="<?php echo admin_h($formValues['withdrawalName'] ?? $result->withName); ?>">
                        </div>
                        <div>
                            <label for="withdrawalMethod">Withdrawal method</label>
                            <input id="withdrawalMethod" class="form-control" type="text" name="withdrawalMethod" required maxlength="200" value="<?php echo admin_h($formValues['withdrawalMethod'] ?? $result->withMethod); ?>">
                        </div>
                        <div>
                            <label for="pointsConvert">Points conversion</label>
                            <input id="pointsConvert" class="form-control" type="text" name="pointsConvert" required maxlength="300" value="<?php echo admin_h($formValues['pointsConvert'] ?? $result->pointsConv); ?>">
                            <span class="form-help">Example: 10000 points = $1.0</span>
                        </div>
                        <div>
                            <label for="note">Withdrawal note</label>
                            <input id="note" class="form-control" type="text" name="note" required maxlength="500" value="<?php echo admin_h($formValues['note'] ?? $result->withNote); ?>">
                        </div>
                        <div>
                            <label for="minPoints">Minimum withdrawal</label>
                            <input id="minPoints" class="form-control" type="number" name="minPoints" min="1" max="999999999999999" step="1" required value="<?php echo admin_h($formValues['minPoints'] ?? $result->withMin); ?>">
                        </div>
                        <div>
                            <label for="supportEmail">Support email</label>
                            <input id="supportEmail" class="form-control" type="email" name="supportEmail" required maxlength="254" value="<?php echo admin_h($formValues['supportEmail'] ?? $result->supportEmail); ?>">
                            <span class="form-help">This address is used by the app Contact Us action.</span>
                        </div>
                        <div>
                            <label for="playStoreUrl">Google Play Store URL</label>
                            <input id="playStoreUrl" class="form-control" type="url" name="playStoreUrl" required maxlength="2048" placeholder="https://play.google.com/store/apps/details?id=..." value="<?php echo admin_h($formValues['playStoreUrl'] ?? $result->playStoreUrl); ?>">
                            <span class="form-help">This link opens when users tap Rate the App / 5 Stars.</span>
                        </div>
                        <div>
                            <label for="websiteUrl">Our Website URL</label>
                            <input id="websiteUrl" class="form-control" type="url" name="websiteUrl" required maxlength="2048" placeholder="https://example.com" value="<?php echo admin_h($formValues['websiteUrl'] ?? $result->websiteUrl); ?>">
                            <span class="form-help">This link opens when users tap Our Website in the app.</span>
                        </div>
                        <div>
                            <label for="admobBannerId">AdMob Banner Unit ID</label>
                            <input id="admobBannerId" class="form-control" type="text" name="admobBannerId" maxlength="80" value="<?php echo admin_h($formValues['admobBannerId'] ?? $result->admobBannerId); ?>">
                        </div>
                        <div>
                            <label for="admobInterstitialId">AdMob Interstitial Unit ID</label>
                            <input id="admobInterstitialId" class="form-control" type="text" name="admobInterstitialId" maxlength="80" value="<?php echo admin_h($formValues['admobInterstitialId'] ?? $result->admobInterstitialId); ?>">
                        </div>
                        <div>
                            <label for="admobRewardId">AdMob Rewarded Unit ID</label>
                            <input id="admobRewardId" class="form-control" type="text" name="admobRewardId" maxlength="80" value="<?php echo admin_h($formValues['admobRewardId'] ?? $result->admobRewardId); ?>">
                        </div>
                        <div>
                            <label for="interstitialEvery">Interstitial frequency (after how many calls)</label>
                            <input id="interstitialEvery" class="form-control" type="number" name="interstitialEvery" min="0" max="3600" step="1" required value="<?php echo admin_h($formValues['interstitialEvery'] ?? $result->interstitialEvery); ?>">
                            <span class="form-help">0 disables interstitial ads. Default: 3.</span>
                        </div>
                        <div>
                            <label for="interstitialCooldown">Interstitial minimum interval (seconds)</label>
                            <input id="interstitialCooldown" class="form-control" type="number" name="interstitialCooldown" min="0" max="3600" step="1" required value="<?php echo admin_h($formValues['interstitialCooldown'] ?? $result->interstitialCooldown); ?>">
                            <span class="form-help">0 disables the time limit. Default: 120 seconds.</span>
                        </div>
                        <div>
                            <label for="appVersion">App version</label>
                            <input id="appVersion" class="form-control" type="text" name="appVersion" required maxlength="50" value="<?php echo admin_h($formValues['appVersion'] ?? $result->appVersion); ?>">
                        </div>
                    </div>
                    <div class="mb-3">
                        <button class="btn btn-primary" name="submit" type="submit">Save settings</button>
                    </div>
                </form>
            </div>
        </section>
    </main>
</div><!-- #content -->
<footer class="sticky-footer">
    <div class="container my-auto">
        <div class="text-center my-auto copyright">Copyright © TokıBoom <?php echo date('Y'); ?></div>
    </div>
</footer>
</div><!-- #content-wrapper -->
</div><!-- #wrapper -->
</body>
</html>
