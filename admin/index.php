<?php
require_once __DIR__.'/../includes/admin-security.php';
if(!empty($_SESSION['alogin'])){header('Location: dashboard.php');}else{header('Location: login.php');}exit;
