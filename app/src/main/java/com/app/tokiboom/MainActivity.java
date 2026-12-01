package com.app.tokiboom;

import static com.app.tokiboom.Config.USER_PROFILE;
import androidx.appcompat.app.AppCompatActivity;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import android.widget.Button;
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
import com.app.tokiboom.util.Constants;
import com.app.tokiboom.util.Tools;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends AppCompatActivity {

    private Button shareBtn, rateBtn, aboutBtn, playBtn, withdrawalBtn;
    private TextView pointsTxt;

    private com.app.tokiboom.util.SecureUserStore.Credentials authCredentials;
    SharedPreferences prefs;
    AdsManager adsManager;
    private RequestQueue requestQueue;
    private final Object requestTag = new Object();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        DisplayMetrics dm = new DisplayMetrics();
        this.getWindowManager().getDefaultDisplay().getMetrics(dm);
        Constants.SCREEN_WIDTH = dm.widthPixels;
        Constants.SCREEN_HEIGHT = dm.heightPixels;
        setContentView(R.layout.activity_main);

        initViews();

        // Ads
        adsManager = new AdsManager(this); // Initialize AdsManager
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

        // Start Button Animation
        Tools.setAnimationBtn(this, playBtn, 1);
        Tools.setAnimationBtn(this,rateBtn, 2);
        Tools.setAnimationBtn(this,shareBtn, 2);
        Tools.setAnimationBtn(this,aboutBtn, 2);

        playBtn.setOnClickListener(v->
        {
            Tools.goToActivity(this, GameActivity.class);
        });

        withdrawalBtn.setOnClickListener(v->
        {
            Tools.goToActivity(this, MyWalletActivity.class);
        });

        aboutBtn.setOnClickListener(v->
        {
            Tools.goToActivity(this, AboutActivity.class);
        });

        rateBtn.setOnClickListener(v->
        {
            Tools.rateAction(this);
        });

        shareBtn.setOnClickListener(v->
        {
            Tools.shareAction(this);
        });


    }

    private void initViews()
    {
        shareBtn = findViewById(R.id.share_btn);
        rateBtn = findViewById(R.id.rate_btn);
        aboutBtn = findViewById(R.id.about_btn);
        pointsTxt = findViewById(R.id.points_txt);
        playBtn = findViewById(R.id.btn_play);
        withdrawalBtn = findViewById(R.id.withdrawal_btn);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (requestQueue != null && authCredentials != null && authCredentials.isValid()
                && pointsTxt != null && !isFinishing() && !isDestroyed()) {
            requestQueue.cancelAll(requestTag);
            setVolley();
        }
    }

    // Volley
    public void setVolley()
    {
        StringRequest MyStringRequest = new StringRequest(Request.Method.POST, USER_PROFILE, response -> {
            if (isFinishing() || isDestroyed()) return;
            try {
                org.json.JSONObject json = new org.json.JSONObject(response);
                if ("success".equals(json.optString("status"))) {
                    org.json.JSONObject user = json.getJSONObject("user");
                    pointsTxt.setText(user.optString("points", "0"));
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

    private void blockedAccountDialog()
    {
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