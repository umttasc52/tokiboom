<?php
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__.'/../includes/config.php';require_once __DIR__.'/../includes/user-auth.php';
$email=strtolower(trim((string)($_POST['email']??'')));$password=(string)($_POST['password']??'');$raw=(string)($_POST['points']??'');
if(!filter_var($email,FILTER_VALIDATE_EMAIL)||$password===''||!preg_match('/^\d{1,7}$/',$raw)||(int)$raw<1||(int)$raw>1000000){http_response_code(400);echo 'Invalid points';exit;}
try{$dbh->beginTransaction();$u=app_auth_user($dbh,$email,$password,true,true);if(!$u){$dbh->rollBack();http_response_code(401);echo 'Sorry, your email or password is incorrect';exit;}$old=max(0,(int)$u->mocions);$new=$old+(int)$raw;$dbh->prepare('UPDATE users SET mocions=:b WHERE id=:id')->execute(['b'=>(string)$new,'id'=>$u->id]);$dbh->commit();echo 'M1'.$old.'M2Mocions Added';}catch(Throwable $e){if($dbh->inTransaction())$dbh->rollBack();error_log('Points update failed: '.$e->getMessage());http_response_code(500);echo 'Server error';}
