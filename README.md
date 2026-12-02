# TokıBoom

This repository contains the TokıBoom Android application and its PHP website/backend.

## Project layout

- `app/` — Android application module
- `gradle/`, `gradlew`, `build.gradle`, `settings.gradle`, `gradle.properties` — Android Gradle project
- `app/src/main/assets/game/` — 22 standalone UI and numeric WebP images
- `app/src/main/assets/game/atlas/` — gameplay texture atlas and JSON frame metadata (25 sprites)
- `app/src/main/res/drawable-nodpi/tokiboom_world_background.webp` — bundled splash/world background
- `tokıboom/` — PHP website, API, admin panel, includes, and logs
- `tokıboom/assets/orijinal/` — retained source-artwork archive; not deployed to the hosting server
- `tokıboom/assets/orijinal/ic_launcher-playstore.png` — Google Play listing icon source, retained in the repository for store publishing.

## Build

```bash
./gradlew assembleDebug
```

The app uses the HTTPS API base URL configured in `app/build.gradle`. Override it with `-PtokiboomApiBaseUrl=https://your-domain/path` or `TOKIBOOM_API_BASE_URL`.

## Image assets

The 25 gameplay sprites (gems, bombs, and rockets) are stored in one WebP texture atlas with JSON frame metadata under `app/src/main/assets/game/atlas/`. The Android code reads both files directly from the app module's standard assets directory; no extra Gradle asset source directory or individual gameplay-sprite fallback files are needed.

The remaining 22 standalone UI and numeric WebP images stay under `app/src/main/assets/game/`. The world/splash background remains in `app/src/main/res/drawable-nodpi/`. The app copies only the standalone assets it still uses into app-private storage and validates their WebP signatures before use.

Original artwork and the Play Store listing icon are retained in `tokıboom/assets/orijinal/` as repository sources only. They are deliberately excluded from FTPS deployment. The server-side WebP directory, asset manifest endpoint, and conversion endpoint have been retired.

## FTPS deployment

GitHub Actions deploys only the PHP website using strict FTPS. Source artwork folders are excluded from deployment. The workflow also removes the retired server game-image folders and their asset-manifest/conversion endpoints, then verifies those public URLs return 403, 404, or 410. Admin panel images under `admin/assets/` remain in use and are deployed normally.
