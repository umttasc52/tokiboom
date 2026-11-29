<?php
declare(strict_types=1);

require_once __DIR__ . '/includes/config.php';
require_once __DIR__ . '/includes/privacy-policy-storage.php';

$defaultPolicy = privacy_policy_default_content();
$policyRecord = null;

try {
    $policyRecord = privacy_policy_get_record($dbh, false);
} catch (Throwable $exception) {
    error_log('Privacy policy read failed: ' . $exception->getMessage());
}

$content = $policyRecord && trim((string) $policyRecord->content) !== ''
    ? (string) $policyRecord->content
    : $defaultPolicy;
$updatedAt = $policyRecord->updated_at ?? '';

function privacy_h($value): string
{
    return htmlspecialchars((string) $value, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8');
}
?>
<!doctype html>
<html lang="tr">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="theme-color" content="#0b1020">
    <meta name="description" content="MOBİLPROF gizlilik politikası">
    <title>Gizlilik Politikası | MOBİLPROF</title>
    <style>
        * { box-sizing: border-box; }
        body {
            margin: 0;
            padding: clamp(16px, 4vw, 48px);
            background: #0b1020;
            color: #e8eef9;
            font: 16px/1.8 system-ui, -apple-system, "Segoe UI", Roboto, Arial, sans-serif;
        }
        main {
            width: 100%;
            max-width: 880px;
            margin: 0 auto;
            padding: clamp(22px, 5vw, 58px);
            border: 1px solid #ffffff16;
            border-radius: 28px;
            background: linear-gradient(155deg, #172238, #121a2d);
            box-shadow: 0 25px 70px #0004;
        }
        h1 {
            margin: 0;
            color: #fff;
            font-size: clamp(28px, 5vw, 44px);
            letter-spacing: -.04em;
            line-height: 1.2;
        }
        h1 span {
            display: block;
            margin-top: 8px;
            color: #9d8aff;
            font-size: .42em;
            letter-spacing: .15em;
            text-transform: uppercase;
        }
        .updated {
            margin: 16px 0 30px;
            color: #8696b3;
            font-size: 13px;
        }
        .policy-content {
            color: #cbd6e8;
            white-space: pre-wrap;
            overflow-wrap: anywhere;
        }
        @media (max-width: 480px) {
            body { padding: 12px; }
            main { border-radius: 20px; }
        }
    </style>
</head>
<body>
<main>
    <h1>Gizlilik Politikası<span>MOBİLPROF</span></h1>
    <?php if ($updatedAt !== ''): ?>
        <div class="updated">Son güncelleme: <?php echo privacy_h($updatedAt); ?></div>
    <?php endif; ?>
    <section class="policy-content"><?php echo privacy_h($content); ?></section>
</main>
</body>
</html>
