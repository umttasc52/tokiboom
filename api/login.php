<?php
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__.'/../includes/config.php';require_once __DIR__.'/../includes/user-auth.php';
$email=strtolower(trim((string)($_POST['email']??'')));$password=(string)($_POST['password']??'');
if(!filter_var($email,FILTER_VALIDATE_EMAIL)||$password===''){echo 'Sorry, your email or password is incorrect';exit;}
$user=app_auth_user($dbh,$email,$password,true,false);
echo $user?'Success':'Sorry, your email or password is incorrect';
