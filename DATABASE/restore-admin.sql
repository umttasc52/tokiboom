-- Restore the original admin login row into the newly imported VOPNIRA database.
-- This restores the existing password HASH from the historical schema dump; it does not contain plaintext password.
-- Run once in phpMyAdmin after importing the cleaned schema.
-- If admin id=1 or username already exists, this script leaves the existing row untouched.
-- After successful login, change the admin password immediately if you still know the old password.

INSERT INTO admin (id, username, email, password, app_url, purchaseCode, api_key)
SELECT 1, 'admin', 'umttasc@gmail.com', '$2y$12$v9kYEeawxos189Yw.6irwOY5e3K0SkscLdzPCqlV3xsUtAWVhhjPC',
       'https://play.google.com/store/apps/details?id=', '', ''
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM admin WHERE id = 1 OR username = 'admin'
);
