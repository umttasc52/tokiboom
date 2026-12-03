-- Add the Google Play Store destination used by Rate the App / 5 Stars.
ALTER TABLE `settings`
  ADD COLUMN `playStoreUrl` varchar(2048) NOT NULL DEFAULT 'https://play.google.com/store/apps/details?id=com.app.tokiboom';
