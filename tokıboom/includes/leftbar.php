<?php
$currentAdminPage = basename($_SERVER['PHP_SELF']);
$adminBrandName = admin_app_name($dbh);
$adminLoginName = (string) ($_SESSION['alogin'] ?? 'Admin');
$adminInitial = strtoupper(substr($adminLoginName, 0, 1));

$adminPageMeta = [
    'dashboard.php' => ['Dashboard', 'A clear view of users, activity and payouts'],
    'users-list.php' => ['User management', 'Find accounts and review their activity'],
    'edit-user.php' => ['Edit user', 'Update account details and balance'],
    'withdrawal-requests.php' => ['Payout center', 'Review and process withdrawal requests'],
    'app-error-logs.php' => ['Android diagnostics', 'Inspect reports received from the app'],
    'notifications.php' => ['Notifications', 'Manage messages and app announcements'],
    'deleted-users.php' => ['Deleted users', 'Review removed accounts'],
    'settings.php' => ['App settings', 'Configure app and withdrawal options'],
    'privacy.php' => ['Privacy policy', 'Manage the published policy text'],
    'profile.php' => ['Admin profile', 'Manage your administrator profile'],
    'change-password.php' => ['Security settings', 'Keep administrator access secure'],
];
[$adminPageTitle, $adminPageSubtitle] = $adminPageMeta[$currentAdminPage] ?? ['Control center', 'Secure administration workspace'];
?>
<aside id="adminSidebar" class="sidebar" aria-label="Admin navigation">
        <div class="container-fluid">
            <a class="sidebar-brand" href="dashboard.php" aria-label="<?php echo admin_h($adminBrandName); ?> dashboard">
                <img src="assets/img/avatars/game-logo.png" alt="" width="43" height="43">
                <span class="brand-copy">
                    <strong><?php echo admin_h($adminBrandName); ?></strong>
                    <small>Control center</small>
                </span>
            </a>

            <div class="sidebar-section-label">Workspace</div>
            <ul class="admin-nav">
                <li class="admin-nav-item">
                    <a class="admin-nav-link <?php echo $currentAdminPage === 'dashboard.php' ? 'active' : ''; ?>" href="dashboard.php">
                        <span class="admin-icon admin-nav-icon" aria-hidden="true"><svg viewBox="0 0 24 24"><rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/></svg></span><span>Overview</span>
                    </a>
                </li>
                <li class="admin-nav-item">
                    <a class="admin-nav-link <?php echo in_array($currentAdminPage, ['users-list.php', 'edit-user.php'], true) ? 'active' : ''; ?>" href="users-list.php">
                        <span class="admin-icon admin-nav-icon" aria-hidden="true"><svg viewBox="0 0 24 24"><circle cx="9" cy="8" r="3.5"/><path d="M2.8 20c.5-3.8 2.5-5.8 6.2-5.8s5.7 2 6.2 5.8M17 8h4M19 6v4M17 16.5c1.8.7 2.8 1.8 3.2 3.5"/></svg></span><span>Users</span>
                    </a>
                </li>
                <li class="admin-nav-item">
                    <a class="admin-nav-link <?php echo $currentAdminPage === 'withdrawal-requests.php' ? 'active' : ''; ?>" href="withdrawal-requests.php">
                        <span class="admin-icon admin-nav-icon" aria-hidden="true"><svg viewBox="0 0 24 24"><rect x="3" y="5" width="18" height="14" rx="2.5"/><path d="M3 9h18M7 15h4M16 13v4"/></svg></span><span>Withdrawals</span>
                    </a>
                </li>
                <li class="admin-nav-item">
                    <a class="admin-nav-link <?php echo $currentAdminPage === 'app-error-logs.php' ? 'active' : ''; ?>" href="app-error-logs.php">
                        <span class="admin-icon admin-nav-icon" aria-hidden="true">⚠</span><span>Android errors</span>
                    </a>
                </li>
                <li class="admin-nav-item">
                    <a class="admin-nav-link <?php echo $currentAdminPage === 'notifications.php' ? 'active' : ''; ?>" href="notifications.php">
                        <span class="admin-icon admin-nav-icon" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M18 9a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9M10 21h4"/></svg></span><span>Notifications</span>
                    </a>
                </li>
                <li class="admin-nav-item">
                    <a class="admin-nav-link <?php echo $currentAdminPage === 'deleted-users.php' ? 'active' : ''; ?>" href="deleted-users.php">
                        <span class="admin-icon admin-nav-icon" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M4 7h16M9 7V4h6v3M7 7l1 13h8l1-13M10 11v5M14 11v5"/></svg></span><span>Deleted users</span>
                    </a>
                </li>
            </ul>

            <div class="sidebar-section-label">Configuration</div>
            <ul class="admin-nav">
                <li class="admin-nav-item">
                    <a class="admin-nav-link <?php echo $currentAdminPage === 'settings.php' ? 'active' : ''; ?>" href="settings.php">
                        <span class="admin-icon admin-nav-icon" aria-hidden="true"><svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.9l.1.1-1.8 1.8-.1-.1a1.7 1.7 0 0 0-1.9-.3 1.7 1.7 0 0 0-1 1.5v.2h-2.6v-.2a1.7 1.7 0 0 0-1-1.5 1.7 1.7 0 0 0-1.9.3l-.1.1-1.8-1.8.1-.1a1.7 1.7 0 0 0 .3-1.9 1.7 1.7 0 0 0-1.5-1H6.2v-2.6h.2a1.7 1.7 0 0 0 1.5-1 1.7 1.7 0 0 0-.3-1.9l-.1-.1 1.8-1.8.1.1a1.7 1.7 0 0 0 1.9.3 1.7 1.7 0 0 0 1-1.5v-.2h2.6v.2a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.9-.3l.1-.1 1.8 1.8-.1.1a1.7 1.7 0 0 0-.3 1.9 1.7 1.7 0 0 0 1.5 1h.2V14h-.2a1.7 1.7 0 0 0-1.5 1z"/></svg></span><span>App settings</span>
                    </a>
                </li>
                <li class="admin-nav-item">
                    <a class="admin-nav-link <?php echo $currentAdminPage === 'privacy.php' ? 'active' : ''; ?>" href="privacy.php">
                        <span class="admin-icon admin-nav-icon" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M12 3 5 6v5c0 4.5 2.8 8 7 10 4.2-2 7-5.5 7-10V6l-7-3z"/><path d="M9 12l2 2 4-4"/></svg></span><span>Privacy policy</span>
                    </a>
                </li>
            </ul>

            <div class="sidebar-bottom">
                <div class="sidebar-bottom-card">
                    <strong>TokıBoom Admin</strong>
                    <span>Manage users, rewards and payouts</span>
                </div>
                <button id="sidebarToggle" type="button" aria-label="Collapse sidebar" aria-expanded="true" aria-controls="adminSidebar"><span class="admin-icon" aria-hidden="true">‹</span></button>
            </div>
        </div>
    </aside>

    <button type="button" class="sidebar-overlay" id="sidebarOverlay" aria-label="Close navigation" hidden></button>

    <div id="content-wrapper">
        <div id="content">
            <header class="topbar">
                <div class="container-fluid">
                    <div class="topbar-left">
                        <button id="sidebarToggleTop" type="button" aria-label="Open navigation" aria-expanded="false" aria-controls="adminSidebar">
                            <span class="admin-icon" aria-hidden="true">☰</span>
                        </button>
                        <div class="topbar-context">
                            <strong><?php echo admin_h($adminPageTitle); ?></strong>
                            <span><?php echo admin_h($adminPageSubtitle); ?></span>
                        </div>
                    </div>
                    <div class="topbar-right">
                        <span class="topbar-status">Admin session active</span>
                        <details class="admin-menu">
                            <summary>
                                <span class="admin-menu-avatar"><?php echo admin_h($adminInitial); ?></span>
                                <span class="admin-menu-name"><strong><?php echo admin_h($adminLoginName); ?></strong><small>Administrator</small></span>
                                <span class="admin-menu-chevron" aria-hidden="true">⌄</span>
                            </summary>
                            <div class="admin-dropdown">
                                <a href="profile.php"><span aria-hidden="true">♙</span> My profile</a>
                                <a href="change-password.php"><span aria-hidden="true">⌑</span> Change password</a>
                                <div class="dropdown-divider"></div>
                                <form method="post" action="logout.php">
                                    <?php echo admin_csrf_field(); ?>
                                    <button type="submit"><span aria-hidden="true">↗</span> Sign out</button>
                                </form>
                            </div>
                        </details>
                    </div>
                </div>
            </header>
            <script src="assets/js/theme.js?v=<?php echo is_file(__DIR__ . '/../admin/assets/js/theme.js') ? (string) filemtime(__DIR__ . '/../admin/assets/js/theme.js') : '1'; ?>" defer></script>
