package com.app.tokiboom.activities;
import static com.app.tokiboom.Config.USER_PROFILE;
import static com.app.tokiboom.Config.USER_GAME_REWARD_START_URL;
import static com.app.tokiboom.Config.USER_GAME_REWARD_CANCEL_URL;
import static com.app.tokiboom.game.Constants.cellWidth;
import static com.app.tokiboom.game.Constants.drawX;
import static com.app.tokiboom.game.Constants.drawY;
import static com.app.tokiboom.game.Constants.screenWidth;
import androidx.appcompat.app.AppCompatActivity;
import android.annotation.SuppressLint;
import android.app.Dialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.app.tokiboom.MainActivity;
import com.app.tokiboom.R;
import com.app.tokiboom.game.GameView;
import com.app.tokiboom.game.FantasyGemRenderer;
import com.app.tokiboom.game.Levels;
import com.app.tokiboom.util.AppRequestQueue;
import com.app.tokiboom.util.AdsManager;
import com.app.tokiboom.util.Tools;
import com.app.tokiboom.util.UiAssetLoader;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class GameActivity extends AppCompatActivity {
    @SuppressLint("StaticFieldLeak")
    public static TextView scoreTxt, moveTxt, levelTxt, gameLevelTxt, gameLevelRequireTxt, gameLevelMovesTxt, goalTxt;
    public static ProgressBar goalProgress;
    public static String attemptToken = "";

    private com.app.tokiboom.util.SecureUserStore.Credentials authCredentials;
    private ProgressDialog pDialog;
    private FrameLayout rootLayout;
    private android.view.View goalPanel;
    private boolean gameCreated = false;
    private GameView gameView;
    public static int levelScore, levelMoves;
    private AdsManager adsManager;
    private RequestQueue requestQueue;
    private final Object requestTag = new Object();

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        DisplayMetrics dm = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getMetrics(dm);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
        screenWidth = dm.widthPixels;
        cellWidth = screenWidth / 9; drawX = (float)(screenWidth - cellWidth * 9) / 2; drawY = screenWidth * 0.78f;
        setContentView(R.layout.activity_game);
        applyImmersiveLayout();
        requestQueue = AppRequestQueue.getInstance(getApplicationContext());
        scoreTxt = findViewById(R.id.scoreTxt); moveTxt = findViewById(R.id.moveTxt); levelTxt = findViewById(R.id.levelTxt);
        goalTxt = findViewById(R.id.goalTxt); goalProgress = findViewById(R.id.goalProgress);
        goalPanel = findViewById(R.id.gameHud);
        ImageView hudArtwork = findViewById(R.id.gameHudArtwork);
        UiAssetLoader.setImage(this, hudArtwork, "tokiboom_game_hud_transparent.webp", 384, 256);
        ImageView backButton = findViewById(R.id.btnGameBack);
        UiAssetLoader.setImage(this, backButton, "back_button.png", 48, 48);
        backButton.setOnClickListener(v -> onBackPressed());
        rootLayout = findViewById(R.id.root_layout);
        com.app.tokiboom.util.SecureUserStore.Credentials credentials =
                com.app.tokiboom.util.SecureUserStore.read(this);
        authCredentials = credentials;
        if (!credentials.isValid()) {
            Tools.goToActivity(this, com.app.tokiboom.activities.WelcomeActivity.class);
            finish();
            return;
        }
        adsManager = new AdsManager(this);
        adsManager.showBannerAdmobAds();
        attemptToken = ""; getGameLevel();
    }

    private void applyImmersiveLayout() {
        View decorView = getWindow().getDecorView();
        decorView.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) applyImmersiveLayout();
    }

    @SuppressLint("SetTextI18n")
    private void showDialogGameLevel(String level, int profileLevel) {
        Dialog dialog = new Dialog(this, R.style.CustomDialog);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_game_level);
        dialog.setCancelable(false);
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(android.graphics.Color.TRANSPARENT));
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams();
        lp.copyFrom(dialog.getWindow().getAttributes());
        lp.width = WindowManager.LayoutParams.WRAP_CONTENT; lp.height = WindowManager.LayoutParams.WRAP_CONTENT;
        gameLevelTxt = dialog.findViewById(R.id.gameLevelTxt);
        gameLevelRequireTxt = dialog.findViewById(R.id.gameLevelRequireTxt);
        gameLevelMovesTxt = dialog.findViewById(R.id.gameLevelMovesTxt);
        // Level rules were calculated before this dialog was created; bind the
        // already-computed values now that the dialog TextViews exist.
        gameLevelRequireTxt.setText(String.valueOf(levelScore));
        gameLevelMovesTxt.setText(String.valueOf(levelMoves));
        ImageView panelArtwork = dialog.findViewById(R.id.levelPanelArtwork);
        UiAssetLoader.setImage(this, panelArtwork, "tokiboom_level_panel_transparent.webp", 312, 374);
        gameLevelTxt.setText(level);
        View startButton = dialog.findViewById(R.id.bt_ok);
        startButton.setOnClickListener(v -> {
            startButton.setEnabled(false);
            openProgressBar();
            requestRewardAttempt(profileLevel, dialog, startButton);
        });
        dialog.findViewById(R.id.bt_close).setOnClickListener(v -> {
            cancelRewardAttempt();
            dialog.dismiss();
            returnToMainMenu();
        });
        dialog.show(); dialog.getWindow().setAttributes(lp);
    }

    private void getGameLevel() {
        StringRequest req = new StringRequest(Request.Method.POST, USER_PROFILE, response -> {
            if (isFinishing() || isDestroyed()) return;
            try {
                JSONObject json = new JSONObject(response);
                if (!"success".equals(json.optString("status"))) {
                    closeProgressBar();
                    Toast.makeText(this, "Could not load profile or level information.", Toast.LENGTH_LONG).show();
                    return;
                }
                int level = json.getJSONObject("user").optInt("level", 0);
                if (level < 1 || level > 200) {
                    closeProgressBar();
                    Toast.makeText(this, "All supported levels have been completed.", Toast.LENGTH_LONG).show();
                    return;
                }
                Levels.setGameLevelDetails(getApplicationContext(), level);
                levelTxt.setText(String.valueOf(level));
                scoreTxt.setText("0");
                moveTxt.setText(String.valueOf(levelMoves));
                goalTxt.setText("0 / " + levelScore);
                goalProgress.setMax(Math.max(1, levelScore));
                goalProgress.setProgress(0);
                closeProgressBar();
                showDialogGameLevel(String.valueOf(level), level);
            } catch (Exception e) {
                closeProgressBar();
                Toast.makeText(this, "The profile response could not be read.", Toast.LENGTH_LONG).show();
            }
        }, error -> {
            closeProgressBar();
            if (!isFinishing() && !isDestroyed()) {
                if (error.networkResponse != null && error.networkResponse.statusCode == 401) {
                    handleExpiredSession();
                } else {
                    Toast.makeText(this, "Could not load profile: " + apiError(error), Toast.LENGTH_LONG).show();
                }
            }
        }) {
            @Override protected Map<String,String> getParams() { Map<String,String> p=new HashMap<>(); authCredentials.addAuthParams(p); return p; }
        };
        req.setShouldCache(false); req.setTag(requestTag); requestQueue.add(req);
    }

    private void requestRewardAttempt(final int profileLevel, final Dialog levelDialog, final View startButton) {
        StringRequest req = new StringRequest(Request.Method.POST, USER_GAME_REWARD_START_URL, response -> {
            try {
                JSONObject json = new JSONObject(response);
                String token = json.optString("attempt_token", "");
                int level = json.optInt("level", 0), reward = json.optInt("points", -1);
                long gameSeed = json.optLong("game_seed", -1L);
                if (isFinishing() || isDestroyed()) {
                    closeProgressBar();
                    cancelRewardAttempt(token);
                    return;
                }
                if (!token.matches("[a-fA-F0-9]{64}") || level != profileLevel
                        || reward < 1 || reward > 50 || gameSeed < 0L || gameSeed > 281474976710655L) {
                    startButton.setEnabled(true);
                    closeProgressBar();
                    Toast.makeText(this, "The level or reward information returned by the server is invalid.", Toast.LENGTH_LONG).show();
                    return;
                }
                attemptToken = token;
                levelTxt.setText(String.valueOf(level));
                GameView.userPoints = reward;
                attachGameView(gameSeed);
                levelDialog.dismiss();
                closeProgressBar();
            } catch (Exception e) {
                startButton.setEnabled(true);
                closeProgressBar();
                if (!isFinishing() && !isDestroyed()) {
                    Toast.makeText(this, "The reward response could not be read.", Toast.LENGTH_LONG).show();
                }
            }
        }, error -> {
            closeProgressBar();
            if (isFinishing() || isDestroyed()) return;
            startButton.setEnabled(true);

            int code = error.networkResponse == null ? 0 : error.networkResponse.statusCode;
            if (code == 401) { handleExpiredSession(); return; }
            if (code == 402) {
                Toast.makeText(this, "You have used all your daily lives. Watch an ad from the main menu to get extra lives.", Toast.LENGTH_LONG).show();
                levelDialog.dismiss();
                finish();
                return;
            }
            String message = apiError(error);
            if (code == 409 && message.toLowerCase(java.util.Locale.ROOT).contains("already claimed")) {
                message = "The reward for this level has already been claimed. Refresh your profile and try again.";
            } else if (code == 409 && message.toLowerCase(java.util.Locale.ROOT).contains("level does not match")) {
                message = "Your level has changed. Return to the main menu and start again.";
            } else if (code == 503) {
                message = "The reward service is unavailable. Check the server and database logs.";
            }
            Toast.makeText(this, "Could not start the game: " + message, Toast.LENGTH_LONG).show();
        }) {
            @Override protected Map<String,String> getParams() { Map<String,String> p=new HashMap<>(); authCredentials.addAuthParams(p); return p; }
        };
        req.setShouldCache(false); req.setTag(requestTag); requestQueue.add(req);
    }


    private void handleExpiredSession() {
        com.app.tokiboom.util.SessionManager.expire(this);
    }

    private void attachGameView(long gameSeed) {
        if (gameCreated) return;
        GameView view = new GameView(this, gameSeed, levelScore, levelMoves);
        gameView = view;
        rootLayout.addView(view, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (goalPanel != null) goalPanel.bringToFront();
        android.view.View gameTopBar = findViewById(R.id.gameTopBar);
        android.view.View gameHud = findViewById(R.id.gameHud);
        if (gameTopBar != null) gameTopBar.bringToFront();
        if (gameHud != null) gameHud.bringToFront();
        gameCreated = true;
    }

    private String apiError(VolleyError error) {
        if (error.networkResponse != null && error.networkResponse.data != null) {
            String body=new String(error.networkResponse.data, StandardCharsets.UTF_8);
            try { return new JSONObject(body).optString("error",body); } catch (Exception ignored) { return body; }
        }
        return error.getMessage()==null ? "Connection error" : error.getMessage();
    }

    private void cancelRewardAttempt() {
        cancelRewardAttempt(attemptToken);
    }

    private void cancelRewardAttempt(String token) {
        if (token == null || token.isEmpty() || authCredentials == null || !authCredentials.isValid()) return;
        final String tokenToCancel = token;
        StringRequest req = new StringRequest(Request.Method.POST, USER_GAME_REWARD_CANCEL_URL,
                response -> { }, error -> { }) {
            @Override protected Map<String,String> getParams() {
                Map<String,String> p = new HashMap<>();
                authCredentials.addAuthParams(p);
                p.put("attempt_token", tokenToCancel);
                return p;
            }
        };
        req.setShouldCache(false);
        // Keep this best-effort cancellation request alive when the Activity finishes.
        requestQueue.add(req);
    }

    private void returnToMainMenu() {
        // MainActivity is already underneath this screen in the task stack.
        // Finishing reveals it without creating a duplicate menu Activity.
        finish();
    }

    @Override public void onBackPressed() {
        cancelRewardAttempt();
        returnToMainMenu();
    }

    @Override
    protected void onPause() {
        if (gameView != null) gameView.pauseRendering();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (gameView != null) gameView.resumeRendering();
    }

    @Override protected void onDestroy() {
        closeProgressBar();
        if (requestQueue != null) requestQueue.cancelAll(requestTag);
        if (gameView != null) gameView.pauseRendering();
        gameView = null;
        if (adsManager != null) { adsManager.destroy(); adsManager = null; }
        scoreTxt = null;
        moveTxt = null;
        levelTxt = null;
        gameLevelTxt = null;
        gameLevelRequireTxt = null;
        gameLevelMovesTxt = null;
        goalTxt = null;
        goalProgress = null;
        super.onDestroy();
    }

    private void openProgressBar() { pDialog=new ProgressDialog(this); pDialog.setMessage(getString(R.string.loading)); pDialog.setCancelable(false); pDialog.setCanceledOnTouchOutside(false); pDialog.show(); }
    private void closeProgressBar() { if (pDialog!=null && pDialog.isShowing()) pDialog.dismiss(); }
}
