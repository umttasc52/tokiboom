<?php
require_once __DIR__ . '/../includes/error-logger.php';
require_once __DIR__ . '/../includes/error-logger.php';
include('../includes/config.php');

$appVersion = $_POST['versionName'];

$sql = "SELECT * from settings;";
		$query = $dbh -> prepare($sql);
		$query->execute();
		$result=$query->fetch(PDO::FETCH_OBJ);
		
		$SqlAppVersion = $result->appVersion;
		
		if ($SqlAppVersion == $appVersion)
		{
		    echo "No Update";
		}
		else {
		    echo "Update the app: ".$appVersion;
		}

?>