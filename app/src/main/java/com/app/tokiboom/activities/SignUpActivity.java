package com.app.tokiboom.activities;

import static com.app.tokiboom.Config.USER_REGISTER;

import androidx.appcompat.app.AppCompatActivity;

import android.app.ProgressDialog;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.app.tokiboom.MainActivity;
import com.app.tokiboom.Config;
import com.app.tokiboom.activities.SplashActivity;
import com.app.tokiboom.R;
import com.app.tokiboom.util.ApiRequestExecutor;
import com.app.tokiboom.util.ErrorLogger;
import com.app.tokiboom.util.GoogleSignInHelper;
import com.app.tokiboom.util.SecureUserStore;
import com.app.tokiboom.util.UiAssetLoader;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class SignUpActivity extends AppCompatActivity {
    private EditText nameTxt;
    private EditText emailTxt;
    private EditText passwordTxt;
    private Button signUpButton;
    private Button googleSignInButton;
    private ProgressDialog progressDialog;
    private ApiRequestExecutor.RequestHandle requestHandle;
    private String name;
    private String email;
    private String password;
    private final ApiRequestExecutor.Callback signUpCallback = this::handleSignUpResponse;
    private final ApiRequestExecutor.Callback verifyCallback = this::handleVerifyResponse;
    private final ApiRequestExecutor.Callback googleSignUpCallback = this::handleGoogleSignUpResponse;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(R.layout.activity_sign_up);
        UiAssetLoader.setFullScreenBackground(this, findViewById(R.id.world_background));
        UiAssetLoader.setLogo(this, findViewById(R.id.app_logo));

        nameTxt = findViewById(R.id.name_edittext);
        emailTxt = findViewById(R.id.email_edittext);
        passwordTxt = findViewById(R.id.password_edittext);
        signUpButton = findViewById(R.id.signupBtn);
        googleSignInButton = findViewById(R.id.googleSignInBtn);
        if (Config.GOOGLE_SIGN_IN_ENABLED && !Config.GOOGLE_SERVER_CLIENT_ID.isEmpty()) googleSignInButton.setOnClickListener(view -> startGoogleSignIn());
        else googleSignInButton.setVisibility(android.view.View.GONE);
        TextView signIn = findViewById(R.id.signInBtn);

        signUpButton.setOnClickListener(view -> submitRegistration());
        signIn.setOnClickListener(view ->
                startActivity(new Intent(SignUpActivity.this, LoginActivity.class)));
    }

    private void submitRegistration() {
        name = nameTxt.getText().toString().trim();
        email = emailTxt.getText().toString().trim();
        password = passwordTxt.getText().toString();
        if (name.isEmpty()) {
            nameTxt.setError("Enter Your Name");
            return;
        }
        if (name.codePointCount(0, name.length()) > 50) {
            nameTxt.setError("Name must be 50 characters or fewer");
            return;
        }
        if (email.isEmpty()) {
            emailTxt.setError("Enter Your Email");
            return;
        }
        if (email.length() > 254 || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailTxt.setError("Invalid email address");
            return;
        }
        if (password.length() < 10) {
            passwordTxt.setError("Password must be at least 10 characters");
            return;
        }
        if (requestHandle != null) return;

        signUpButton.setEnabled(false);
        openProgressDialog();
        Map<String, String> params = new HashMap<>();
        params.put("name", name);
        params.put("email", email);
        params.put("password", password);
        params.put("deviceinfo", Build.MANUFACTURER + " " + Build.MODEL);
        requestHandle = ApiRequestExecutor.post(USER_REGISTER, params, signUpCallback);
    }

    private void handleSignUpResponse(ApiRequestExecutor.Response result) {
        requestHandle = null;
        if (isFinishing() || isDestroyed()) return;
        closeProgressDialog();

        String accessToken = "";
        String sessionMode = "";
        String responseStatus = "";
        String errorCode = result.networkError ? "network_error" : "registration_failed";
        boolean apiSuccess = false;
        try {
            JSONObject response = new JSONObject(result.body);
            responseStatus = response.optString("status", "");
            accessToken = response.optString("access_token", "");
            sessionMode = response.optString("session_mode", "");
            errorCode = response.optString("error", errorCode);
            apiSuccess = "success".equals(responseStatus);
        } catch (Exception ignored) {
            errorCode = "invalid_server_response";
        }

        if (result.isSuccessful() && "verification_required".equals(responseStatus)) {
            showVerificationDialog();
            return;
        }

        if (result.isSuccessful() && apiSuccess
                && accessToken.matches("[a-fA-F0-9]{64}")) {
            if (!SecureUserStore.saveToken(this, email, accessToken)) {
                signUpButton.setEnabled(true);
                Toast.makeText(this, getString(R.string.secure_storage_error), Toast.LENGTH_LONG).show();
                return;
            }
            Toast.makeText(this, "Registration completed successfully.", Toast.LENGTH_SHORT).show();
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

        ErrorLogger.log(this, "SIGNUP", "Registration failed; HTTP "
                + result.statusCode + ", code=" + errorCode);
        signUpButton.setEnabled(true);
        String message;
        if (result.networkError) message = "Could not connect to the server. Check your internet connection.";
        else if ("email_already_used".equals(errorCode)) message = "This email address is already in use.";
        else if ("invalid_registration_details".equals(errorCode)) message = "Check your registration details.";
        else if ("registration_rate_limited".equals(errorCode)) message = "Too many registration attempts. Please try again later.";
        else message = "Registration failed. (" + errorCode + ")";
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }


    private void showVerificationDialog() {
        android.widget.LinearLayout panel = com.app.tokiboom.util.AuthDialogStyle.panel(this);
        panel.addView(com.app.tokiboom.util.AuthDialogStyle.title(this, "Verify your email"));
        panel.addView(com.app.tokiboom.util.AuthDialogStyle.message(this,
                "Enter the 6-digit code sent to " + email));
        EditText codeInput = com.app.tokiboom.util.AuthDialogStyle.input(this, "6-digit email code",
                android.text.InputType.TYPE_CLASS_NUMBER);
        codeInput.setLetterSpacing(0.25f);
        codeInput.setGravity(android.view.Gravity.CENTER);
        codeInput.setTextSize(22);
        panel.addView(codeInput);
        AlertDialog dialog = new AlertDialog.Builder(this).setView(panel).setCancelable(false)
                .setPositiveButton("Verify", (dialogInterface, which) -> {
                    String code = codeInput.getText().toString().trim();
                    if (!code.matches("\\d{6}")) {
                        Toast.makeText(this, "Enter the 6-digit code.", Toast.LENGTH_LONG).show();
                        showVerificationDialog();
                        return;
                    }
                    openProgressDialog();
                    Map<String,String> params = new HashMap<>();
                    params.put("email", email); params.put("code", code);
                    requestHandle = ApiRequestExecutor.post(Config.USER_VERIFY_EMAIL, params, verifyCallback);
                }).setNegativeButton("Cancel", (dialogInterface, which) -> signUpButton.setEnabled(true)).create();
        com.app.tokiboom.util.AuthDialogStyle.apply(dialog, this);
        dialog.show();
    }

    private void handleVerifyResponse(ApiRequestExecutor.Response result) {
        requestHandle = null;
        if (isFinishing() || isDestroyed()) return;
        closeProgressDialog();
        try {
            JSONObject json = new JSONObject(result.body);
            String token = json.optString("access_token", "");
            if (result.isSuccessful() && "success".equals(json.optString("status"))
                    && token.matches("[a-fA-F0-9]{64}")) {
                if (!SecureUserStore.saveToken(this, email, token)) {
                    Toast.makeText(this, getString(R.string.secure_storage_error), Toast.LENGTH_LONG).show();
                    signUpButton.setEnabled(true); return;
                }
                Intent intent = new Intent(this, MainActivity.class);
                intent.putExtra(SplashActivity.EXTRA_SESSION_EMAIL, email);
                intent.putExtra(SplashActivity.EXTRA_SESSION_TOKEN, token);
                startActivity(intent); finish(); return;
            }
            String error = json.optString("error", "verification_failed");
            Toast.makeText(this, "Verification failed. (" + error + ")", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Invalid server response.", Toast.LENGTH_LONG).show();
        }
        signUpButton.setEnabled(true);
    }

    private void startGoogleSignIn() {
        if (requestHandle != null) return;
        signUpButton.setEnabled(false);
        googleSignInButton.setEnabled(false);
        openProgressDialog();
        GoogleSignInHelper.start(this, new GoogleSignInHelper.Callback() {
            @Override public void onToken(String idToken, String nonce) {
                if (isFinishing() || isDestroyed()) return;
                Map<String, String> params = new HashMap<>();
                params.put("id_token", idToken);
                params.put("nonce", nonce);
                params.put("deviceinfo", Build.MANUFACTURER + " " + Build.MODEL);
                requestHandle = ApiRequestExecutor.post(Config.USER_GOOGLE_LOGIN, params, googleSignUpCallback);
            }
            @Override public void onError(String message) {
                if (isFinishing() || isDestroyed()) return;
                closeProgressDialog();
                signUpButton.setEnabled(true);
                googleSignInButton.setEnabled(true);
                Toast.makeText(SignUpActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void handleGoogleSignUpResponse(ApiRequestExecutor.Response result) {
        requestHandle = null;
        if (isFinishing() || isDestroyed()) return;
        closeProgressDialog();
        String token = "";
        String email = "";
        String error = result.networkError ? "network_error" : "google_auth_failed";
        boolean success = false;
        try {
            JSONObject json = new JSONObject(result.body);
            token = json.optString("access_token", "");
            email = json.optString("email", "");
            error = json.optString("error", error);
            success = "success".equals(json.optString("status"));
        } catch (Exception ignored) { error = "invalid_server_response"; }
        if (result.isSuccessful() && success && token.matches("[a-fA-F0-9]{64}")
                && android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
                && SecureUserStore.saveToken(this, email, token)) {
            Intent intent = new Intent(this, MainActivity.class);
            intent.putExtra(SplashActivity.EXTRA_SESSION_EMAIL, email);
            intent.putExtra(SplashActivity.EXTRA_SESSION_TOKEN, token);
            startActivity(intent);
            finish();
            return;
        }
        signUpButton.setEnabled(true);
        googleSignInButton.setEnabled(true);
        ErrorLogger.log(this, "GOOGLE_SIGNUP", "Google sign-in failed; code=" + error);
        Toast.makeText(this, result.networkError ? "Could not connect to the server."
                : ("google_sign_in_disabled".equals(error) ? "Google sign-in is not available yet." : "Google sign-in failed. (" + error + ")"), Toast.LENGTH_LONG).show();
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
