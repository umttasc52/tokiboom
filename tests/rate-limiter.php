<?php
declare(strict_types=1);

require_once __DIR__ . '/../tokıboom/includes/rate-limiter.php';

function rate_limit_assert(bool $condition, string $message): void
{
    if (!$condition) {
        fwrite(STDERR, 'FAIL: ' . $message . PHP_EOL);
        exit(1);
    }
}

$testDirectory = sys_get_temp_dir() . '/tokiboom-rate-limit-' . getmypid();
if (!is_dir($testDirectory) && !mkdir($testDirectory, 0700, true) && !is_dir($testDirectory)) {
    throw new RuntimeException('Could not create rate limiter test directory');
}
putenv('TOKIBOOM_RATE_LIMIT_DIR=' . $testDirectory);

$first = app_rate_limit_check('test-login', '127.0.0.1|user@example.test', 2, 60);
$second = app_rate_limit_check('test-login', '127.0.0.1|user@example.test', 2, 60);
$third = app_rate_limit_check('test-login', '127.0.0.1|user@example.test', 2, 60);

rate_limit_assert($first['allowed'] === true, 'first attempt is allowed');
rate_limit_assert($second['allowed'] === true, 'attempts within the configured limit are allowed');
rate_limit_assert($third['allowed'] === false, 'attempts beyond the configured limit are blocked');
rate_limit_assert($third['retry_after'] > 0, 'blocked attempts return a retry delay');

// A broken storage path must not silently disable authentication protection.
$blockingFile = $testDirectory . '/not-a-directory';
file_put_contents($blockingFile, 'x');
putenv('TOKIBOOM_RATE_LIMIT_DIR=' . $blockingFile . '/child');
$degraded = app_rate_limit_check('test-login', '127.0.0.1|degraded@example.test', 2, 60);
rate_limit_assert($degraded['allowed'] === false, 'storage failures fail closed');
rate_limit_assert($degraded['degraded'] === true, 'storage failures are marked degraded');

// Restore the working store before checking successful-authentication reset.
putenv('TOKIBOOM_RATE_LIMIT_DIR=' . $testDirectory);
app_rate_limit_clear('test-login', '127.0.0.1|user@example.test');
$afterClear = app_rate_limit_check('test-login', '127.0.0.1|user@example.test', 2, 60);
rate_limit_assert($afterClear['allowed'] === true, 'successful authentication can clear the counter');

$store = $testDirectory . '/auth-rate-limit.json';
if (is_file($store)) unlink($store);
if (is_file($blockingFile)) unlink($blockingFile);
rmdir($testDirectory);
putenv('TOKIBOOM_RATE_LIMIT_DIR');

echo 'Rate limiter tests passed.' . PHP_EOL;
