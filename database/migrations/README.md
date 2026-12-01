# Database migrations

## Import

1. Export a full database backup first.
2. Import `001_create_additive_application_tables.sql` from phpMyAdmin or the MySQL client.
3. The file is designed for MariaDB 10.11+ and can be imported again safely.

The migration creates the six application tables only when they are missing. For existing tables, it leaves their columns, indexes, and rows intact, except for one deliberate compatibility adjustment: `admin_audit_log.details` is widened from `VARCHAR(500)` to `TEXT` so longer admin audit descriptions are stored without truncation. Existing audit data is preserved.

It does not update or delete users, payments, settings, balances, reward history, or existing ledger/audit records. It does not reset AUTO_INCREMENT values or run automatically during FTP deployment.

## Important

`CREATE TABLE IF NOT EXISTS` does not reconcile arbitrary schema differences. This migration intentionally keeps the column types and indexes compatible with the supplied production database dump rather than forcing unrelated type changes on live data.

Do not commit database credentials.
