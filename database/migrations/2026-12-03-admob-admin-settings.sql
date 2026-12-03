-- Add admin-managed AdMob ad units and interstitial frequency controls.
ALTER TABLE `settings`
  ADD COLUMN `admobBannerId` varchar(80) NOT NULL DEFAULT 'ca-app-pub-2680848791349501/6488268059',
  ADD COLUMN `admobInterstitialId` varchar(80) NOT NULL DEFAULT 'ca-app-pub-2680848791349501/2325982561',
  ADD COLUMN `admobRewardId` varchar(80) NOT NULL DEFAULT 'ca-app-pub-2680848791349501/3254378863',
  ADD COLUMN `interstitialEvery` smallint(5) UNSIGNED NOT NULL DEFAULT 3,
  ADD COLUMN `interstitialCooldown` smallint(5) UNSIGNED NOT NULL DEFAULT 120;
