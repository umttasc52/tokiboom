package com.app.tokiboom.activities;

import static com.app.tokiboom.Config.APP_SETTINGS_URL;
import static com.app.tokiboom.Config.USER_WITHDRAWAL;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.AsyncTask;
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
import com.app.tokiboom.util.Constants;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public class MyWalletActivity extends AppCompatActivity {

    String email, password, method;
    private com.app.tokiboom.util.SecureUserStore.Credentials authCredentials;
    TextView withNameTxt, withConvertTxt, withdrawalMethodTxt, withNote;
    Button requestBtn;
    AdsManager adsManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        DisplayMetrics dm = new DisplayMetrics();
        this.getWindowManager().getDefaultDisplay().getMetrics(dm);
        Constants.SCREEN_WIDTH = dm.widthPixels;
        Constants.SCREEN_HEIGHT = dm.heightPixels;
        setContentView(R.layout.activity_my_wallet);

        setToolbar();
        initViews();

        // Ads
        adsManager = new AdsManager(this); // Initialize AdsManager
        adsManager.showBannerAdmobAds();


        com.app.tokiboom.util.SecureUserStore.Credentials credentials =
                com.app.tokiboom.util.SecureUserStore.read(this);
        authCredentials = credentials;
        email = credentials.email;
        password = credentials.password;
        if (!credentials.isValid()) {
            Toast.makeText(this, getString(R.string.session_expired), Toast.LENGTH_LONG).show();
            finish();
            return;
        }


        requestBtn.setEnabled(false);
        requestBtn.setOnClickListener(view -> showDialogFullscreen());

        //openProgressBar();
        new SendRequest1().execute();
    }

    private void initViews() {
        requestBtn = findViewById(R.id.request_btn);
        withNameTxt = findViewById(R.id.withNameTxt);
        withConvertTxt = findViewById(R.id.withConvertTxt);
        withdrawalMethodTxt = findViewById(R.id.withdrawalMethodTxt);
        withNote = findViewById(R.id.withNote);
    }

    public class SendRequest extends AsyncTask<String, Void, String> {

        protected void onPreExecute(){
            requestBtn.setEnabled(false);
        }

        protected String doInBackground(String... arg0) {
            HttpURLConnection conn = null;
            try{
                URL url = new URL(USER_WITHDRAWAL);

                JSONObject postDataParams = new JSONObject();
                postDataParams.put("email", email);
                if (authCredentials.accessToken != null && !authCredentials.accessToken.isEmpty()) {
                    postDataParams.put("access_token", authCredentials.accessToken);
                } else {
                    postDataParams.put("password", password);
                }
                postDataParams.put("method", method);

                // Do not log account credentials or payout wallet details.

                conn = (HttpURLConnection) url.openConnection();
                conn.setReadTimeout(15000 /* milliseconds */);
                conn.setConnectTimeout(15000 /* milliseconds */);
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
                conn.setRequestProperty("Accept", "text/plain");
                conn.setRequestProperty("User-Agent", "TokıBoom-Android");
                conn.setDoInput(true);
                conn.setDoOutput(true);

                OutputStream os = conn.getOutputStream();
                BufferedWriter writer = new BufferedWriter(
                        new OutputStreamWriter(os, "UTF-8"));
                writer.write(getPostDataString(postDataParams));

                writer.flush();
                writer.close();
                os.close();

                int responseCode = conn.getResponseCode();
                java.io.InputStream responseStream = (responseCode >= 200 && responseCode < 300)
                        ? conn.getInputStream() : conn.getErrorStream();
                StringBuilder response = new StringBuilder();
                if (responseStream != null) {
                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(responseStream, StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            response.append(line);
                        }
                    }
                }
                if (responseCode < 200 || responseCode >= 300) {
                    return "HTTP " + responseCode + ": " + response.toString();
                }
                return response.toString();
            }
            catch(Exception e){
                return "Exception: " + e.getMessage();
            } finally {
                if (conn != null) conn.disconnect();
            }
        }

        @Override
        protected void onPostExecute(String result) {
            if (isFinishing() || isDestroyed()) return;
            requestBtn.setEnabled(true);
            String body = result == null ? "" : result.trim();
            int responseCode = 200;
            if (body.startsWith("HTTP ")) {
                int separator = body.indexOf(':');
                if (separator > 5) {
                    try { responseCode = Integer.parseInt(body.substring(5, separator).trim()); }
                    catch (NumberFormatException ignored) { responseCode = 500; }
                    body = body.substring(separator + 1).trim();
                }
            }

            String errorCode = "";
            try {
                JSONObject json = new JSONObject(body);
                if ("success".equals(json.optString("status"))) {
                    Toast.makeText(MyWalletActivity.this, getString(R.string.withdrawal_request_sent), Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                errorCode = json.optString("error", "withdrawal_failed");
            } catch (Exception ignored) {
                errorCode = "invalid_server_response";
            }

            if (responseCode == 401 || "authentication_failed".equals(errorCode)) {
                com.app.tokiboom.util.SecureUserStore.clear(MyWalletActivity.this);
                Toast.makeText(MyWalletActivity.this, getString(R.string.session_expired), Toast.LENGTH_LONG).show();
                Intent intent = new Intent(MyWalletActivity.this, WelcomeActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
                return;
            }

            String message;
            switch (errorCode) {
                case "insufficient_points": message = getString(R.string.no_minimum_withdrawal); break;
                case "withdrawal_pending": message = "Zaten bekleyen bir para çekme talebin var."; break;
                case "withdrawal_settings_unavailable": message = "Para çekme ayarları şu anda kullanılamıyor."; break;
                default: message = "Para çekme talebi gönderilemedi. (" + errorCode + ")"; break;
            }
            Toast.makeText(MyWalletActivity.this, message, Toast.LENGTH_LONG).show();
        }
    }

    public class SendRequest1 extends AsyncTask<String, Void, String> {

        protected void onPreExecute(){}

        protected String doInBackground(String... arg0) {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(APP_SETTINGS_URL);
                JSONObject postDataParams = new JSONObject();
                postDataParams.put("email", email);

                conn = (HttpURLConnection) url.openConnection();
                conn.setReadTimeout(15000);
                conn.setConnectTimeout(15000);
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
                conn.setRequestProperty("Accept", "text/plain");
                conn.setRequestProperty("User-Agent", "TokıBoom-Android");
                conn.setDoInput(true);
                conn.setDoOutput(true);

                try (OutputStream os = conn.getOutputStream();
                     BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(os, StandardCharsets.UTF_8))) {
                    writer.write(getPostDataString(postDataParams));
                    writer.flush();
                }

                int responseCode = conn.getResponseCode();
                java.io.InputStream stream = (responseCode >= 200 && responseCode < 300)
                        ? conn.getInputStream() : conn.getErrorStream();
                StringBuilder response = new StringBuilder();
                if (stream != null) {
                    try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            response.append(line);
                        }
                    }
                }
                if (responseCode < 200 || responseCode >= 300) {
                    return "HTTP " + responseCode + ": " + response.toString();
                }
                return response.toString();
            } catch (Exception e) {
                return "ERROR: " + e.getClass().getSimpleName();
            } finally {
                if (conn != null) conn.disconnect();
            }
        }

        @SuppressLint("SetTextI18n")
        @Override
        protected void onPostExecute(String result) {
            if (result == null || result.startsWith("HTTP ") || result.startsWith("ERROR: ") || result.trim().isEmpty()) {
                setSettingsLoadError();
                Toast.makeText(MyWalletActivity.this, "Wallet bilgileri yüklenemedi. İnternet bağlantını kontrol et.", Toast.LENGTH_LONG).show();
                return;
            }

            try {
                JSONObject json = new JSONObject(result);
                if (!"success".equals(json.optString("status"))) {
                    throw new IllegalStateException("Wallet settings response is not successful");
                }
                JSONObject settings = json.getJSONObject("settings");
                withNameTxt.setText(settings.optString("withdrawal_name", ""));
                withConvertTxt.setText(settings.optString("points_conversion", ""));
                withdrawalMethodTxt.setText(settings.optString("withdrawal_method", ""));
                withNote.setText(settings.optString("withdrawal_note", ""));
                boolean ready = !withdrawalMethodTxt.getText().toString().trim().isEmpty();
                requestBtn.setEnabled(ready);
            } catch (Exception exception) {
                setSettingsLoadError();
                Toast.makeText(MyWalletActivity.this, "Wallet ayarları okunamadı. Daha sonra tekrar dene.", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void setSettingsLoadError() {
        requestBtn.setEnabled(false);
        withNameTxt.setText("Unavailable");
        withConvertTxt.setText("Unavailable");
        withdrawalMethodTxt.setText("Unavailable");
        withNote.setText("Wallet settings could not be loaded. Please try again later.");
    }

    public String getPostDataString(JSONObject params) throws Exception {
        StringBuilder result = new StringBuilder();
        boolean first = true;

        Iterator<String> itr = params.keys();

        while(itr.hasNext()){

            String key= itr.next();
            Object value = params.get(key);

            if (first)
                first = false;
            else
                result.append("&");

            result.append(URLEncoder.encode(key, "UTF-8"));
            result.append("=");
            result.append(URLEncoder.encode(value.toString(), "UTF-8"));

        }
        return result.toString();
    }

    private void setToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        TextView toolbarTitle = findViewById(R.id.toolbar_title);
        toolbarTitle.setText(R.string.toolbar_myWallet);
        ActionBar actionBar = getSupportActionBar();
        actionBar.setDisplayHomeAsUpEnabled(true);
        actionBar.setHomeButtonEnabled(false);
        actionBar.setDisplayShowTitleEnabled(false);
    }


    private void showDialogFullscreen() {

        final AlertDialog dialogBuilder = new AlertDialog.Builder(this).create();
        LayoutInflater inflater = this.getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_redeem, null);

        ImageButton close = dialogView.findViewById(R.id.bt_close);
        Button SendRequest = dialogView.findViewById(R.id.send_request_btn);
        final EditText CoinbaseAddress = dialogView.findViewById(R.id.coinbase_address);
        TextView inputLabel = dialogView.findViewById(R.id.request_input_label);
        String payoutMethod = withdrawalMethodTxt.getText().toString().trim();
        inputLabel.setText("Your " + payoutMethod);
        CoinbaseAddress.setHint("Enter " + payoutMethod);

        close.setOnClickListener(view -> dialogBuilder.dismiss());

        SendRequest.setOnClickListener(view -> {
            String payoutAddress = CoinbaseAddress.getText().toString().trim();
            if (payoutAddress.isEmpty()) {
                CoinbaseAddress.setError("Enter your payout details");
                CoinbaseAddress.requestFocus();
                return;
            }
            method = payoutAddress;
            dialogBuilder.dismiss();
            // openProgressBar();
            new SendRequest().execute();
        });

        dialogBuilder.setView(dialogView);
        dialogBuilder.show();
    }
}