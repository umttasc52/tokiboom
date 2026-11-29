<?php
// Public landing page removed. Send visitors to the admin entry point.
header('Location: /admin/index.php', true, 302);
exit;
