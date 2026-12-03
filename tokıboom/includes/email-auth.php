<?php
declare(strict_types=1);

/**
 * SMTP settings are supplied outside the public repository:
 * TOKIBOOM_SMTP_HOST, TOKIBOOM_SMTP_PORT, TOKIBOOM_SMTP_USER,
 * TOKIBOOM_SMTP_PASS, TOKIBOOM_SMTP_FROM (optional).
 */
function app_mail_send(string $to, string $subject, string $html): bool {
    // API endpoints load includes/config.php before this helper. Prefer its local
    // constants so credentials never need to be committed to the repository.
    $privateConfig = dirname(__DIR__, 3) . '/private/tokiboom-mail.php';
    $mailConfig = is_file($privateConfig) ? require $privateConfig : [];
    if (!is_array($mailConfig)) $mailConfig = [];
    $host = trim((string)($mailConfig['host'] ?? (defined('TOKIBOOM_SMTP_HOST') ? TOKIBOOM_SMTP_HOST : getenv('TOKIBOOM_SMTP_HOST')))) ?: 'smtp.turkticaret.net';
    $portValue = $mailConfig['port'] ?? (defined('TOKIBOOM_SMTP_PORT') ? TOKIBOOM_SMTP_PORT : getenv('TOKIBOOM_SMTP_PORT'));
    $port = (int)($portValue ?: 465);
    $user = trim((string)($mailConfig['username'] ?? (defined('TOKIBOOM_SMTP_USER') ? TOKIBOOM_SMTP_USER : getenv('TOKIBOOM_SMTP_USER'))));
    $pass = (string)($mailConfig['password'] ?? (defined('TOKIBOOM_SMTP_PASS') ? TOKIBOOM_SMTP_PASS : getenv('TOKIBOOM_SMTP_PASS')));
    $from = trim((string)($mailConfig['from'] ?? (defined('TOKIBOOM_SMTP_FROM') ? TOKIBOOM_SMTP_FROM : getenv('TOKIBOOM_SMTP_FROM')))) ?: $user;
    if ($user === '' || $pass === '' || !filter_var($from, FILTER_VALIDATE_EMAIL)) {
        error_log('TokıBoom SMTP is not configured.');
        return false;
    }
    $remote = ($port === 465 ? 'ssl://' : 'tcp://') . $host . ':' . $port;
    $socket = @stream_socket_client($remote, $errno, $errstr, 15, STREAM_CLIENT_CONNECT);
    if (!$socket) { error_log('SMTP connect failed: ' . $errstr); return false; }
    stream_set_timeout($socket, 15);
    $read = static function() use ($socket): string {
        $response = '';
        do {
            $line = fgets($socket, 515);
            if ($line === false) break;
            $response .= $line;
        } while (isset($line[3]) && $line[3] === '-');
        return $response;
    };
    $send = static function(string $command, array $codes) use ($socket, $read): bool {
        fwrite($socket, $command . "\r\n");
        $response = $read();
        $code = (int)substr($response, 0, 3);
        if (!in_array($code, $codes, true)) { error_log('SMTP command rejected: ' . trim($response)); return false; }
        return true;
    };
    $greeting = $read();
    if ((int)substr($greeting,0,3) !== 220
        || !$send('EHLO sevapp.store',[250])
        || ($port !== 465 && (!$send('STARTTLS',[220]) || !stream_socket_enable_crypto($socket,true,STREAM_CRYPTO_METHOD_TLS_CLIENT)))
        || ($port !== 465 && !$send('EHLO sevapp.store',[250]))
        || !$send('AUTH LOGIN',[334])
        || !$send(base64_encode($user),[334])
        || !$send(base64_encode($pass),[235])
        || !$send('MAIL FROM:<' . $from . '>',[250])
        || !$send('RCPT TO:<' . $to . '>',[250,251])
        || !$send('DATA',[354])) {
        fclose($socket); return false;
    }
    $encodedSubject = '=?UTF-8?B?' . base64_encode($subject) . '?=';
    $headers = "From: TokıBoom <{$from}>\r\nTo: <{$to}>\r\nSubject: {$encodedSubject}\r\nDate: " . date(DATE_RFC2822) . "\r\nMIME-Version: 1.0\r\nContent-Type: text/html; charset=UTF-8\r\nContent-Transfer-Encoding: base64\r\n";
    $message = $headers . "\r\n" . chunk_split(base64_encode($html));
    $message = preg_replace('/(^|\r\n)\./', '$1..', $message);
    fwrite($socket, $message . "\r\n.\r\n");
    $accepted = (int)substr($read(),0,3) === 250;
    $send('QUIT',[221]);
    fclose($socket);
    return $accepted;
}

function app_email_code_html(string $code): string {
    return '<div style="font-family:Arial,sans-serif;background:#171326;color:#fff;padding:32px;border-radius:16px">'
        . '<h2>TokıBoom e-posta doğrulama</h2><p>Hesabını doğrulamak için bu kodu kullan:</p>'
        . '<div style="font-size:32px;font-weight:bold;letter-spacing:8px;color:#c49aff">' . htmlspecialchars($code, ENT_QUOTES, 'UTF-8') . '</div>'
        . '<p>Bu kod 10 dakika geçerlidir. Bu işlemi sen başlatmadıysan e-postayı yok say.</p></div>';
}
