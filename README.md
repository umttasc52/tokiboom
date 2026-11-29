# TokıBoom

This repository contains the TokıBoom Android application and its PHP website/backend.

## Project layout

- `app/` — Android application module
- `gradle/`, `gradlew`, `build.gradle`, `settings.gradle`, `gradle.properties` — Android Gradle project at repository root
- `tokıboom/` — PHP website, API, admin panel, includes, and logs
- `.github/workflows/` — CI and FTP deployment

Open/clone this repository root directly in CodeAssist IDE. The Android project is no longer nested under `uygulama/`.

## Build

The Android app requires the deployed HTTPS API base URL:

```bash
./gradlew assembleDebug -PvopniraApiBaseUrl=https://YOUR-LIVE-DOMAIN
```

Alternatively provide `VOPNIRA_API_BASE_URL` in the build environment or `vopniraApiBaseUrl` in a user-level Gradle properties file outside this repository. Include the hosting subdirectory if required, without a trailing slash. The build intentionally fails if the value is missing or is not HTTPS.

## AppLovin Quality Service

Provide `APPLOVIN_QUALITY_API_KEY` through the environment or `-PapplovinQualityApiKey=...`. Do not commit private API keys.

## FTP deployment

GitHub Actions deploys the PHP site from `tokıboom/` along with the other tracked website files, while Android Gradle sources and build files are excluded from FTP deployment.
