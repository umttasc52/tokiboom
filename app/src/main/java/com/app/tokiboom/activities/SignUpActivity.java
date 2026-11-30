package com.app.tokiboom.activities;

import static com.app.tokiboom.Config.USER_REGISTER;

import androidx.appcompat.app.AppCompatActivity;

import android.app.ProgressDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.AsyncTask;
import android.os.Build;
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
import java.nio.charset.StandardCharsets;
import java.util.Iterator;

import javax.net.ssl.HttpsURLConnection;

import es.dmoral.toasty.Toasty;

public class SignUpActivity extends AppCompatActivity {

    private EditText nameTxt, emailTxt, passwordTxt;
    Button signUpBtn;
    TextView signIn;
    private String name, email, password, deviceInfo;
    SharedPreferences prefs;
    private ProgressDialog pDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        DisplayMetrics dm = new DisplayMetrics();
        this.getWindowManager().getDefaultDisplay().getMetrics(dm);
        Constants.SCREEN_WIDTH = dm.widthPixels;
        Constants.SCREEN_HEIGHT = dm.heightPixels;
        setContentView(R.layout.activity_sign_up);

        initViews();

        deviceInfo = Build.MANUFACTURER + " " + Build.MODEL;

        signUpBtn.setOnClickListener(view -> {

            name = nameTxt.getText().toString().trim();
            email = emailTxt.getText().toString().trim();
            password = passwordTxt.getText().toString();

            if (name.isEmpty())
            {
                nameTxt.setError("Enter Your Name");
                return;
            }
            else if (name.codePointCount(0, name.length()) > 50)
            {
                nameTxt.setError("Name must be 50 characters or fewer");
                return;
            }
            else if (email.isEmpty())
            {
                emailTxt.setError("Enter Your Email");
                return;
            }
            else if (email.length() > 254 || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches())
            {
                emailTxt.setError("Invalid email address");
                return;
            }
            else if (password.length() < 6)
            {
                passwordTxt.setError("Password must be at least 6 characters");
                return;
            }

            openProgressBar();
            new SendRequest().execute();
        });

        signIn.setOnClickListener(view -> {
            Intent GoSignIn = new Intent(SignUpActivity.this, LoginActivity.class);
            startActivity(GoSignIn);
        });

    }

    private void initViews()
    {
        nameTxt = findViewById(R.id.name_edittext);
        emailTxt = findViewById(R.id.email_edittext);
        passwordTxt = findViewById(R.id.password_edittext);
        signUpBtn = findViewById(R.id.signupBtn);
        signIn = findViewById(R.id.signInBtn);
    }

    public class SendRequest extends AsyncTask<String, Void, String> {

        protected void onPreExecute(){}

        protected String doInBackground(String... arg0) {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(USER_REGISTER);
                JSONObject postDataParams = new JSONObject();
                postDataParams.put("name", name); postDataParams.put("email", email); postDataParams.put("password", password); postDataParams.put("deviceinfo", deviceInfo);
                conn = (HttpURLConnection) url.openConnection();
                conn.setReadTimeout(15000); conn.setConnectTimeout(15000);
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
                conn.setRequestProperty("Accept", "text/plain, application/json");
                conn.setRequestProperty("User-Agent", "TokıBoom-Android");
                conn.setDoInput(true); conn.setDoOutput(true);
                try (OutputStream os = conn.getOutputStream(); BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(os, StandardCharsets.UTF_8))) {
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
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line; while ((line = reader.readLine()) != null) sb.append(line);
            }
            return sb.toString();
        }

        @Override
        protected void onPostExecute(String result) {
            if (isFinishing() || isDestroyed()) return;
            closeProgressBar();
            String accessToken = "";
            String errorCode = "registration_failed";
            try {
                JSONObject response = new JSONObject(result == null ? "{}" : result);
                accessToken = response.optString("access_token", "");
                errorCode = response.optString("error", errorCode);
            } catch (Exception ignored) {
                errorCode = "invalid_server_response";
            }
            if (accessToken.matches("[a-fA-F0-9]{64}")) {
                if (!com.app.tokiboom.util.SecureUserStore.saveToken(SignUpActivity.this, email, accessToken)) {
                    Toast.makeText(SignUpActivity.this, getString(R.string.secure_storage_error), Toast.LENGTH_LONG).show();
                    return;
                }
                Toasty.success(getApplicationContext(), "Registration Successful", Toast.LENGTH_SHORT, true).show();
                Intent intent = new Intent(SignUpActivity.this, MainActivity.class);
                startActivity(intent);
                finish();
            } else {
                String message = "Kayıt tamamlanamadı. (" + errorCode + ")";
                if ("email_already_used".equals(errorCode)) message = "Bu e-posta adresi zaten kullanılıyor.";
                else if ("invalid_registration_details".equals(errorCode)) message = "Kayıt bilgilerini kontrol et.";
                Toast.makeText(SignUpActivity.this, message, Toast.LENGTH_LONG).show();
                com.app.tokiboom.util.ErrorLogger.log(SignUpActivity.this, "SIGNUP", "Registration failed: " + errorCode);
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