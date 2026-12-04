<?php
declare(strict_types=1);
?><!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="robots" content="noindex,follow">
<meta name="theme-color" content="#0b1020">
<title>Delete Account | TokıBoom</title>
<style>
*{box-sizing:border-box}body{margin:0;min-height:100vh;padding:24px;background:#0b1020;color:#e8eef9;font:16px/1.6 system-ui,-apple-system,"Segoe UI",sans-serif;display:grid;place-items:center}
main{width:min(100%,520px);padding:30px;border:1px solid #ffffff20;border-radius:24px;background:linear-gradient(155deg,#172238,#121a2d);box-shadow:0 20px 60px #0006}
h1{margin:0 0 8px;font-size:30px;color:#fff}p{color:#cbd6e8}.muted{color:#9aa9c2;font-size:14px}
label{display:block;margin:18px 0 6px;font-weight:600}input{width:100%;padding:14px;border:1px solid #53627b;border-radius:12px;background:#0b1020;color:#fff;font:inherit}
button{width:100%;margin-top:22px;padding:14px;border:0;border-radius:12px;background:#8b42ef;color:white;font-weight:700;font-size:16px}
button:disabled{opacity:.6}#result{display:none;margin-top:18px;padding:14px;border-radius:12px;background:#ffffff12;overflow-wrap:anywhere}.links a{color:#bca5ff}
</style>
</head>
<body>
<main>
<h1>Delete your TokıBoom account</h1>
<p>Enter the email address and password for your TokıBoom account. We will verify your credentials and submit an account deletion request.</p>
<p class="muted">If your account has a pending withdrawal request, it cannot be deleted until that request is resolved. Contact umttasc@gmail.com for assistance.</p>
<form id="deleteForm">
<label for="email">Email address</label>
<input id="email" name="email" type="email" autocomplete="username" maxlength="254" required>
<label for="password">Account password</label>
<input id="password" name="password" type="password" autocomplete="current-password" required>
<button id="submit" type="submit">Request account deletion</button>
</form>
<div id="result" role="status" aria-live="polite"></div>
<p class="muted">When an eligible request is completed, your account record is deleted and active sessions are revoked. Certain transaction, accounting, security, fraud-prevention and audit records may be retained where necessary or required by law. See our <span class="links"><a href="privacy_policy.php">Privacy Policy</a></span> for details.</p>
<p class="muted">Need help? Contact <a href="mailto:umttasc@gmail.com">umttasc@gmail.com</a>.</p>
</main>
<script>
const form=document.getElementById('deleteForm');
const button=document.getElementById('submit');
const result=document.getElementById('result');
const messages={
 authentication_failed:'The email address or password is incorrect. Please check your details and try again.',
 pending_withdrawal:'Your account has a pending withdrawal request. Please contact support or wait until it is resolved before requesting deletion.',
 invalid_request:'Please enter a valid email address.',
 account_deletion_failed:'We could not complete the deletion request. Please contact support.',
 method_not_allowed:'The request could not be processed. Please try again.'
};
form.addEventListener('submit',async event=>{
 event.preventDefault();
 button.disabled=true;button.textContent='Submitting…';result.style.display='block';result.textContent='Verifying your account…';
 try{
  const body=new URLSearchParams(new FormData(form));
  const response=await fetch('api/delete-account.php',{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded;charset=UTF-8','Accept':'application/json'},body,credentials:'same-origin'});
  const data=await response.json();
  if(response.ok&&data.status==='success'){
   form.reset();
   result.textContent='Your TokıBoom account has been deleted successfully. You can close this page.';
  }else{
   result.textContent=messages[data.error]||'We could not process your request. Please contact umttasc@gmail.com.';
  }
 }catch(error){
  result.textContent='A connection error occurred. Please try again or contact umttasc@gmail.com.';
 }finally{
  button.disabled=false;button.textContent='Request account deletion';
 }
});
</script>
</body>
</html>
