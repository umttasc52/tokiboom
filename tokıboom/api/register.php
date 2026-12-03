<?php
header('Content-Type: application/json; charset=utf-8');
header('Cache-Control: no-store');
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__ . '/../includes/config.php';
require_once __DIR__ . '/../includes/user-auth.php';
require_once __DIR__ . '/../includes/api-response.php';
require_once __DIR__ . '/../includes/rate-limiter.php';
require_once __DIR__ . '/../includes/email-auth.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') { header('Allow: POST'); app_api_error('method_not_allowed',405); exit; }
$rate=app_rate_limit_check('user-registration',app_rate_limit_identity('registration'),8,3600);
if(!$rate['allowed']){app_api_error('registration_rate_limited',429,['retry_after'=>$rate['retry_after']]);exit;}
$name=trim((string)($_POST['name']??'')); $email=strtolower(trim((string)($_POST['email']??'')));
$password=(string)($_POST['password']??''); $device=trim((string)($_POST['deviceinfo']??''));
$count=preg_match_all('/./us',$name);
if($name===''||$count===false||$count>50||!filter_var($email,FILTER_VALIDATE_EMAIL)||strlen($email)>254||strlen($password)<10||strlen($device)>120){app_api_error('invalid_registration_details',400);exit;}
try{
 $q=$dbh->prepare('SELECT id,email_verified FROM users WHERE email=:e LIMIT 1');$q->execute(['e'=>$email]);$existing=$q->fetch(PDO::FETCH_ASSOC);
 if($existing && (int)$existing['email_verified']===1){app_api_error('email_already_used',409);exit;}
 $dbh->beginTransaction();
 if($existing){$uid=(int)$existing['id'];$dbh->prepare('UPDATE users SET name=:n,password=:p,deviceinfo=:d WHERE id=:id')->execute(['n'=>$name,'p'=>password_hash($password,PASSWORD_DEFAULT),'d'=>$device,'id'=>$uid]);}
 else{$dbh->prepare("INSERT INTO users(name,email,password,mocions,deviceinfo,level,status,email_verified) VALUES(:n,:e,:p,0,:d,1,1,0)")->execute(['n'=>$name,'e'=>$email,'p'=>password_hash($password,PASSWORD_DEFAULT),'d'=>$device]);$uid=(int)$dbh->lastInsertId();}
 $code=(string)random_int(100000,999999);
 $dbh->prepare('DELETE FROM email_verification_codes WHERE user_id=:id')->execute(['id'=>$uid]);
 $dbh->prepare('INSERT INTO email_verification_codes(user_id,code_hash,expires_at,created_at) VALUES(:id,:hash,DATE_ADD(UTC_TIMESTAMP(),INTERVAL 10 MINUTE),UTC_TIMESTAMP())')->execute(['id'=>$uid,'hash'=>hash('sha256',$code)]);
 $dbh->commit();
 if(!app_mail_send($email,'TokıBoom e-posta doğrulama kodu',app_email_code_html($code))){app_api_error('email_delivery_failed',503);exit;}
 app_api_json(['status'=>'verification_required','email'=>$email]);
}catch(Throwable $e){if($dbh->inTransaction())$dbh->rollBack();error_log('Registration failed: '.$e->getMessage());app_api_error('registration_failed',500);}
