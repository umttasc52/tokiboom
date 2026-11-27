<?php
require_once __DIR__.'/../includes/admin-security.php';require_once __DIR__.'/../includes/config.php';admin_require_login();
function appName($dbh){$r=$dbh->query('SELECT name FROM frontend LIMIT 1')->fetch();echo admin_h($r->name??'Admin');}
$q=$dbh->prepare('SELECT purchaseCode,api_key,app_url FROM admin WHERE username=:n LIMIT 1');$q->execute(['n'=>$_SESSION['alogin']]);$current=$q->fetch();if(!$current){http_response_code(404);exit('Admin record not found');}
$msg='';$err='';
if($_SERVER['REQUEST_METHOD']==='POST'){
 admin_verify_csrf();$newCode=trim((string)($_POST['purchaseCode']??''));$url=trim((string)($_POST['app_url']??''));$key=trim((string)($_POST['api_key']??''));
 if($url==='')$url=(string)($current->app_url??'');if($key==='')$key=(string)($current->api_key??'');$code=$newCode!==''?$newCode:(string)($current->purchaseCode??'');
 if($code==='')$err='Enter a purchase code before verifying.';
 elseif($url!==''&&!filter_var($url,FILTER_VALIDATE_URL))$err='Please enter a valid App URL.';
 else{
  $verified=true;
  if($newCode!==''){$ctx=stream_context_create(['http'=>['timeout'=>5]]);$response=@file_get_contents('https://ibrahimodeh.com/codecanyon/code.php?pCode='.rawurlencode($newCode),false,$ctx);$verified=trim((string)$response)==='Success';}
  if(!$verified)$err='Purchase code could not be verified. The saved code was not changed.';
  else{$save=$dbh->prepare('UPDATE admin SET purchaseCode=:c,app_url=:u,api_key=:k WHERE username=:n');$save->execute(['c'=>$code,'u'=>$url,'k'=>$key,'n'=>$_SESSION['alogin']]);$current->app_url=$url;$msg=$newCode!==''?'Purchase code verified and settings saved.':'Settings saved; existing purchase code kept.';}
 }
}
?><!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Purchase Verification - <?php appName($dbh); ?></title><link rel="stylesheet" href="assets/bootstrap/css/bootstrap.min.css"><link rel="stylesheet" href="assets/fonts/fontawesome-all.min.css"><link rel="stylesheet" href="assets/css/Login-Form-Clean.css"></head><body><div id="wrapper"><?php include('../includes/leftbar.php'); ?><div class="container-fluid"><h3 class="mb-4">Purchase Verification / API Settings</h3><?php if($msg): ?><div class="alert alert-success"><?php echo admin_h($msg); ?></div><?php endif; ?><?php if($err): ?><div class="alert alert-danger"><?php echo admin_h($err); ?></div><?php endif; ?><div class="card"><div class="card-body"><form method="post"><?php echo admin_csrf_field(); ?><div class="mb-3"><label class="form-label">Purchase code</label><input class="form-control" name="purchaseCode" type="password" autocomplete="new-password" placeholder="Enter new code to verify"><small class="text-muted">Leave blank to keep the currently saved purchase code.</small></div><div class="mb-3"><label class="form-label">App / Play Store URL</label><input class="form-control" name="app_url" type="url" value="<?php echo admin_h($current->app_url??''); ?>"></div><div class="mb-3"><label class="form-label">API key (optional)</label><input class="form-control" name="api_key" type="password" autocomplete="new-password" placeholder="Leave blank to keep current key"></div><button class="btn btn-primary" type="submit">Verify & Save</button></form></div></div></div></div></body></html>
