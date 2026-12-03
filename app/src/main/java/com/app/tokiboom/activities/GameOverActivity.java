package com.app.tokiboom.activities;

import static com.app.tokiboom.Config.USER_GAME_REWARD_BONUS_STATUS_URL;
import static com.app.tokiboom.Config.USER_GAME_REWARD_CLAIM_URL;
import static com.app.tokiboom.Config.USER_GAME_REWARD_CANCEL_URL;

import androidx.appcompat.app.AppCompatActivity;

import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import android.widget.ImageView;
import android.widget.TextView;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.app.tokiboom.MainActivity;
import com.app.tokiboom.R;
import com.app.tokiboom.game.FantasyGemRenderer;
import com.app.tokiboom.util.AdsManager;
import com.app.tokiboom.util.SecureUserStore;
import com.app.tokiboom.util.Tools;
import com.app.tokiboom.util.UiAssetLoader;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class GameOverActivity extends AppCompatActivity {
    private TextView txtGameResult;
    private TextView boardTitle;
    private Button btnNextLevel;
    private Button btnDoublePoints;
    private Button btnMenuMain;

    private String status;
    private String token;
    private String movesJson = "[]";
    private SecureUserStore.Credentials authCredentials;

    private AdsManager adsManager;
    private RequestQueue requestQueue;
    private final Object requestTag = new Object();
    private ProgressDialog claimProgress;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Runnable bonusPollRunnable;

    private boolean claimDone;
    private boolean claimBusy;
    private boolean cancelDone;
    private boolean cancelBusy;
    private boolean expired;
    private boolean authFailed;
    private boolean rewardedInProgress;
    private boolean rewardEarned;
    private boolean bonusCredited;
    private boolean bonusCheckBusy;

    private int completedLevel;
    private int basePoints;
    private int bonusPollAttempts;

    private static final int MAX_BONUS_POLLS = 15;
    private static final long BONUS_POLL_DELAY_MS = 2000L;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN
        );
        setContentView(R.layout.activity_game_over);
        UiAssetLoader.setFullScreenBackground(this, findViewById(R.id.world_background));
        requestQueue = Volley.newRequestQueue(getApplicationContext());

        txtGameResult = findViewById(R.id.txt_game_result);
        boardTitle = findViewById(R.id.boardTxt);
        Bundle extras = getIntent().getExtras();
        status = extras == null ? "lose" : extras.getString("gameStatus", "lose");

        if ("won".equals(status)) {
            btnNextLevel = findViewById(R.id.btn_art_next_level);
            btnDoublePoints = findViewById(R.id.btn_art_double_points);
            btnMenuMain = findViewById(R.id.btn_art_main);
        } else {
            btnNextLevel = findViewById(R.id.btn_next_level);
            btnDoublePoints = findViewById(R.id.btn_double_points);
            btnMenuMain = findViewById(R.id.btn_main);
        }

        android.graphics.Typeface actionTypeface =
                android.graphics.Typeface.create("sans-serif-black", android.graphics.Typeface.NORMAL);
        btnNextLevel.setTypeface(actionTypeface);
        btnDoublePoints.setTypeface(actionTypeface);
        btnMenuMain.setTypeface(actionTypeface);
        int gameScore = extras == null ? 0 : extras.getInt("gameScore", 0);
        int targetScore = extras == null ? 0 : extras.getInt("targetScore", 0);
        int earnedStars = "won".equals(status) ? calculateEarnedStars(gameScore, targetScore) : 0;
        ImageView starsFrame = findViewById(R.id.resultStarsBackground);
        UiAssetLoader.setImage(this, starsFrame, "level_stars_frame.png", 276, 82);
        bindResultStar(R.id.resultStar1, earnedStars >= 1);
        bindResultStar(R.id.resultStar2, earnedStars >= 2);
        bindResultStar(R.id.resultStar3, earnedStars >= 3);
        bindResultStar(R.id.artResultStar1, earnedStars >= 1);
        bindResultStar(R.id.artResultStar2, earnedStars >= 2);
        bindResultStar(R.id.artResultStar3, earnedStars >= 3);
        ImageView resultGem = findViewById(R.id.resultGem);
        if (resultGem != null) {
            int crystalColor = "won".equals(status) ? 3 : 1;
            int crystalSize = Math.round(112f * getResources().getDisplayMetrics().density);
            resultGem.setImageBitmap(FantasyGemRenderer.createGem(crystalSize, crystalColor));
        }
        token = extras == null ? "" : extras.getString("attemptToken", "");
        movesJson = extras == null ? "[]" : extras.getString("movesJson", "[]");

        SecureUserStore.Credentials credentials = SecureUserStore.read(this);
        authCredentials = credentials;
        authFailed = !credentials.isValid();

        adsManager = new AdsManager(this);
        adsManager.showBannerAdmobAds();
        adsManager.setInterAds();
        adsManager.setRewardedAd();

        btnNextLevel.setOnClickListener(view -> onPrimaryButtonClicked());
        btnDoublePoints.setOnClickListener(view -> onDoublePointsClicked());
        btnMenuMain.setText(R.string.game_menu_button);
        btnMenuMain.setOnClickListener(view -> returnToMenu());

        FrameLayout resultArtworkPanel = findViewById(R.id.resultArtworkPanel);
        ScrollView legacyResultContent = findViewById(R.id.legacyResultContent);
        ImageView resultPanelArtwork = findViewById(R.id.resultPanelArtwork);
        UiAssetLoader.setImage(this, resultPanelArtwork, "tokiboom_level_completed_panel.webp", 320, 407);
        TextView artResultMessage = findViewById(R.id.artResultMessage);

        if ("won".equals(status)) {
            resultArtworkPanel.setVisibility(View.VISIBLE);
            legacyResultContent.setVisibility(View.GONE);
            txtGameResult = artResultMessage;
            boardTitle.setText(R.string.game_complete_title);
            btnDoublePoints.setVisibility(View.VISIBLE);
            btnDoublePoints.setText(R.string.game_double_points_button);
            btnDoublePoints.setEnabled(false);

            if (authFailed) {
                showLoginRequired();
            } else {
                btnNextLevel.setText(R.string.game_claiming_reward);
                btnNextLevel.setEnabled(false);
                txtGameResult.setText(R.string.game_claiming_reward);
                claimReward();
            }
        } else {
            resultArtworkPanel.setVisibility(View.GONE);
            legacyResultContent.setVisibility(View.VISIBLE);
            boardTitle.setText(R.string.game_over_title);
            txtGameResult.setText(R.string.you_lose);
            btnNextLevel.setText(R.string.game_retry_button);
            btnDoublePoints.setVisibility(View.GONE);
            btnNextLevel.setEnabled(false);
            cancelAttempt();
        }
    }

    private int calculateEarnedStars(int score, int target) {
        if (score <= 0 || target <= 0) return 0;
        double ratio = score / (double) target;
        if (ratio >= 1.50d) return 3;
        if (ratio >= 1.25d) return 2;
        return 1;
    }

    private void bindResultStar(int viewId, boolean earned) {
        ImageView star = findViewById(viewId);
        UiAssetLoader.setImage(this, star, earned ? "star_gold.png" : "star_silver.png", 48, 48);
    }

    private void showLoginRequired() {
        authFailed = true;
        txtGameResult.setText(R.string.session_expired);
        btnNextLevel.setText(R.string.game_login_button);
        btnNextLevel.setEnabled(true);
        btnDoublePoints.setVisibility(View.GONE);
        btnMenuMain.setEnabled(true);
    }

    private void onPrimaryButtonClicked() {
        if ("lose".equals(status)) {
            if (cancelDone) {
                startNextGame();
            } else if (!cancelBusy) {
                cancelAttempt();
            }
            return;
        }

        if (authFailed) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        } else if (claimDone || expired) {
            startNextGame();
        } else if (!claimBusy) {
            claimReward();
        }
    }

    private void onDoublePointsClicked() {
        if (authFailed || rewardedInProgress || bonusCredited) {
            return;
        }

        if (!claimDone) {
            if (!claimBusy && !expired) {
                txtGameResult.setText("Checking the level reward before opening the bonus ad.");
                claimReward();
            }
            return;
        }

        // Once the client SDK reports the reward, only the signed AdMob SSV
        // callback can credit the bonus. A tap here only checks its server status.
        if (rewardEarned) {
            bonusPollAttempts = 0;
            requestBonusStatus();
            return;
        }

        if (!token.matches("[a-fA-F0-9]{64}")) {
            txtGameResult.setText("The game attempt token is invalid. The bonus cannot be claimed.");
            return;
        }

        rewardedInProgress = true;
        btnDoublePoints.setEnabled(false);
        btnDoublePoints.setText("LOADING AD...");
        txtGameResult.setText("Looking for a rewarded ad. Please wait.");
        adsManager.showRewardsAs(
                token,
                () -> {
                    if (isFinishing() || isDestroyed()) return;
                    rewardedInProgress = false;
                    rewardEarned = true;
                    bonusPollAttempts = 0;
                    btnDoublePoints.setText(R.string.game_rewarded_pending);
                    btnDoublePoints.setEnabled(false);
                    txtGameResult.setText(R.string.game_reward_ad_pending);
                    requestBonusStatus();
                },
                () -> {
                    if (isFinishing() || isDestroyed()) return;
                    rewardedInProgress = false;
                    btnDoublePoints.setEnabled(true);
                    btnDoublePoints.setText(R.string.game_reward_ad_retry);
                    txtGameResult.setText("The ad could not be loaded. Try again to reload and open the ad.");
                }
        );
    }

    private void startNextGame() {
        Runnable continueToGame = () -> {
            if (isFinishing() || isDestroyed()) return;
            Tools.goToActivity(this, GameActivity.class);
            finish();
        };

        // Every successful Next Level tap may show an interstitial.
        // AdsManager continues immediately if the ad is not ready or cannot show.
        if ("won".equals(status) && claimDone) {
            adsManager.showInterstitial(continueToGame);
        } else {
            continueToGame.run();
        }
    }

    /**
     * Claim the normal level reward immediately after a win.
     * This request never depends on the optional rewarded video.
     */
    private void claimReward() {
        if (claimBusy || claimDone) return;

        if (!token.matches("[a-fA-F0-9]{64}")) {
            expired = true;
            txtGameResult.setText("The game attempt token is missing. Restart this level.");
            btnNextLevel.setText(R.string.game_restart_level);
            btnNextLevel.setEnabled(true);
            btnDoublePoints.setEnabled(false);
            return;
        }

        claimBusy = true;
        btnNextLevel.setEnabled(false);
        btnDoublePoints.setEnabled(false);
        btnMenuMain.setEnabled(false);

        claimProgress = ProgressDialog.show(this, "", getString(R.string.loading), true);
        claimProgress.setCancelable(false);

        StringRequest request = new StringRequest(
                Request.Method.POST,
                USER_GAME_REWARD_CLAIM_URL,
                response -> {
                    claimBusy = false;
                    dismissClaimProgress();
                    if (isFinishing() || isDestroyed()) return;

                    try {
                        JSONObject json = new JSONObject(response);
                        if (!"success".equals(json.optString("status"))) {
                            throw new Exception("Claim not successful");
                        }

                        claimDone = true;
                        basePoints = json.optInt("points", 0);
                        int nextLevel = json.optInt("level", 0);
                        completedLevel = Math.max(1, nextLevel - 1);
                        long balance = json.optLong("balance", 0L);

                        txtGameResult.setText(
                                "LEVEL " + completedLevel + " COMPLETED\n"
                                        + "Base reward: " + basePoints + " points\n"
                                        + "Watch an ad to earn the same amount as a bonus."
                        );
                        btnNextLevel.setText(R.string.game_next_level_button);
                        btnNextLevel.setEnabled(true);
                        btnDoublePoints.setText(R.string.game_double_points_button);
                        btnDoublePoints.setEnabled(true);
                        btnMenuMain.setEnabled(true);
                    } catch (Exception exception) {
                        showClaimRetry("The reward response could not be read. You can safely retry the request.");
                    }
                },
                error -> {
                    claimBusy = false;
                    dismissClaimProgress();
                    if (isFinishing() || isDestroyed()) return;
                    handleClaimError(error);
                }
        ) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                authCredentials.addAuthParams(params);
                params.put("attempt_token", token);
                params.put("moves_json", movesJson);
                return params;
            }
        };

        request.setShouldCache(false);
        request.setTag(requestTag);
        requestQueue.add(request);
    }

    private void handleClaimError(VolleyError error) {
        int code = error.networkResponse == null ? 0 : error.networkResponse.statusCode;
        String message = errorText(error);
        String normalized = message.toLowerCase(java.util.Locale.ROOT);

        if (code == 410) {
            expired = true;
            txtGameResult.setText("The game attempt expired. You can restart this level.");
            btnNextLevel.setText(R.string.game_restart_level);
            btnNextLevel.setEnabled(true);
        } else if (code == 409 && normalized.contains("duration too short")) {
            // Keep the result panel clean; the retry actions remain available without a warning message.
            txtGameResult.setText("");
            btnNextLevel.setText(R.string.game_retry_reward);
            btnNextLevel.setEnabled(true);
            btnDoublePoints.setEnabled(true);
        } else if (code == 401) {
            com.app.tokiboom.util.SessionManager.expire(this);
        } else if (code == 503) {
            showClaimRetry("The reward service is unavailable. You can retry the normal reward claim.");
        } else {
            showClaimRetry("The reward could not be verified: " + message);
        }

        btnMenuMain.setEnabled(true);
    }

    private void showClaimRetry(String message) {
        txtGameResult.setText(message);
        btnNextLevel.setText(R.string.game_retry_reward);
        btnNextLevel.setEnabled(true);
        btnDoublePoints.setEnabled(false);
        btnMenuMain.setEnabled(true);
    }

    private void requestBonusStatus() {
        if (!rewardEarned || bonusCredited || bonusCheckBusy || isFinishing() || isDestroyed()) {
            return;
        }

        if (bonusPollRunnable != null) {
            mainHandler.removeCallbacks(bonusPollRunnable);
            bonusPollRunnable = null;
        }

        bonusCheckBusy = true;
        StringRequest request = new StringRequest(
                Request.Method.POST,
                USER_GAME_REWARD_BONUS_STATUS_URL,
                response -> {
                    bonusCheckBusy = false;
                    if (isFinishing() || isDestroyed()) return;

                    try {
                        JSONObject json = new JSONObject(response);
                        if ("success".equals(json.optString("status"))) {
                            bonusCredited = true;
                            int bonusPoints = json.optInt("bonus_points", basePoints);
                            long balance = json.optLong("balance", 0L);
                            btnDoublePoints.setText(R.string.game_bonus_received);
                            btnDoublePoints.setEnabled(false);
                            txtGameResult.setText(
                                    "Base reward: " + basePoints + " + bonus: " + bonusPoints
                                            + " = " + (basePoints + bonusPoints) + " points\n"
                                            + "Total balance: " + balance
                            );
                            return;
                        }

                        if ("pending".equals(json.optString("status"))) {
                            scheduleOrFinishBonusPoll();
                        } else {
                            finishBonusPolling();
                        }
                    } catch (Exception exception) {
                        scheduleOrFinishBonusPoll();
                    }
                },
                error -> {
                    bonusCheckBusy = false;
                    if (!isFinishing() && !isDestroyed()) {
                        if (error.networkResponse != null && error.networkResponse.statusCode == 401) {
                            com.app.tokiboom.util.SessionManager.expire(this);
                        } else {
                            scheduleOrFinishBonusPoll();
                        }
                    }
                }
        ) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                authCredentials.addAuthParams(params);
                params.put("attempt_token", token);
                return params;
            }
        };

        request.setShouldCache(false);
        request.setTag(requestTag);
        requestQueue.add(request);
    }

    private void scheduleOrFinishBonusPoll() {
        if (bonusPollAttempts >= MAX_BONUS_POLLS) {
            finishBonusPolling();
            return;
        }

        bonusPollAttempts++;
        if (bonusPollRunnable != null) {
            mainHandler.removeCallbacks(bonusPollRunnable);
        }
        bonusPollRunnable = this::requestBonusStatus;
        mainHandler.postDelayed(bonusPollRunnable, BONUS_POLL_DELAY_MS);
    }

    private void finishBonusPolling() {
        btnDoublePoints.setText(R.string.game_bonus_check);
        btnDoublePoints.setEnabled(true);
        txtGameResult.setText(R.string.game_bonus_waiting);
    }

    private void returnToMenu() {
        if (claimBusy) return;

        if ("lose".equals(status) && !cancelDone && !cancelBusy) {
            cancelAttempt();
        }
        // MainActivity remains below GameOverActivity after GameActivity finishes.
        finish();
    }

    private void cancelAttempt() {
        if (cancelBusy || cancelDone) return;

        if (!token.matches("[a-fA-F0-9]{64}")) {
            cancelDone = true;
            btnNextLevel.setEnabled(true);
            return;
        }

        cancelBusy = true;
        btnNextLevel.setEnabled(false);
        StringRequest request = new StringRequest(
                Request.Method.POST,
                USER_GAME_REWARD_CANCEL_URL,
                response -> {
                    cancelBusy = false;
                    cancelDone = true;
                    if (!isFinishing() && !isDestroyed()) {
                        btnNextLevel.setEnabled(true);
                    }
                },
                error -> {
                    cancelBusy = false;
                    if (!isFinishing() && !isDestroyed()) {
                        if (error.networkResponse != null && error.networkResponse.statusCode == 401) {
                            com.app.tokiboom.util.SessionManager.expire(this);
                            return;
                        }
                        btnNextLevel.setEnabled(true);
                        txtGameResult.setText(
                                "The game attempt could not be cancelled. You can retry; the next start will safely refresh the attempt."
                        );
                    }
                }
        ) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                authCredentials.addAuthParams(params);
                params.put("attempt_token", token);
                return params;
            }
        };

        request.setShouldCache(false);
        // Cancellation must survive onDestroy queue cleanup.
        requestQueue.add(request);
    }

    private void dismissClaimProgress() {
        if (claimProgress != null && claimProgress.isShowing()) {
            claimProgress.dismiss();
        }
        claimProgress = null;
    }

    private String errorText(VolleyError error) {
        if (error.networkResponse != null && error.networkResponse.data != null) {
            String body = new String(error.networkResponse.data, StandardCharsets.UTF_8);
            try {
                return new JSONObject(body).optString("error", body);
            } catch (Exception ignored) {
                return body;
            }
        }
        return error.getMessage() == null ? "Connection error" : error.getMessage();
    }

    @Override
    public void onBackPressed() {
        if (claimBusy) return;
        returnToMenu();
    }

    @Override
    protected void onDestroy() {
        if (bonusPollRunnable != null) {
            mainHandler.removeCallbacks(bonusPollRunnable);
            bonusPollRunnable = null;
        }
        dismissClaimProgress();
        if (requestQueue != null) requestQueue.cancelAll(requestTag);
        if (adsManager != null) { adsManager.destroy(); adsManager = null; }
        super.onDestroy();
    }
}
