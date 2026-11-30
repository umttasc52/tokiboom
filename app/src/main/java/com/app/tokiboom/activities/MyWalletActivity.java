package com.app.tokiboom.activities;

import static com.app.tokiboom.Config.APP_SETTINGS_URL;
import static com.app.tokiboom.Config.USER_WITHDRAWAL;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import android.content.Intent;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import com.app.tokiboom.R;
import com.app.tokiboom.util.AdsManager;
import com.app.tokiboom.util.ApiRequestExecutor;
import com.app.tokiboom.util.Constants;
import com.app.tokiboom.util.SecureUserStore;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class MyWalletActivity extends AppCompatActivity {
    private String email;
    private String password;
    private SecureUserStore.Credentials authCredentials;
    private TextView withNameTxt;
    private TextView withConvertTxt;
    private TextView withdrawalMethodTxt;
    private TextView withNote;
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
        DisplayMetrics metrics = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getMetrics(metrics);
        Constants.SCREEN_WIDTH = metrics.widthPixels;
        Constants.SCREEN_HEIGHT = metrics.heightPixels;
        setContentView(R.layout.activity_my_wallet);

        setToolbar();
        initViews();

        adsManager = new AdsManager(this);
        adsManager.showBannerAdmobAds();

        authCredentials = SecureUserStore.read(this);
        email = authCredentials.email;
        password = authCredentials.password;
        if (!authCredentials.isValid()) {
            Toast.makeText(this, getString(R.string.session_expired), Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        requestBtn.setEnabled(false);
        requestBtn.setOnClickListener(view -> showWithdrawalDialog());
        loadSettings();
    }

    private void initViews() {
        requestBtn = findViewById(R.id.request_btn);
        withNameTxt = findViewById(R.id.withNameTxt);
        withConvertTxt = findViewById(R.id.withConvertTxt);
        withdrawalMethodTxt = findViewById(R.id.withdrawalMethodTxt);
        withNote = findViewById(R.id.withNote);
    }

    private void loadSettings() {
        Map<String, String> params = new HashMap<>();
        params.put("email", email == null ? "" : email);
        settingsRequest = ApiRequestExecutor.post(APP_SETTINGS_URL, params, settingsCallback);
    }

    private void handleSettingsResponse(ApiRequestExecutor.Response response) {
        settingsRequest = null;
        if (isFinishing() || isDestroyed()) return;
        if (!response.isSuccessful()) {
            setSettingsLoadError();
            Toast.makeText(this, "Wallet bilgileri yüklenemedi. İnternet bağlantını kontrol et.",
                    Toast.LENGTH_LONG).show();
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
            withNote.setText(settings.optString("withdrawal_note", ""));
            settingsLoaded = !withdrawalMethodTxt.getText().toString().trim().isEmpty();
            requestBtn.setEnabled(settingsLoaded);
        } catch (Exception exception) {
            setSettingsLoadError();
            Toast.makeText(this, "Wallet ayarları okunamadı. Daha sonra tekrar dene.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void setSettingsLoadError() {
        settingsLoaded = false;
        requestBtn.setEnabled(false);
        withNameTxt.setText("Unavailable");
        withConvertTxt.setText("Unavailable");
        withdrawalMethodTxt.setText("Unavailable");
        withNote.setText("Wallet settings could not be loaded. Please try again later.");
    }

    private void showWithdrawalDialog() {
        if (!settingsLoaded || withdrawalInProgress || isFinishing() || isDestroyed()) return;

        AlertDialog dialog = new AlertDialog.Builder(this).create();
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_redeem, null);
        ImageButton close = dialogView.findViewById(R.id.bt_close);
        Button sendButton = dialogView.findViewById(R.id.send_request_btn);
        EditText payoutAddress = dialogView.findViewById(R.id.coinbase_address);
        TextView inputLabel = dialogView.findViewById(R.id.request_input_label);
        String payoutMethod = withdrawalMethodTxt.getText().toString().trim();
        inputLabel.setText("Your " + payoutMethod);
        payoutAddress.setHint("Enter " + payoutMethod);

        close.setOnClickListener(view -> dialog.dismiss());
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
                message = getString(R.string.no_minimum_withdrawal);
                break;
            case "withdrawal_pending":
                message = "Zaten bekleyen bir para çekme talebin var.";
                break;
            case "withdrawal_settings_unavailable":
                message = "Para çekme ayarları şu anda kullanılamıyor.";
                break;
            case "invalid_withdrawal_request":
                message = "Para çekme bilgilerini kontrol et.";
                break;
            default:
                message = response.networkError
                        ? "Bağlantı kurulamadı. İnternet bağlantını kontrol et."
                        : "Para çekme talebi gönderilemedi. (" + errorCode + ")";
                break;
        }
        requestBtn.setEnabled(settingsLoaded);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void expireSession() {
        SecureUserStore.clear(this);
        Toast.makeText(this, getString(R.string.session_expired), Toast.LENGTH_LONG).show();
        Intent intent = new Intent(this, WelcomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        TextView toolbarTitle = findViewById(R.id.toolbar_title);
        toolbarTitle.setText(R.string.toolbar_myWallet);
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
            actionBar.setHomeButtonEnabled(false);
            actionBar.setDisplayShowTitleEnabled(false);
        }
    }

    @Override
    protected void onDestroy() {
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
