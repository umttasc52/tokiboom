package com.app.tokiboom.activities;

import static com.app.tokiboom.Config.APP_UPDATE;
import static com.app.tokiboom.Config.USER_LOGIN;

import androidx.appcompat.app.AppCompatActivity;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.app.tokiboom.MainActivity;
import com.app.tokiboom.R;
import com.app.tokiboom.util.ApiRequestExecutor;
import com.app.tokiboom.util.AssetCache;
import com.app.tokiboom.util.SecureUserStore;
import com.app.tokiboom.util.Tools;
import android.widget.ImageView;

import java.util.Collections;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@SuppressLint("CustomSplashScreen")
public class SplashActivity extends AppCompatActivity {
    public static final String EXTRA_SESSION_EMAIL = "com.app.tokiboom.session.EMAIL";
    public static final String EXTRA_SESSION_PASSWORD = "com.app.tokiboom.session.PASSWORD";
    public static final String EXTRA_SESSION_TOKEN = "com.app.tokiboom.session.TOKEN";

    private ImageView logo;
    private ProgressBar progressBar;
    private LinearLayout noConnectionLayout;
    private View noInternetOverlay;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService credentialExecutor = Executors.newSingleThreadExecutor();
    private ApiRequestExecutor.RequestHandle updateRequest;
    private ApiRequestExecutor.RequestHandle sessionUpgradeRequest;
    private SecureUserStore.Credentials storedCredentials;
    private boolean hasSession;
    private boolean assetsLoading;

    private final Runnable startupCheck = () -> {
        if (isFinishing() || isDestroyed()) return;
        if (isConnectingToInternet(this)) startUpdateCheck();
        else showNoInternet();
    };
    private final ApiRequestExecutor.Callback updateCallback = this::handleUpdateResponse;
    private final ApiRequestExecutor.Callback sessionUpgradeCallback = this::handleSessionUpgradeResponse;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        com.app.tokiboom.util.ErrorLogger.install(this);
        if (com.app.tokiboom.Config.API_URL_FALLBACK_USED) {
            com.app.tokiboom.util.ErrorLogger.log(this, "CONFIG",
                    "Invalid BuildConfig API base URL; using the verified default API host.");
        }

        View decorView = getWindow().getDecorView();
        decorView.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);

        logo = findViewById(R.id.app_logo);
        progressBar = findViewById(R.id.progress_bar);
        noConnectionLayout = findViewById(R.id.lyt_no_connection);
        noInternetOverlay = findViewById(R.id.noInternetOverlay);
        progressBar.setVisibility(View.VISIBLE);
        noConnectionLayout.setVisibility(View.GONE);

        Animation fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in);
        logo.startAnimation(fadeIn);
        // Android Keystore access and encrypted preference reads can block on some devices.
        // Read credentials on a worker thread so the splash screen remains responsive.
        credentialExecutor.execute(() -> {
            SecureUserStore.Credentials credentials =
                    SecureUserStore.read(getApplicationContext());
            mainHandler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                storedCredentials = credentials;
                hasSession = credentials.isValid();
                mainHandler.postDelayed(startupCheck, 450L);
            });
        });
        noConnectionLayout.setOnClickListener(view -> {
            if (updateRequest != null) return;
            progressBar.setVisibility(View.VISIBLE);
            noConnectionLayout.setVisibility(View.GONE);
            mainHandler.postDelayed(startupCheck, 1000L);
        });
    }

    private void startUpdateCheck() {
        if (updateRequest != null || isFinishing() || isDestroyed()) return;
        progressBar.setVisibility(View.VISIBLE);
        java.util.Map<String, String> params = Collections.singletonMap(
                "versionName", Tools.getVersionName(getApplicationContext()));
        updateRequest = ApiRequestExecutor.post(APP_UPDATE, params, updateCallback);
    }

    private void handleUpdateResponse(ApiRequestExecutor.Response response) {
        updateRequest = null;
        if (isFinishing() || isDestroyed()) return;
        progressBar.setVisibility(View.GONE);
        boolean updateRequired = false;
        String minimumVersion = "";
        if (response.isSuccessful()) {
            try {
                org.json.JSONObject json = new org.json.JSONObject(response.body);
                updateRequired = "success".equals(json.optString("status"))
                        && json.optBoolean("update_required", false);
                minimumVersion = json.optString("minimum_version", "");
            } catch (Exception exception) {
                com.app.tokiboom.util.ErrorLogger.report("UPDATE_RESPONSE",
                        "Could not parse app update response", APP_UPDATE, response.statusCode, exception);
            }
        }
        if (updateRequired) {
            showDialogNewUpdate(minimumVersion);
        } else {
            prepareAssets();
        }
    }

    private void prepareAssets() {
        if (assetsLoading || isFinishing() || isDestroyed()) return;
        assetsLoading = true;
        progressBar.setVisibility(View.VISIBLE);
        AssetCache.prepare(getApplicationContext(), (success, message) -> {
            assetsLoading = false;
            if (isFinishing() || isDestroyed()) return;
            progressBar.setVisibility(View.GONE);
            if (success) {
                getTheData();
            } else {
                com.app.tokiboom.util.ErrorLogger.report("ASSET_DOWNLOAD",
                        message, "bundled://game-assets", 0,
                        new IllegalStateException(message));
                showNoInternet();
                Toast.makeText(this,
                        "Game resources could not be downloaded. Check your connection and retry.",
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void getTheData() {
        if (!hasSession) {
            startActivity(new Intent(this, WelcomeActivity.class));
            finish();
            return;
        }

        // Convert older encrypted password sessions into revocable bearer tokens automatically.
        if ((storedCredentials.accessToken == null || storedCredentials.accessToken.isEmpty())
                && storedCredentials.password != null && !storedCredentials.password.isEmpty()) {
            progressBar.setVisibility(View.VISIBLE);
            java.util.Map<String, String> params = new java.util.HashMap<>();
            params.put("email", storedCredentials.email);
            params.put("password", storedCredentials.password);
            sessionUpgradeRequest = ApiRequestExecutor.post(USER_LOGIN, params, sessionUpgradeCallback);
            return;
        }
        openMainActivity();
    }

    private void handleSessionUpgradeResponse(ApiRequestExecutor.Response response) {
        sessionUpgradeRequest = null;
        if (isFinishing() || isDestroyed()) return;
        progressBar.setVisibility(View.GONE);
        if (response.isSuccessful()) {
            try {
                org.json.JSONObject json = new org.json.JSONObject(response.body);
                String accessToken = json.optString("access_token", "");
                if (accessToken.matches("[a-fA-F0-9]{64}")
                        && SecureUserStore.saveToken(this, storedCredentials.email, accessToken)) {
                    storedCredentials = SecureUserStore.Credentials.fromValues(
                            storedCredentials.email, "", accessToken);
                }
            } catch (Exception exception) {
                com.app.tokiboom.util.ErrorLogger.report("SESSION_UPGRADE_RESPONSE",
                        "Could not parse session upgrade response", USER_LOGIN, response.statusCode, exception);
            }
        }
        // Retain legacy fallback if token exchange is temporarily unavailable.
        openMainActivity();
    }

    private void openMainActivity() {
        if (isFinishing() || isDestroyed()) return;
        Intent intent = new Intent(this, MainActivity.class);
        if (storedCredentials != null) {
            intent.putExtra(EXTRA_SESSION_EMAIL, storedCredentials.email);
            intent.putExtra(EXTRA_SESSION_PASSWORD, storedCredentials.password);
            intent.putExtra(EXTRA_SESSION_TOKEN, storedCredentials.accessToken);
        }
        startActivity(intent);
        finish();
    }

    private void showNoInternet() {
        progressBar.setVisibility(View.GONE);
        noInternetOverlay.setVisibility(View.VISIBLE);
        noConnectionLayout.setVisibility(View.VISIBLE);
    }

    public static boolean isConnectingToInternet(Context context) {
        ConnectivityManager connectivity =
                (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivity == null) return false;
        Network activeNetwork = connectivity.getActiveNetwork();
        if (activeNetwork == null) return false;
        NetworkCapabilities capabilities = connectivity.getNetworkCapabilities(activeNetwork);
        return capabilities != null
                && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }

    private void showDialogNewUpdate(String minimumVersion) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setIcon(R.drawable.ic_update);
        builder.setTitle(getString(R.string.new_version));
        builder.setMessage(getString(R.string.new_update_msg)
                + (minimumVersion == null || minimumVersion.isEmpty() ? "" : " (" + minimumVersion + ")"));
        builder.setCancelable(false);
        builder.setPositiveButton(getString(R.string.close), (dialog, which) -> {
            dialog.cancel();
            finish();
        });
        builder.setNegativeButton(getString(R.string.update), (dialog, which) -> {
            dialog.cancel();
            finish();
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("market://details?id=" + getPackageName())));
            } catch (ActivityNotFoundException exception) {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=" + getPackageName())));
            }
        });
        builder.show();
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        credentialExecutor.shutdownNow();
        if (updateRequest != null) {
            updateRequest.cancel();
            updateRequest = null;
        }
        if (sessionUpgradeRequest != null) {
            sessionUpgradeRequest.cancel();
            sessionUpgradeRequest = null;
        }
        super.onDestroy();
    }
}
