-- VOPNIRA schema alignment migration
-- Built against DATABASE/if0_43508747_V.sql in branch maintenance/db-safety-step1-2.
-- Run on the VOPNIRA database only after taking a fresh full backup outside the repo.
-- This script is not run automatically by the website or deployment workflow.
--
-- Important:
-- 1. Run the PRE-FLIGHT duplicate query first.
-- 2. If it returns ANY rows, stop and resolve duplicates manually; do not delete/merge accounts automatically.
-- 3. Confirm the live schema matches the dump before proceeding.
-- 4. ALTER statements below widen fields only; they do not delete user/test data.
-- 5. The unique index creation is conditional so rerunning won't fail just because it already exists.

-- PRE-FLIGHT: duplicate emails, normalized for whitespace and case.
-- A unique index under utf8mb4_unicode_ci will be case-insensitive.
SELECT LOWER(TRIM(email)) AS normalized_email,
       COUNT(*) AS duplicate_count,
       GROUP_CONCAT(id ORDER BY id) AS user_ids
FROM users
GROUP BY LOWER(TRIM(email))
HAVING COUNT(*) > 1;

-- PRE-FLIGHT: verify current schema/indexes against the sanitized dump.
-- Live DB screenshot shows feedback.receiver; dump has feedback.reciver (typo drift).
-- This migration only alters feedback.sender and deliberately does not rename receiver.
SHOW COLUMNS FROM users;
SHOW INDEX FROM users;
SHOW COLUMNS FROM frontend;
SHOW COLUMNS FROM deleteduser;
SHOW COLUMNS FROM notification;
SHOW COLUMNS FROM feedback;
SHOW COLUMNS FROM payments;

-- STEP A: align site settings with admin/site-settings.php validation.
-- name <= 80, about <= 500, email <= 254, Play Store URL <= 2048.
ALTER TABLE frontend
  MODIFY name VARCHAR(80) NOT NULL,
  MODIFY email VARCHAR(254) NOT NULL,
  MODIFY playStore VARCHAR(2048) NOT NULL,
  MODIFY about VARCHAR(500) NOT NULL;

-- STEP B: widen non-indexed email fields used by registration and deletion history.
-- Keep indexed identity columns (notification.notireciver, live feedback.receiver,
-- payments.sender) at their current width for now: on older MySQL/MariaDB hosts,
-- widening them can exceed the InnoDB index-byte limit. Review those indexes
-- separately against the actual server version before changing them.
ALTER TABLE users
  MODIFY email VARCHAR(254) NOT NULL;

ALTER TABLE deleteduser
  MODIFY email VARCHAR(254) NOT NULL;

ALTER TABLE notification
  MODIFY notiuser VARCHAR(254) NOT NULL;

ALTER TABLE feedback
  MODIFY sender VARCHAR(254) NOT NULL;

-- STEP C: add UNIQUE email index only when there are no normalized duplicates
-- and no single-column UNIQUE index already exists. If duplicates exist,
-- the script safely skips index creation and reports that for manual review.
SET @duplicate_email_groups := (
  SELECT COUNT(*)
  FROM (
    SELECT LOWER(TRIM(email)) AS normalized_email
    FROM users
    GROUP BY LOWER(TRIM(email))
    HAVING COUNT(*) > 1
  ) AS duplicate_groups
);

SET @has_users_email_unique := (
  SELECT COUNT(*)
  FROM (
    SELECT index_name
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'users'
      AND non_unique = 0
      AND index_type = 'BTREE'
    GROUP BY index_name
    HAVING COUNT(*) = 1
       AND MAX(column_name) = 'email'
       AND MIN(seq_in_index) = 1
  ) AS unique_email_indexes
);
SET @add_users_email_unique_sql := IF(
  @duplicate_email_groups > 0,
  'SELECT ''Duplicate normalized emails exist; UNIQUE index was NOT added. Resolve duplicates manually.'' AS migration_note',
  IF(
    @has_users_email_unique = 0,
    'ALTER TABLE users ADD UNIQUE KEY uq_users_email (email)',
    'SELECT ''users.email already has a single-column unique index; skipped'' AS migration_note'
  )
);
PREPARE add_users_email_unique_stmt FROM @add_users_email_unique_sql;
EXECUTE add_users_email_unique_stmt;
DEALLOCATE PREPARE add_users_email_unique_stmt;

-- POST-FLIGHT: confirm resulting column definitions and indexes.
SHOW COLUMNS FROM users;
SHOW INDEX FROM users;
SHOW COLUMNS FROM frontend;
SHOW COLUMNS FROM deleteduser;
SHOW COLUMNS FROM notification;
SHOW COLUMNS FROM feedback;
SHOW COLUMNS FROM payments;
