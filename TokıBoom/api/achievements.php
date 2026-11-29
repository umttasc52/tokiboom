<?php
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__.'/../includes/config.php';require_once __DIR__.'/../includes/user-auth.php';
if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    header('Allow: POST');
    echo 'POST required';
    exit;
}

$email=strtolower(trim((string)($_POST['email']??'')));$password=(string)($_POST['password']??'');$action=(string)($_POST['action']??'');
if(!filter_var($email,FILTER_VALIDATE_EMAIL)||$password===''){http_response_code(401);echo 'Sorry, your email or password is incorrect';exit;}
$u=app_auth_user($dbh,$email,$password,true,false);if(!$u){http_response_code(401);echo 'Sorry, your email or password is incorrect';exit;}
if($action==='Get'){echo 'N1'.($u->achiev_1??'0').'N2'.'M1'.($u->achiev_2??'0').'M2'.'E1'.($u->achiev_3??'0').'E2';exit;}
if($action==='Set'){$id=(int)($_POST['achID']??0);$col=[1=>'achiev_1',2=>'achiev_2',3=>'achiev_3'][$id]??null;if(!$col){http_response_code(400);echo 'Null';exit;}$q=$dbh->prepare('UPDATE users SET '.$col.'=1 WHERE id=:id');$q->execute(['id'=>$u->id]);echo 'Done';exit;}
http_response_code(400);echo 'Invalid action';
