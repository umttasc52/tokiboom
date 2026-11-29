# TokıBoom Android + Web Project

This repository contains the TokıBoom Android app, PHP API, and admin panel.

## Repository layout

- `app/` — Android application module
- `gradle/`, `gradlew`, `build.gradle`, `settings.gradle`, `gradle.properties` — Android Gradle project files
- `admin/` — PHP admin panel
- `api/` — PHP API endpoints
- `includes/` — shared PHP files
- `DATABASE/` — SQL schema and migration files

The Android Gradle project is at the repository root. Open/clone the repository itself in CodeAssist IDE; do not open a nested `uygulama/` folder.

## Build the Android app

The app requires the deployed HTTPS API base URL. From the repository root:

```bash
./gradlew assembleDebug -PvopniraApiBaseUrl=https://YOUR-LIVE-DOMAIN
```

Alternatively set `VOPNIRA_API_BASE_URL` in the build environment or `vopniraApiBaseUrl` in a user-level Gradle properties file outside this repository. Include the hosting subdirectory when required, without a trailing slash. The build intentionally fails if the value is missing or is not HTTPS.

## AppLovin Quality Service

Supply `APPLOVIN_QUALITY_API_KEY` through the environment or `-PapplovinQualityApiKey=...`. Do not commit private API keys.

## FTP deployment

GitHub Actions deploys the PHP website, API, and admin panel. Android project files are explicitly excluded from FTP deployment, so Gradle files and Android source code are not copied into the public website directory.
