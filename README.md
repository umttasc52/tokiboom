# TokıBoom

This repository contains the TokıBoom Android application and its PHP website/backend.

## Project layout

- `app/` — Android application module
- `gradle/`, `gradlew`, `build.gradle`, `settings.gradle`, `gradle.properties` — Android Gradle project at repository root
- `tokıboom/` — PHP website, API, admin panel, includes, and logs
- `.github/workflows/` — CI and FTP deployment

Open/clone this repository root directly in CodeAssist IDE. The Android project is no longer nested under `uygulama/`.

## Build

The Android app is version 1.0.2 (versionCode 3) and uses the default HTTPS API base URL configured in `app/build.gradle`. Override it with `-PtokiboomApiBaseUrl=https://your-domain/path` or `TOKIBOOM_API_BASE_URL`; non-HTTPS values are rejected.

```bash
./gradlew assembleDebug
```

Include the hosting subdirectory when required; trailing slashes are removed automatically.

## Runtime image assets

The Android app downloads game and UI artwork as WebP files from the PHP asset manifest and verifies each file before caching it privately. The 31 original PNG sources are stored on the hosting server in `tokıboom/assets/images/` alongside their optimized WebP versions; they are not packaged into the APK or kept in this repository. The Android app downloads the WebP versions through the manifest and caches them privately. Original PNGs remain on the server for future edits and can be converted again through the protected deployment workflow.

Native Android resources such as launcher graphics, layouts, and icons remain in `app/src/main/res/`.

## FTPS deployment

GitHub Actions deploys the PHP site from `tokıboom/` over explicit FTPS (port 21), while Android Gradle sources and build files are excluded from the transfer. WebP generation runs on the hosting server from the original PNGs already stored in `assets/images/`. Both original PNGs and generated WebP files are excluded from ordinary deployment synchronization so they are not deleted or overwritten. The hosting account must support FTPS with a valid TLS certificate; plaintext FTP is intentionally not used.
