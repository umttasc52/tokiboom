<?php
require_once __DIR__.'/../includes/admin-security.php';require_once __DIR__.'/../includes/config.php';admin_require_login();

if($_SERVER['REQUEST_METHOD']==='POST'){
    admin_verify_csrf();
    $id=filter_input(INPUT_POST,'id',FILTER_VALIDATE_INT);
    $act=(string)($_POST['action']??'');
    if($id&&$act==='delete'){
        $dbh->beginTransaction();
        try{
            $q=$dbh->prepare('SELECT id,email,mocions FROM users WHERE id=:id FOR UPDATE');
            $q->execute(['id'=>$id]);
            $u=$q->fetch(PDO::FETCH_OBJ);
            if($u){
                $pending=$dbh->prepare('SELECT id FROM payments WHERE confirm=0 AND (user_id=:uid OR (user_id IS NULL AND sender=:email)) LIMIT 1 FOR UPDATE');
                $pending->execute(['uid'=>$id,'email'=>$u->email]);
                if($pending->fetch()){
                    $dbh->commit();
                    $_SESSION['admin_notice']='User cannot be deleted while a withdrawal request is pending. Reject/refund or mark it paid first.';
                }else{
                    $dbh->prepare('INSERT INTO deleteduser(email) VALUES(:email)')->execute(['email'=>$u->email]);
                    $dbh->prepare("INSERT INTO account_ledger(user_id,event_type,direction,amount,reference_type,reference_id,idempotency_key,actor,reason) VALUES(:uid,'account_deletion','info',0,'user',:uid2,:key,:actor,'Admin deleted account')")
                        ->execute(['uid'=>$id,'uid2'=>$id,'key'=>'account-deletion:'.$id.':'.bin2hex(random_bytes(8)),'actor'=>(string)$_SESSION['alogin']]);
                    $dbh->prepare("INSERT INTO admin_audit_log(admin_username,action,entity_type,entity_id,details) VALUES(:admin,'user_deleted','user',:id,'Account deleted; payment/ledger history retained')")
                        ->execute(['admin'=>(string)$_SESSION['alogin'],'id'=>$id]);
                    $dbh->prepare('DELETE FROM users WHERE id=:id')->execute(['id'=>$id]);
                    $dbh->commit();
                    $_SESSION['admin_notice']='User deleted. Payment and balance history were retained.';
                }
            }else{$dbh->commit();}
        }catch(Throwable $e){
            if($dbh->inTransaction())$dbh->rollBack();
            error_log('User delete failed: '.$e->getMessage());
            $_SESSION['admin_notice']='User could not be deleted.';
        }
    }elseif($id&&$act==='status'){
        $st=filter_input(INPUT_POST,'status',FILTER_VALIDATE_INT);
        if($st===0||$st===1){
            try{
                $dbh->beginTransaction();
                $dbh->prepare('UPDATE users SET status=:status WHERE id=:id')->execute(['status'=>$st,'id'=>$id]);
                $dbh->prepare("INSERT INTO admin_audit_log(admin_username,action,entity_type,entity_id,details) VALUES(:admin,'user_status_changed','user',:id,:details)")
                    ->execute(['admin'=>(string)$_SESSION['alogin'],'id'=>$id,'details'=>$st===1?'User enabled':'User disabled']);
                $dbh->commit();
            }catch(Throwable $e){
                if($dbh->inTransaction())$dbh->rollBack();
                error_log('User status update failed: '.$e->getMessage());
                $_SESSION['admin_notice']='User status could not be updated.';
            }
        }
    }
    header('Location: users-list.php');exit;
}
$notice=(string)($_SESSION['admin_notice']??'');unset($_SESSION['admin_notice']);$limit=30;$rawPage=$_GET['page']??1;$validatedPage=is_scalar($rawPage)?filter_var((string)$rawPage,FILTER_VALIDATE_INT):false;$page=($validatedPage!==false&&$validatedPage!==null)?(int)$validatedPage:1;if($page<1)$page=1;$search=trim((string)($_GET['q']??''));$where='';$params=[];if($search!==''){$where=' WHERE name LIKE :qname OR email LIKE :qemail';$params['qname']='%'.$search.'%';$params['qemail']='%'.$search.'%';}$c=$dbh->prepare('SELECT COUNT(*) FROM users'.$where);$c->execute($params);$total=(int)$c->fetchColumn();$pages=max(1,(int)ceil($total/$limit));$page=min($page,$pages);$off=(int)(($page-1)*$limit);$q=$dbh->prepare('SELECT id,name,email,mocions,level,deviceinfo,status FROM users'.$where.' ORDER BY id DESC LIMIT :o,:l');foreach($params as $k=>$v)$q->bindValue(':'.$k,$v);$q->bindValue(':o',$off,PDO::PARAM_INT);$q->bindValue(':l',$limit,PDO::PARAM_INT);$q->execute();$rows=$q->fetchAll();
?><!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Users - <?php echo admin_h(admin_app_name($dbh)); ?></title><link rel="stylesheet" href="assets/bootstrap/css/bootstrap.min.css">    <link rel="stylesheet" href="assets/css/admin-responsive.css?v=<?php echo is_file(__DIR__ . '/assets/css/admin-responsive.css') ? (string) filemtime(__DIR__ . '/assets/css/admin-responsive.css') : '1'; ?>">
</head><body><div id="wrapper"><?php include('../includes/leftbar.php'); ?><div class="container-fluid"><h3 class="mb-4">Users · <?php echo $total; ?></h3><?php if($notice!==''): ?><div class="alert alert-info"><?php echo admin_h($notice); ?></div><?php endif; ?><div class="card"><div class="card-body"><form class="row g-2 mb-3" method="get"><div class="col-md-8"><input class="form-control" name="q" value="<?php echo admin_h($search); ?>" placeholder="Search name or email"></div><div class="col-md-4"><button class="btn btn-primary">Search</button> <a class="btn btn-outline-secondary" href="users-list.php">Reset</a></div></form><div class="table-responsive"><table class="table table-striped align-middle"><thead><tr><th>ID</th><th>Name</th><th>Email</th><th>Points</th><th>Level</th><th>Device</th><th>Status</th><th>Actions</th></tr></thead><tbody><?php foreach($rows as $u): ?><tr><td><?php echo (int)$u->id; ?></td><td><?php echo admin_h($u->name); ?></td><td><?php echo admin_h($u->email); ?></td><td><?php echo admin_h($u->mocions); ?></td><td><?php echo admin_h($u->level); ?></td><td class="device-cell"><?php echo admin_h($u->deviceinfo); ?></td><td><?php echo (int)$u->status===1?'Active':'Disabled'; ?></td><td><a class="btn btn-sm btn-outline-primary mb-1" href="edit-user.php?edit=<?php echo (int)$u->id; ?>">Edit</a><form method="post" class="d-inline"><?php echo admin_csrf_field(); ?><input type="hidden" name="id" value="<?php echo (int)$u->id; ?>"><input type="hidden" name="action" value="status"><input type="hidden" name="status" value="<?php echo (int)$u->status===1?0:1; ?>"><button class="btn btn-sm btn-outline-warning mb-1"><?php echo (int)$u->status===1?'Disable':'Enable'; ?></button></form><form method="post" class="d-inline" data-confirm="Delete this user?"><?php echo admin_csrf_field(); ?><input type="hidden" name="id" value="<?php echo (int)$u->id; ?>"><input type="hidden" name="action" value="delete"><button class="btn btn-sm btn-outline-danger mb-1">Delete</button></form></td></tr><?php endforeach; ?><?php if(!$rows): ?><tr><td colspan="8" class="text-center">No users found.</td></tr><?php endif; ?></tbody></table></div><ul class="pagination"><?php for($p=max(1,$page-3);$p<=min($pages,$page+3);$p++): ?><li class="page-item <?php echo $p===$page?'active':''; ?>"><a class="page-link" href="?page=<?php echo $p; ?>&q=<?php echo rawurlencode($search); ?>"><?php echo $p; ?></a></li><?php endfor; ?></ul></div></div></div></div></div>
</div>
</body></html>
