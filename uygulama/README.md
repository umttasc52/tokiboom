# MobilProf

Mobile application workspace. The admin panel is maintained separately in the `admin-panel` branch.


## AppLovin Quality Service

The AppLovin Quality Service API key is not stored in source control. Set the `APPLOVIN_QUALITY_API_KEY` environment variable or pass `-PapplovinQualityApiKey=...` when building. If the previously committed key was real, revoke/rotate it in the AppLovin dashboard because it remains in Git history.
