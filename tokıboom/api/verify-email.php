<?php
header('Content-Type: application/json; charset=utf-8'); header('Cache-Control: no-store');
require_once __DIR__.'/../includes/error-logger.php'; require_once __DIR__.'/../includes/config.php';
require_once __DIR__.'/../includes/user-auth.php'; require_once __DIR__.'/../includes/api-response.php'; require_once __DIR__.'/../includes/rate-limiter.php';
if($_SERVER['REQUEST_METHOD']!=='POST'){header('Allow: POST');app_api_error('method_not_allowed',405);exit;}
$email=strtolower(trim((string)($_POST['email']??'')));$code=trim((string)($_POST['code']??''));
if(!filter_var($email,FILTER_VALIDATE_EMAIL)||!preg_match('/^\d{6}$/',$code)){app_api_error('invalid_verification_code',400);exit;}
$rate=app_rate_limit_check('email-verify',app_rate_limit_identity($email),10,900);if(!$rate['allowed']){app_api_error('too_many_attempts',429);exit;}
try{
 $dbh->beginTransaction();$q=$dbh->prepare('SELECT u.id,u.password,u.status,c.id AS code_id,c.code_hash FROM users u JOIN email_verification_codes c ON c.user_id=u.id WHERE u.email=:email AND u.email_verified=0 AND c.expires_at>UTC_TIMESTAMP() ORDER BY c.id DESC LIMIT 1 FOR UPDATE');$q->execute(['email'=>$email]);$row=$q->fetch(PDO::FETCH_OBJ);
 if(!$row||!hash_equals((string)$row->code_hash,hash('sha256',$code))){$dbh->rollBack();app_api_error('invalid_or_expired_code',400);exit;}
 $dbh->prepare('UPDATE users SET email_verified=1 WHERE id=:id')->execute(['id'=>$row->id]);$dbh->prepare('DELETE FROM email_verification_codes WHERE user_id=:id')->execute(['id'=>$row->id]);$dbh->commit();
 $user=(object)['id'=>(int)$row->id,'password'=>(string)$row->password];$token=app_issue_session($dbh,$user);
 app_api_json(['status'=>'success','access_token'=>$token,'token_type'=>'Bearer','expires_in'=>2592000]);
}catch(Throwable $e){if($dbh->inTransaction())$dbh->rollBack();error_log('Email verification failed: '.$e->getMessage());app_api_error('verification_service_unavailable',503);}
