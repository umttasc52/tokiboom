package com.app.tokiboom;

import static com.app.tokiboom.Config.USER_PROFILE;
import androidx.appcompat.app.AppCompatActivity;

import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.app.tokiboom.activities.AboutActivity;
import com.app.tokiboom.activities.GameActivity;
import com.app.tokiboom.activities.MyWalletActivity;
import com.app.tokiboom.util.AdsManager;
import com.app.tokiboom.util.Tools;
import com.app.tokiboom.util.UiAssetLoader;

import java.util.HashMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private View aboutBtn, playBtn, withdrawalBtn;
    private TextView currentLevelTxt, levelProgressLabel;
    private LinearLayout coinDigitsContainer;
    private ProgressBar levelProgress;

    private com.app.tokiboom.util.SecureUserStore.Credentials authCredentials;
    AdsManager adsManager;
    private RequestQueue requestQueue;
    private final Object requestTag = new Object();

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

        com.app.tokiboom.util.SecureUserStore.Credentials credentials =
                com.app.tokiboom.util.SecureUserStore.read(this);
        authCredentials = credentials;
        if (!credentials.isValid()) {
            Tools.goToActivity(this, com.app.tokiboom.activities.WelcomeActivity.class);
            finish();
            return;
        }

        requestQueue = Volley.newRequestQueue(getApplicationContext());

        playBtn.setOnClickListener(v -> Tools.goToActivity(this, GameActivity.class));

        withdrawalBtn.setOnClickListener(v ->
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
        currentLevelTxt = findViewById(R.id.current_level_txt);
        coinDigitsContainer = findViewById(R.id.wallet_coin_digits);
        levelProgress = findViewById(R.id.level_progress);
        levelProgressLabel = findViewById(R.id.level_progress_label);
        playBtn = findViewById(R.id.btn_play);
        withdrawalBtn = findViewById(R.id.withdrawal_btn);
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
                    int level = Math.max(1, Math.min(70, user.optInt("level", 1)));
                    setCoinDigits(points);
                    currentLevelTxt.setText("Seviye " + level);
                    levelProgress.setMax(70);
                    levelProgress.setProgress(level);
                    levelProgressLabel.setText(level + " / 70");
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
        if (requestQueue != null) requestQueue.cancelAll(requestTag);
        if (adsManager != null) {
            adsManager.destroy();
            adsManager = null;
        }
        super.onDestroy();
    }
}