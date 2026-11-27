<?php
require_once __DIR__ . '/../includes/error-logger.php';

// Retired: this endpoint accepted arbitrary points supplied by the client.
// The server-controlled, one-time reward flow is implemented in
// gameRewardStart.php and gameRewardClaim.php. Android integration is
// documented in APP.md and must be completed before the new flow is used.
http_response_code(410);
header('Content-Type: text/plain; charset=utf-8');
echo 'Reward API retired. Please update the app.';
