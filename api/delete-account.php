<?php
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__.'/../includes/config.php';require_once __DIR__.'/../includes/user-auth.php';
if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    header('Allow: POST');
    echo 'POST required';
    exit;
}

$email=strtolower(trim((string)($_POST['email']??'')));$password=(string)($_POST['password']??'');
if(!filter_var($email,FILTER_VALIDATE_EMAIL)||$password===''){http_response_code(400);echo 'Invalid request';exit;}
try{$dbh->beginTransaction();$u=app_auth_user($dbh,$email,$password,false,true);if(!$u){$dbh->rollBack();http_response_code(401);echo 'Sorry, your email or password is incorrect';exit;}$dbh->prepare('INSERT INTO deleteduser(email) VALUES(:e)')->execute(['e'=>$u->email]);$dbh->prepare('DELETE FROM users WHERE id=:id')->execute(['id'=>$u->id]);$dbh->commit();echo 'Account Deleted Successfully';}catch(Throwable $e){if($dbh->inTransaction())$dbh->rollBack();error_log('Account deletion failed: '.$e->getMessage());http_response_code(500);echo 'Error deleting account.';}
