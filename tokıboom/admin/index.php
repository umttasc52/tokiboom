<?php
require_once __DIR__ . '/../includes/admin-security.php';

$destination = !empty($_SESSION['alogin'])
    ? 'dashboard.php'
    : 'login.php';

header('Location: ' . $destination);
exit;
