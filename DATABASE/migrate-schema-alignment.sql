-- VOPNIRA schema alignment migration (reviewed 2026-11-28)
-- IMPORTANT:
-- 1) Take a fresh full database backup outside this repository first.
-- 2) Run the preflight SELECTs and inspect results.
-- 3) If duplicate emails are returned, STOP and resolve them manually before adding UNIQUE.
-- 4) Execute the ALTER statements only after confirming the live schema matches the expected baseline.
-- 5) This file is not automatically executed by the website/deploy workflow.

-- PRE-FLIGHT: duplicate user emails (case-insensitive under current collation)
SELECT LOWER(TRIM(email)) AS normalized_email, COUNT(*) AS duplicate_count
FROM users
GROUP BY LOWER(TRIM(email))
HAVING COUNT(*) > 1;

-- PRE-FLIGHT: verify current column definitions and any existing unique email index
SHOW COLUMNS FROM users LIKE 'email';
SHOW INDEX FROM users;
SHOW COLUMNS FROM frontend;

-- STEP A: align frontend column limits with admin/site-settings.php validation.
-- Current form limits: name 80, about 500, email 254, playStore URL 2048.
ALTER TABLE frontend
  MODIFY name VARCHAR(80) NOT NULL,
  MODIFY about VARCHAR(500) NOT NULL,
  MODIFY email VARCHAR(254) NOT NULL,
  MODIFY playStore VARCHAR(2048) NOT NULL;

-- STEP B: align users.email with standard application validation limit.
-- This ALTER does not delete or rewrite existing email values.
ALTER TABLE users
  MODIFY email VARCHAR(254) NOT NULL;

-- STEP C: add uniqueness only after duplicate preflight returns NO rows.
-- If a unique index already exists, skip this statement.
ALTER TABLE users
  ADD UNIQUE KEY uq_users_email (email);
-- The previous non-unique idx_users_email may be left temporarily; remove it only
-- after confirming the unique index exists and it is not needed by another plan.
-- ALTER TABLE users DROP INDEX idx_users_email;

-- POST-FLIGHT
SHOW COLUMNS FROM users LIKE 'email';
SHOW INDEX FROM users;
SHOW COLUMNS FROM frontend;
