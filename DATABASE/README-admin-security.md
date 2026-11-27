# Admin security database update

Existing database: export a full backup, run `upgrade-admin-security.sql` once, and skip any ADD INDEX statement whose index already exists. Set DB_HOST, DB_USER, DB_PASS and DB_NAME in the hosting environment or update the fallback credentials in includes/config.php. If the database has the known sample admin password, login will request a new password of at least 12 characters. Other legacy MD5 admin passwords are upgraded after a successful login. App user passwords stored as legacy MD5 are upgraded to password_hash on the next successful app authentication; new registrations use password_hash.

Fresh install: import CandyMatch3.sql. It omits demo/test users, feedback, notifications and payment rows. The seeded admin password is blank; the login page guides you through setting it. Do not import the fresh-install dump over a live database; it creates tables rather than preserving existing records.


## Deploying the app/backend pair
- Deploy the PHP backend and admin files from the `admin-panel` branch to the website document root.
- Set database credentials in `includes/config.php` or the DB_* environment variables before opening the admin.
- In the Android project on `main`, set `Config.API_URL` to your own backend base URL (without a trailing slash) before building the APK.
- Use Admin → Purchase Verification / API Settings to submit and verify a new purchase code. A blank purchase-code field preserves the saved code.
