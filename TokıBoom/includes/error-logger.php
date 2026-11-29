<?php
declare(strict_types=1);

/**
 * Central PHP error logging for the admin area.
 * Log files live in /logs and are denied by the directory .htaccess.
 */
$logDirectory = dirname(__DIR__) . '/logs';
if (!is_dir($logDirectory)) {
    @mkdir($logDirectory, 0750, true);
}
$logFile = $logDirectory . '/error.log';

ini_set('display_errors', '0');
ini_set('display_startup_errors', '0');
ini_set('log_errors', '1');
ini_set('error_log', $logFile);

if (!defined('APP_ERROR_LOGGER_REGISTERED')) {
    define('APP_ERROR_LOGGER_REGISTERED', true);

    set_error_handler(static function (int $severity, string $message, string $file, int $line): bool {
        if (!(error_reporting() & $severity)) {
            return false;
        }
        error_log(sprintf('[PHP %d] %s in %s:%d', $severity, $message, basename($file), $line));
        return true;
    });

    set_exception_handler(static function (Throwable $exception): void {
        error_log(sprintf(
            '[UNCAUGHT %s] %s in %s:%d',
            get_class($exception),
            $exception->getMessage(),
            basename($exception->getFile()),
            $exception->getLine()
        ));
        if (!headers_sent()) {
            http_response_code(500);
            header('Content-Type: text/plain; charset=utf-8');
        }
        echo 'A server error occurred. Please try again later.';
    });

    register_shutdown_function(static function (): void {
        $lastError = error_get_last();
        if ($lastError && in_array($lastError['type'], [E_ERROR, E_PARSE, E_CORE_ERROR, E_COMPILE_ERROR, E_USER_ERROR], true)) {
            error_log(sprintf(
                '[FATAL %d] %s in %s:%d',
                $lastError['type'],
                $lastError['message'],
                basename($lastError['file']),
                $lastError['line']
            ));
        }
    });
}
