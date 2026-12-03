package com.app.tokiboom;

public class Config {
    private static final String DEFAULT_API_BASE_URL = "https://sevapp.store/tok%C4%B1boom";
    private static final String CONFIGURED_API_BASE_URL = BuildConfig.API_BASE_URL;

    // A malformed Gradle property must never become a URL such as
    // "providers.gradleProperty(...)/api/login.php" at runtime.
    public static final boolean API_URL_FALLBACK_USED = !isValidApiBaseUrl(CONFIGURED_API_BASE_URL);
    public static final String API_URL = normalizeApiBaseUrl(
            API_URL_FALLBACK_USED ? DEFAULT_API_BASE_URL : CONFIGURED_API_BASE_URL);

    private static boolean isValidApiBaseUrl(String value) {
        if (value == null) return false;
        String candidate = value.trim();
        return candidate.startsWith("https://")
                && !candidate.contains("providers.gradleProperty")
                && !candidate.contains("$")
                && !candidate.contains("\\")
                && candidate.indexOf(' ') < 0;
    }

    private static String normalizeApiBaseUrl(String value) {
        String result = value == null ? DEFAULT_API_BASE_URL : value.trim();
        while (result.endsWith("/")) result = result.substring(0, result.length() - 1);
        return result;
    }


    public static final String DEFAULT_SUPPORT_EMAIL = "support@mobilprof.store";
    public static final String WEBSITE_HOME_URL = API_URL + "/";
    public static final String PRIVACY_POLICY_URL = API_URL + "/privacy_policy.php";
    public static final String USER_PROFILE = API_URL + "/api/profile.php";
    public static final String USER_LOGIN = API_URL + "/api/login.php";
    public static final String USER_GOOGLE_LOGIN = API_URL + "/api/google-login.php";
    public static final boolean GOOGLE_SIGN_IN_ENABLED = BuildConfig.GOOGLE_SIGN_IN_ENABLED;
    public static final String GOOGLE_SERVER_CLIENT_ID = BuildConfig.GOOGLE_SERVER_CLIENT_ID;
    public static final String USER_WITHDRAWAL = API_URL + "/api/withdrawal.php";
    public static final String DELETE_ACCOUNT_URL = API_URL + "/api/delete-account.php";
    public static final String USER_REGISTER = API_URL + "/api/register.php";
    public static final String USER_VERIFY_EMAIL = API_URL + "/api/verify-email.php";
    public static final String USER_FORGOT_PASSWORD = API_URL + "/api/forgot-password.php";
    public static final String USER_RESET_PASSWORD = API_URL + "/api/reset-password.php";
    public static final String APP_SETTINGS_URL = API_URL + "/api/App-Settings.php";
    public static final String APP_UPDATE = API_URL + "/api/appUpdate.php";
    public static final String USER_GAME_REWARD_START_URL = API_URL + "/api/gameRewardStart.php";
    public static final String USER_GAME_LIVES_STATUS_URL = API_URL + "/api/gameLivesStatus.php";
    public static final String USER_GAME_LIFE_AD_START_URL = API_URL + "/api/gameLifeAdStart.php";
    public static final String USER_GAME_LIFE_AD_STATUS_URL = API_URL + "/api/gameLifeAdStatus.php";
    public static final String USER_GAME_LIFE_AD_CANCEL_URL = API_URL + "/api/gameLifeAdCancel.php";
    public static final String USER_GAME_REWARD_CLAIM_URL = API_URL + "/api/gameRewardClaim.php";
    public static final String USER_GAME_REWARD_CANCEL_URL = API_URL + "/api/gameRewardCancel.php";
    public static final String USER_GAME_REWARD_BONUS_STATUS_URL = API_URL + "/api/gameRewardBonusStatus.php";
    @Deprecated public static final String USER_POINTS = API_URL + "/api/points.php";
    @Deprecated public static final String USER_LEVEL_URL = API_URL + "/api/userLevel.php";
}
