-- VOPNIRA: enforce unique user email addresses
-- IMPORTANT: Back up the live database first.
-- Step 1: Run this preflight query and manually reconcile duplicates before continuing.
-- Email comparison follows the users.email column collation (the shipped schema is case-insensitive).

SELECT LOWER(TRIM(email)) AS normalized_email, COUNT(*) AS row_count,
       GROUP_CONCAT(id ORDER BY id) AS user_ids
FROM users
GROUP BY LOWER(TRIM(email))
HAVING COUNT(*) > 1;

-- Step 2: Only after the query above returns no rows and the existing index name
-- has been confirmed, run the following statement:
-- ALTER TABLE users DROP INDEX idx_users_email,
--   ADD UNIQUE KEY uq_users_email (email);

-- Do not automatically delete/merge duplicate users. Reconcile balances,
-- withdrawals, notifications, and account ownership manually before migration.
