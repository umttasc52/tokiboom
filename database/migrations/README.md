# Database migrations

Run the SQL files in numeric order after taking a database backup.

The current migration is additive and uses `CREATE TABLE IF NOT EXISTS`. It creates the session, reward-attempt, reward-ledger, account-ledger, admin-audit, and privacy-policy tables required by the current application. It does not update or delete existing users, payments, settings, balances, or audit records.

Before applying it to an existing installation, compare the current definitions of any tables that already exist. `CREATE TABLE IF NOT EXISTS` will leave an existing table unchanged; it does not reconcile columns, indexes, or data types.

Example:

```bash
mysql --host=HOST --user=USER --password DATABASE < database/migrations/001_create_additive_application_tables.sql
```

Do not commit database credentials. Do not run migrations automatically during FTP deployment.
