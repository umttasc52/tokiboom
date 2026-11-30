<?php
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__.'/../includes/config.php';
require_once __DIR__.'/../includes/user-auth.php';
header('Cache-Control: no-store, private');
if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    header('Allow: POST');
    echo 'POST required';
    exit;
}


// App license/purchase verification has been retired.
// Keep profile authentication and account-status checks intact.
$email=strtolower(trim((string)($_POST['email']??'')));
$password=(string)($_POST['password']??'');
$user=filter_var($email,FILTER_VALIDATE_EMAIL)&&$password!==''?app_auth_user($dbh,$email,$password,false,false):null;
if(!$user){http_response_code(401);header('Content-Type: text/plain; charset=utf-8');echo 'AUTH_ERROR';exit;}
if((int)$user->status!==1){echo (string)$user->status;exit;}
echo 'N1'.$user->name.'N2'.'M1'.$user->mocions.'M2'.'E1'.$user->email.'E2'.'I1'.$user->id.'I2'.'L1'.$user->level.'L2';
