         <?php $adminResponsiveCss = __DIR__.'/../admin/assets/css/admin-responsive.css'; ?>
<link rel="stylesheet" href="assets/css/admin-responsive.css?v=<?php echo is_file($adminResponsiveCss) ? (string)filemtime($adminResponsiveCss) : '3'; ?>">
         <?php
         
         $currentAdminPage = basename($_SERVER['PHP_SELF']);
         
         ?>
        <!--start: Left Bar -->
        <nav id="adminSidebar" class="navbar navbar-dark align-items-start sidebar sidebar-dark accordion bg-gradient-primary p-0">
            <div class="container-fluid d-flex flex-column p-0"><a class="navbar-brand d-flex justify-content-center align-items-center sidebar-brand m-0" href="#">
                    <div class="sidebar-brand-icon rotate-n-15"><i class="fas fa-globe-americas"></i></div>
                    <div class="sidebar-brand-text mx-3"><span><?php
                        $sidebarAppName = (isset($dbh) && $dbh instanceof PDO) ? admin_app_name($dbh) : 'Admin';
                        echo htmlspecialchars($sidebarAppName, ENT_QUOTES, 'UTF-8');
                    ?></span></div>
                </a>
                <hr class="sidebar-divider my-0">
                <ul class="navbar-nav text-light" id="accordionSidebar">
                    <li class="nav-item"><a class="nav-link <?php echo ($currentAdminPage == "dashboard.php" ? "active" : "")?>" href="dashboard.php"><i class="fas fa-tachometer-alt"></i><span>Dashboard</span></a></li>
                    <li class="nav-item"><a class="nav-link <?php echo ($currentAdminPage == "profile.php" ? "active" : "")?>" href="profile.php"><i class="fas fa-user"></i><span>My Profile</span></a></li>
                    <li class="nav-item"><a class="nav-link <?php echo ($currentAdminPage == "settings.php" ? "active" : "")?>" href="settings.php"><i class="fa fa-cog"></i><span>App Settings</span></a></li>
                    <li class="nav-item"><a class="nav-link <?php echo ($currentAdminPage == "site-settings.php" ? "active" : "")?>" href="site-settings.php"><i class="fa fa-cog"></i><span>Site Settings</span></a></li>
                    <li class="nav-item"><a class="nav-link <?php echo ($currentAdminPage == "users-list.php" ? "active" : "")?>" href="users-list.php"><i class="fas fa-table"></i><span>Users List</span></a></li>
                    <li class="nav-item"><a class="nav-link <?php echo ($currentAdminPage == "feedback.php" ? "active" : "")?>" href="feedback.php"><i class="fa fa-edit"></i><span>Users Feedback</span></a></li>
                    <li class="nav-item"><a class="nav-link <?php echo ($currentAdminPage == "withdrawal-requests.php" ? "active" : "")?>" href="withdrawal-requests.php"><i class="fa fa-money"></i><span>Withdrawal Requests</span></a></li>
                    <li class="nav-item"><a class="nav-link <?php echo ($currentAdminPage == "notifications.php" ? "active" : "")?>" href="notifications.php"><i class="fa fa-bell-o"></i><span>Notifications</span></a></li>
                    <li class="nav-item"><a class="nav-link <?php echo ($currentAdminPage == "deleted-users.php" ? "active" : "")?>" href="deleted-users.php"><i class="fa fa-user-times"></i><span>Deleted Users</span></a></li>
                </ul>
                <div class="text-center d-none d-md-inline"><button class="btn rounded-circle border-0" id="sidebarToggle" type="button"></button></div>
            </div>
        </nav>
        <button type="button" class="sidebar-overlay" id="sidebarOverlay" aria-label="Close sidebar" hidden></button>
        <div class="d-flex flex-column" id="content-wrapper">
            <div id="content">
                <nav class="navbar navbar-light navbar-expand bg-white shadow mb-4 topbar static-top">
                    <div class="container-fluid"><button class="btn btn-link d-md-none rounded-circle me-3" id="sidebarToggleTop" type="button"><i class="fas fa-bars"></i></button>
                        <form class="d-none d-sm-inline-block me-auto ms-md-3 my-2 my-md-0 mw-100 navbar-search">
                            <div class="input-group"></div>
                        </form>
                        <ul class="navbar-nav flex-nowrap ms-auto">
                            <li class="nav-item dropdown d-sm-none no-arrow"><a class="dropdown-toggle nav-link" aria-expanded="false" data-bs-toggle="dropdown" href="#"><i class="fas fa-search"></i></a>
                                <div class="dropdown-menu dropdown-menu-end p-3 animated--grow-in" aria-labelledby="searchDropdown">
                                    <form class="me-auto navbar-search w-100">
                                        <div class="input-group"><input class="bg-light form-control border-0 small" type="text" placeholder="Search for ...">
                                            <div class="input-group-append"><button class="btn btn-primary py-0" type="button"><i class="fas fa-search"></i></button></div>
                                        </div>
                                    </form>
                                </div>
                            </li>
                            <li class="nav-item dropdown no-arrow mx-1"></li>
                            <li class="nav-item dropdown no-arrow mx-1">
                                <div class="shadow dropdown-list dropdown-menu dropdown-menu-end" aria-labelledby="alertsDropdown"></div>
                            </li>
                            <div class="d-none d-sm-block topbar-divider"></div>
                            <li class="nav-item dropdown no-arrow">
                                <!-- Admin Drop list -->
                                <div class="nav-item dropdown no-arrow"><a class="dropdown-toggle nav-link" aria-expanded="false" data-bs-toggle="dropdown" href="#"><span class="d-none d-lg-inline me-2 text-gray-600 small">Admin</span><img class="border rounded-circle img-profile" src="../admin/assets/img/avatars/game-logo.png"></a>
                                    <div class="dropdown-menu shadow dropdown-menu-end animated--grow-in"><a class="dropdown-item" href="profile.php"><i class="fas fa-user fa-sm fa-fw me-2 text-gray-400"></i>&nbsp;Profile</a><a class="dropdown-item" href="settings.php"><i class="fas fa-cogs fa-sm fa-fw me-2 text-gray-400"></i>&nbsp;Settings</a><a class="dropdown-item" href="change-password.php"><i class="fas fa-list fa-sm fa-fw me-2 text-gray-400"></i>&nbsp;Change Password</a>
                                        <div class="dropdown-divider"></div><button class="dropdown-item admin-refresh-css" type="button" id="adminRefreshCss"><i class="fas fa-sync-alt fa-sm fa-fw me-2"></i>Refresh CSS</button><div class="dropdown-divider"></div><form method="post" action="logout.php" class="m-0"><?php echo admin_csrf_field(); ?><button class="dropdown-item" type="submit"><i class="fas fa-sign-out-alt fa-sm fa-fw me-2 text-gray-400"></i>&nbsp;Logout</button></form>
                                    </div>
                                </div>
                            </li>
                        </ul>
                    </div>
                </nav>
                <script>
                (function(){var b=document.getElementById('adminRefreshCss');if(!b||b.dataset.bound)return;b.dataset.bound='1';document.body.addEventListener('click',function(e){if(e.target===document.body&&window.innerWidth<768&&document.body.classList.contains('sidebar-toggled')){document.body.classList.remove('sidebar-toggled');var s=document.querySelector('.sidebar');if(s)s.classList.remove('toggled');}});b.addEventListener('click',function(){document.querySelectorAll('link[rel~="stylesheet"]').forEach(function(link){var href=link.getAttribute('href');if(!href||href.indexOf('data:')===0)return;var u=new URL(href,window.location.href);u.searchParams.set('css-refresh',Date.now().toString());link.setAttribute('href',u.href);});b.innerHTML='<i class="fas fa-check fa-sm fa-fw me-2"></i>CSS refreshed';setTimeout(function(){b.innerHTML='<i class="fas fa-sync-alt fa-sm fa-fw me-2"></i>CSS Yenile';},1800);});})();
                </script>
                <script>
                document.addEventListener('submit',function(e){var form=e.target;if(form&&form.dataset&&form.dataset.confirm&&!window.confirm(form.dataset.confirm)){e.preventDefault();}});
                </script>
                <script src="assets/bootstrap/js/bootstrap.min.js"></script>
                <?php $adminThemeJs = __DIR__.'/../admin/assets/js/theme.js'; ?>
                <script src="assets/js/theme.js?v=<?php echo is_file($adminThemeJs) ? (string)filemtime($adminThemeJs) : '1'; ?>"></script>
                <!--end: Left Bar -->