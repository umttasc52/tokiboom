<?php
header('Content-Type: application/json; charset=utf-8');header('Cache-Control: no-store');
require_once __DIR__.'/../includes/config.php';require_once __DIR__.'/../includes/api-response.php';require_once __DIR__.'/../includes/rate-limiter.php';require_once __DIR__.'/../includes/email-auth.php';
if($_SERVER['REQUEST_METHOD']!=='POST'){header('Allow: POST');app_api_error('method_not_allowed',405);exit;}
$email=strtolower(trim((string)($_POST['email']??'')));if(!filter_var($email,FILTER_VALIDATE_EMAIL)){app_api_error('invalid_email',400);exit;}
$rate=app_rate_limit_check('password-reset',app_rate_limit_identity($email),5,3600);if(!$rate['allowed']){app_api_error('too_many_attempts',429);exit;}
try{
 $q=$dbh->prepare('SELECT id FROM users WHERE email=:email AND email_verified=1 AND status=1 LIMIT 1');$q->execute(['email'=>$email]);$user=$q->fetch(PDO::FETCH_ASSOC);
 if($user){$raw=bin2hex(random_bytes(32));$dbh->prepare('INSERT INTO password_reset_tokens(user_id,token_hash,expires_at,created_at) VALUES(:id,:hash,DATE_ADD(UTC_TIMESTAMP(),INTERVAL 20 MINUTE),UTC_TIMESTAMP())')->execute(['id'=>$user['id'],'hash'=>hash('sha256',$raw)]);
 $html='<div style="font-family:Arial;background:#171326;color:#fff;padding:30px"><h2>TokıBoom şifre yenileme</h2><p>Uygulamadaki şifre yenileme ekranına bu kodu gir:</p><p style="font-size:20px;word-break:break-all;color:#c49aff">'.htmlspecialchars($raw,ENT_QUOTES,'UTF-8').'</p><p>Bu kod 20 dakika geçerlidir. Sen istemediysen yok say.</p></div>';
 if(!app_mail_send($email,'TokıBoom şifre sıfırlama', $html)){error_log('Password reset email delivery failed.');app_api_error('email_delivery_failed',503);exit;}}
 app_api_json(['status'=>'success','message'=>'If the account exists, reset instructions have been sent.']);
}catch(Throwable $e){error_log('Password reset request failed: '.$e->getMessage());app_api_error('password_reset_unavailable',503);}
