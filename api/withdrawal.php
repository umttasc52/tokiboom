<?php
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__.'/../includes/config.php';require_once __DIR__.'/../includes/user-auth.php';
if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    header('Allow: POST');
    echo 'POST required';
    exit;
}

$email=strtolower(trim((string)($_POST['email']??'')));$password=(string)($_POST['password']??'');$method=trim((string)($_POST['method']??''));
if(!filter_var($email,FILTER_VALIDATE_EMAIL)||$password===''||$method===''||strlen($method)>200){echo 'Sorry, your email or password is incorrect';exit;}
try{$dbh->beginTransaction();$u=app_auth_user($dbh,$email,$password,true,true);if(!$u){$dbh->rollBack();echo 'Sorry, your email or password is incorrect';exit;}
$settings=$dbh->query('SELECT withMin FROM settings ORDER BY id LIMIT 1')->fetch(PDO::FETCH_OBJ);$min=(int)($settings->withMin??0);$balance=max(0,(int)$u->mocions);
if($min<=0){$dbh->rollBack();echo 'Withdrawal settings unavailable';exit;}if($balance<$min){$dbh->rollBack();echo 'You need more Points';exit;}
$pending=$dbh->prepare('SELECT id FROM payments WHERE sender=:e AND confirm=0 LIMIT 1');$pending->execute(['e'=>$email]);if($pending->fetch()){$dbh->rollBack();echo 'Request already pending';exit;}
$newBalance=$balance-$min;$dbh->prepare('INSERT INTO payments(sender,method,mocions,confirm) VALUES(:e,:m,:p,0)')->execute(['e'=>$email,'m'=>$method,'p'=>(string)$min]);$dbh->prepare('INSERT INTO notification(notiuser,notireciver,notitype) VALUES(:u,:r,:t)')->execute(['u'=>$email,'r'=>'Admin','t'=>'Payment Request']);$dbh->prepare('UPDATE users SET mocions=:b WHERE id=:id')->execute(['b'=>(string)$newBalance,'id'=>$u->id]);$dbh->commit();echo 'Request Send';
}catch(Throwable $e){if($dbh->inTransaction())$dbh->rollBack();error_log('Withdrawal request failed: '.$e->getMessage());http_response_code(500);echo 'Server error';}
