# TokıBoom

This repository contains the TokıBoom Android application and its PHP website/backend.

## Project layout

- `app/` — Android application module
- `gradle/`, `gradlew`, `build.gradle`, `settings.gradle`, `gradle.properties` — Android Gradle project
- `tokıboom/` — PHP website, API, admin panel, includes, logs, and server-managed assets
- `tokıboom/assets/orijinal/` — original artwork (PNG sources and already-WebP images), deployed to the server and not publicly accessible
- `tokıboom/assets/images/` — server-generated WebP artwork delivered to the Android app
- `tokıboom/assets/orijinal/ic_launcher-playstore.png` — Google Play listing icon source, deployed with the original artwork and excluded from WebP game-asset conversion.

## Build

```bash
./gradlew assembleDebug
```

The app uses the HTTPS API base URL configured in `app/build.gradle`. Override it with `-PtokiboomApiBaseUrl=https://your-domain/path` or `TOKIBOOM_API_BASE_URL`.

## Image asset pipeline

The Android application bundles its launcher artwork and vertical splash background locally so the first frame matches the final splash screen without waiting for a network download. The splash logo reuses the launcher foreground artwork. Game and large UI artwork are downloaded as WebP files from `/api/assets.php`, validated by size and SHA-256 hash, and stored in app-private cache. Small form icons are vector drawables.

Original PNGs and source WebP images belong in `tokıboom/assets/orijinal/`. FTPS deployment places them on the hosting server under `assets/orijinal/`; direct HTTP access to that directory is denied. After deployment, a one-time protected endpoint uses PHP GD to convert PNGs into WebP and copies already-WebP images into `assets/images/`, validating image type, dimensions, file size and hash before atomic replacement. Existing WebP files are not overwritten unless their source is newer.

To add an image, add its PNG or WebP source to `tokıboom/assets/orijinal/` and add the matching `.webp` filename to the allow-list in `tokıboom/api/assets.php`. A push to `main` or manual workflow run deploys and converts it. Do not place PNGs in Android app assets.

## FTPS deployment

GitHub Actions deploys the PHP website using strict FTPS. The entire server-owned `assets/images/` directory is excluded from synchronization, protecting generated WebP files. The workflow verifies the live manifest and every listed WebP signature, size, and SHA-256 hash after conversion.

The hosting account must support FTPS with a valid TLS certificate. Plaintext FTP is not used.
