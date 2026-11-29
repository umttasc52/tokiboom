<?php
declare(strict_types=1);
?><!doctype html>
<html lang="tr">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <meta name="theme-color" content="#111827">
  <meta name="description" content="TokıBoom — Candy Match 3 oyununa ait resmi web sitesi.">
  <title>TokıBoom | Candy Match 3</title>
  <style>
    :root{color-scheme:dark;--bg:#0b1020;--panel:#151d31;--text:#f8fafc;--muted:#aab6ca;--accent:#8b5cf6;--accent2:#ec4899}
    *{box-sizing:border-box}body{margin:0;min-height:100vh;display:grid;place-items:center;padding:24px;background:radial-gradient(ellipse at top,#25234b 0%,var(--bg) 58%);font-family:system-ui,-apple-system,Segoe UI,Roboto,Arial,sans-serif;color:var(--text)}
    main{width:min(100%,680px);padding:clamp(28px,7vw,56px);text-align:center;background:rgba(21,29,49,.94);border:1px solid #ffffff18;border-radius:28px;box-shadow:0 24px 80px #0007}
    .logo{width:76px;height:76px;margin:0 auto 20px;display:grid;place-items:center;border-radius:22px;background:linear-gradient(135deg,var(--accent),var(--accent2));font-size:38px}
    h1{margin:0;font-size:clamp(34px,8vw,52px);letter-spacing:-1.5px}h1 span{color:#c4b5fd}
    .tag{margin:12px 0 0;color:var(--muted);font-size:18px}.description{max-width:470px;margin:22px auto 30px;color:#d5dbea;line-height:1.7}
    nav{display:flex;flex-wrap:wrap;justify-content:center;gap:12px}.btn{display:inline-block;padding:12px 19px;border-radius:12px;text-decoration:none;font-weight:650;color:white;background:linear-gradient(120deg,var(--accent),#6d5ce7)}.btn.secondary{background:#26334d;border:1px solid #ffffff20}
    footer{margin-top:34px;color:#8290a8;font-size:13px}a:focus-visible{outline:3px solid #f9a8d4;outline-offset:3px}
  </style>
</head>
<body>
  <main>
    <div class="logo" aria-hidden="true">🍬</div>
    <h1>Tokı<span>Boom</span></h1>
    <p class="tag">Candy Match 3</p>
    <p class="description">TokıBoom'un resmi web sayfasına hoş geldin. Oyunla ilgili destek, gizlilik ve hesap işlemleri için aşağıdaki bağlantıları kullanabilirsin.</p>
    <nav aria-label="Bağlantılar">
      <a class="btn" href="privacy_policy.php">Gizlilik Politikası</a>
      <a class="btn secondary" href="mailto:umttasc@gmail.com">Destek: umttasc@gmail.com</a>
      <a class="btn secondary" href="admin/index.php">Yönetici Girişi</a>
    </nav>
    <footer>© <?php echo date('Y'); ?> TokıBoom. Tüm hakları saklıdır.</footer>
  </main>
</body>
</html>
