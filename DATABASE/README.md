# VOPNIRA database files

## Which SQL should I use?

- **New/empty database:** import `if0_43508747_V.sql` once. It creates the cleaned schema, unique identity indexes, numeric balance/payment columns and the ledger/audit tables. It includes only safe default frontend/settings rows; it does not seed admin credentials or user/activity records.
- **Database already imported from the earlier cleaned schema:** do **not** import the schema file again. Take a full export outside the repository, then run `migrate-db-safety-complete.sql` once. It aligns existing columns/indexes, adds stable payment user IDs and ledger/audit tables, and imports historical reward/payment records into the unified ledger idempotently.
- **Admin row missing after a clean import:** `restore-admin.sql` restores the previous admin row if id=1 or username=admin is not already present. It contains a password hash and account metadata; keep the repository private and never publish the file. After login, change the admin password.

## Migration notes

- The migration is intended for the project's inactive/test database and does not delete users or payment history.
- It normalizes payment status to 0=pending, 1=paid, 2=rejected. Rejected requests are retained; future rejection/refund credits the user's balance and records a ledger event.
- It adds `payments.user_id`; `payments.sender` remains an email snapshot for display/history.
- Numeric conversion is gated. If migration emits a WARNING, the affected numeric conversion/index step was skipped; inspect the preflight rows and correct the data before enabling finance flows.
- Existing user balances are captured as opening-balance snapshots; previous movements are not fabricated. Existing game reward ledger rows are imported idempotently. Existing payment rows are informational history because their original balance-before/after values cannot be reconstructed reliably.
- Verify the post-flight column/index output and both `account_ledger` and `admin_audit_log` tables. This SQL is not automatically run by FTP deployment.

Always keep the real database backup outside Git. Do not run both the clean schema import and the migration against the same database.


## Latest schema snapshot (2026-11-28)

- `latest-schema-2026-11-28.sql` was created from the owner's newest database export after the database migration.
- This snapshot contains the current table definitions, indexes, and the default frontend/settings seed rows. It is a **schema snapshot / clean-import source**, not an update script for an already populated database. Do not import it over the live database; use it only to create a new empty database.
- The original export contained an admin row with a password hash. That row was intentionally removed from the repository copy. Restore/create the admin account separately using the private `restore-admin.sql` workflow, then change its password.
- Server/database identifiers in the export header were redacted. Keep future raw exports and full backups outside Git.
- The owner confirmed that `migrate-db-safety-complete.sql` imported successfully (106 queries). This does not replace application smoke tests for withdrawals, refunds, rewards, and account deletion.
