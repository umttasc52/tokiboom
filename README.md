# TokıBoom

This repository contains the TokıBoom Android application and its PHP website/backend.

## Project layout

- `app/` — Android application module
- `gradle/`, `gradlew`, `build.gradle`, `settings.gradle`, `gradle.properties` — Android Gradle project
- `tokıboom/` — PHP website, API, admin panel, includes, and logs
- `tokıboom/assets/orijinal/` — retained source-artwork archive; not deployed to the hosting server
- `app/src/main/assets/game/` — 32 bundled WebP game and UI images
- `app/src/main/res/drawable-nodpi/tokiboom_world_background.webp` — bundled splash/world background
- `tokıboom/assets/orijinal/ic_launcher-playstore.png` — Google Play listing icon source, retained in the repository for store publishing.

## Build

```bash
./gradlew assembleDebug
```

The app uses the HTTPS API base URL configured in `app/build.gradle`. Override it with `-PtokiboomApiBaseUrl=https://your-domain/path` or `TOKIBOOM_API_BASE_URL`.

## Image assets

The Android application bundles all 33 game and large UI WebP images locally. Thirty-two files are stored in `app/src/main/assets/game/`; the world/splash background is stored in `app/src/main/res/drawable-nodpi/`. The app copies the bundled files into app-private storage and validates their WebP signatures before use. Gameplay and large UI artwork no longer depend on a server download.

Original artwork and the Play Store listing icon are retained in `tokıboom/assets/orijinal/` as repository sources only. They are deliberately excluded from FTPS deployment. The server-side WebP directory, asset manifest endpoint, and conversion endpoint have been retired.

## FTPS deployment

GitHub Actions deploys only the PHP website using strict FTPS. Source artwork folders are excluded from deployment. The workflow also removes the retired server game-image folders and their asset-manifest/conversion endpoints, then verifies those public URLs return 403, 404, or 410. Admin panel images under `admin/assets/` remain in use and are deployed normally.

The hosting account must support FTPS with a valid TLS certificate. Plaintext FTP is not used.
