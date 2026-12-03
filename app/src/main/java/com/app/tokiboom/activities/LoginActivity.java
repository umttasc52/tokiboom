package com.app.tokiboom.activities;

import static com.app.tokiboom.Config.USER_LOGIN;

import androidx.appcompat.app.AppCompatActivity;

import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.app.tokiboom.MainActivity;
import com.app.tokiboom.activities.SplashActivity;
import com.app.tokiboom.R;
import com.app.tokiboom.util.ApiRequestExecutor;
import com.app.tokiboom.util.ErrorLogger;
import com.app.tokiboom.util.SecureUserStore;
import com.app.tokiboom.util.UiAssetLoader;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class LoginActivity extends AppCompatActivity {
    private EditText emailEdtTxt;
    private EditText passwordEdtTxt;
    private ProgressDialog progressDialog;
    private String email;
    private String password;
    private Button loginButton;
    private ApiRequestExecutor.RequestHandle requestHandle;
    private final ApiRequestExecutor.Callback loginCallback = this::handleLoginResponse;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(R.layout.activity_login);
        UiAssetLoader.setFullScreenBackground(this, findViewById(R.id.world_background));

        emailEdtTxt = findViewById(R.id.name_edittext);
        passwordEdtTxt = findViewById(R.id.password_edittext);
        TextView signUp = findViewById(R.id.sign_up);
        loginButton = findViewById(R.id.loginBtn);

        loginButton.setOnClickListener(view -> submitLogin());
        signUp.setOnClickListener(view ->
                startActivity(new Intent(LoginActivity.this, SignUpActivity.class)));
    }

    private void submitLogin() {
        email = emailEdtTxt.getText().toString().trim();
        password = passwordEdtTxt.getText().toString();
        if (email.isEmpty()) {
            emailEdtTxt.setError("Enter Your Email");
            return;
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailEdtTxt.setError("Invalid email address");
            return;
        }
        if (password.isEmpty()) {
            passwordEdtTxt.setError("Enter Your Password");
            return;
        }
        if (requestHandle != null) return;

        loginButton.setEnabled(false);
        openProgressDialog();
        Map<String, String> params = new HashMap<>();
        params.put("email", email);
        params.put("password", password);
        requestHandle = ApiRequestExecutor.post(USER_LOGIN, params, loginCallback);
    }

    private void handleLoginResponse(ApiRequestExecutor.Response result) {
        requestHandle = null;
        if (isFinishing() || isDestroyed()) return;
        closeProgressDialog();

        String accessToken = "";
        String sessionMode = "";
        String errorCode = result.networkError ? "network_error" : "authentication_failed";
        boolean apiSuccess = false;
        try {
            JSONObject response = new JSONObject(result.body);
            accessToken = response.optString("access_token", "");
            sessionMode = response.optString("session_mode", "");
            errorCode = response.optString("error", errorCode);
            apiSuccess = "success".equals(response.optString("status"));
        } catch (Exception ignored) {
            errorCode = "invalid_server_response";
        }

        if (result.isSuccessful() && apiSuccess
                && accessToken.matches("[a-fA-F0-9]{64}")) {
            if (!SecureUserStore.saveToken(this, email, accessToken)) {
                loginButton.setEnabled(true);
                Toast.makeText(this, getString(R.string.secure_storage_error), Toast.LENGTH_LONG).show();
                return;
            }
            Intent intent = new Intent(this, MainActivity.class);
            intent.putExtra(SplashActivity.EXTRA_SESSION_EMAIL, email);
            intent.putExtra(SplashActivity.EXTRA_SESSION_TOKEN, accessToken);
            startActivity(intent);
            finish();
            return;
        }

        if (result.isSuccessful() && apiSuccess
                && "password_fallback".equals(sessionMode)
                && SecureUserStore.save(this, email, password)) {
            Toast.makeText(this,
                    "Secure token sessions are unavailable; your password was stored encrypted on this device.",
                    Toast.LENGTH_LONG).show();
            Intent intent = new Intent(this, MainActivity.class);
            intent.putExtra(SplashActivity.EXTRA_SESSION_EMAIL, email);
            intent.putExtra(SplashActivity.EXTRA_SESSION_PASSWORD, password);
            startActivity(intent);
            finish();
            return;
        }

        ErrorLogger.report("LOGIN", "Login failed; code=" + errorCode, USER_LOGIN, result.statusCode, null);
        loginButton.setEnabled(true);
        String message;
        if (result.networkError) {
            message = "Could not connect to the server. Check your internet connection.";
        } else if ("authentication_failed".equals(errorCode)
                || "invalid_credentials".equals(errorCode)) {
            message = "The email address or password is incorrect.";
        } else if ("too_many_attempts".equals(errorCode)) {
            message = getString(R.string.too_many_login_attempts);
        } else {
            message = "Sign-in failed. (" + errorCode + ")";
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void openProgressDialog() {
        if (progressDialog != null && progressDialog.isShowing()) return;
        progressDialog = new ProgressDialog(this);
        progressDialog.setMessage(getString(R.string.loading));
        progressDialog.setCancelable(false);
        progressDialog.setCanceledOnTouchOutside(false);
        progressDialog.show();
    }

    private void closeProgressDialog() {
        if (progressDialog != null && progressDialog.isShowing()) progressDialog.dismiss();
        progressDialog = null;
    }

    @Override
    protected void onDestroy() {
        if (requestHandle != null) {
            requestHandle.cancel();
            requestHandle = null;
        }
        closeProgressDialog();
        super.onDestroy();
    }
}
