package com.app.tokiboom;
public class Config {
    // All Android API and website endpoints use the verified SevApp hosting path.
    public static final String API_URL = BuildConfig.API_BASE_URL;
    public static final String EMAIL_ADDRESS = "umttasc@gmail.com";
    public static final String WEBSITE_HOME_URL = API_URL + "/";
    public static final String PRIVACY_POLICY_URL = API_URL + "/privacy_policy.php";
    public static final String USER_PROFILE = API_URL + "/api/profile.php";
    public static final String USER_FEEDBACK = API_URL + "/api/feedback.php";
    public static final String USER_LOGIN = API_URL + "/api/login.php";
    public static final String USER_WITHDRAWAL = API_URL + "/api/withdrawal.php";
    public static final String DELETE_ACCOUNT_URL = API_URL + "/api/delete-account.php";
    public static final String PAY_LATEST = API_URL + "/api/latestWithdrawal.json";
    public static final String USER_REGISTER = API_URL + "/api/register.php";
    public static final String APP_SETTINGS_URL = API_URL + "/api/App-Settings.php";
    public static final String APP_UPDATE = API_URL + "/api/appUpdate.php";
    public static final String USER_ACHIEVEMENTS_URL = API_URL + "/api/achievements.php";
    public static final String USER_GAME_REWARD_START_URL = API_URL + "/api/gameRewardStart.php";
    public static final String USER_GAME_REWARD_CLAIM_URL = API_URL + "/api/gameRewardClaim.php";
    public static final String USER_GAME_REWARD_CANCEL_URL = API_URL + "/api/gameRewardCancel.php";
    public static final String USER_GAME_REWARD_BONUS_STATUS_URL = API_URL + "/api/gameRewardBonusStatus.php";
    @Deprecated public static final String USER_POINTS = API_URL + "/api/points.php";
    @Deprecated public static final String USER_LEVEL_URL = API_URL + "/api/userLevel.php";
}
