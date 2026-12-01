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

## Database migration

Review and apply SQL migrations manually after taking a database backup. See `database/migrations/README.md`. The migrations are not executed by CI or FTP deployment.

## FTPS deployment

GitHub Actions deploys the PHP site from `tokıboom/` over explicit FTPS (port 21), while Android Gradle sources and build files are excluded from the transfer. The hosting account must support FTPS with a valid TLS certificate; plaintext FTP is intentionally not used.
