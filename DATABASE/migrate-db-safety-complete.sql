-- VOPNIRA database safety/alignment migration (one-time)
-- Target: the database imported from DATABASE/if0_43508747_V.sql.
-- Take a full export outside Git before running. This migration stops before changing
-- numeric data if it finds malformed balances, amounts, settings or progression values.
-- Tested by source/schema review only; not executed against the hosting database.
--
-- The project is inactive and the imported database is expected to contain only the
-- restored admin + default frontend/settings rows. Do not run on a different DB.

DELIMITER $$

DROP PROCEDURE IF EXISTS vopnira_migrate_db_safety $$
CREATE PROCEDURE vopnira_migrate_db_safety()
BEGIN
  DECLARE bad_count BIGINT DEFAULT 0;
  DECLARE duplicate_count BIGINT DEFAULT 0;
  DECLARE has_column INT DEFAULT 0;
  DECLARE has_index INT DEFAULT 0;

  -- Refuse unsafe numeric conversions instead of silently turning malformed values into 0.
  SELECT COUNT(*) INTO bad_count
  FROM users
  WHERE TRIM(COALESCE(mocions,'')) NOT REGEXP '^[0-9]{1,19}$'
     OR (level IS NOT NULL AND TRIM(level) NOT REGEXP '^[0-9]{1,10}$');
  IF bad_count > 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Migration stopped: users balance/level contains non-numeric data; review it before migration.';
  END IF;

  SELECT COUNT(*) INTO bad_count
  FROM payments
  WHERE TRIM(COALESCE(mocions,'')) NOT REGEXP '^[0-9]{1,19}$';
  IF bad_count > 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Migration stopped: payment amount contains non-numeric data; review it before migration.';
  END IF;

  SELECT COUNT(*) INTO bad_count
  FROM settings
  WHERE (withMin IS NOT NULL AND TRIM(withMin) <> '' AND TRIM(withMin) NOT REGEXP '^[0-9]{1,19}$')
     OR TRIM(COALESCE(giftPoints,'')) NOT REGEXP '^[0-9]{1,10}$';
  IF bad_count > 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Migration stopped: settings minimum/gift points contains non-numeric data.';
  END IF;

  SELECT COUNT(*) INTO duplicate_count
  FROM (
    SELECT LOWER(TRIM(email)) AS normalized_email
    FROM users
    GROUP BY LOWER(TRIM(email))
    HAVING COUNT(*) > 1
  ) duplicate_emails;
  IF duplicate_count > 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Migration stopped: duplicate normalized user emails exist; resolve them without deleting accounts.';
  END IF;

  SELECT COUNT(*) INTO duplicate_count
  FROM (SELECT username FROM admin GROUP BY username HAVING COUNT(*)>1) duplicate_admin_names;
  IF duplicate_count > 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Migration stopped: duplicate admin usernames exist.';
  END IF;
  SELECT COUNT(*) INTO duplicate_count
  FROM (SELECT LOWER(TRIM(email)) AS normalized_email FROM admin GROUP BY LOWER(TRIM(email)) HAVING COUNT(*)>1) duplicate_admin_emails;
  IF duplicate_count > 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Migration stopped: duplicate admin emails exist.';
  END IF;

  -- Normalize existing numeric text after validation.
  UPDATE users SET email=LOWER(TRIM(email)), mocions=CAST(TRIM(mocions) AS UNSIGNED),
                   level=CASE WHEN level IS NULL OR TRIM(level)='' THEN 1 ELSE CAST(TRIM(level) AS UNSIGNED) END;
  UPDATE deleteduser SET email=LOWER(TRIM(email));
  UPDATE notification SET notiuser=LOWER(TRIM(notiuser));
  UPDATE feedback SET sender=LOWER(TRIM(sender));
  UPDATE admin SET email=LOWER(TRIM(email));
  UPDATE frontend SET email=LOWER(TRIM(email));
  UPDATE settings
     SET withMin=CASE WHEN withMin IS NULL OR TRIM(withMin)='' THEN NULL ELSE CAST(TRIM(withMin) AS UNSIGNED) END,
         giftPoints=CAST(TRIM(giftPoints) AS UNSIGNED);

  -- Add the stable user ID to withdrawals; sender remains a display snapshot.
  SELECT COUNT(*) INTO has_column
  FROM information_schema.columns
  WHERE table_schema=DATABASE() AND table_name='payments' AND column_name='user_id';
  IF has_column=0 THEN
    ALTER TABLE payments ADD COLUMN user_id INT(11) DEFAULT NULL AFTER id;
  END IF;

  -- Remove the email-based composite index before widening sender; user_id is indexed instead.
  SELECT COUNT(*) INTO has_index
  FROM information_schema.statistics
  WHERE table_schema=DATABASE() AND table_name='payments' AND index_name='idx_payments_sender_confirm';
  IF has_index>0 THEN
    ALTER TABLE payments DROP INDEX idx_payments_sender_confirm;
  END IF;

  -- Convert legacy payment states to 0=pending, 1=paid, 2=rejected.
  UPDATE payments
     SET confirm=CASE
       WHEN LOWER(TRIM(COALESCE(confirm,''))) IN ('1','paid','complete','completed') THEN 1
       WHEN LOWER(TRIM(COALESCE(confirm,''))) IN ('2','rejected','declined','failed','cancelled','canceled') THEN 2
       ELSE 0
     END;
  UPDATE payments p
  LEFT JOIN users u ON LOWER(TRIM(u.email))=LOWER(TRIM(p.sender))
     SET p.user_id=u.id
   WHERE p.user_id IS NULL;

  ALTER TABLE admin
    MODIFY email VARCHAR(254) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL;
  SET has_index=0;
  SELECT COUNT(*) INTO has_index FROM information_schema.statistics
   WHERE table_schema=DATABASE() AND table_name='admin' AND index_name='uq_admin_username';
  IF has_index=0 THEN
    ALTER TABLE admin ADD UNIQUE KEY uq_admin_username (username);
  END IF;
  SET has_index=0;
  SELECT COUNT(*) INTO has_index FROM information_schema.statistics
   WHERE table_schema=DATABASE() AND table_name='admin' AND index_name='uq_admin_email';
  IF has_index=0 THEN
    ALTER TABLE admin ADD UNIQUE KEY uq_admin_email (email);
  END IF;
  ALTER TABLE deleteduser
    MODIFY email VARCHAR(254) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL;
  ALTER TABLE feedback
    MODIFY sender VARCHAR(254) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL;
  ALTER TABLE frontend
    MODIFY name VARCHAR(80) NOT NULL,
    MODIFY email VARCHAR(254) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL,
    MODIFY playStore VARCHAR(2048) NOT NULL,
    MODIFY about VARCHAR(500) NOT NULL;
  ALTER TABLE notification
    MODIFY notiuser VARCHAR(254) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL;
  ALTER TABLE users
    MODIFY email VARCHAR(254) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL,
    MODIFY mocions BIGINT(20) UNSIGNED NOT NULL DEFAULT 0,
    MODIFY level INT(10) UNSIGNED NOT NULL DEFAULT 1,
    MODIFY status TINYINT(3) UNSIGNED NOT NULL DEFAULT 1;
  ALTER TABLE payments
    MODIFY sender VARCHAR(254) CHARACTER SET ascii COLLATE ascii_general_ci NOT NULL,
    MODIFY mocions BIGINT(20) UNSIGNED NOT NULL,
    MODIFY confirm TINYINT(3) UNSIGNED NOT NULL DEFAULT 0;
  ALTER TABLE settings
    MODIFY withMin BIGINT(20) UNSIGNED DEFAULT NULL,
    MODIFY giftPoints INT(10) UNSIGNED NOT NULL DEFAULT 0;

  -- Replace the old non-unique email index with a case-insensitive unique index.
  SELECT COUNT(*) INTO has_index
  FROM information_schema.statistics
  WHERE table_schema=DATABASE() AND table_name='users'
    AND index_name='idx_users_email';
  IF has_index>0 THEN
    ALTER TABLE users DROP INDEX idx_users_email;
  END IF;
  SET has_index=0;
  SELECT COUNT(*) INTO has_index
  FROM (
    SELECT index_name
    FROM information_schema.statistics
    WHERE table_schema=DATABASE() AND table_name='users'
      AND non_unique=0 AND index_type='BTREE'
    GROUP BY index_name
    HAVING COUNT(*)=1 AND MAX(column_name)='email' AND MIN(seq_in_index)=1
  ) single_email_unique_indexes;
  IF COALESCE(has_index,0)=0 THEN
    ALTER TABLE users ADD UNIQUE KEY uq_users_email (email);
  END IF;

  SELECT COUNT(*) INTO has_index
  FROM information_schema.statistics
  WHERE table_schema=DATABASE() AND table_name='payments' AND index_name='idx_payments_user_status';
  IF has_index=0 THEN
    ALTER TABLE payments ADD KEY idx_payments_user_status (user_id,confirm);
  END IF;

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
END $$

DELIMITER ;

CALL vopnira_migrate_db_safety();
DROP PROCEDURE IF EXISTS vopnira_migrate_db_safety;

-- POST-FLIGHT checks: verify these show expected column types and indexes.
SHOW COLUMNS FROM users;
SHOW INDEX FROM users;
SHOW COLUMNS FROM frontend;
SHOW COLUMNS FROM payments;
SHOW INDEX FROM payments;
SHOW COLUMNS FROM settings;
SHOW TABLES LIKE 'account_ledger';
SHOW TABLES LIKE 'admin_audit_log';
