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

The Android app downloads the 31 game and UI images as WebP files from the PHP asset manifest. Each downloaded file is checked against its declared size and SHA-256 hash, then cached privately on the device.

The only server-side copies of these runtime assets are the optimized WebP files in `tokıboom/assets/images/`. No PNG source set is stored in this repository, uploaded to the hosting account, or converted during deployment. To add or replace an asset, upload the prepared WebP file directly to the server's `assets/images/` directory and update the allow-listed `assetNames` array in `tokıboom/api/assets.php` when adding a new filename.

Native Android resources such as launcher graphics, layouts, and icons remain in `app/src/main/res/`.

## FTPS deployment

GitHub Actions deploys the PHP site from `tokıboom/` over explicit FTPS (port 21), while Android Gradle sources and build files are excluded from the transfer. The entire server-owned `assets/images/` directory is excluded from deployment synchronization, so existing WebP files and its server-side configuration are never overwritten or deleted by a website deployment. After deployment, the workflow verifies the live 31-file WebP manifest, file signatures, sizes, and SHA-256 hashes.

The hosting account must support FTPS with a valid TLS certificate; plaintext FTP is intentionally not used.
