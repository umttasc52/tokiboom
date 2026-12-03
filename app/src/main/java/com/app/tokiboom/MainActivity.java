package com.app.tokiboom;

import static com.app.tokiboom.Config.USER_PROFILE;
import androidx.appcompat.app.AppCompatActivity;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.app.tokiboom.activities.AboutActivity;
import com.app.tokiboom.activities.SplashActivity;
import com.app.tokiboom.activities.GameActivity;
import com.app.tokiboom.activities.MyWalletActivity;
import com.app.tokiboom.util.AppRequestQueue;
import com.app.tokiboom.util.AdsManager;
import com.app.tokiboom.util.Tools;
import com.app.tokiboom.util.UiAssetLoader;

import java.util.HashMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private View aboutBtn, playBtn, walletCoinButton;
    private LinearLayout coinDigitsContainer;

    private com.app.tokiboom.util.SecureUserStore.Credentials authCredentials;
    AdsManager adsManager;
    private RequestQueue requestQueue;
    private final Object requestTag = new Object();
    private ImageView livesIndicator;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Runnable lifePollRunnable;
    private int lifePollAttempts;
    private boolean lifeAdInProgress;
    private String pendingLifeAdToken = "";
    private static final int MAX_LIFE_POLLS = 15;
    private static final long LIFE_POLL_DELAY_MS = 2000L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
        setContentView(R.layout.activity_main);
        applyImmersiveLayout();

        initViews();

        // Ads
        adsManager = new AdsManager(this);
        adsManager.showBannerAdmobAds();
        adsManager.setRewardedAd();

        // SplashActivity already decrypts the session on a worker thread.
        // Reuse that result instead of repeating Keystore I/O on the UI thread.
        Intent launchIntent = getIntent();
        authCredentials = com.app.tokiboom.util.SecureUserStore.Credentials.fromValues(
                launchIntent.getStringExtra(SplashActivity.EXTRA_SESSION_EMAIL),
                launchIntent.getStringExtra(SplashActivity.EXTRA_SESSION_PASSWORD),
                launchIntent.getStringExtra(SplashActivity.EXTRA_SESSION_TOKEN));
        com.app.tokiboom.util.SecureUserStore.Credentials credentials = authCredentials;
        if (!credentials.isValid()) {
            Tools.goToActivity(this, com.app.tokiboom.activities.WelcomeActivity.class);
            finish();
            return;
        }

        requestQueue = AppRequestQueue.getInstance(getApplicationContext());

        playBtn.setOnClickListener(v -> checkLivesBeforeOpeningGame());
        livesIndicator.setOnClickListener(v -> {
            if (livesIndicator.isClickable() && !lifeAdInProgress) requestLifeAd();
        });

        walletCoinButton.setOnClickListener(v ->
                Tools.goToActivity(this, MyWalletActivity.class));

        aboutBtn.setOnClickListener(v ->
                Tools.goToActivity(this, AboutActivity.class));
    }

    private void applyImmersiveLayout() {
        View decorView = getWindow().getDecorView();
        decorView.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) applyImmersiveLayout();
    }

    private void initViews() {
        aboutBtn = findViewById(R.id.about_btn);
        livesIndicator = findViewById(R.id.lives_indicator);
        coinDigitsContainer = findViewById(R.id.wallet_coin_digits);
        playBtn = findViewById(R.id.btn_play);
        walletCoinButton = findViewById(R.id.wallet_coin_button);
        UiAssetLoader.setFullScreenBackground(this, findViewById(R.id.world_background));
        UiAssetLoader.setLogo(this, findViewById(R.id.main_logo));
        UiAssetLoader.setImage(this, (ImageView) playBtn, "play_button.png", 340, 112);
        UiAssetLoader.setImage(this, (ImageView) aboutBtn, "settings.png", 48, 48);
        UiAssetLoader.setImage(this, (ImageView) findViewById(R.id.wallet_coin_frame_image),
                "wallet_coin_frame.webp", 156, 52);
        setCoinDigits("0");
    }

    private void setCoinDigits(String points) {
        if (coinDigitsContainer == null) return;

        String digits = points == null ? "" : points.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) digits = "0";

        coinDigitsContainer.removeAllViews();
        coinDigitsContainer.setContentDescription("Coins: " + digits);

        final float digitAspectRatio = 112f / 144f;
        final int availableWidthDp = 80;
        int digitHeightDp = Math.max(8, Math.min(24,
                (int) Math.floor(availableWidthDp / (digits.length() * digitAspectRatio))));
        int digitWidthDp = Math.max(1, Math.round(digitHeightDp * digitAspectRatio));
        float density = getResources().getDisplayMetrics().density;
        int digitWidthPx = Math.max(1, Math.round(digitWidthDp * density));
        int digitHeightPx = Math.max(1, Math.round(digitHeightDp * density));

        for (int index = 0; index < digits.length(); index++) {
            char digit = digits.charAt(index);
            ImageView digitView = new ImageView(this);
            digitView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            digitView.setContentDescription(null);
            UiAssetLoader.setImage(this, digitView, "coin_digit_" + digit + ".webp",
                    digitWidthDp, digitHeightDp);
            coinDigitsContainer.addView(digitView,
                    new LinearLayout.LayoutParams(digitWidthPx, digitHeightPx));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (requestQueue != null && authCredentials != null && authCredentials.isValid()
                && !isFinishing() && !isDestroyed()) {
            requestQueue.cancelAll(requestTag);
            setVolley();
            refreshLives();
            if (!pendingLifeAdToken.isEmpty()) {
                lifeAdInProgress = true;
                lifePollAttempts = 0;
                if (lifePollRunnable != null) mainHandler.removeCallbacks(lifePollRunnable);
                pollLifeAdStatus(pendingLifeAdToken);
            }
        }
    }

    public void setVolley() {
        StringRequest MyStringRequest = new StringRequest(Request.Method.POST, USER_PROFILE, response -> {
            if (isFinishing() || isDestroyed()) return;
            try {
                org.json.JSONObject json = new org.json.JSONObject(response);
                if ("success".equals(json.optString("status"))) {
                    org.json.JSONObject user = json.getJSONObject("user");
                    String points = user.optString("points", "0");
                    setCoinDigits(points);
                } else if ("account_blocked".equals(json.optString("error"))) {
                    blockedAccountDialog();
                }
            } catch (Exception exception) {
                com.app.tokiboom.util.ErrorLogger.report("PROFILE_RESPONSE",
                        "Could not parse profile API response", USER_PROFILE, 200, exception);
                Toast.makeText(MainActivity.this, "Profile response could not be read.", Toast.LENGTH_LONG).show();
            }
        }, error -> {
            int status = error.networkResponse == null ? 0 : error.networkResponse.statusCode;
            String detail = error.getClass().getSimpleName() + ": "
                    + (error.getMessage() == null ? "Volley request failed" : error.getMessage());
            com.app.tokiboom.util.ErrorLogger.report("PROFILE_NETWORK",
                    detail, USER_PROFILE, status, error);
            if (error.networkResponse != null
                    && error.networkResponse.statusCode == 401) {
                handleExpiredProfileSession();
                return;
            }
            if (error.networkResponse != null
                    && error.networkResponse.statusCode == 403) {
                blockedAccountDialog();
                return;
            }
            if (!isFinishing() && !isDestroyed()) {
                Toast.makeText(MainActivity.this,
                        "Could not load profile information. Check your internet connection.",
                        Toast.LENGTH_LONG).show();
            }
        }) {
            protected Map<String, String> getParams() {
                Map<String, String> MyData = new HashMap<>();
                authCredentials.addAuthParams(MyData);
                return MyData;
            }
        };

        MyStringRequest.setTag(requestTag);
        requestQueue.add(MyStringRequest);
    }

    private void checkLivesBeforeOpeningGame() {
        if (playBtn == null || requestQueue == null || authCredentials == null
                || !authCredentials.isValid()) return;

        playBtn.setEnabled(false);
        StringRequest request = new StringRequest(Request.Method.POST, Config.USER_GAME_LIVES_STATUS_URL,
                response -> {
                    playBtn.setEnabled(true);
                    if (isFinishing() || isDestroyed()) return;
                    try {
                        org.json.JSONObject json = new org.json.JSONObject(response);
                        if (!"success".equals(json.optString("status"))) {
                            Toast.makeText(this, "Can bilgisi şu anda kontrol edilemiyor. Tekrar dene.",
                                    Toast.LENGTH_LONG).show();
                            return;
                        }
                        int available = Math.max(0, json.optInt("lives_available", 0));
                        if (available <= 0) {
                            showNoLivesDialog(Math.max(0, json.optInt("ad_slots_remaining", 0)));
                            refreshLives();
                            return;
                        }
                        refreshLives();
                        Tools.goToActivity(this, GameActivity.class);
                    } catch (Exception exception) {
                        com.app.tokiboom.util.ErrorLogger.report("LIVES_PLAY_CHECK",
                                "Could not parse lives before opening game",
                                Config.USER_GAME_LIVES_STATUS_URL, 200, exception);
                        Toast.makeText(this, "Can bilgisi okunamadı. Tekrar dene.", Toast.LENGTH_LONG).show();
                    }
                },
                error -> {
                    playBtn.setEnabled(true);
                    int code = error.networkResponse == null ? 0 : error.networkResponse.statusCode;
                    if (code == 401) {
                        handleExpiredProfileSession();
                    } else {
                        com.app.tokiboom.util.ErrorLogger.report("LIVES_PLAY_CHECK",
                                "Could not verify lives before opening game",
                                Config.USER_GAME_LIVES_STATUS_URL, code, error);
                        Toast.makeText(this, "Can bilgisi kontrol edilemedi. İnternet bağlantını kontrol et.",
                                Toast.LENGTH_LONG).show();
                    }
                }) {
            @Override protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                authCredentials.addAuthParams(params);
                return params;
            }
        };
        request.setShouldCache(false);
        request.setTag(requestTag);
        requestQueue.add(request);
    }

    private void showNoLivesDialog(int adSlotsRemaining) {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.dialog_lives_empty);
        dialog.setCancelable(true);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams params = dialog.getWindow().getAttributes();
            params.dimAmount = 0.68f;
            dialog.getWindow().setAttributes(params);
        }

        ImageView heartArtwork = dialog.findViewById(R.id.lives_empty_artwork);
        TextView title = dialog.findViewById(R.id.lives_empty_title);
        TextView message = dialog.findViewById(R.id.lives_empty_message);
        TextView dailyLimit = dialog.findViewById(R.id.lives_empty_limit);
        View watchAdButton = dialog.findViewById(R.id.lives_empty_watch_ad);
        View closeButton = dialog.findViewById(R.id.lives_empty_close);

        UiAssetLoader.setImage(this, heartArtwork, "lives_0.webp", 174, 66);
        title.setText("CANIN TÜKENDİ!");
        message.setText("Kristal macerana devam etmek için yeni bir cana ihtiyacın var.");
        dailyLimit.setVisibility(adSlotsRemaining > 0 ? View.GONE : View.VISIBLE);
        dailyLimit.setText("Bugünkü reklamla kazanabileceğin ek can hakkın doldu. Yarın tekrar görüşürüz!");

        watchAdButton.setVisibility(adSlotsRemaining > 0 ? View.VISIBLE : View.GONE);
        watchAdButton.setOnClickListener(v -> {
            dialog.dismiss();
            requestLifeAd();
        });
        closeButton.setOnClickListener(v -> dialog.dismiss());

        dialog.setOnShowListener(ignored -> {
            if (dialog.getWindow() != null) {
                float density = getResources().getDisplayMetrics().density;
                int screenWidth = getResources().getDisplayMetrics().widthPixels;
                int width = Math.min(Math.round(360 * density), screenWidth - Math.round(40 * density));
                dialog.getWindow().setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
            }
        });
        dialog.show();
        if (dialog.getWindow() != null) {
            float density = getResources().getDisplayMetrics().density;
            int screenWidth = getResources().getDisplayMetrics().widthPixels;
            int width = Math.min(Math.round(360 * density), screenWidth - Math.round(40 * density));
            dialog.getWindow().setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
        }
    }

    private void refreshLives() {
        StringRequest request = new StringRequest(Request.Method.POST, Config.USER_GAME_LIVES_STATUS_URL,
                response -> {
                    if (isFinishing() || isDestroyed()) return;
                    try {
                        org.json.JSONObject json = new org.json.JSONObject(response);
                        if (!"success".equals(json.optString("status"))) return;
                        int available = json.optInt("lives_available", 0);
                        int adSlots = json.optInt("ad_slots_remaining", 0);
                        int displayedLives = Math.max(0, Math.min(5, available));
                        UiAssetLoader.setImage(this, livesIndicator,
                                "lives_" + displayedLives + ".webp", 140, 46);
                        boolean canWatchAd = displayedLives == 0 && adSlots > 0 && !lifeAdInProgress;
                        livesIndicator.setClickable(canWatchAd);
                        livesIndicator.setFocusable(canWatchAd);
                        livesIndicator.setContentDescription(canWatchAd
                                ? "No lives remaining. Tap to watch an ad for one extra life."
                                : "Lives remaining: " + displayedLives + " of 5");
                    } catch (Exception exception) {
                        com.app.tokiboom.util.ErrorLogger.report("LIVES_RESPONSE",
                                "Could not parse lives status response", Config.USER_GAME_LIVES_STATUS_URL, 200, exception);
                    }
                },
                error -> {
                    int code = error.networkResponse == null ? 0 : error.networkResponse.statusCode;
                    if (code == 401) handleExpiredProfileSession();
                    else com.app.tokiboom.util.ErrorLogger.report("LIVES_NETWORK",
                            "Could not load daily lives", Config.USER_GAME_LIVES_STATUS_URL, code, error);
                }) {
            @Override protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                authCredentials.addAuthParams(params);
                return params;
            }
        };
        request.setShouldCache(false);
        request.setTag(requestTag);
        requestQueue.add(request);
    }

    private void requestLifeAd() {
        if (lifeAdInProgress || adsManager == null || authCredentials == null || !authCredentials.isValid()) return;
        lifeAdInProgress = true;
        livesIndicator.setClickable(false);
        StringRequest request = new StringRequest(Request.Method.POST, Config.USER_GAME_LIFE_AD_START_URL,
                response -> {
                    if (isFinishing() || isDestroyed()) return;
                    try {
                        org.json.JSONObject json = new org.json.JSONObject(response);
                        String token = json.optString("ad_token", "");
                        if (!token.matches("[a-fA-F0-9]{64}")) throw new Exception("Invalid ad token");
                        pendingLifeAdToken = token;
                        adsManager.showRewardsAs(token,
                                () -> {
                                    if (isFinishing() || isDestroyed()) return;
                                    lifePollAttempts = 0;
                                    livesIndicator.setContentDescription("Rewarded ad completed. Verifying extra life.");
                                    pollLifeAdStatus(token);
                                },
                                () -> {
                                    if (isFinishing() || isDestroyed()) return;
                                    cancelLifeAdAttempt(token);
                                });
                    } catch (Exception exception) {
                        lifeAdInProgress = false;
                        refreshLives();
                        Toast.makeText(this, "Reklam isteği doğrulanamadı.", Toast.LENGTH_LONG).show();
                    }
                },
                error -> {
                    lifeAdInProgress = false;
                    refreshLives();
                    int code = error.networkResponse == null ? 0 : error.networkResponse.statusCode;
                    if (code == 401) handleExpiredProfileSession();
                    else Toast.makeText(this, "Ek can reklamı başlatılamadı.", Toast.LENGTH_LONG).show();
                }) {
            @Override protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                authCredentials.addAuthParams(params);
                return params;
            }
        };
        request.setShouldCache(false);
        request.setTag(requestTag);
        requestQueue.add(request);
    }

    private void cancelLifeAdAttempt(String token) {
        if (token == null || !token.matches("[a-fA-F0-9]{64}")) return;
        StringRequest request = new StringRequest(Request.Method.POST, Config.USER_GAME_LIFE_AD_CANCEL_URL,
                response -> {
                    if (isFinishing() || isDestroyed()) return;
                    pendingLifeAdToken = "";
                    lifeAdInProgress = false;
                    refreshLives();
                    Toast.makeText(this, "Reklam açılamadı. Günlük can alma hakkın korunuyor.",
                            Toast.LENGTH_LONG).show();
                },
                error -> {
                    if (isFinishing() || isDestroyed()) return;
                    int code = error.networkResponse == null ? 0 : error.networkResponse.statusCode;
                    if (code == 401) {
                        handleExpiredProfileSession();
                    } else {
                        // The server-side attempt expires automatically after ten minutes.
                        lifeAdInProgress = false;
                        refreshLives();
                        Toast.makeText(this, "Reklam açılamadı. Hakkın kısa süre içinde otomatik geri verilecek.",
                                Toast.LENGTH_LONG).show();
                    }
                }) {
            @Override protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                authCredentials.addAuthParams(params);
                params.put("ad_token", token);
                return params;
            }
        };
        request.setShouldCache(false);
        request.setTag(requestTag);
        requestQueue.add(request);
    }

    private void pollLifeAdStatus(String token) {
        if (isFinishing() || isDestroyed()) return;
        StringRequest request = new StringRequest(Request.Method.POST, Config.USER_GAME_LIFE_AD_STATUS_URL,
                response -> {
                    if (isFinishing() || isDestroyed()) return;
                    try {
                        org.json.JSONObject json = new org.json.JSONObject(response);
                        String status = json.optString("status");
                        if ("success".equals(status)) {
                            lifeAdInProgress = false;
                            pendingLifeAdToken = "";
                            refreshLives();
                            Toast.makeText(this, "Ek can hesabına eklendi!", Toast.LENGTH_LONG).show();
                        } else if ("pending".equals(status)) {
                            scheduleLifePoll(token);
                        } else {
                            lifeAdInProgress = false;
                            pendingLifeAdToken = "";
                            refreshLives();
                            Toast.makeText(this, "Reklam ödülü doğrulanamadı. Biraz sonra tekrar deneyebilirsin.", Toast.LENGTH_LONG).show();
                        }
                    } catch (Exception exception) {
                        scheduleLifePoll(token);
                    }
                },
                error -> {
                    if (error.networkResponse != null && error.networkResponse.statusCode == 401) {
                        handleExpiredProfileSession();
                    } else {
                        scheduleLifePoll(token);
                    }
                }) {
            @Override protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                authCredentials.addAuthParams(params);
                params.put("ad_token", token);
                return params;
            }
        };
        request.setShouldCache(false);
        request.setTag(requestTag);
        requestQueue.add(request);
    }

    private void scheduleLifePoll(String token) {
        if (lifePollAttempts >= MAX_LIFE_POLLS) {
            lifeAdInProgress = false;
            refreshLives();
            Toast.makeText(this, "Ödül sunucu tarafından henüz doğrulanmadı. Biraz sonra tekrar kontrol et.", Toast.LENGTH_LONG).show();
            return;
        }
        lifePollAttempts++;
        if (lifePollRunnable != null) mainHandler.removeCallbacks(lifePollRunnable);
        lifePollRunnable = () -> pollLifeAdStatus(token);
        mainHandler.postDelayed(lifePollRunnable, LIFE_POLL_DELAY_MS);
    }

    private void handleExpiredProfileSession() {
        com.app.tokiboom.util.SessionManager.expire(this);
    }

    private void blockedAccountDialog() {
        AlertDialog.Builder build = new AlertDialog.Builder(MainActivity.this);
        build.setTitle(getString(R.string.sorry));
        build.setMessage(getString(R.string.account_blocked));
        build.setCancelable(false);

        build.setPositiveButton(getString(R.string.Ok), (dialog, which) -> {
            dialog.cancel();
            finish();
        });

        AlertDialog olustur = build.create();
        olustur.show();
    }

    boolean doubleBackToExitPressedOnce = false;

    @Override
    public void onBackPressed() {
        if (doubleBackToExitPressedOnce) {
            super.onBackPressed();
            finishAffinity();
            return;
        }

        this.doubleBackToExitPressedOnce = true;
        Toast.makeText(this, getString(R.string.press_back_exit), Toast.LENGTH_SHORT).show();

        new Handler(Looper.getMainLooper()).postDelayed(() -> doubleBackToExitPressedOnce = false, 2000);
    }

    @Override
    protected void onDestroy() {
        if (lifePollRunnable != null) mainHandler.removeCallbacks(lifePollRunnable);
        if (requestQueue != null) requestQueue.cancelAll(requestTag);
        if (adsManager != null) {
            adsManager.destroy();
            adsManager = null;
        }
        super.onDestroy();
    }
}