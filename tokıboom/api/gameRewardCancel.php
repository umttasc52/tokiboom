<?php
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__ . '/../includes/config.php';
require_once __DIR__ . '/../includes/user-auth.php';
require_once __DIR__ . '/../includes/game-reward.php';
if ($_SERVER['REQUEST_METHOD'] !== 'POST') { http_response_code(405); header('Allow: POST'); app_game_reward_json(['error'=>'POST required']); exit; }
$email=strtolower(trim((string)($_POST['email']??''))); $password=(string)($_POST['password']??''); $token=strtolower(trim((string)($_POST['attempt_token']??'')));
if(!filter_var($email,FILTER_VALIDATE_EMAIL)||($password===''&&!app_request_has_access_token())||!preg_match('/^[a-f0-9]{64}$/',$token)){http_response_code(400);app_game_reward_json(['error'=>'Invalid cancellation request']);exit;}
try {
 $dbh->beginTransaction(); $user=app_auth_user($dbh,$email,$password,true,true);
 if(!$user){$dbh->rollBack();http_response_code(401);app_game_reward_json(['error'=>'Authentication failed']);exit;}
 $hash=hash('sha256',$token); $q=$dbh->prepare('SELECT id,status FROM game_reward_attempts WHERE user_id=:uid AND token_hash=:token FOR UPDATE');
 $q->execute(['uid'=>$user->id,'token'=>$hash]); $attempt=$q->fetch(PDO::FETCH_OBJ);
 if(!$attempt){$dbh->rollBack();http_response_code(404);app_game_reward_json(['error'=>'Reward attempt not found']);exit;}
 if($attempt->status==='claimed'){$dbh->rollBack();http_response_code(409);app_game_reward_json(['error'=>'A claimed reward cannot be cancelled']);exit;}
 if($attempt->status==='started'){$u=$dbh->prepare("UPDATE game_reward_attempts SET status='cancelled' WHERE id=:id AND status='started'");$u->execute(['id'=>$attempt->id]);}
 $dbh->commit(); app_game_reward_json(['status'=>'cancelled']);
} catch(Throwable $e) { if($dbh->inTransaction())$dbh->rollBack(); error_log('Game reward cancellation failed: '.$e->getMessage()); http_response_code(503); app_game_reward_json(['error'=>'Reward service unavailable; database migration may be required']); }
