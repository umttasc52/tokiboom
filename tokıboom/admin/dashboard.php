<?php
require_once __DIR__.'/../includes/admin-security.php';
require_once __DIR__.'/../includes/config.php';
admin_require_login();
$totalPoints = (int)$dbh->query("SELECT COALESCE(SUM(mocions), 0) FROM users")->fetchColumn();
    $topUserQuery = $dbh->query("SELECT id, name FROM users ORDER BY CAST(`mocions` AS UNSIGNED) DESC LIMIT 1");
    $topUser = $topUserQuery->fetch(PDO::FETCH_OBJ) ?: null;
    

$withdrawalStats = $dbh->query(
    'SELECT
        COALESCE(SUM(confirm = 0), 0) AS unpaid,
        COALESCE(SUM(confirm = 1), 0) AS paid
     FROM payments'
)->fetch(PDO::FETCH_OBJ);

$activeUserStats = $dbh->query(
    'SELECT
        COALESCE(SUM(status = 0), 0) AS blocked,
        COALESCE(SUM(status = 1), 0) AS active
     FROM users'
)->fetch(PDO::FETCH_OBJ);

$withdrawalsChartConfig = [
    'type' => 'doughnut',
    'data' => [
        'labels' => ['Unpaid', 'Paid'],
        'datasets' => [[
            'label' => '',
            'backgroundColor' => ['#4e73df', '#1cc88a'],
            'borderColor' => ['#ffffff', '#ffffff'],
            'data' => [(int) $withdrawalStats->unpaid, (int) $withdrawalStats->paid],
        ]],
    ],
    'options' => [
        'maintainAspectRatio' => false,
        'legend' => ['display' => false, 'labels' => ['fontStyle' => 'normal']],
        'title' => ['fontStyle' => 'normal'],
    ],
];

$activeUsersChartConfig = [
    'type' => 'doughnut',
    'data' => [
        'labels' => ['Blocked', 'Active'],
        'datasets' => [[
            'label' => '',
            'backgroundColor' => ['#4e73df', '#1cc88a'],
            'borderColor' => ['#ffffff', '#ffffff'],
            'data' => [(int) $activeUserStats->blocked, (int) $activeUserStats->active],
        ]],
    ],
    'options' => [
        'maintainAspectRatio' => false,
        'legend' => ['display' => false, 'labels' => ['fontStyle' => 'normal']],
        'title' => ['fontStyle' => 'normal'],
    ],
];

?>
	
<!DOCTYPE html>
<html>
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0, shrink-to-fit=no">
    <title>Dashboard - <?php echo admin_h(admin_app_name($dbh)); ?></title>
    <link rel="stylesheet" href="assets/bootstrap/css/bootstrap.min.css">

    <!-- Website Logo -->
    <link href="assets/img/favicon.ico" rel="icon">
    <link rel="stylesheet" href="assets/css/admin-responsive.css?v=<?php echo is_file(__DIR__ . '/assets/css/admin-responsive.css') ? (string) filemtime(__DIR__ . '/assets/css/admin-responsive.css') : '1'; ?>">
</head>

<body id="page-top">
    <div id="wrapper">
                <?php include('../includes/leftbar.php'); ?>
                <main id="admin-dashboard-main" class="admin-dashboard-main">
                <div class="container-fluid">
                    <div class="d-sm-flex justify-content-between align-items-center mb-4">
                        <h3 class="text-dark mb-0">Dashboard</h3>
                    </div>
<?php 
$sql ="SELECT COUNT(*) AS total FROM users";
$query = $dbh -> prepare($sql);
$query->execute();
$bg=(int)$query->fetchColumn();
?>
                    <div class="row">
                        <div class="col-md-6 col-xl-3 mb-4">
                            <div class="card shadow border-start-primary py-2">
                                <div class="card-body">
                                    <div class="row align-items-center no-gutters">
                                        <div class="col me-2">
                                            <div class="text-uppercase text-primary fw-bold text-xs mb-1"><span>Total users</span></div>
                                            <div class="text-dark fw-bold h5 mb-0"><span><?php echo htmlentities($bg);?></span></div>
                                            <a class="btn btn-primary btn-sm mt-2" href="users-list.php">View All</a>
                                        </div>
                                        <div class="col-auto"><span class="admin-icon admin-icon-large text-gray-300" aria-hidden="true">♙</span></div>
                                    </div>
                                </div>
                            </div>
                        </div>
<?php 
$receiver = 'Admin';
$sql1 = "SELECT COUNT(*) FROM feedback WHERE receiver = :receiver";
$query1 = $dbh->prepare($sql1);
$query1->execute(['receiver' => $receiver]);
$regbd = (int)$query1->fetchColumn();
?>
                        <div class="col-md-6 col-xl-3 mb-4">
                            <div class="card shadow border-start-success py-2">
                                <div class="card-body">
                                    <div class="row align-items-center no-gutters">
                                        <div class="col me-2">
                                            <div class="text-uppercase text-success fw-bold text-xs mb-1"><span>User feedback</span></div>
                                            <div class="text-dark fw-bold h5 mb-0"><span><?php echo htmlentities($regbd);?></span></div>
                                            <a class="btn btn-primary btn-sm mt-2" href="feedback.php">View All</a>
                                        </div>
                                        <div class="col-auto"><span class="admin-icon admin-icon-large text-gray-300" aria-hidden="true">✎</span></div>
                                    </div>
                                </div>
                            </div>
                        </div>
<?php 
$reciver = 'Admin';
$sql12 = "SELECT COUNT(*) FROM notification WHERE notireciver = :reciver";
$query12 = $dbh->prepare($sql12);
$query12->execute(['reciver' => $reciver]);
$regbd2 = (int)$query12->fetchColumn();
?>
                        <div class="col-md-6 col-xl-3 mb-4">
                            <div class="card shadow border-start-info py-2">
                                <div class="card-body">
                                    <div class="row align-items-center no-gutters">
                                        <div class="col me-2">
                                            <div class="text-uppercase text-info fw-bold text-xs mb-1"><span>notifications</span></div>
                                            <div class="row g-0 align-items-center">
                                                <div class="col-auto">
                                                    <div class="text-dark fw-bold h5 mb-0 me-3"><span><?php echo htmlentities($regbd2);?></span></div>
                                                    <a class="btn btn-primary btn-sm mt-2" href="notifications.php">View All</a>
                                                </div>
                                            </div>
                                        </div>
                                        <div class="col-auto"><span class="admin-icon admin-icon-large text-gray-300" aria-hidden="true">♧</span></div>
                                    </div>
                                </div>
                            </div>
                        </div>
<?php 
$sql6 = "SELECT COUNT(*) FROM payments";
$query6 = $dbh->prepare($sql6);
$query6->execute();
$query = (int)$query6->fetchColumn();
?>
                        <div class="col-md-6 col-xl-3 mb-4">
                            <div class="card shadow border-start-warning py-2">
                                <div class="card-body">
                                    <div class="row align-items-center no-gutters">
                                        <div class="col me-2">
                                            <div class="text-uppercase text-warning fw-bold text-xs mb-1"><span>Withdrawal requests</span></div>
                                            <div class="text-dark fw-bold h5 mb-0"><span><?php echo htmlentities($query); ?></span></div>
                                            <a class="btn btn-primary btn-sm mt-2" href="withdrawal-requests.php">View All</a>
                                        </div>
                                        <div class="col-auto"><span class="admin-icon admin-icon-large text-gray-300" aria-hidden="true">₿</span></div>
                                    </div>
                                </div>
                            </div>
                        </div>
                        
                        <!-- Total points of all the users -->
                        <div class="col-md-6 col-xl-3 mb-4">
                            <div class="card shadow border-start-warning py-2">
                                <div class="card-body">
                                    <div class="row align-items-center no-gutters">
                                        <div class="col me-2">
                                            <div class="text-uppercase text-warning fw-bold text-xs mb-1"><span>Total user points</span></div>
                                            <div class="text-dark fw-bold h5 mb-0"><span><?php echo htmlentities($totalPoints);?></span></div>
                                            <a class="btn btn-primary btn-sm mt-2" href="users-list.php">View All</a>
                                        </div>
                                        <div class="col-auto"><span class="admin-icon admin-icon-large text-gray-300" aria-hidden="true">●</span></div>
                                    </div>
                                </div>
                            </div>
                        </div>
                        
                        <!-- Top user -->
                        <div class="col-md-6 col-xl-3 mb-4">
                            <div class="card shadow border-start-warning py-2">
                                <div class="card-body">
                                    <div class="row align-items-center no-gutters">
                                        <div class="col me-2">
                                            <div class="text-uppercase text-warning fw-bold text-xs mb-1"><span>Best User</span></div>
                                            <div class="text-dark fw-bold h5 mb-0"><span><?php echo admin_h($topUser->name ?? ''); ?></span></div>
                                            <a class="btn btn-primary btn-sm mt-2" href="edit-user.php?edit=<?php echo (int)($topUser->id ?? 0); ?>">View Details</a>
                                        </div>
                                        <div class="col-auto"><span class="admin-icon admin-icon-large text-gray-300" aria-hidden="true">♙</span></div>
                                    </div>
                                </div>
                            </div>
                        </div>
                        
                    </div>
                    
                
                </div>
                <div class="container-fluid dashboard-charts">
                 <div class="row">
                    
                    <!-- Users Withdrawals Chart -->
                <div class="col-12 col-lg-6 col-xl-5">
                            <div class="card shadow border-start-primary py-2">
                                <div class="card-header d-flex justify-content-between align-items-center">
                                    <h6 class="text-primary fw-bold m-0">Users Withdrawals</h6>
                                </div>
                                <div class="card-body">
                                    <div class="chart-area"><canvas data-bss-chart="<?php echo admin_h(json_encode($withdrawalsChartConfig, JSON_UNESCAPED_SLASHES)); ?>" class="chartjs-render-monitor"></canvas></div>
                                    <div class="text-center small mt-4"><span class="me-2"><span class="admin-icon" aria-hidden="true">●</span>&nbsp;Unpaid</span><span class="me-2"><span class="admin-icon" aria-hidden="true">●</span>&nbsp;Paid</span></div>
                                </div>
                            </div>
                        </div>
                    <!-- End: Users Withdrawals Chart -->
                    
                <!-- Active Users Chart -->
                <div class="col-12 col-lg-6 col-xl-5">
                            <div class="card shadow border-start-primary py-2">
                                <div class="card-header d-flex justify-content-between align-items-center">
                                    <h6 class="text-primary fw-bold m-0">Active Users</h6>
                                </div>
                                <div class="card-body">
                                    <div class="chart-area"><canvas data-bss-chart="<?php echo admin_h(json_encode($activeUsersChartConfig, JSON_UNESCAPED_SLASHES)); ?>" class="chartjs-render-monitor"></canvas></div>
                                    <div class="text-center small mt-4"><span class="me-2"><span class="admin-icon" aria-hidden="true">●</span>&nbsp;Blocked</span><span class="me-2"><span class="admin-icon" aria-hidden="true">●</span>&nbsp;Active</span></div>
                                </div>
                            </div>
                        </div>
                 <!-- End: Users Confirmed Chart -->
                </div>
                </div>
                </main>
            </div>
            <!-- VOPNIRA footer attribution cleaned -->
            <footer class="bg-white sticky-footer">
                <div class="container my-auto">
                    <div class="text-center my-auto copyright"><span>Copyright © VOPNIRA <?php echo date('Y'); ?></span></div>
                </div>
            </footer>
        </div><a class="border rounded d-inline scroll-to-top" href="#page-top"><span class="admin-icon" aria-hidden="true">↑</span></a>
    </div>
    
    <!-- JavaScript -->
    <script src="assets/js/chart.min.js"></script>
    <script src="assets/js/bs-init.js"></script>
</body>

</html>
