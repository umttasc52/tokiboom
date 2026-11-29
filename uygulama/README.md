# MobileProf

Mobile application workspace. The admin panel and backend live in the repository root.

## VOPNIRA API address

The Android app no longer uses the original CodeCanyon demo server. Configure the deployed HTTPS base URL before building:

```bash
./gradlew assembleDebug -PvopniraApiBaseUrl=https://YOUR-LIVE-DOMAIN
```

Alternatively add `vopniraApiBaseUrl=https://YOUR-LIVE-DOMAIN` to the user-level Gradle `gradle.properties` outside this repository. Include a hosting subdirectory when required, without a trailing slash. The Gradle build intentionally fails if this value is missing or not HTTPS.

## AppLovin Quality Service

Supply `APPLOVIN_QUALITY_API_KEY` through the environment or `-PapplovinQualityApiKey=...`. Do not commit private API keys. Rotate any previously exposed key.
