package com.app.tokiboom.activities;

import static com.app.tokiboom.Config.APP_SETTINGS_URL;
import static com.app.tokiboom.Config.USER_WITHDRAWAL;
import static com.app.tokiboom.Config.USER_PROFILE;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import com.app.tokiboom.R;
import com.app.tokiboom.util.AdsManager;
import com.app.tokiboom.util.ApiRequestExecutor;
import com.app.tokiboom.util.SecureUserStore;
import com.app.tokiboom.util.UiAssetLoader;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class MyWalletActivity extends AppCompatActivity {
    private SecureUserStore.Credentials authCredentials;
    private TextView withNameTxt;
    private LinearLayout walletBalanceDigits;
    private ApiRequestExecutor.RequestHandle profileRequest;
    private TextView withConvertTxt;
    private TextView withdrawalMethodTxt;
    private TextView minimumWithdrawalTxt;
    private TextView withNote;
    private long minimumWithdrawalPoints;
    private Button requestBtn;
    private AdsManager adsManager;
    private ApiRequestExecutor.RequestHandle settingsRequest;
    private ApiRequestExecutor.RequestHandle withdrawalRequest;
    private boolean settingsLoaded;
    private boolean withdrawalInProgress;

    private final ApiRequestExecutor.Callback settingsCallback = this::handleSettingsResponse;
    private final ApiRequestExecutor.Callback withdrawalCallback = this::handleWithdrawalResponse;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(R.layout.activity_my_wallet);
        UiAssetLoader.setFullScreenBackground(this, findViewById(R.id.world_background));

        setToolbar();
        initViews();

        adsManager = new AdsManager(this);
        adsManager.showBannerAdmobAds();

        authCredentials = SecureUserStore.read(this);
        if (!authCredentials.isValid()) {
            Toast.makeText(this, getString(R.string.session_expired), Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        requestBtn.setEnabled(false);
        requestBtn.setOnClickListener(view -> showWithdrawalDialog());
        loadSettings();
        loadWalletBalance();
    }

    private void initViews() {
        requestBtn = findViewById(R.id.request_btn);
        withNameTxt = findViewById(R.id.withNameTxt);
        withConvertTxt = findViewById(R.id.withConvertTxt);
        withdrawalMethodTxt = findViewById(R.id.withdrawalMethodTxt);
        minimumWithdrawalTxt = findViewById(R.id.minimumWithdrawalTxt);
        withNote = findViewById(R.id.withNote);
        UiAssetLoader.setImage(this, (ImageView) findViewById(R.id.wallet_payout_image),
                "wallet_payout_info_large_fields.webp", 360, 390);
        walletBalanceDigits = findViewById(R.id.wallet_balance_digits);
        UiAssetLoader.setImage(this, (ImageView) findViewById(R.id.wallet_header_image),
                "wallet_header.webp", 360, 186);
    }

    private void loadWalletBalance() {
        Map<String, String> params = new HashMap<>();
        authCredentials.addAuthParams(params);
        profileRequest = ApiRequestExecutor.post(USER_PROFILE, params, response -> {
            profileRequest = null;
            if (isFinishing() || isDestroyed()) return;
            if (!response.isSuccessful()) return;
            try {
                JSONObject json = new JSONObject(response.body);
                if ("success".equals(json.optString("status"))) {
                    String points = json.getJSONObject("user").optString("points", "0");
                    setWalletBalanceDigits(points);
                }
            } catch (Exception exception) {
                com.app.tokiboom.util.ErrorLogger.report("WALLET_PROFILE_RESPONSE",
                        "Could not parse wallet profile balance", USER_PROFILE, 200, exception);
            }
        });
    }

    private void setWalletBalanceDigits(String points) {
        if (walletBalanceDigits == null) return;
        String digits = points == null ? "" : points.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) digits = "0";
        walletBalanceDigits.removeAllViews();
        walletBalanceDigits.setContentDescription("Total coin balance: " + digits);

        float aspect = 112f / 144f;
        int heightDp = Math.max(12, Math.min(34, (int) Math.floor(116f / (digits.length() * aspect))));
        int widthDp = Math.max(1, Math.round(heightDp * aspect));
        float density = getResources().getDisplayMetrics().density;
        for (int i = 0; i < digits.length(); i++) {
            ImageView digitView = new ImageView(this);
            digitView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            UiAssetLoader.setImage(this, digitView, "coin_digit_" + digits.charAt(i) + ".webp",
                    widthDp, heightDp);
            LinearLayout.LayoutParams digitParams = new LinearLayout.LayoutParams(
                    Math.max(1, Math.round(widthDp * density)),
                    Math.max(1, Math.round(heightDp * density)));
            if (i > 0) digitParams.leftMargin = -Math.round(3f * density);
            walletBalanceDigits.addView(digitView, digitParams);
        }
    }

    private void loadSettings() {
        settingsRequest = ApiRequestExecutor.post(APP_SETTINGS_URL, new HashMap<>(), settingsCallback);
    }

    private void handleSettingsResponse(ApiRequestExecutor.Response response) {
        settingsRequest = null;
        if (isFinishing() || isDestroyed()) return;
        if (!response.isSuccessful()) {
            setSettingsLoadError();
            Toast.makeText(this, getString(R.string.wallet_settings_load_error), Toast.LENGTH_LONG).show();
            return;
        }

        try {
            JSONObject json = new JSONObject(response.body);
            if (!"success".equals(json.optString("status"))) {
                throw new IllegalStateException("Settings response not successful");
            }
            JSONObject settings = json.getJSONObject("settings");
            withNameTxt.setText(settings.optString("withdrawal_name", ""));
            withConvertTxt.setText(settings.optString("points_conversion", ""));
            withdrawalMethodTxt.setText(settings.optString("withdrawal_method", ""));
            minimumWithdrawalPoints = settings.optLong("minimum_withdrawal_points", 0L);
            if (minimumWithdrawalPoints < 1L) {
                throw new IllegalStateException("Invalid minimum withdrawal setting");
            }
            minimumWithdrawalTxt.setText(getString(R.string.wallet_minimum_withdrawal,
                    String.format(java.util.Locale.US, "%,d", minimumWithdrawalPoints)));
            fitPayoutTextToCard();
            withNote.setText(settings.optString("withdrawal_note", ""));
            fitPayoutTextToCard();
            settingsLoaded = !withdrawalMethodTxt.getText().toString().trim().isEmpty();
            requestBtn.setEnabled(settingsLoaded);
        } catch (Exception exception) {
            setSettingsLoadError();
            Toast.makeText(this, getString(R.string.wallet_settings_load_error), Toast.LENGTH_LONG).show();
        }
    }

    private void fitPayoutTextToCard() {
        fitText(withNameTxt, 11f, 8f, 10);
        fitText(withConvertTxt, 10f, 7f, 14);
        fitText(withdrawalMethodTxt, 11f, 8f, 11);
        fitText(minimumWithdrawalTxt, 12f, 9f, 16);
        fitText(withNote, 11f, 8f, 105);
    }

    private void fitText(TextView view, float normalSize, float minSize, int comfortableChars) {
        if (view == null || view.getText() == null) return;
        int length = view.getText().toString().trim().length();
        float size = length <= comfortableChars ? normalSize
                : Math.max(minSize, normalSize * comfortableChars / (float) length);
        view.setSingleLine(view == withNameTxt || view == withConvertTxt
                || view == withdrawalMethodTxt || view == minimumWithdrawalTxt);
        view.setTextSize(size);
        view.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        view.setTextColor(android.graphics.Color.rgb(255, 215, 92));
        view.setShadowLayer(2.2f, 0f, 1.2f, android.graphics.Color.rgb(92, 35, 0));
        view.setIncludeFontPadding(false);
    }

    private void setSettingsLoadError() {
        settingsLoaded = false;
        requestBtn.setEnabled(false);
        withNameTxt.setText("Unavailable");
        withConvertTxt.setText("Unavailable");
        withdrawalMethodTxt.setText("Unavailable");
        minimumWithdrawalPoints = 0L;
        minimumWithdrawalTxt.setText(R.string.wallet_minimum_withdrawal_unavailable);
        withNote.setText(R.string.wallet_settings_unavailable);
    }

    private void showWithdrawalDialog() {
        if (!settingsLoaded || withdrawalInProgress || isFinishing() || isDestroyed()) return;

        AlertDialog dialog = new AlertDialog.Builder(this).create();
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_redeem, null);
        ImageButton close = dialogView.findViewById(R.id.bt_close);
        setBackButtonImage(close, 40);
        close.setOnClickListener(view -> dialog.dismiss());
        Button sendButton = dialogView.findViewById(R.id.send_request_btn);
        EditText payoutAddress = dialogView.findViewById(R.id.coinbase_address);
        TextView inputLabel = dialogView.findViewById(R.id.request_input_label);
        String payoutMethod = withdrawalMethodTxt.getText().toString().trim();
        inputLabel.setText("Your " + payoutMethod);
        payoutAddress.setHint("Enter " + payoutMethod);

        sendButton.setOnClickListener(view -> {
            String value = payoutAddress.getText().toString().trim();
            if (value.isEmpty()) {
                payoutAddress.setError("Enter your payout details");
                payoutAddress.requestFocus();
                return;
            }
            if (withdrawalRequest != null || withdrawalInProgress) return;
            dialog.dismiss();
            submitWithdrawal(value);
        });

        dialog.setView(dialogView);
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            dialog.getWindow().setLayout(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams windowParams = dialog.getWindow().getAttributes();
            windowParams.dimAmount = 0.76f;
            dialog.getWindow().setAttributes(windowParams);
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
    }

    private void submitWithdrawal(String payoutDetails) {
        if (withdrawalRequest != null || withdrawalInProgress || !authCredentials.isValid()) return;
        withdrawalInProgress = true;
        requestBtn.setEnabled(false);

        Map<String, String> params = new HashMap<>();
        authCredentials.addAuthParams(params);
        params.put("method", payoutDetails);
        withdrawalRequest = ApiRequestExecutor.post(USER_WITHDRAWAL, params, withdrawalCallback);
    }

    private void handleWithdrawalResponse(ApiRequestExecutor.Response response) {
        withdrawalRequest = null;
        withdrawalInProgress = false;
        if (isFinishing() || isDestroyed()) return;

        JSONObject json = null;
        String errorCode = "invalid_server_response";
        try {
            json = new JSONObject(response.body);
            if ("success".equals(json.optString("status"))) {
                Toast.makeText(this, getString(R.string.withdrawal_request_sent), Toast.LENGTH_LONG).show();
                finish();
                return;
            }
            errorCode = json.optString("error", errorCode);
        } catch (Exception ignored) { }

        if (response.statusCode == 401 || "authentication_failed".equals(errorCode)) {
            expireSession();
            return;
        }

        String message;
        switch (errorCode) {
            case "insufficient_points":
                long required = json == null ? minimumWithdrawalPoints
                        : json.optLong("required_points", minimumWithdrawalPoints);
                if (required > 0L) {
                    minimumWithdrawalPoints = required;
                    minimumWithdrawalTxt.setText(getString(R.string.wallet_minimum_withdrawal,
                            String.format(java.util.Locale.US, "%,d", required)));
                }
                message = getString(R.string.no_minimum_withdrawal, Long.toString(required));
                break;
            case "withdrawal_pending":
                message = getString(R.string.withdrawal_pending_message);
                break;
            case "withdrawal_settings_unavailable":
                message = getString(R.string.withdrawal_settings_unavailable);
                break;
            case "invalid_withdrawal_request":
                message = getString(R.string.invalid_withdrawal_request);
                break;
            default:
                message = response.networkError
                        ? getString(R.string.network_connection_error)
                        : getString(R.string.withdrawal_failed, errorCode);
                break;
        }
        requestBtn.setEnabled(settingsLoaded);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void expireSession() {
        com.app.tokiboom.util.SessionManager.expire(this);
    }

    private void setToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        TextView toolbarTitle = findViewById(R.id.toolbar_title);
        toolbarTitle.setText("");
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(false);
            actionBar.setHomeButtonEnabled(false);
            actionBar.setDisplayShowTitleEnabled(false);
        }
        ImageButton backButton = new ImageButton(this);
        setBackButtonImage(backButton, 48);
        Toolbar.LayoutParams params = new Toolbar.LayoutParams(
                Math.round(48f * getResources().getDisplayMetrics().density),
                Math.round(48f * getResources().getDisplayMetrics().density),
                android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
        toolbar.addView(backButton, params);
        backButton.setOnClickListener(view -> getOnBackPressedDispatcher().onBackPressed());
    }

    private void setBackButtonImage(ImageButton button, int sizeDp) {
        if (button == null) return;
        button.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        button.setPadding(0, 0, 0, 0);
        button.setScaleType(ImageView.ScaleType.FIT_CENTER);
        button.setImageTintList(null);
        java.io.File asset = com.app.tokiboom.util.AssetCache.getCachedFile(this, "back_button.webp");
        if (asset == null) {
            android.util.Log.e("MyWalletActivity", "Back button artwork is not available in the asset cache");
            return;
        }
        android.graphics.Bitmap bitmap = android.graphics.BitmapFactory.decodeFile(asset.getAbsolutePath());
        if (bitmap == null) return;
        int size = Math.round(sizeDp * getResources().getDisplayMetrics().density);
        android.graphics.Bitmap scaled = android.graphics.Bitmap.createScaledBitmap(bitmap, size, size, true);
        if (scaled != bitmap) bitmap.recycle();
        button.setImageBitmap(scaled);
        button.setContentDescription(getString(R.string.close));
    }

    @Override
    protected void onDestroy() {
        if (profileRequest != null) {
            profileRequest.cancel();
            profileRequest = null;
        }
        if (settingsRequest != null) {
            settingsRequest.cancel();
            settingsRequest = null;
        }
        if (withdrawalRequest != null) {
            withdrawalRequest.cancel();
            withdrawalRequest = null;
        }
        if (adsManager != null) {
            adsManager.destroy();
            adsManager = null;
        }
        super.onDestroy();
    }
}
