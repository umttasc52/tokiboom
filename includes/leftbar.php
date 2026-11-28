         <?php $adminResponsiveCss = __DIR__.'/../admin/assets/css/admin-responsive.css'; ?>
<link rel="stylesheet" href="assets/css/admin-responsive.css?v=<?php echo is_file($adminResponsiveCss) ? (string)filemtime($adminResponsiveCss) : '3'; ?>">
         <?php
         
         $currentAdminPage = basename($_SERVER['PHP_SELF']);
         
         ?>
        <!--start: Left Bar -->
        <nav id="adminSidebar" class="navbar navbar-dark align-items-start sidebar sidebar-dark accordion bg-gradient-primary p-0">
            <div class="container-fluid d-flex flex-column p-0"><a class="navbar-brand d-flex justify-content-center align-items-center sidebar-brand m-0" href="dashboard.php" aria-label="VOPNIRA Admin dashboard">
                    <div class="sidebar-brand-icon rotate-n-15"><span class="admin-icon" aria-hidden="true">◎</span></div>
                    <div class="sidebar-brand-text mx-3"><span><?php
                        $sidebarAppName = (isset($dbh) && $dbh instanceof PDO) ? admin_app_name($dbh) : 'Admin';
                        echo htmlspecialchars($sidebarAppName, ENT_QUOTES, 'UTF-8');
                    ?></span></div>
                </a>
                <hr class="sidebar-divider my-0">
                <ul class="navbar-nav text-light" id="accordionSidebar">
                    <li class="nav-item"><a class="nav-link <?php echo ($currentAdminPage == "dashboard.php" ? "active" : "")?>" href="dashboard.php"><span class="admin-icon" aria-hidden="true">▦</span><span>Dashboard</span></a></li>
                    <li class="nav-item"><a class="nav-link <?php echo ($currentAdminPage == "profile.php" ? "active" : "")?>" href="profile.php"><span class="admin-icon" aria-hidden="true">♙</span><span>My Profile</span></a></li>
                    <li class="nav-item"><a class="nav-link <?php echo ($currentAdminPage == "settings.php" ? "active" : "")?>" href="settings.php"><span class="admin-icon" aria-hidden="true">⚙</span><span>App Settings</span></a></li>
                    <li class="nav-item"><a class="nav-link <?php echo ($currentAdminPage == "users-list.php" ? "active" : "")?>" href="users-list.php"><span class="admin-icon" aria-hidden="true">▤</span><span>Users List</span></a></li>
                    <li class="nav-item"><a class="nav-link <?php echo ($currentAdminPage == "feedback.php" ? "active" : "")?>" href="feedback.php"><span class="admin-icon" aria-hidden="true">✎</span><span>Users Feedback</span></a></li>
                    <li class="nav-item"><a class="nav-link <?php echo ($currentAdminPage == "withdrawal-requests.php" ? "active" : "")?>" href="withdrawal-requests.php"><span class="admin-icon" aria-hidden="true">₿</span><span>Withdrawal Requests</span></a></li>
                    <li class="nav-item"><a class="nav-link <?php echo ($currentAdminPage == "notifications.php" ? "active" : "")?>" href="notifications.php"><span class="admin-icon" aria-hidden="true">♧</span><span>Notifications</span></a></li>
                    <li class="nav-item"><a class="nav-link <?php echo ($currentAdminPage == "deleted-users.php" ? "active" : "")?>" href="deleted-users.php"><span class="admin-icon" aria-hidden="true">♙×</span><span>Deleted Users</span></a></li>
                </ul>
                <div class="text-center d-none d-md-inline"><button class="btn rounded-circle border-0" id="sidebarToggle" type="button" aria-label="Collapse sidebar" aria-expanded="true" aria-controls="adminSidebar"><span class="admin-icon" aria-hidden="true">‹</span></button></div>
            </div>
        </nav>
        <button type="button" class="sidebar-overlay" id="sidebarOverlay" aria-label="Close sidebar" hidden></button>
        <div class="d-flex flex-column" id="content-wrapper">
            <div id="content">
                <nav class="navbar navbar-light navbar-expand bg-white shadow mb-4 topbar static-top">
                    <div class="container-fluid"><button class="btn btn-link d-md-none rounded-circle me-3" id="sidebarToggleTop" type="button" aria-label="Toggle sidebar" aria-expanded="false" aria-controls="adminSidebar"><span class="admin-icon" aria-hidden="true">☰</span></button>
                        <div class="d-none d-sm-flex me-auto ms-md-3 align-items-center"><span class="small text-muted fw-semibold">Administration</span></div>
                        <ul class="navbar-nav flex-nowrap ms-auto">
                            
                            <div class="d-none d-sm-block topbar-divider"></div>
                            <li class="nav-item dropdown no-arrow">
                                <!-- Admin Drop list -->
                                <div class="nav-item dropdown no-arrow"><a class="dropdown-toggle nav-link" aria-expanded="false" data-bs-toggle="dropdown" href="#"><span class="d-none d-lg-inline me-2 text-gray-600 small">Admin</span><img class="border rounded-circle img-profile" src="../admin/assets/img/avatars/game-logo.png" alt="Admin profile"></a>
                                    <div class="dropdown-menu shadow dropdown-menu-end animated--grow-in"><a class="dropdown-item" href="profile.php"><span class="admin-icon admin-icon-small text-gray-400" aria-hidden="true">♙</span>&nbsp;Profile</a><a class="dropdown-item" href="settings.php"><span class="admin-icon admin-icon-small text-gray-400" aria-hidden="true">⚙</span>&nbsp;Settings</a><a class="dropdown-item" href="change-password.php"><span class="admin-icon admin-icon-small text-gray-400" aria-hidden="true">☷</span>&nbsp;Change Password</a>
                                        <div class="dropdown-divider"></div><button class="dropdown-item admin-refresh-css" type="button" id="adminRefreshCss"><span class="admin-icon admin-icon-small" aria-hidden="true">↻</span>Refresh CSS</button><div class="dropdown-divider"></div><form method="post" action="logout.php" class="m-0"><?php echo admin_csrf_field(); ?><button class="dropdown-item" type="submit"><span class="admin-icon admin-icon-small text-gray-400" aria-hidden="true">⇥</span>&nbsp;Logout</button></form>
                                    </div>
                                </div>
                            </li>
                        </ul>
                    </div>
                </nav>
                <script>
                (function(){var b=document.getElementById('adminRefreshCss');if(!b||b.dataset.bound)return;b.dataset.bound='1';b.addEventListener('click',function(){document.querySelectorAll('link[rel~="stylesheet"]').forEach(function(link){var href=link.getAttribute('href');if(!href||href.indexOf('data:')===0)return;var u=new URL(href,window.location.href);u.searchParams.set('css-refresh',Date.now().toString());link.setAttribute('href',u.href);});b.innerHTML='<span class="admin-icon admin-icon-small" aria-hidden="true">✓</span>Styles refreshed';setTimeout(function(){b.innerHTML='<span class="admin-icon admin-icon-small" aria-hidden="true">↻</span>Refresh styles';},1800);});})();
                </script>
                <script>
                document.addEventListener('submit',function(e){var form=e.target;if(form&&form.dataset&&form.dataset.confirm&&!window.confirm(form.dataset.confirm)){e.preventDefault();}});
                </script>
                <script src="assets/bootstrap/js/bootstrap.min.js"></script>
                <?php if (!in_array($currentAdminPage, ['feedback.php', 'notifications.php'], true)): ?>
                <?php $adminThemeJs = __DIR__.'/../admin/assets/js/theme.js'; ?>
                <script src="assets/js/theme.js?v=<?php echo is_file($adminThemeJs) ? (string)filemtime($adminThemeJs) : '1'; ?>"></script>
                <?php endif; ?>
                <!--end: Left Bar -->