-- Add an admin-managed support email consumed by the Android app settings API.
ALTER TABLE `settings`
  ADD COLUMN `supportEmail` varchar(254) NOT NULL DEFAULT 'support@mobilprof.store';
