<?php
declare(strict_types=1);
require_once __DIR__ . '/error-logger.php';
if(session_status()!==PHP_SESSION_ACTIVE){
 ini_set('session.use_strict_mode','1');
 $https=isset($_SERVER['HTTPS'])&&$_SERVER['HTTPS']!==''&&strtolower((string)$_SERVER['HTTPS'])!=='off';
 session_set_cookie_params(['lifetime'=>0,'path'=>'/','secure'=>$https,'httponly'=>true,'samesite'=>'Lax']); session_start();
}
function admin_h($v):string{return htmlspecialchars((string)$v,ENT_QUOTES|ENT_SUBSTITUTE,'UTF-8');}
function admin_csrf_token():string{if(empty($_SESSION['admin_csrf']))$_SESSION['admin_csrf']=bin2hex(random_bytes(32));return $_SESSION['admin_csrf'];}
function admin_csrf_field():string{return '<input type="hidden" name="csrf_token" value="'.admin_h(admin_csrf_token()).'">';}
function admin_verify_csrf():void{$s=$_SESSION['admin_csrf']??'';$p=$_POST['csrf_token']??'';if(!is_string($s)||$s===''||!is_string($p)||!hash_equals($s,$p)){http_response_code(403);exit('Invalid or expired request token. Refresh and retry.');}}
function admin_require_login():void{if(empty($_SESSION['alogin'])||!is_string($_SESSION['alogin'])){header('Location: login.php');exit;}}

function admin_app_name(PDO $dbh):string{try{$q=$dbh->query('SELECT name FROM frontend WHERE id=1 LIMIT 1');$v=$q?$q->fetchColumn():false;return is_string($v)&&trim($v)!==''?trim($v):'Admin';}catch(Throwable $e){error_log('Admin app name lookup failed: '.$e->getMessage());return 'Admin';}}
