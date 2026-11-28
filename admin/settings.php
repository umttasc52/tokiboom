<?php
require_once __DIR__.'/../includes/admin-security.php';
require_once __DIR__.'/../includes/config.php';
admin_require_login();
error_reporting(E_ALL & ~E_NOTICE);
$msg = ''; // Initialize feedback before rendering.
$msgType = 'success';
$formValues = [];

if(strlen($_SESSION['alogin'])==0)
	{	
header('location:index.php');
}
else{
    
    
    function appName($dbh)
    {
        $query = $dbh->prepare('SELECT name FROM frontend WHERE id=1 LIMIT 1');
        $query->execute();
        $result = $query->fetch(PDO::FETCH_OBJ);
        echo admin_h($result->name ?? 'Admin');
    }
    
	
if (isset($_POST['submit'])) {
    admin_verify_csrf();

    $fieldLimits = [
        'withdrawalName' => 150,
        'withdrawalMethod' => 200,
        'pointsConvert' => 300,
        'note' => 500,
        'minPoints' => 100,
        'appVersion' => 50,
    ];
    $formValues = [];
    $errors = [];

    foreach ($fieldLimits as $field => $maxLength) {
        $raw = $_POST[$field] ?? '';
        if (!is_string($raw)) {
            $errors[] = 'Invalid settings value.';
            $raw = '';
        }
        $formValues[$field] = trim($raw);
        if ($formValues[$field] === '' || strlen($formValues[$field]) > $maxLength) {
            $errors[] = 'All fields are required and must be within their allowed length.';
        }
    }

    $minPoints = $formValues['minPoints'] ?? '';
    if (!preg_match('/^\\d{1,15}$/', $minPoints) || (int) $minPoints < 1) {
        $errors[] = 'Minimum withdrawal must be a positive whole number.';
    }

    $appVersion = $formValues['appVersion'] ?? '';
    if ($appVersion !== '' && !preg_match('/^[A-Za-z0-9][A-Za-z0-9._+-]{0,49}$/', $appVersion)) {
        $errors[] = 'App version may contain letters, numbers, dots, underscores, plus signs and hyphens only.';
    }

    // Android receives this setting as a legacy text protocol; keep its exact
    // "10000 points = $1.0" shape while validating both numeric sides.
    $conversionParts = [];
    if (!preg_match('/^([1-9][0-9]{0,14})\s*points\s*=\s*\$([1-9][0-9]*(?:\.[0-9]{1,4})?)$/i', $formValues['pointsConvert'] ?? '', $conversionParts)
        || (float)($conversionParts[2] ?? 0) <= 0) {
        $errors[] = 'Points Convert must use a format like 10000 points = $1.0.';
    }

    if ($errors) {
        $msgType = 'danger';
        $msg = implode(' ', array_unique($errors));
    } else {
        try {
            $dbh->beginTransaction();
            $exists = $dbh->prepare('SELECT id FROM settings WHERE id=1 FOR UPDATE');
            $exists->execute();
            if (!$exists->fetch()) {
                throw new RuntimeException('Required settings row id=1 is missing.');
            }
            $sql = 'UPDATE settings SET withName=:withdrawalName, withMethod=:withdrawalMethod,
                    withNote=:note, pointsConv=:pointsConvert, appVersion=:appVersion, withMin=:minPoints
                    WHERE id=1';
            $query = $dbh->prepare($sql);
            $query->execute([
                'withdrawalName' => $formValues['withdrawalName'],
                'withdrawalMethod' => $formValues['withdrawalMethod'],
                'note' => $formValues['note'],
                'pointsConvert' => $formValues['pointsConvert'],
                'appVersion' => $formValues['appVersion'],
                'minPoints' => $formValues['minPoints'],
            ]);
            $dbh->commit();
            $msg = 'Settings updated successfully.';
        } catch (Throwable $e) {
            if ($dbh->inTransaction()) $dbh->rollBack();
            error_log('App settings update failed: ' . $e->getMessage());
            $msgType = 'danger';
            $msg = 'Settings could not be saved. Required database settings row may be missing.';
        }
    }
}
?>

<!DOCTYPE html>
<html>

<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0, shrink-to-fit=no">
    <title>App Settings - <?php appName($dbh); ?></title>
    <link rel="stylesheet" href="assets/bootstrap/css/bootstrap.min.css">
    <link rel="stylesheet" href="https://fonts.googleapis.com/css?family=Nunito:200,200i,300,300i,400,400i,600,600i,700,700i,800,800i,900,900i">
    <link rel="stylesheet" href="assets/fonts/fontawesome-all.min.css">
    <link rel="stylesheet" href="assets/fonts/font-awesome.min.css">
    <link rel="stylesheet" href="assets/fonts/fontawesome5-overrides.min.css">
    </head>

<body>
    <?php
        $query = $dbh->prepare('SELECT * FROM settings WHERE id=1 LIMIT 1');
        $query->execute();
        $result = $query->fetch(PDO::FETCH_OBJ);
        if (!$result) {
            $result = (object) ['withName'=>'','withMethod'=>'','pointsConv'=>'','withNote'=>'','withMin'=>'','appVersion'=>''];
        }
?>
    <div id="wrapper">
        <?php include('../includes/leftbar.php');?>
                <div class="container-fluid">
                    <h3 class="text-dark mb-4">App Settings</h3>
                    <div class="row mb-3">
                        <div class="col-lg-8">
                            <div class="row">
                                <div class="col">
                                    <div class="card shadow mb-3">
                                        <div class="card-header py-3">
                                            <p class="text-primary m-0 fw-bold">Withdrawal Settings</p>
                                        </div>
                                        <?php if($msg){?><div id="succWrap" class="alert alert-<?php echo htmlentities($msgType, ENT_QUOTES, 'UTF-8'); ?>" role="alert"><?php echo htmlentities($msg, ENT_QUOTES, 'UTF-8'); ?></div><?php } ?>
                                        <div class="card-body">
                                            <form method="post"><?php echo admin_csrf_field(); ?>
                                                <div class="row">
                                                    <div class="col">
                                                        <div class="mb-3"><label class="form-label"><strong>Withdrawal Name</strong><br></label><input class="form-control" type="text" name="withdrawalName" required value="<?php echo htmlentities($formValues['withdrawalName'] ?? $result->withName, ENT_QUOTES, 'UTF-8');?>"></div>
                                                    </div>
                                                    <div class="col">
                                                        <div class="mb-3"><label class="form-label"><strong>Withdrawal Method</strong></label><input class="form-control" type="text" name="withdrawalMethod" required value="<?php echo htmlentities($formValues['withdrawalMethod'] ?? $result->withMethod, ENT_QUOTES, 'UTF-8');?>"></div>
                                                    </div>
                                                </div>
                                                <div class="row">
                                                    <div class="col">
                                                        <div class="mb-3"><label class="form-label"><strong>Points Convert</strong></label><input class="form-control" type="text" name="pointsConvert" required value="<?php echo htmlentities($formValues['pointsConvert'] ?? $result->pointsConv, ENT_QUOTES, 'UTF-8');?>"></div>
                                                    </div>
                                                    <div class="col">
                                                        <div class="mb-3"><label class="form-label"><strong>Withdrawal Note</strong></label><input class="form-control" type="text" name="note" required value="<?php echo htmlentities($formValues['note'] ?? $result->withNote, ENT_QUOTES, 'UTF-8');?>"></div>
                                                    </div>
                                                </div>
                                                <div class="row">
                                                    <div class="col">
                                                        <div class="mb-3"><label class="form-label"><strong>Minimum Withdrawal</strong></label><input class="form-control" type="text" name="minPoints" required value="<?php echo htmlentities($formValues['minPoints'] ?? $result->withMin, ENT_QUOTES, 'UTF-8');?>"></div>
                                                    </div>
                                                    <div class="col">
                                                        <div class="mb-3"><label class="form-label"><strong>App Version</strong></label><input class="form-control" type="text" name="appVersion" required value="<?php echo htmlentities($formValues['appVersion'] ?? $result->appVersion, ENT_QUOTES, 'UTF-8');?>"></div>
                                                    </div>
                                                </div>
                                                <div class="mb-3"><button class="btn btn-primary btn-sm" name="submit" type="submit">Save Settings</button></div>
                                            </form>
                                        </div>
                                    </div>
                                </div>
                            </div>
                            
                        </div>
                    </div>
                </div>
            </div>
            <footer class="bg-white sticky-footer">
                <div class="container my-auto">
                    <div class="text-center my-auto copyright"><span><a href="https://ibrahimodeh.com">Copyright © IbrahimOdeh 2021-<?php echo date('Y'); ?></a></span></div>
                </div>
            </footer>
        </div>
    </div>
    </body>

</html>

<?php } ?>