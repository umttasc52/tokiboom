<?php
require_once __DIR__ . '/../includes/error-logger.php';

// Retired: each request incremented the account level and credited client
// supplied points, so replaying the request repeatedly generated rewards.
// Use gameRewardStart.php and gameRewardClaim.php after migration and app
// integration documented in APP.md.
http_response_code(410);
header('Content-Type: text/plain; charset=utf-8');
echo 'Reward API retired. Please update the app.';
