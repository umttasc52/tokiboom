-- VOPNIRA complete DB alignment and safety migration (run once).
-- Target: DB imported from DATABASE/if0_43508747_V.sql plus restored admin row.
-- Take a full backup outside Git first. Does not delete accounts/payment history.
-- No CREATE ROUTINE privilege is needed. Numeric conversions are gated; warnings mean
-- those columns remain unmigrated and must be reviewed before using finance actions.

-- PRE-FLIGHT: review returned rows. Duplicate emails must be reconciled without deleting users.
SELECT id,mocions FROM users WHERE TRIM(COALESCE(mocions,'')) NOT REGEXP '^[0-9]{1,18}$';
SELECT id,level,status FROM users
 WHERE (level IS NOT NULL AND TRIM(level)<>'' AND TRIM(level) NOT REGEXP '^[0-9]{1,10}$')
    OR status<0 OR status>255;
SELECT id,mocions,confirm FROM payments WHERE TRIM(COALESCE(mocions,'')) NOT REGEXP '^[0-9]{1,18}$';
SELECT id,withMin,giftPoints FROM settings
 WHERE (withMin IS NOT NULL AND TRIM(withMin)<>'' AND TRIM(withMin) NOT REGEXP '^[0-9]{1,18}$')
    OR TRIM(COALESCE(giftPoints,'')) NOT REGEXP '^[0-9]{1,10}$';
SELECT LOWER(TRIM(email)) normalized_email,COUNT(*) duplicate_count,GROUP_CONCAT(id ORDER BY id) user_ids
 FROM users GROUP BY LOWER(TRIM(email)) HAVING COUNT(*)>1;
SELECT username,COUNT(*) duplicate_count FROM admin GROUP BY username HAVING COUNT(*)>1;
SELECT LOWER(TRIM(email)) normalized_email,COUNT(*) duplicate_count FROM admin
 GROUP BY LOWER(TRIM(email)) HAVING COUNT(*)>1;

SET @duplicate_users := (
 SELECT COUNT(*) FROM (SELECT LOWER(TRIM(email)) e FROM users GROUP BY LOWER(TRIM(email)) HAVING COUNT(*)>1) d
);
SET @safe_numeric_conversion := IF(
 (SELECT COUNT(*) FROM users
  WHERE TRIM(COALESCE(mocions,'')) NOT REGEXP '^[0-9]{1,18}$'
     OR (level IS NOT NULL AND TRIM(level)<>'' AND TRIM(level) NOT REGEXP '^[0-9]{1,10}$')
     OR (level IS NOT NULL AND TRIM(level) REGEXP '^[0-9]{1,10}$' AND CAST(TRIM(level) AS UNSIGNED)>4294967295)
     OR status<0 OR status>255)=0
 AND (SELECT COUNT(*) FROM payments WHERE TRIM(COALESCE(mocions,'')) NOT REGEXP '^[0-9]{1,18}$')=0
 AND (SELECT COUNT(*) FROM settings
      WHERE (withMin IS NOT NULL AND TRIM(withMin)<>'' AND TRIM(withMin) NOT REGEXP '^[0-9]{1,18}$')
         OR TRIM(COALESCE(giftPoints,'')) NOT REGEXP '^[0-9]{1,10}$'
         OR (TRIM(COALESCE(giftPoints,'')) REGEXP '^[0-9]{1,10}$' AND CAST(TRIM(giftPoints) AS UNSIGNED)>4294967295))=0,
 1,0
);

-- Normalize account email only if normalized duplicates do not exist.
SET @sql := IF(@duplicate_users=0,'UPDATE users SET email=LOWER(TRIM(email))',
 'SELECT ''WARNING: users.email normalization skipped; duplicate email groups exist'' AS migration_note');
PREPARE db_stmt FROM @sql; EXECUTE db_stmt; DEALLOCATE PREPARE db_stmt;
UPDATE admin SET email=LOWER(TRIM(email));
UPDATE deleteduser SET email=LOWER(TRIM(email));
UPDATE notification SET notiuser=LOWER(TRIM(notiuser));
UPDATE feedback SET sender=LOWER(TRIM(sender));
UPDATE payments SET sender=LOWER(TRIM(sender));
UPDATE frontend SET email=LOWER(TRIM(email));

-- Add stable user_id to payment history and replace the email-based index.
SET @has_user_id := (SELECT COUNT(*) FROM information_schema.columns
 WHERE table_schema=DATABASE() AND table_name='payments' AND column_name='user_id');
SET @sql := IF(@has_user_id=0,'ALTER TABLE payments ADD COLUMN user_id INT(11) DEFAULT NULL AFTER id',
 'SELECT ''payments.user_id already exists'' AS migration_note');
PREPARE db_stmt FROM @sql; EXECUTE db_stmt; DEALLOCATE PREPARE db_stmt;
SET @has_sender_index := (SELECT COUNT(*) FROM information_schema.statistics
 WHERE table_schema=DATABASE() AND table_name='payments' AND index_name='idx_payments_sender_confirm');
SET @sql := IF(@has_sender_index>0,'ALTER TABLE payments DROP INDEX idx_payments_sender_confirm',
 'SELECT ''Legacy payment sender index absent'' AS migration_note');
PREPARE db_stmt FROM @sql; EXECUTE db_stmt; DEALLOCATE PREPARE db_stmt;

-- Normalize payment status: 0=pending, 1=paid, 2=rejected.
UPDATE payments SET confirm=CASE
 WHEN LOWER(TRIM(COALESCE(confirm,''))) IN ('1','paid','complete','completed') THEN 1
 WHEN LOWER(TRIM(COALESCE(confirm,''))) IN ('2','rejected','declined','failed','cancelled','canceled') THEN 2
 ELSE 0 END;
UPDATE payments p LEFT JOIN users u ON LOWER(TRIM(u.email))=LOWER(TRIM(p.sender))
 SET p.user_id=u.id WHERE p.user_id IS NULL;

ALTER TABLE admin MODIFY email VARCHAR(254) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL;
ALTER TABLE deleteduser MODIFY email VARCHAR(254) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL;
ALTER TABLE feedback MODIFY sender VARCHAR(254) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL;
ALTER TABLE frontend
 MODIFY name VARCHAR(80) NOT NULL,
 MODIFY email VARCHAR(254) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL,
 MODIFY playStore VARCHAR(2048) NOT NULL,
 MODIFY about VARCHAR(500) NOT NULL;
ALTER TABLE notification MODIFY notiuser VARCHAR(254) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL;
ALTER TABLE users MODIFY email VARCHAR(254) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL;
ALTER TABLE payments MODIFY sender VARCHAR(254) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL;

-- Convert legacy numeric text only if every relevant value is valid and fits PHP's signed integer range.
SET @sql := IF(@safe_numeric_conversion=1,
 'UPDATE users SET mocions=CAST(TRIM(mocions) AS UNSIGNED),level=CASE WHEN level IS NULL OR LENGTH(TRIM(level))=0 THEN 1 ELSE CAST(TRIM(level) AS UNSIGNED) END',
 'SELECT ''WARNING: users balance/level conversion skipped; inspect preflight rows'' AS migration_note');
PREPARE db_stmt FROM @sql; EXECUTE db_stmt; DEALLOCATE PREPARE db_stmt;
SET @sql := IF(@safe_numeric_conversion=1,'UPDATE payments SET mocions=CAST(TRIM(mocions) AS UNSIGNED)',
 'SELECT ''WARNING: payment amount conversion skipped; inspect preflight rows'' AS migration_note');
PREPARE db_stmt FROM @sql; EXECUTE db_stmt; DEALLOCATE PREPARE db_stmt;
SET @sql := IF(@safe_numeric_conversion=1,
 'UPDATE settings SET withMin=CASE WHEN withMin IS NULL OR LENGTH(TRIM(withMin))=0 THEN NULL ELSE CAST(TRIM(withMin) AS UNSIGNED) END,giftPoints=CAST(TRIM(giftPoints) AS UNSIGNED)',
 'SELECT ''WARNING: settings numeric conversion skipped; inspect preflight rows'' AS migration_note');
PREPARE db_stmt FROM @sql; EXECUTE db_stmt; DEALLOCATE PREPARE db_stmt;

SET @sql := IF(@safe_numeric_conversion=1,
 'ALTER TABLE users MODIFY mocions BIGINT(20) UNSIGNED NOT NULL DEFAULT 0, MODIFY level INT(10) UNSIGNED NOT NULL DEFAULT 1, MODIFY status TINYINT(3) UNSIGNED NOT NULL DEFAULT 1',
 'SELECT ''WARNING: numeric users column types not changed'' AS migration_note');
PREPARE db_stmt FROM @sql; EXECUTE db_stmt; DEALLOCATE PREPARE db_stmt;
SET @sql := IF(@safe_numeric_conversion=1,
 'ALTER TABLE payments MODIFY mocions BIGINT(20) UNSIGNED NOT NULL, MODIFY confirm TINYINT(3) UNSIGNED NOT NULL DEFAULT 0',
 'SELECT ''WARNING: numeric payment column types not changed'' AS migration_note');
PREPARE db_stmt FROM @sql; EXECUTE db_stmt; DEALLOCATE PREPARE db_stmt;
SET @sql := IF(@safe_numeric_conversion=1,
 'ALTER TABLE settings MODIFY withMin BIGINT(20) UNSIGNED DEFAULT NULL, MODIFY giftPoints INT(10) UNSIGNED NOT NULL DEFAULT 0',
 'SELECT ''WARNING: numeric settings column types not changed'' AS migration_note');
PREPARE db_stmt FROM @sql; EXECUTE db_stmt; DEALLOCATE PREPARE db_stmt;

-- Enforce case-insensitive unique user email when duplicate preflight is clear.
SET @has_users_email_idx := (SELECT COUNT(*) FROM information_schema.statistics
 WHERE table_schema=DATABASE() AND table_name='users' AND index_name='idx_users_email');
SET @sql := IF(@has_users_email_idx>0 AND @duplicate_users=0,'ALTER TABLE users DROP INDEX idx_users_email',
 'SELECT ''Old user email index not dropped (absent or duplicate gate)'' AS migration_note');
PREPARE db_stmt FROM @sql; EXECUTE db_stmt; DEALLOCATE PREPARE db_stmt;
SET @has_users_email_unique := (SELECT COUNT(*) FROM (
 SELECT index_name FROM information_schema.statistics
 WHERE table_schema=DATABASE() AND table_name='users' AND non_unique=0 AND index_type='BTREE'
 GROUP BY index_name HAVING COUNT(*)=1 AND MAX(column_name)='email' AND MIN(seq_in_index)=1
) unique_email_indexes);
SET @sql := IF(@duplicate_users=0 AND @has_users_email_unique=0,
 'ALTER TABLE users ADD UNIQUE KEY uq_users_email (email)',
 'SELECT ''users.email UNIQUE index exists or duplicate gate prevented creation'' AS migration_note');
PREPARE db_stmt FROM @sql; EXECUTE db_stmt; DEALLOCATE PREPARE db_stmt;

-- Unique admin login identity; don't add duplicate redundant indexes.
SET @duplicate_admin_username := (SELECT COUNT(*) FROM (SELECT username FROM admin GROUP BY username HAVING COUNT(*)>1) d);
SET @duplicate_admin_email := (SELECT COUNT(*) FROM (SELECT LOWER(TRIM(email)) e FROM admin GROUP BY LOWER(TRIM(email)) HAVING COUNT(*)>1) d);
SET @has_admin_username_unique := (SELECT COUNT(*) FROM (
 SELECT index_name FROM information_schema.statistics
 WHERE table_schema=DATABASE() AND table_name='admin' AND non_unique=0
 GROUP BY index_name HAVING COUNT(*)=1 AND MAX(column_name)='username' AND MIN(seq_in_index)=1
) unique_admin_names);
SET @sql := IF(@duplicate_admin_username=0 AND @has_admin_username_unique=0,
 'ALTER TABLE admin ADD UNIQUE KEY uq_admin_username (username)',
 'SELECT ''Admin username unique index exists or duplicate gate prevented creation'' AS migration_note');
PREPARE db_stmt FROM @sql; EXECUTE db_stmt; DEALLOCATE PREPARE db_stmt;
SET @has_admin_email_unique := (SELECT COUNT(*) FROM (
 SELECT index_name FROM information_schema.statistics
 WHERE table_schema=DATABASE() AND table_name='admin' AND non_unique=0
 GROUP BY index_name HAVING COUNT(*)=1 AND MAX(column_name)='email' AND MIN(seq_in_index)=1
) unique_admin_emails);
SET @sql := IF(@duplicate_admin_email=0 AND @has_admin_email_unique=0,
 'ALTER TABLE admin ADD UNIQUE KEY uq_admin_email (email)',
 'SELECT ''Admin email unique index exists or duplicate gate prevented creation'' AS migration_note');
PREPARE db_stmt FROM @sql; EXECUTE db_stmt; DEALLOCATE PREPARE db_stmt;

SET @has_payment_user_index := (SELECT COUNT(*) FROM information_schema.statistics
 WHERE table_schema=DATABASE() AND table_name='payments' AND index_name='idx_payments_user_status');
SET @sql := IF(@has_payment_user_index=0,'ALTER TABLE payments ADD KEY idx_payments_user_status (user_id,confirm)',
 'SELECT ''Payment user/status index exists'' AS migration_note');
PREPARE db_stmt FROM @sql; EXECUTE db_stmt; DEALLOCATE PREPARE db_stmt;

CREATE TABLE IF NOT EXISTS account_ledger (
 id BIGINT(20) UNSIGNED NOT NULL AUTO_INCREMENT,
 user_id INT(11) DEFAULT NULL,
 event_type ENUM('game_reward','withdrawal_request','withdrawal_paid','withdrawal_rejected','admin_adjustment','account_deletion') NOT NULL,
 direction ENUM('credit','debit','info') NOT NULL,
 amount BIGINT(20) UNSIGNED NOT NULL DEFAULT 0,
 balance_before BIGINT(20) UNSIGNED DEFAULT NULL,
 balance_after BIGINT(20) UNSIGNED DEFAULT NULL,
 reference_type VARCHAR(32) DEFAULT NULL,
 reference_id BIGINT(20) UNSIGNED DEFAULT NULL,
 idempotency_key VARCHAR(100) NOT NULL,
 actor VARCHAR(100) DEFAULT NULL,
 reason VARCHAR(500) DEFAULT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY (id),
 UNIQUE KEY uq_account_ledger_idempotency (idempotency_key),
 KEY idx_account_ledger_user_time (user_id,created_at),
 KEY idx_account_ledger_reference (reference_type,reference_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS admin_audit_log (
 id BIGINT(20) UNSIGNED NOT NULL AUTO_INCREMENT,
 admin_username VARCHAR(50) NOT NULL,
 action VARCHAR(80) NOT NULL,
 entity_type VARCHAR(40) NOT NULL,
 entity_id BIGINT(20) UNSIGNED DEFAULT NULL,
 details VARCHAR(500) DEFAULT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY (id),
 KEY idx_admin_audit_time (created_at),
 KEY idx_admin_audit_entity (entity_type,entity_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Snapshot each existing balance as the ledger opening point; prior movements are unavailable.
INSERT IGNORE INTO account_ledger
(user_id,event_type,direction,amount,balance_before,balance_after,reference_type,reference_id,idempotency_key,actor,reason)
SELECT id,'admin_adjustment','info',mocions,NULL,mocions,'user',id,CONCAT('opening-balance:',id),
       'migration','Opening balance snapshot; earlier balance history unavailable'
FROM users WHERE TRIM(COALESCE(mocions,'')) REGEXP '^[0-9]{1,18}
-- their original before/after balances cannot be reconstructed reliably.
INSERT IGNORE INTO account_ledger
(user_id,event_type,direction,amount,balance_before,balance_after,reference_type,reference_id,idempotency_key,actor,reason,created_at)
SELECT user_id,'game_reward','credit',points,balance_before,balance_after,'game_reward_attempt',attempt_id,
 CONCAT('game-reward:',attempt_id),'migration','Existing game reward ledger imported',created_at
FROM game_reward_ledger;

INSERT IGNORE INTO account_ledger
(user_id,event_type,direction,amount,reference_type,reference_id,idempotency_key,actor,reason)
SELECT user_id,
 CASE WHEN confirm=1 THEN 'withdrawal_paid' WHEN confirm=2 THEN 'withdrawal_rejected' ELSE 'withdrawal_request' END,
 'info',mocions,'payment',id,CONCAT('legacy-payment:',id),'migration',
 'Legacy payment retained; balance movement not reconstructed'
FROM payments WHERE TRIM(COALESCE(mocions,'')) REGEXP '^[0-9]{1,18}$';

-- POST-FLIGHT: inspect types, indexes and migration_note warnings.
SHOW COLUMNS FROM users;
SHOW INDEX FROM users;
SHOW COLUMNS FROM frontend;
SHOW COLUMNS FROM payments;
SHOW INDEX FROM payments;
SHOW COLUMNS FROM settings;
SHOW INDEX FROM admin;
SHOW TABLES LIKE 'account_ledger';
SHOW TABLES LIKE 'admin_audit_log';
;

-- Import historical rewards idempotently. Legacy payments are informational because
-- their original before/after balances cannot be reconstructed reliably.
INSERT IGNORE INTO account_ledger
(user_id,event_type,direction,amount,balance_before,balance_after,reference_type,reference_id,idempotency_key,actor,reason,created_at)
SELECT user_id,'game_reward','credit',points,balance_before,balance_after,'game_reward_attempt',attempt_id,
 CONCAT('game-reward:',attempt_id),'migration','Existing game reward ledger imported',created_at
FROM game_reward_ledger;

INSERT IGNORE INTO account_ledger
(user_id,event_type,direction,amount,reference_type,reference_id,idempotency_key,actor,reason)
SELECT user_id,
 CASE WHEN confirm=1 THEN 'withdrawal_paid' WHEN confirm=2 THEN 'withdrawal_rejected' ELSE 'withdrawal_request' END,
 'info',mocions,'payment',id,CONCAT('legacy-payment:',id),'migration',
 'Legacy payment retained; balance movement not reconstructed'
FROM payments WHERE TRIM(COALESCE(mocions,'')) REGEXP '^[0-9]{1,18}$';

-- POST-FLIGHT: inspect types, indexes and migration_note warnings.
SHOW COLUMNS FROM users;
SHOW INDEX FROM users;
SHOW COLUMNS FROM frontend;
SHOW COLUMNS FROM payments;
SHOW INDEX FROM payments;
SHOW COLUMNS FROM settings;
SHOW INDEX FROM admin;
SHOW TABLES LIKE 'account_ledger';
SHOW TABLES LIKE 'admin_audit_log';
