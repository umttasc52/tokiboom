-- Add the destination URL used by the Android app's Our Website action.
ALTER TABLE `settings`
  ADD COLUMN `websiteUrl` varchar(2048) NOT NULL DEFAULT 'https://sevapp.store/tok%C4%B1boom';
