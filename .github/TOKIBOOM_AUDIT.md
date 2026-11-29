# TokıBoom Android + PHP integration audit

Date: 2026-11-29
Repository: umttasc52/tokiboom (main)

## Scope reviewed
- Android game lifecycle, board/match logic, level configuration and game result/reward flow.
- PHP reward start/claim/cancel APIs, user authentication helper and profile/achievement response contract.
- Android server URL and level reward point parity.
- FTP deployment workflow behavior and recent GitHub Actions logs.

## Changes committed
- `tokıboom/api/gameRewardStart.php`: an authenticated new start now atomically replaces an existing unclaimed attempt's token and resets its 20-minute window. This recovers a session abandoned by a crash/network loss without accepting the previous token.
- `app/src/main/java/com/app/tokiboom/game/DrawThread.java`: guarded drawing/update loop and safe teardown error handling.
- `app/src/main/java/com/app/tokiboom/game/GameView.java`: fixed score display/counting, long-run and crossing match detection, falling-piece match timing, swipe bounds/precedence, UI-thread text updates, duplicate result-screen launches and surface thread shutdown.
- `app/src/main/java/com/app/tokiboom/activities/GameActivity.java`: validates the server start response against the current profile level and the server reward formula; cancels a late attempt response when the screen has already closed; safer activity teardown and cancellation.
- `app/src/main/java/com/app/tokiboom/activities/GameOverActivity.java`: avoids claim/cancel overlap, safely dismisses progress on teardown and retries an already-earned reward claim without making the player watch another ad.
- `.github/workflows/ftp-deploy.yml`: excludes temporary `test.php`/`tests.php` probes and project notes; uses a refreshed FTP sync-state file to avoid stale remote-state replacements.

- `app/src/main/java/com/app/tokiboom/activities/FeedbackActivity.java`: adds the form-urlencoded content type required by PHP `$_POST`, matches server-side title/message limits, and displays HTTP error responses.
- `app/src/main/java/com/app/tokiboom/activities/MyWalletActivity.java`: adds the expected form content type to both wallet POST calls and removes duplicate/confusing response toasts.
- `app/src/main/java/com/app/tokiboom/activities/SignUpActivity.java`: validates the server's minimum password length and name/email limits before sending.
- `app/src/main/java/com/app/tokiboom/activities/SplashActivity.java`: correctly form-encodes the version check expected by `appUpdate.php`.
- `app/src/main/java/com/app/tokiboom/util/ErrorLogger.java`: guards the Android 11+ storage-manager API and falls back to app-scoped logging on older supported Android versions.
- `tokıboom/includes/game-reward.php` and `tokıboom/api/profile.php`: mark token-bearing reward responses and personal profile data as no-store.
- `tokıboom/api/App-Settings.php`: uses a stable `__DIR__` include, enforces POST and handles unavailable settings without warnings.
- `app/build.gradle` + `Config.java`: one build-configured SevApp API base URL; removed the stale mobilprof fallback. Android workflow now publishes the tested debug APK as an artifact.

## Verified consistency
- Android `Levels.java` has 70 levels.
- All 70 Android point values match PHP `app_game_reward_points(level) = level + 9`.
- Earlier Android build runs for the changed code completed successfully; latest checked build for commit `1ff4fd6e838225ca0dabb91b0dd952468f5e5d58` completed successfully.
- PHP lint and admin JavaScript syntax checks passed in the FTP run before the upload step.

## Preserved
- Admin panel and its login files.
- Existing user/account data and database tables.
- Existing database migration files. No live SQL migration was applied.

## Remaining verification / known limits
- FTP first failed with 553 because the previous sync manifest was stale. The workflow now uses `.ftp-deploy-sync-state-v2.json`; the fresh sync and later PHP deployments completed successfully (runs 46304680456, 46304826808, 46305249222 and 46305252638). Temporary test probes and project notes are excluded from future deployments, and FTP runs are serialized with a concurrency group. Exclusions do not delete any copies previously uploaded to the remote server.
- No database schema dump for `game_reward_attempts`, `game_reward_ledger` or `account_ledger` was available in the repository, so their exact production columns/indexes and end-to-end reward claim transaction cannot be fully verified from source alone.
- Reward claim is initiated after the Android AdMob rewarded callback. AdMob server-side verification (SSV) is not configured in the inspected app/API sources; the server's 60-second minimum attempt duration is not equivalent to cryptographic ad verification. Configure and verify AdMob SSV before treating rewards as production-secure.
- No live device test was performed for swipe/gameplay, app background/foreground, ad completion or reward posting. Use a test account and confirm one full level claim, retry behavior and next-level progression.
- Android builds completed successfully through the reward-flow fixes; the latest build including form/content-type and BuildConfig changes plus APK artifact upload was still running at the time of this audit update.
