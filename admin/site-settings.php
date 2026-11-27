<?php
require_once __DIR__.'/../includes/admin-security.php';
require_once __DIR__.'/../includes/config.php';
admin_require_login();

$msg = '';
$msgType = 'success';
$formValues = [];

error_reporting(E_ALL & ~E_NOTICE);

if (empty($_SESSION['alogin'])) {
    header('Location: index.php');
    exit;
}

function appName($dbh)
{
    $query = $dbh->prepare("SELECT name FROM frontend WHERE id=1");
    $query->execute();
    $result = $query->fetch(PDO::FETCH_OBJ);
    echo htmlentities($result->name ?? '', ENT_QUOTES, 'UTF-8');
}

if (isset($_POST['submit'])) {
    admin_verify_csrf();

    $fieldNames = ['name', 'about', 'email', 'playStore', 'youtubeLink', 'facebook', 'instagram', 'twitter'];
    $values = [];
    $errors = [];

    foreach ($fieldNames as $field) {
        $raw = $_POST[$field] ?? '';
        if (!is_string($raw)) {
            $errors[] = 'Geçersiz alan: ' . $field;
            $raw = '';
        }
        $values[$field] = trim($raw);
    }

    $formValues = $values;

    if ($values['name'] === '' || mb_strlen($values['name'], 'UTF-8') > 80) {
        $errors[] = 'Site adı boş olamaz ve en fazla 80 karakter olmalıdır.';
    }
    if ($values['about'] === '' || mb_strlen($values['about'], 'UTF-8') > 500) {
        $errors[] = 'Uygulama açıklaması boş olamaz ve en fazla 500 karakter olmalıdır.';
    }
    if ($values['email'] === '' || strlen($values['email']) > 254 || !filter_var($values['email'], FILTER_VALIDATE_EMAIL)) {
        $errors[] = 'Geçerli bir e-posta adresi girin (en fazla 254 karakter).';
    }

    $urlFields = [
        'playStore' => 'Play Store',
        'youtubeLink' => 'YouTube',
        'facebook' => 'Facebook',
        'instagram' => 'Instagram',
        'twitter' => 'Twitter'
    ];

    foreach ($urlFields as $field => $label) {
        $url = $values[$field];
        if ($url === '') {
            continue; // Social/profile links are optional.
        }
        if (strlen($url) > 2048 || !filter_var($url, FILTER_VALIDATE_URL)) {
            $errors[] = $label . ' bağlantısı geçerli bir URL olmalıdır (en fazla 2048 karakter).';
            continue;
        }
        $scheme = strtolower((string) parse_url($url, PHP_URL_SCHEME));
        if (!in_array($scheme, ['http', 'https'], true) || parse_url($url, PHP_URL_HOST) === null) {
            $errors[] = $label . ' bağlantısı http:// veya https:// ile başlamalıdır.';
        }
    }

    if ($errors) {
        $msgType = 'danger';
        $msg = implode(' ', array_unique($errors));
    } else {
        $sql = "UPDATE frontend SET name=:name, email=:email, playStore=:playStore,
                youtubeLink=:youtubeLink, about=:about, facebook=:facebook,
                instagram=:instagram, twitter=:twitter WHERE id=1";
        $query = $dbh->prepare($sql);
        foreach ($values as $field => $value) {
            $query->bindValue(':' . $field, $value, PDO::PARAM_STR);
        }
        $query->execute();
        $msg = 'Site ayarları başarıyla güncellendi.';
    }
}
?>
<!DOCTYPE html>
<html>
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0, shrink-to-fit=no">
    <title>Site Settings - <?php appName($dbh); ?></title>
    <link rel="stylesheet" href="assets/bootstrap/css/bootstrap.min.css">
    <link rel="stylesheet" href="https://fonts.googleapis.com/css?family=Nunito:200,200i,300,300i,400,400i,500,600,700,800,900">
    <link rel="stylesheet" href="assets/fonts/fontawesome-all.min.css">
    <link rel="stylesheet" href="assets/fonts/font-awesome.min.css">
    <link rel="stylesheet" href="assets/fonts/fontawesome5-overrides.min.css">
</head>
<body>
<?php
$query = $dbh->prepare("SELECT * FROM frontend WHERE id=1");
$query->execute();
$result = $query->fetch(PDO::FETCH_OBJ);
if (!$result) {
    $result = (object) array_fill_keys(['name','about','email','playStore','youtubeLink','facebook','instagram','twitter'], '');
}
$fieldValue = function ($field) use ($result, $formValues) {
    $value = array_key_exists($field, $formValues) ? $formValues[$field] : ($result->$field ?? '');
    return htmlentities((string) $value, ENT_QUOTES, 'UTF-8');
};
?>
<div id="wrapper">
    <?php include('../includes/leftbar.php'); ?>
    <div class="container-fluid">
        <h3 class="text-dark mb-4">Landing Page Settings</h3>
        <div class="row mb-3">
            <div class="col-lg-8">
                <div class="card shadow mb-3">
                    <div class="card-header py-3"><p class="text-primary m-0 fw-bold">Website Settings</p></div>
                    <?php if ($msg): ?>
                    <div class="alert alert-<?php echo htmlentities($msgType, ENT_QUOTES, 'UTF-8'); ?> m-3" role="alert"><?php echo htmlentities($msg, ENT_QUOTES, 'UTF-8'); ?></div>
                    <?php endif; ?>
                    <div class="card-body">
                        <form method="post" novalidate>
                            <?php echo admin_csrf_field(); ?>
                            <div class="row">
                                <div class="col">
                                    <div class="mb-3">
                                        <label class="form-label"><strong>Website Name</strong></label>
                                        <input class="form-control" type="text" name="name" maxlength="80" required value="<?php echo $fieldValue('name'); ?>">
                                    </div>
                                </div>
                                <div class="col">
                                    <div class="mb-3">
                                        <label class="form-label"><strong>About App</strong></label>
                                        <input class="form-control" type="text" name="about" maxlength="500" required value="<?php echo $fieldValue('about'); ?>">
                                    </div>
                                </div>
                            </div>
                            <div class="row">
                                <div class="col">
                                    <div class="mb-3">
                                        <label class="form-label"><strong>Your Email</strong></label>
                                        <input class="form-control" type="email" name="email" maxlength="254" required value="<?php echo $fieldValue('email'); ?>">
                                    </div>
                                </div>
                                <div class="col">
                                    <div class="mb-3">
                                        <label class="form-label"><strong>Play Store Link (optional)</strong></label>
                                        <input class="form-control" type="url" name="playStore" maxlength="2048" value="<?php echo $fieldValue('playStore'); ?>">
                                    </div>
                                </div>
                            </div>
                            <div class="row">
                                <div class="col">
                                    <div class="mb-3">
                                        <label class="form-label"><strong>Facebook Link (optional)</strong></label>
                                        <input class="form-control" type="url" name="facebook" maxlength="2048" value="<?php echo $fieldValue('facebook'); ?>">
                                    </div>
                                </div>
                                <div class="col">
                                    <div class="mb-3">
                                        <label class="form-label"><strong>YouTube Link (optional)</strong></label>
                                        <input class="form-control" type="url" name="youtubeLink" maxlength="2048" value="<?php echo $fieldValue('youtubeLink'); ?>">
                                    </div>
                                </div>
                            </div>
                            <div class="row">
                                <div class="col">
                                    <div class="mb-3">
                                        <label class="form-label"><strong>Instagram Link (optional)</strong></label>
                                        <input class="form-control" type="url" name="instagram" maxlength="2048" value="<?php echo $fieldValue('instagram'); ?>">
                                    </div>
                                </div>
                                <div class="col">
                                    <div class="mb-3">
                                        <label class="form-label"><strong>Twitter Link (optional)</strong></label>
                                        <input class="form-control" type="url" name="twitter" maxlength="2048" value="<?php echo $fieldValue('twitter'); ?>">
                                    </div>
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
<footer class="bg-white sticky-footer">
    <div class="container my-auto">
        <div class="text-center my-auto copyright"><span><a href="https://ibrahimodeh.com">Copyright © IbrahimOdeh 2021-<?php echo date('Y'); ?></a></span></div>
    </div>
</footer>
</div>
</body>
</html>
<?php } ?>
