<?php
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__.'/../includes/config.php';require_once __DIR__.'/../includes/user-auth.php';
if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    header('Allow: POST');
    echo 'POST required';
    exit;
}

$email=strtolower(trim((string)($_POST['user']??'')));$password=(string)($_POST['password']??'');$title=trim((string)($_POST['title']??''));$message=trim((string)($_POST['message']??''));
if(!filter_var($email,FILTER_VALIDATE_EMAIL)||$password===''||$title===''||$message===''||strlen($title)>100||strlen($message)>500){http_response_code(400);echo 'Invalid feedback';exit;}
$u=app_auth_user($dbh,$email,$password,true,false);if(!$u){http_response_code(401);echo 'Sorry, your email or password is incorrect';exit;}
try{$dbh->beginTransaction();$dbh->prepare('INSERT INTO feedback(sender,receiver,title,feedbackdata) VALUES(:u,\'Admin\',:t,:m)')->execute(['u'=>$email,'t'=>$title,'m'=>$message]);$dbh->prepare('INSERT INTO notification(notiuser,notireciver,notitype) VALUES(:u,\'Admin\',\'Sent Feedback\')')->execute(['u'=>$email]);$dbh->commit();echo 'Feedback Send';}catch(Throwable $e){if($dbh->inTransaction())$dbh->rollBack();error_log('Feedback submit failed: '.$e->getMessage());http_response_code(500);echo 'Server error';}
