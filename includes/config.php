<?php
declare(strict_types=1);
define('DB_HOST', getenv('DB_HOST') ?: 'localhost');
define('DB_USER', getenv('DB_USER') ?: 'name');
define('DB_PASS', getenv('DB_PASS') ?: 'pass');
define('DB_NAME', getenv('DB_NAME') ?: 'name');
try {
 $dbh=new PDO('mysql:host='.DB_HOST.';dbname='.DB_NAME.';charset=utf8mb4',DB_USER,DB_PASS,[
  PDO::ATTR_ERRMODE=>PDO::ERRMODE_EXCEPTION,PDO::ATTR_DEFAULT_FETCH_MODE=>PDO::FETCH_OBJ,
  PDO::ATTR_EMULATE_PREPARES=>false,PDO::ATTR_STRINGIFY_FETCHES=>false
 ]);
} catch(PDOException $e) { error_log('DB connection failed: '.$e->getMessage()); http_response_code(503); exit('Service temporarily unavailable.'); }
