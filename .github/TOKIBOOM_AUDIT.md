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
- `.github/workflows/ftp-deploy.yml`: excludes temporary `test.php` and `tests.php` probes from FTP publishing.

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
- The PHP FTP transfer previously failed with FTP 553 while trying to upload temporary `tokıboom/test.php`; the workflow now excludes temporary probes and a fresh deployment has been triggered. Confirm its final status before considering the server deployment complete.
- No database schema dump for `game_reward_attempts`, `game_reward_ledger` or `account_ledger` was available in the repository, so their exact production columns/indexes and end-to-end reward claim transaction cannot be fully verified from source alone.
- Reward claim is initiated after the Android AdMob rewarded callback. AdMob server-side verification (SSV) is not configured in the inspected app/API sources; the server's 60-second minimum attempt duration is not equivalent to cryptographic ad verification. Configure and verify AdMob SSV before treating rewards as production-secure.
- No live device test was performed for swipe/gameplay, app background/foreground, ad completion or reward posting. Use a test account and confirm one full level claim, retry behavior and next-level progression.
