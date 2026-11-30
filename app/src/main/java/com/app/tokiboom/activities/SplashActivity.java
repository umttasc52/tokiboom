package com.app.tokiboom.activities;

import static com.app.tokiboom.Config.APP_UPDATE;

import androidx.appcompat.app.AppCompatActivity;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.app.tokiboom.MainActivity;
import com.app.tokiboom.R;
import com.app.tokiboom.util.Tools;
import com.mikhaellopez.circularimageview.CircularImageView;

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

import javax.net.ssl.HttpsURLConnection;

@SuppressLint("CustomSplashScreen")
public class SplashActivity extends AppCompatActivity {

    private CircularImageView logo;
    private String userEmail, userPassword;
    private ProgressBar progressBar;
    private LinearLayout lytNoConnection;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable startupCheck = () -> {
        if (isFinishing() || isDestroyed()) return;
        if (isConnectingToInternet(this)) new SendRequest().execute();
        else showNoInterNet();
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        com.app.tokiboom.util.ErrorLogger.install(this);

        View decorView = getWindow().getDecorView();
        decorView.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);

        logo = findViewById(R.id.app_logo);
        TextView textApp = findViewById(R.id.textApp);
        progressBar = findViewById(R.id.progress_bar);
        lytNoConnection = findViewById(R.id.lyt_no_connection);

        progressBar.setVisibility(View.GONE);
        lytNoConnection.setVisibility(View.GONE);

        Animation myanim = AnimationUtils.loadAnimation(this, R.anim.fade_in);
        logo.startAnimation(myanim);
        textApp.startAnimation(myanim);

        com.app.tokiboom.util.SecureUserStore.Credentials credentials =
                com.app.tokiboom.util.SecureUserStore.read(this);
        userEmail = credentials.email;
        userPassword = credentials.password;

        mainHandler.postDelayed(startupCheck, 2500L);


        lytNoConnection.setOnClickListener(v -> {
            progressBar.setVisibility(View.VISIBLE);
            lytNoConnection.setVisibility(View.GONE);

            mainHandler.postDelayed(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (isConnectingToInternet(this)) {
                    new SendRequest().execute();
                } else {
                    progressBar.setVisibility(View.GONE);
                    lytNoConnection.setVisibility(View.VISIBLE);
                }
            }, 1000L);
        });

    }



    private void getTheData() {
        if (userEmail.isEmpty() || userPassword.isEmpty()) {
            Intent intent = new Intent(SplashActivity.this, WelcomeActivity.class);
            startActivity(intent);
            finish();
        } else {
            Intent i = new Intent(SplashActivity.this, MainActivity.class);
            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            finish();
        }
    }

    private void showNoInterNet() {
        logo.setVisibility(View.GONE);

        progressBar.setVisibility(View.GONE);
        lytNoConnection.setVisibility(View.VISIBLE);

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

    @SuppressLint("StaticFieldLeak")
    public class SendRequest extends AsyncTask<String, Void, String> {

        protected void onPreExecute(){}

        protected String doInBackground(String... arg0) {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(APP_UPDATE);
                JSONObject postDataParams = new JSONObject();
                postDataParams.put("versionName", Tools.getVersionName(getApplicationContext()));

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
                     BufferedWriter writer = new BufferedWriter(
                             new OutputStreamWriter(os, StandardCharsets.UTF_8))) {
                    writer.write(getPostDataString(postDataParams));
                    writer.flush();
                }

                int responseCode = conn.getResponseCode();
                java.io.InputStream stream = responseCode >= 200 && responseCode < 400
                        ? conn.getInputStream() : conn.getErrorStream();
                StringBuilder body = new StringBuilder();
                if (stream != null) {
                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = reader.readLine()) != null) body.append(line);
                    }
                }
                if (responseCode == HttpsURLConnection.HTTP_OK) return body.toString();
                return "HTTP_ERROR|" + responseCode;
            } catch (Exception e) {
                return "NETWORK_ERROR";
            } finally {
                if (conn != null) conn.disconnect();
            }
        }

        @Override
        protected void onPostExecute(String result) {
            if (isFinishing() || isDestroyed()) return;
            if (result != null && result.trim().startsWith("Update required:")) {
                showDialogNewUpdate();
            } else {
                // A failed update check does not block sign-in; the server remains authoritative for API access.
                getTheData();
            }
        }
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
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

    private void showDialogNewUpdate()
    {
        AlertDialog.Builder build = new AlertDialog.Builder(SplashActivity.this);
        build.setIcon(R.drawable.ic_update);
        build.setTitle(getString(R.string.new_version));
        build.setMessage(getString(R.string.new_update_msg));

        build.setCancelable(false);

        build.setPositiveButton(getString(R.string.close), (dialog, which) -> {
            dialog.cancel();
            finish();
        });

        build.setNegativeButton(getString(R.string.update), (dialog, which) -> {
            dialog.cancel();
            finish();
            try {
                Uri uri = Uri.parse("market://details?id=" + getPackageName());
                Intent goToMarket = new Intent(Intent.ACTION_VIEW, uri);
                startActivity(goToMarket);
            } catch (ActivityNotFoundException e) {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("http://play.google.com/store/apps/details?id=" + getPackageName())));
            }
        });

        AlertDialog olustur = build.create();
        olustur.show();
    }

}