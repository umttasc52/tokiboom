<?php
header('Content-Type: application/json; charset=utf-8');header('Cache-Control: no-store');
require_once __DIR__.'/../includes/config.php';require_once __DIR__.'/../includes/user-auth.php';require_once __DIR__.'/../includes/api-response.php';require_once __DIR__.'/../includes/rate-limiter.php';
if($_SERVER['REQUEST_METHOD']!=='POST'){header('Allow: POST');app_api_error('method_not_allowed',405);exit;}
$token=trim((string)($_POST['token']??''));$password=(string)($_POST['password']??'');
if(!preg_match('/^[a-f0-9]{64}$/',$token)||strlen($password)<10){app_api_error('invalid_reset_details',400);exit;}
$rate=app_rate_limit_check('password-reset-confirm',app_rate_limit_identity(),10,900);if(!$rate['allowed']){app_api_error('too_many_attempts',429);exit;}
try{$dbh->beginTransaction();$q=$dbh->prepare('SELECT id,user_id FROM password_reset_tokens WHERE token_hash=:hash AND used_at IS NULL AND expires_at>UTC_TIMESTAMP() LIMIT 1 FOR UPDATE');$q->execute(['hash'=>hash('sha256',$token)]);$row=$q->fetch(PDO::FETCH_ASSOC);
if(!$row){$dbh->rollBack();app_api_error('invalid_or_expired_reset_token',400);exit;}
$newHash=password_hash($password,PASSWORD_DEFAULT);$dbh->prepare('UPDATE users SET password=:password WHERE id=:id')->execute(['password'=>$newHash,'id'=>$row['user_id']]);$dbh->prepare('UPDATE password_reset_tokens SET used_at=UTC_TIMESTAMP() WHERE user_id=:id AND used_at IS NULL')->execute(['id'=>$row['user_id']]);$dbh->prepare('UPDATE password_reset_tokens SET used_at=UTC_TIMESTAMP() WHERE id=:id')->execute(['id'=>$row['id']]);$dbh->commit();
try{app_revoke_user_sessions($dbh,(int)$row['user_id']);}catch(Throwable $ignored){}
app_api_json(['status'=>'success']);
}catch(Throwable $e){if($dbh->inTransaction())$dbh->rollBack();error_log('Password reset failed: '.$e->getMessage());app_api_error('password_reset_failed',503);}
