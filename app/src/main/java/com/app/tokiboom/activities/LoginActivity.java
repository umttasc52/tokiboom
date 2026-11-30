package com.app.tokiboom.activities;

import static com.app.tokiboom.Config.USER_LOGIN;

import androidx.appcompat.app.AppCompatActivity;

import android.app.ProgressDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.AsyncTask;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.app.tokiboom.MainActivity;
import com.app.tokiboom.R;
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
import java.util.Iterator;

import javax.net.ssl.HttpsURLConnection;

public class LoginActivity extends AppCompatActivity {

    private EditText emailEdtTxt, passwordEdtTxt;
    private ProgressDialog pDialog;
    private String email, password;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        DisplayMetrics dm = new DisplayMetrics();
        this.getWindowManager().getDefaultDisplay().getMetrics(dm);
        Constants.SCREEN_WIDTH = dm.widthPixels;
        Constants.SCREEN_HEIGHT = dm.heightPixels;
        setContentView(R.layout.activity_login);

        emailEdtTxt = findViewById(R.id.name_edittext);
        passwordEdtTxt = findViewById(R.id.password_edittext);
        TextView signUp = findViewById(R.id.sign_up);
        Button loginBtn =  findViewById(R.id.loginBtn);


        loginBtn.setOnClickListener(view -> {

            email = emailEdtTxt.getText().toString();
            password = passwordEdtTxt.getText().toString();

            if (email.isEmpty())
            {
                emailEdtTxt.setError("Enter Your Email");
                return;
            }
            else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches())
            {
                emailEdtTxt.setError("Invalid email address");
                return;
            }
            else if (password.isEmpty())
            {
                passwordEdtTxt.setError("Enter Your Password");
                return;
            }

            openProgressBar();
            new SendRequest().execute();

        });

        signUp.setOnClickListener(view -> {
            Intent intent = new Intent(LoginActivity.this, SignUpActivity.class);
            startActivity(intent);
        });

    }

    public class SendRequest extends AsyncTask<String, Void, String> {

        protected void onPreExecute(){}

        protected String doInBackground(String... arg0) {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(USER_LOGIN);
                JSONObject postDataParams = new JSONObject();
                postDataParams.put("email", email); postDataParams.put("password", password);
                conn = (HttpURLConnection) url.openConnection();
                conn.setReadTimeout(15000); conn.setConnectTimeout(15000);
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
                conn.setRequestProperty("Accept", "text/plain, application/json");
                conn.setRequestProperty("User-Agent", "TokıBoom-Android");
                conn.setDoInput(true); conn.setDoOutput(true);
                try (OutputStream os = conn.getOutputStream(); BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(os, "UTF-8"))) {
                    writer.write(getPostDataString(postDataParams)); writer.flush();
                }
                int code = conn.getResponseCode(); String contentType = conn.getContentType();
                java.io.InputStream stream = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
                String body = readResponse(stream);
                if ((contentType != null && contentType.toLowerCase(java.util.Locale.ROOT).contains("text/html"))
                        || body.trim().toLowerCase(java.util.Locale.ROOT).startsWith("<!doctype html")
                        || body.trim().toLowerCase(java.util.Locale.ROOT).startsWith("<html")) return "API_BLOCKED|" + code;
                if (code != HttpURLConnection.HTTP_OK) return "HTTP_ERROR|" + code;
                return body.trim();
            } catch (Exception e) { return "NETWORK_ERROR"; }
            finally { if (conn != null) conn.disconnect(); }
        }

        private String readResponse(java.io.InputStream stream) throws Exception {
            if (stream == null) return "";
            StringBuilder sb = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, "UTF-8"))) {
                String line; while ((line = reader.readLine()) != null) sb.append(line);
            }
            return sb.toString();
        }

        @Override
        protected void onPostExecute(String result) {
            if (isFinishing() || isDestroyed()) return;
            closeProgressBar();
            String accessToken = "";
            String errorCode = "authentication_failed";
            try {
                JSONObject response = new JSONObject(result == null ? "{}" : result);
                accessToken = response.optString("access_token", "");
                errorCode = response.optString("error", errorCode);
            } catch (Exception ignored) {
                errorCode = "invalid_server_response";
            }
            if (accessToken.matches("[a-fA-F0-9]{64}")) {
                if (!com.app.tokiboom.util.SecureUserStore.saveToken(LoginActivity.this, email, accessToken)) {
                    Toast.makeText(LoginActivity.this, getString(R.string.secure_storage_error), Toast.LENGTH_LONG).show();
                    return;
                }
                Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                startActivity(intent);
                finish();
            } else {
                com.app.tokiboom.util.ErrorLogger.log(LoginActivity.this, "LOGIN", "Login failed: " + errorCode);
                String message = "Bağlantı kurulamadı veya giriş başarısız oldu. (" + errorCode + ")";
                if ("authentication_failed".equals(errorCode) || "invalid_credentials".equals(errorCode)) {
                    message = "E-posta veya şifre hatalı.";
                }
                Toast.makeText(LoginActivity.this, message, Toast.LENGTH_LONG).show();
            }
        }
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



    protected void openProgressBar(){
        if (pDialog != null && pDialog.isShowing()) return;
        pDialog = new ProgressDialog(this);
        pDialog.setMessage(getString(R.string.loading));
        pDialog.show();
        pDialog.setCancelable(false);
        pDialog.setCanceledOnTouchOutside(false);
    }

    protected void closeProgressBar(){
        if (pDialog != null && pDialog.isShowing()) pDialog.dismiss();
        pDialog = null;
    }
}