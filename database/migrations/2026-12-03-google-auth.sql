-- Additive Google identity support. Safe to run repeatedly on MariaDB 10.11.
SET @google_sub_column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'google_sub'
);
SET @google_sub_column_sql = IF(
    @google_sub_column_exists = 0,
    'ALTER TABLE users ADD COLUMN google_sub VARCHAR(255) CHARACTER SET ascii COLLATE ascii_bin NULL DEFAULT NULL AFTER achiev_3',
    'SELECT 1'
);
PREPARE google_sub_column_stmt FROM @google_sub_column_sql;
EXECUTE google_sub_column_stmt;
DEALLOCATE PREPARE google_sub_column_stmt;

SET @google_sub_index_exists = (
    SELECT COUNT(*) FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND INDEX_NAME = 'uq_users_google_sub'
);
SET @google_sub_index_sql = IF(
    @google_sub_index_exists = 0,
    'CREATE UNIQUE INDEX uq_users_google_sub ON users (google_sub)',
    'SELECT 1'
);
PREPARE google_sub_index_stmt FROM @google_sub_index_sql;
EXECUTE google_sub_index_stmt;
DEALLOCATE PREPARE google_sub_index_stmt;

CREATE TABLE IF NOT EXISTS google_auth_token_uses (
    token_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    used_at DATETIME NOT NULL,
    PRIMARY KEY (token_hash),
    KEY idx_google_auth_token_used_at (used_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
