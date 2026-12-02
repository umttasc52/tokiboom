# TokıBoom

This repository contains the TokıBoom Android application and its PHP website/backend.

## Project layout

- `app/` — Android application module
- `gradle/`, `gradlew`, `build.gradle`, `settings.gradle`, `gradle.properties` — Android Gradle project
- `tokıboom/` — PHP website, API, admin panel, includes, logs, and server-managed assets
- `tokıboom/assets/orijinal/` — original PNG artwork, deployed to the server and not publicly accessible
- `tokıboom/assets/images/` — server-generated WebP artwork delivered to the Android app

## Build

```bash
./gradlew assembleDebug
```

The app uses the HTTPS API base URL configured in `app/build.gradle`. Override it with `-PtokiboomApiBaseUrl=https://your-domain/path` or `TOKIBOOM_API_BASE_URL`.

## Image asset pipeline

The Android application contains no source PNG artwork. It downloads only WebP files from `/api/assets.php`, validates each file's size and SHA-256 hash, and stores verified files in app-private cache.

Original PNGs belong in `tokıboom/assets/orijinal/`. FTPS deployment places them on the hosting server under `assets/orijinal/`; direct HTTP access to that directory is denied. After deployment, a one-time protected server endpoint uses PHP GD to convert new or updated PNGs into WebP files in `assets/images/`, preserving dimensions and transparency. Existing WebP files are not overwritten unless their corresponding PNG is newer.

To add an image, add its PNG to `tokıboom/assets/orijinal/` and add the matching `.webp` filename to the allow-list in `tokıboom/api/assets.php`. A push to `main` or manual workflow run deploys and converts it. Do not place PNGs in Android app assets.

## FTPS deployment

GitHub Actions deploys the PHP website using strict FTPS. The entire server-owned `assets/images/` directory is excluded from synchronization, protecting generated WebP files. The workflow verifies the live manifest and every listed WebP signature, size, and SHA-256 hash after conversion.

The hosting account must support FTPS with a valid TLS certificate. Plaintext FTP is not used.
