<?php
declare(strict_types=1);

/**
 * Small cross-request rate limiter for shared hosting.
 * Counters are stored outside the public web root in /logs and protected by flock.
 * Storage failures fail closed for authentication checks to prevent brute-force protection from silently disabling.
 */
function app_rate_limit_update(callable $mutator): array
{
    $configuredDirectory = getenv('TOKIBOOM_RATE_LIMIT_DIR');
    $directory = is_string($configuredDirectory) && $configuredDirectory !== ''
        ? $configuredDirectory
        : dirname(__DIR__) . '/logs';
    if (!is_dir($directory) && !@mkdir($directory, 0750, true) && !is_dir($directory)) {
        error_log('Rate limiter storage directory is unavailable.');
        return ['allowed' => false, 'retry_after' => 60, 'degraded' => true];
    }

    $path = $directory . '/auth-rate-limit.json';
    $handle = @fopen($path, 'c+');
    if ($handle === false) {
        error_log('Rate limiter storage file could not be opened.');
        return ['allowed' => false, 'retry_after' => 60, 'degraded' => true];
    }

    if (!flock($handle, LOCK_EX)) {
        fclose($handle);
        error_log('Rate limiter storage file could not be locked.');
        return ['allowed' => false, 'retry_after' => 60, 'degraded' => true];
    }

    rewind($handle);
    $raw = stream_get_contents($handle);
    $data = is_string($raw) ? json_decode($raw, true) : null;
    if (!is_array($data)) $data = [];

    $result = $mutator($data);
    if (count($data) > 5000) {
        uasort($data, static function ($left, $right): int {
            $leftLast = is_array($left) && $left ? (int)end($left) : 0;
            $rightLast = is_array($right) && $right ? (int)end($right) : 0;
            return $rightLast <=> $leftLast;
        });
        $data = array_slice($data, 0, 5000, true);
    }

    $encoded = json_encode($data, JSON_UNESCAPED_SLASHES);
    rewind($handle);
    ftruncate($handle, 0);
    $written = is_string($encoded) ? fwrite($handle, $encoded) : false;
    fflush($handle);
    flock($handle, LOCK_UN);
    fclose($handle);

    if ($written === false) {
        error_log('Rate limiter counters could not be persisted.');
        return ['allowed' => false, 'retry_after' => 60, 'degraded' => true];
    }

    return is_array($result) ? $result : ['allowed' => true, 'retry_after' => 0, 'degraded' => false];
}

/** Count a request against the given scope and identity. */
function app_rate_limit_check(string $scope, string $identity, int $maximum, int $windowSeconds): array
{
    if ($scope === '' || $identity === '' || $maximum < 1 || $windowSeconds < 1) {
        throw new InvalidArgumentException('Invalid rate limit configuration');
    }

    $key = hash('sha256', $scope . '|' . $identity);
    $now = time();
    $cutoff = $now - $windowSeconds;

    return app_rate_limit_update(static function (array &$data) use ($key, $now, $cutoff, $maximum, $windowSeconds): array {
        foreach ($data as $storedKey => $timestamps) {
            if (!is_array($timestamps)) {
                unset($data[$storedKey]);
                continue;
            }
            $timestamps = array_values(array_filter($timestamps, static function ($timestamp) use ($cutoff): bool {
                return is_int($timestamp) && $timestamp > $cutoff;
            }));
            if (!$timestamps) unset($data[$storedKey]);
            else $data[$storedKey] = $timestamps;
        }

        $attempts = $data[$key] ?? [];
        $attempts[] = $now;
        $data[$key] = $attempts;
        $allowed = count($attempts) <= $maximum;
        $retryAfter = $allowed ? 0 : max(1, $windowSeconds - ($now - (int)$attempts[0]));

        return ['allowed' => $allowed, 'retry_after' => $retryAfter, 'degraded' => false];
    });
}

/** Clear the counter after a successful authentication. */
function app_rate_limit_clear(string $scope, string $identity): void
{
    if ($scope === '' || $identity === '') return;
    $key = hash('sha256', $scope . '|' . $identity);
    app_rate_limit_update(static function (array &$data) use ($key): array {
        unset($data[$key]);
        return ['allowed' => true, 'retry_after' => 0, 'degraded' => false];
    });
}

/** Combine the server-observed client address with a normalized account identifier. */
function app_rate_limit_identity(string $subject = ''): string
{
    $address = (string)($_SERVER['REMOTE_ADDR'] ?? 'unknown');
    return hash('sha256', $address . '|' . strtolower(trim($subject)));
}
