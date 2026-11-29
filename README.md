# TokıBoom

This repository contains the TokıBoom Android application and its PHP website/backend.

## Project layout

- `app/` — Android application module
- `gradle/`, `gradlew`, `build.gradle`, `settings.gradle`, `gradle.properties` — Android Gradle project at repository root
- `tokıboom/` — PHP website, API, admin panel, includes, and logs
- `.github/workflows/` — CI and FTP deployment

Open/clone this repository root directly in CodeAssist IDE. The Android project is no longer nested under `uygulama/`.

## Build

The Android app has a default HTTPS API base URL configured in `app/build.gradle`:

```bash
./gradlew assembleDebug
```

To override it, pass `-PvopniraApiBaseUrl=https://your-domain/path` or set `VOPNIRA_API_BASE_URL` in the build environment. Include the hosting subdirectory if required, without a trailing slash. Non-HTTPS values are rejected by the build.

## AppLovin Quality Service

Provide `APPLOVIN_QUALITY_API_KEY` through the environment or `-PapplovinQualityApiKey=...`. Do not commit private API keys.

## FTP deployment

GitHub Actions deploys the PHP site from `tokıboom/` along with the other tracked website files, while Android Gradle sources and build files are excluded from FTP deployment.
