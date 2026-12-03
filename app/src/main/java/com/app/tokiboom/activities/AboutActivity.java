
package com.app.tokiboom.activities;

import static com.app.tokiboom.Config.WEBSITE_HOME_URL;
import static com.app.tokiboom.Config.DELETE_ACCOUNT_URL;
import static com.app.tokiboom.Config.APP_SETTINGS_URL;
import static com.app.tokiboom.Config.DEFAULT_SUPPORT_EMAIL;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.app.ProgressDialog;
import android.net.Uri;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.FrameLayout;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.app.tokiboom.R;
import com.app.tokiboom.util.ApiRequestExecutor;
import com.app.tokiboom.util.SecureUserStore;
import org.json.JSONObject;
import java.util.HashMap;
import java.util.Map;
import com.app.tokiboom.util.Tools;
import com.app.tokiboom.util.UiAssetLoader;

public class AboutActivity extends AppCompatActivity {

    TextView appVersionTxt;
    LinearLayout contactBtn, rateBtn, shareBtn, privacyBtn, websiteBtn, deleteAccountBtn;
    private ApiRequestExecutor.RequestHandle deletionRequest;
    private ApiRequestExecutor.RequestHandle supportSettingsRequest;
    private String supportEmail = DEFAULT_SUPPORT_EMAIL;
    private String websiteUrl = WEBSITE_HOME_URL;
    private String playStoreUrl = "";
    private ProgressDialog deletionProgress;
    private final ApiRequestExecutor.Callback deletionCallback = this::handleDeletionResponse;

    @SuppressLint("SetTextI18n")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(R.layout.activity_about);
        UiAssetLoader.setFullScreenBackground(this, findViewById(R.id.world_background));
        UiAssetLoader.setImage(this, (ImageView) findViewById(R.id.settings_header_image),
                "settings_header.webp", 360, 140);
        UiAssetLoader.setLogo(this, (ImageView) findViewById(R.id.image));
        loadSettingsMenuArtwork();

        setToolbar();
        initViews();

        loadSupportEmail();

        // App Version Name
        appVersionTxt.setText(getString(R.string.app_version) + " " + Tools.getVersionName(this));

        contactBtn.setOnClickListener(v ->
        {
            Tools.contactAction(this, supportEmail);
        });

        rateBtn.setOnClickListener(v ->
        {
            Tools.rateAction(this, playStoreUrl);
        });

        shareBtn.setOnClickListener(v ->
        {
            Tools.shareAction(this);
        });

        privacyBtn.setOnClickListener(v ->
        {
            Tools.goToActivity(this, PrivacyActivity.class);
        });

        websiteBtn.setOnClickListener(v -> openWebsite());

        deleteAccountBtn.setOnClickListener(v ->
        {
            Tools.customDialog(this, R.drawable.trash, getString(R.string.delete_account),
                    getString(R.string.delete_your_account), getString(R.string.delete), v2->
                    {
                        deleteAccount();
                    });
        });
    }

    private void loadSupportEmail() {
        supportSettingsRequest = ApiRequestExecutor.post(APP_SETTINGS_URL, new HashMap<>(), response -> {
            supportSettingsRequest = null;
            if (isFinishing() || isDestroyed() || !response.isSuccessful()) return;
            try {
                JSONObject json = new JSONObject(response.body);
                if (!"success".equals(json.optString("status"))) return;
                String candidate = json.getJSONObject("settings").optString("support_email", "");
                if (android.util.Patterns.EMAIL_ADDRESS.matcher(candidate).matches()) {
                    supportEmail = candidate;
                }
                String candidateStoreUrl = json.getJSONObject("settings").optString("play_store_url", "");
                Uri storeUri = Uri.parse(candidateStoreUrl);
                if (storeUri.isHierarchical() && storeUri.getHost() != null
                        && "https".equalsIgnoreCase(storeUri.getScheme())) {
                    playStoreUrl = candidateStoreUrl;
                }
                String candidateUrl = json.getJSONObject("settings").optString("website_url", "");
                Uri parsed = Uri.parse(candidateUrl);
                String scheme = parsed.getScheme();
                if (parsed.isHierarchical() && parsed.getHost() != null
                        && ("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme))) {
                    websiteUrl = candidateUrl;
                }
            } catch (Exception ignored) { }
        });
    }

    private void openWebsite() {
        try {
            Intent website = new Intent(Intent.ACTION_VIEW, Uri.parse(websiteUrl));
            startActivity(website);
        } catch (android.content.ActivityNotFoundException exception) {
            android.widget.Toast.makeText(this, "No browser app is available.", android.widget.Toast.LENGTH_LONG).show();
        }
    }

    private void deleteAccount() {
        if (deletionRequest != null || isFinishing() || isDestroyed()) return;
        SecureUserStore.Credentials credentials = SecureUserStore.read(this);
        if (!credentials.isValid()) {
            com.app.tokiboom.util.SessionManager.expire(this);
            return;
        }

        Map<String, String> params = new HashMap<>();
        credentials.addAuthParams(params);
        deletionProgress = new ProgressDialog(this);
        deletionProgress.setMessage(getString(R.string.loading));
        deletionProgress.setCancelable(false);
        deletionProgress.show();
        deletionRequest = ApiRequestExecutor.post(DELETE_ACCOUNT_URL, params, deletionCallback);
    }

    private void handleDeletionResponse(ApiRequestExecutor.Response response) {
        deletionRequest = null;
        if (deletionProgress != null && deletionProgress.isShowing()) deletionProgress.dismiss();
        deletionProgress = null;
        if (isFinishing() || isDestroyed()) return;

        String errorCode = "account_deletion_failed";
        try {
            JSONObject json = new JSONObject(response.body);
            if (response.isSuccessful() && "success".equals(json.optString("status"))) {
                SecureUserStore.clear(this);
                Intent intent = new Intent(this, com.app.tokiboom.activities.WelcomeActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
                return;
            }
            errorCode = json.optString("error", errorCode);
        } catch (Exception ignored) { }

        String message;
        if (response.networkError) {
            message = "The server could not be reached. Check your connection and try again.";
        } else if ("pending_withdrawal".equals(errorCode)) {
            message = "Resolve your pending withdrawal request before deleting your account.";
        } else if (response.statusCode == 401 || "authentication_failed".equals(errorCode)) {
            com.app.tokiboom.util.SessionManager.expire(this);
            return;
        } else {
            message = "Account deletion failed. (" + errorCode + ")";
        }
        new android.app.AlertDialog.Builder(this)
                .setTitle("Account deletion failed")
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }

    private void loadSettingsMenuArtwork() {
        FrameLayout panel = findViewById(R.id.settings_menu_panel);
        ImageView artwork = findViewById(R.id.settings_menu_image);
        LinearLayout rows = findViewById(R.id.settings_menu_rows);

        UiAssetLoader.setImage(this, artwork, "settings_menu_icons_transparent.webp",
                370, 278, ImageView.ScaleType.FIT_XY);

        // Keep the artwork's original 1446:1087 aspect ratio on every screen width.
        panel.post(() -> {
            int width = panel.getWidth();
            if (width <= 0) return;

            int height = Math.round(width * (1087f / 1446f));
            ViewGroup.LayoutParams panelParams = panel.getLayoutParams();
            if (panelParams.height != height) {
                panelParams.height = height;
                panel.setLayoutParams(panelParams);
            }

            int topInset = Math.round(height * 0.068f);
            int bottomInset = Math.round(height * 0.07f);
            rows.setPadding(rows.getPaddingLeft(), topInset,
                    rows.getPaddingRight(), bottomInset);
        });
    }

    private void setToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        TextView toolbarTitle = findViewById(R.id.toolbar_title);
        toolbarTitle.setText("");
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
            actionBar.setHomeButtonEnabled(false);
            actionBar.setDisplayShowTitleEnabled(false);
        }
        java.io.File backAsset = com.app.tokiboom.util.AssetCache.getCachedFile(this, "back_button.webp");
        if (backAsset != null) {
            android.graphics.Bitmap bitmap = android.graphics.BitmapFactory.decodeFile(backAsset.getAbsolutePath());
            if (bitmap != null) {
                int iconSize = Math.round(48f * getResources().getDisplayMetrics().density);
                android.graphics.Bitmap scaled = android.graphics.Bitmap.createScaledBitmap(
                        bitmap, iconSize, iconSize, true);
                if (scaled != bitmap) bitmap.recycle();
                toolbar.setNavigationIcon(new android.graphics.drawable.BitmapDrawable(getResources(), scaled));
                toolbar.setNavigationOnClickListener(view -> getOnBackPressedDispatcher().onBackPressed());
            }
        }
    }

    @Override
    protected void onDestroy() {
        if (supportSettingsRequest != null) {
            supportSettingsRequest.cancel();
            supportSettingsRequest = null;
        }
        if (deletionRequest != null) {
            deletionRequest.cancel();
            deletionRequest = null;
        }
        if (deletionProgress != null && deletionProgress.isShowing()) deletionProgress.dismiss();
        deletionProgress = null;
        super.onDestroy();
    }

    private void initViews()
    {
        appVersionTxt = findViewById(R.id.appVersionTxt);
        contactBtn = findViewById(R.id.contactBtn);
        rateBtn = findViewById(R.id.rateBtn);
        shareBtn = findViewById(R.id.shareBtn);
        privacyBtn = findViewById(R.id.privacyBtn);
        websiteBtn = findViewById(R.id.websiteBtn);
        deleteAccountBtn = findViewById(R.id.deleteAccountBtn);
    }
}