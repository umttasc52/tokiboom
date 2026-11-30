<?php
require_once __DIR__ . '/../includes/api-response.php';

// Retired insecure reward endpoint. Use the server-replayed game reward flow.
app_api_error('reward_api_retired', 410, ['message' => 'Please update the app.']);
