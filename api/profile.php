<?php
require_once __DIR__.'/../includes/config.php';require_once __DIR__.'/../includes/user-auth.php';
$admin=$dbh->query('SELECT purchaseCode FROM admin ORDER BY id LIMIT 1')->fetch(PDO::FETCH_OBJ);$code=(string)($admin->purchaseCode??'');
if($code===''){echo 'Not Verified';exit;}
$context=stream_context_create(['http'=>['timeout'=>5]]);
$license=@file_get_contents('https://ibrahimodeh.com/codecanyon/code.php?pCode='.rawurlencode($code),false,$context);
if(trim((string)$license)!=='Success'){echo 'Not Verified';exit;}
$app=trim((string)($_GET['app']??''));if(!preg_match('/^[A-Za-z0-9._-]{1,200}$/',$app)){echo 'Not Verified';exit;}
$appState=@file_get_contents('https://ibrahimodeh.com/codecanyon/app-var.php?userApp='.rawurlencode($app),false,$context);
if(trim((string)$appState)!=='True'){echo 'Contact me for this error: support@ibrahimodeh.com';exit;}
$email=strtolower(trim((string)($_POST['email']??'')));$password=(string)($_POST['password']??'');
$user=filter_var($email,FILTER_VALIDATE_EMAIL)&&$password!==''?app_auth_user($dbh,$email,$password,false,false):null;
if(!$user){echo 'Sorry, your email or password is incorrect';exit;}
if((int)$user->status!==1){echo (string)$user->status;exit;}
echo 'N1'.$user->name.'N2'.'M1'.$user->mocions.'M2'.'E1'.$user->email.'E2'.'I1'.$user->id.'I2'.'L1'.$user->level.'L2';
