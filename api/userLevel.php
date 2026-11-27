<?php
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__.'/../includes/config.php';require_once __DIR__.'/../includes/user-auth.php';
$email=strtolower(trim((string)($_POST['email']??'')));$password=(string)($_POST['password']??'');$raw=(string)($_POST['points']??'');
if(!filter_var($email,FILTER_VALIDATE_EMAIL)||$password===''||!preg_match('/^\d{1,7}$/',$raw)||(int)$raw>1000000){http_response_code(400);echo 'Invalid request';exit;}
try{$dbh->beginTransaction();$u=app_auth_user($dbh,$email,$password,true,true);if(!$u){$dbh->rollBack();http_response_code(401);echo 'Sorry, your email or password is incorrect';exit;}$level=max(1,(int)$u->level)+1;$balance=max(0,(int)$u->mocions)+(int)$raw;$dbh->prepare('UPDATE users SET level=:l,mocions=:b WHERE id=:id')->execute(['l'=>(string)$level,'b'=>(string)$balance,'id'=>$u->id]);$dbh->commit();echo 'Success';}catch(Throwable $e){if($dbh->inTransaction())$dbh->rollBack();error_log('Level reward failed: '.$e->getMessage());http_response_code(500);echo 'Server error';}
