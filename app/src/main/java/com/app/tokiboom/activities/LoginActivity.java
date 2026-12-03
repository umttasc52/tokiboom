package com.app.tokiboom.activities;

import static com.app.tokiboom.Config.USER_LOGIN;

import androidx.appcompat.app.AppCompatActivity;

import android.app.ProgressDialog;
import android.app.AlertDialog;
import android.content.Intent;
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

public class LoginActivity extends AppCompatActivity {
    private EditText emailEdtTxt;
    private EditText passwordEdtTxt;
    private ProgressDialog progressDialog;
    private String email;
    private String password;
    private Button loginButton;
    private Button googleSignInButton;
    private ApiRequestExecutor.RequestHandle requestHandle;
    private final ApiRequestExecutor.Callback loginCallback = this::handleLoginResponse;
    private final ApiRequestExecutor.Callback forgotCallback = this::handleForgotResponse;
    private final ApiRequestExecutor.Callback resetCallback = this::handleResetResponse;
    private final ApiRequestExecutor.Callback googleLoginCallback = this::handleGoogleLoginResponse;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(R.layout.activity_login);
        UiAssetLoader.setFullScreenBackground(this, findViewById(R.id.world_background));
        UiAssetLoader.setLogo(this, findViewById(R.id.app_logo));

        emailEdtTxt = findViewById(R.id.name_edittext);
        passwordEdtTxt = findViewById(R.id.password_edittext);
        TextView signUp = findViewById(R.id.sign_up);
        loginButton = findViewById(R.id.loginBtn);
        findViewById(R.id.forgot_password).setOnClickListener(view -> showForgotPasswordDialog());
        googleSignInButton = findViewById(R.id.googleSignInBtn);
        if (Config.GOOGLE_SIGN_IN_ENABLED && !Config.GOOGLE_SERVER_CLIENT_ID.isEmpty()) googleSignInButton.setOnClickListener(view -> startGoogleSignIn());
        else googleSignInButton.setVisibility(android.view.View.GONE);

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

        if ("email_not_verified".equals(errorCode)) {
            Toast.makeText(this, "Please verify your email before signing in.", Toast.LENGTH_LONG).show();
            loginButton.setEnabled(true);
            return;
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


    private void showForgotPasswordDialog() {
        android.widget.LinearLayout panel = com.app.tokiboom.util.AuthDialogStyle.panel(this);
        panel.addView(com.app.tokiboom.util.AuthDialogStyle.title(this, "Reset password"));
        panel.addView(com.app.tokiboom.util.AuthDialogStyle.message(this,
                "We will send a one-time reset code to your email."));
        EditText emailInput = com.app.tokiboom.util.AuthDialogStyle.input(this, "Email address",
                android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        if (emailEdtTxt != null) emailInput.setText(emailEdtTxt.getText().toString().trim());
        panel.addView(emailInput);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(panel).setPositiveButton("Send code", (d,w) -> {
                    String address=emailInput.getText().toString().trim();
                    if(!android.util.Patterns.EMAIL_ADDRESS.matcher(address).matches()){
                        Toast.makeText(this,"Enter a valid email address.",Toast.LENGTH_LONG).show();return;
                    }
                    openProgressDialog();
                    Map<String,String> params=new HashMap<>();params.put("email",address);
                    requestHandle=ApiRequestExecutor.post(Config.USER_FORGOT_PASSWORD,params,forgotCallback);
                }).setNegativeButton("Cancel",null).create();
        com.app.tokiboom.util.AuthDialogStyle.apply(dialog, this);
        dialog.show();
    }

    private void handleForgotResponse(ApiRequestExecutor.Response result) {
        requestHandle=null; closeProgressDialog();
        if(isFinishing()||isDestroyed())return;
        if(!result.isSuccessful()){
            Toast.makeText(this,"Could not request password reset. Try again later.",Toast.LENGTH_LONG).show();return;
        }
        showResetTokenDialog();
    }

    private void showResetTokenDialog() {
        android.widget.LinearLayout layout = com.app.tokiboom.util.AuthDialogStyle.panel(this);
        layout.addView(com.app.tokiboom.util.AuthDialogStyle.title(this, "Choose a new password"));
        layout.addView(com.app.tokiboom.util.AuthDialogStyle.message(this,
                "Enter the reset code from your email and choose a new password."));
        EditText tokenInput = com.app.tokiboom.util.AuthDialogStyle.input(this, "Reset code from email",
                android.text.InputType.TYPE_CLASS_TEXT);
        EditText newPassword = com.app.tokiboom.util.AuthDialogStyle.input(this, "New password (10+ characters)",
                android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        layout.addView(tokenInput); layout.addView(newPassword);
        AlertDialog dialog = new AlertDialog.Builder(this).setView(layout)
                .setPositiveButton("Update password",(d,w)->{
                    String token=tokenInput.getText().toString().trim();String pass=newPassword.getText().toString();
                    if(!token.matches("[a-fA-F0-9]{64}")||pass.length()<10){Toast.makeText(this,"Check the reset code and password.",Toast.LENGTH_LONG).show();return;}
                    openProgressDialog();Map<String,String> params=new HashMap<>();params.put("token",token);params.put("password",pass);
                    requestHandle=ApiRequestExecutor.post(Config.USER_RESET_PASSWORD,params,resetCallback);
                }).setNegativeButton("Cancel",null).create();
        com.app.tokiboom.util.AuthDialogStyle.apply(dialog, this);
        dialog.show();
    }

    private void handleResetResponse(ApiRequestExecutor.Response result) {
        requestHandle=null;closeProgressDialog();if(isFinishing()||isDestroyed())return;
        try{JSONObject json=new JSONObject(result.body);
            if(result.isSuccessful()&&"success".equals(json.optString("status"))){
                Toast.makeText(this,"Password updated. You can sign in now.",Toast.LENGTH_LONG).show();return;
            }
            Toast.makeText(this,"Password reset failed. ("+json.optString("error","unknown")+")",Toast.LENGTH_LONG).show();
        }catch(Exception e){Toast.makeText(this,"Invalid server response.",Toast.LENGTH_LONG).show();}
    }

    private void startGoogleSignIn() {
        if (requestHandle != null) return;
        loginButton.setEnabled(false);
        googleSignInButton.setEnabled(false);
        openProgressDialog();
        GoogleSignInHelper.start(this, new GoogleSignInHelper.Callback() {
            @Override public void onToken(String idToken, String nonce) {
                if (isFinishing() || isDestroyed()) return;
                Map<String, String> params = new HashMap<>();
                params.put("id_token", idToken);
                params.put("nonce", nonce);
                params.put("deviceinfo", android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL);
                requestHandle = ApiRequestExecutor.post(Config.USER_GOOGLE_LOGIN, params, googleLoginCallback);
            }
            @Override public void onError(String message) {
                if (isFinishing() || isDestroyed()) return;
                closeProgressDialog();
                loginButton.setEnabled(true);
                googleSignInButton.setEnabled(true);
                Toast.makeText(LoginActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void handleGoogleLoginResponse(ApiRequestExecutor.Response result) {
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
        loginButton.setEnabled(true);
        googleSignInButton.setEnabled(true);
        ErrorLogger.report("GOOGLE_LOGIN", "Google sign-in failed; code=" + error, Config.USER_GOOGLE_LOGIN, result.statusCode, null);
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
