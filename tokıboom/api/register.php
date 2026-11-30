<?php
header('Content-Type: text/plain; charset=utf-8');
header('Cache-Control: no-store');
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__.'/../includes/config.php';
if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    header('Allow: POST');
    echo 'POST required';
    exit;
}

$name=trim((string)($_POST['name']??''));$email=strtolower(trim((string)($_POST['email']??'')));$password=(string)($_POST['password']??'');$device=trim((string)($_POST['deviceinfo']??''));
$nameCharacterCount=preg_match_all('/./us',$name);if($name===''||$nameCharacterCount===false||$nameCharacterCount>50||!filter_var($email,FILTER_VALIDATE_EMAIL)||strlen($email)>254||strlen($password)<6||strlen($device)>120){http_response_code(400);echo 'Invalid registration details';exit;}
$q=$dbh->prepare('SELECT id FROM users WHERE email=:e LIMIT 1');$q->execute(['e'=>$email]);if($q->fetch()){echo 'This email is already used!';exit;}
try{$dbh->beginTransaction();$dbh->prepare('INSERT INTO users(name,email,password,mocions,deviceinfo,level,status) VALUES(:n,:e,:p,\'0\',:d,\'1\',1)')->execute(['n'=>$name,'e'=>$email,'p'=>password_hash($password,PASSWORD_DEFAULT),'d'=>$device]);$dbh->prepare('INSERT INTO notification(notiuser,notireciver,notitype) VALUES(:u,\'Admin\',\'Create Account\')')->execute(['u'=>$email]);$dbh->commit();echo 'Registration Successful!';}catch(Throwable $e){if($dbh->inTransaction())$dbh->rollBack();if($e instanceof PDOException){$sqlState=(string)$e->getCode();$driverCode=(int)($e->errorInfo[1]??0);if($driverCode===1062){echo 'This email is already used!';exit;}}error_log('Registration failed: '.$e->getMessage());http_response_code(500);echo 'Something went wrong. Please try again';}
