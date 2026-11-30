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
import android.widget.TextView;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.app.tokiboom.MainActivity;
import com.app.tokiboom.R;
import com.app.tokiboom.util.AdsManager;
import com.app.tokiboom.util.SecureUserStore;
import com.app.tokiboom.util.Tools;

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
    private String email;
    private String password;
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
        requestQueue = Volley.newRequestQueue(getApplicationContext());

        txtGameResult = findViewById(R.id.txt_game_result);
        boardTitle = findViewById(R.id.boardTxt);
        btnNextLevel = findViewById(R.id.btn_next_level);
        btnDoublePoints = findViewById(R.id.btn_double_points);
        btnMenuMain = findViewById(R.id.btn_main);

        Bundle extras = getIntent().getExtras();
        status = extras == null ? "lose" : extras.getString("gameStatus", "lose");
        token = extras == null ? "" : extras.getString("attemptToken", "");
        movesJson = extras == null ? "[]" : extras.getString("movesJson", "[]");

        SecureUserStore.Credentials credentials = SecureUserStore.read(this);
        authCredentials = credentials;
        email = credentials.email;
        password = credentials.password;
        authFailed = !credentials.isValid();

        adsManager = new AdsManager(this);
        adsManager.showBannerAdmobAds();
        adsManager.setInterAds();
        adsManager.setRewardedAd();

        btnNextLevel.setOnClickListener(view -> onPrimaryButtonClicked());
        btnDoublePoints.setOnClickListener(view -> onDoublePointsClicked());
        btnMenuMain.setText(R.string.game_menu_button);
        btnMenuMain.setOnClickListener(view -> returnToMenu());

        if ("won".equals(status)) {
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
            boardTitle.setText(R.string.game_over_title);
            txtGameResult.setText(R.string.you_lose);
            btnNextLevel.setText(R.string.game_retry_button);
            btnDoublePoints.setVisibility(View.GONE);
            btnNextLevel.setEnabled(false);
            cancelAttempt();
        }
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
        if (!claimDone || authFailed || rewardedInProgress || bonusCredited) {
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
            txtGameResult.setText("Oyun denemesi anahtarı geçersiz. Bonus alınamadı.");
            return;
        }

        rewardedInProgress = true;
        btnDoublePoints.setEnabled(false);
        btnDoublePoints.setText("REKLAM YÜKLENİYOR...");
        txtGameResult.setText("Ödüllü reklam aranıyor. Lütfen bekle.");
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
                    txtGameResult.setText("Reklam şu anda yüklenemedi. Tekrar dene; düğme yeniden reklam yükleyip açmayı deneyecek.");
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
            txtGameResult.setText("Oyun denemesi anahtarı bulunamadı. Aynı seviyeyi yeniden başlat.");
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
                                "LEVEL " + completedLevel + " TAMAMLANDI\n"
                                        + "Normal ödül: " + basePoints + " puan\n"
                                        + "İstersen reklamla aynı miktarda bonus al."
                        );
                        btnNextLevel.setText(R.string.game_next_level_button);
                        btnNextLevel.setEnabled(true);
                        btnDoublePoints.setText(R.string.game_double_points_button);
                        btnDoublePoints.setEnabled(true);
                        btnMenuMain.setEnabled(true);
                    } catch (Exception exception) {
                        showClaimRetry("Ödül yanıtı okunamadı. Aynı istek güvenle tekrar denenebilir.");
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
            txtGameResult.setText("Deneme süresi doldu. Aynı seviyeyi yeniden başlatabilirsin.");
            btnNextLevel.setText(R.string.game_restart_level);
            btnNextLevel.setEnabled(true);
        } else if (code == 409 && normalized.contains("duration too short")) {
            txtGameResult.setText("Ödül isteği için en az 60 saniye geçmeli. Biraz bekleyip tekrar dene.");
            btnNextLevel.setText(R.string.game_retry_reward);
            btnNextLevel.setEnabled(true);
        } else if (code == 401) {
            com.app.tokiboom.util.SessionManager.expire(this);
        } else if (code == 503) {
            showClaimRetry("Ödül servisi şu anda kullanılamıyor. Normal ödül için tekrar deneyebilirsin.");
        } else {
            showClaimRetry("Ödül doğrulanamadı: " + message);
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
                                    "Normal ödül: " + basePoints + " + bonus: " + bonusPoints
                                            + " = " + (basePoints + bonusPoints) + " puan\n"
                                            + "Toplam bakiye: " + balance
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
        Volley.newRequestQueue(getApplicationContext()).add(request);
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
        Intent menuIntent = new Intent(this, MainActivity.class);
        menuIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(menuIntent);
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
                                "Deneme kapatılamadı. Yeniden deneyebilirsin; sonraki başlatmada kayıt güvenli şekilde yenilenir."
                        );
                    }
                }
        ) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("email", email);
                params.put("password", password);
                params.put("attempt_token", token);
                return params;
            }
        };

        request.setShouldCache(false);
        Volley.newRequestQueue(getApplicationContext()).add(request);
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
        return error.getMessage() == null ? "Bağlantı hatası" : error.getMessage();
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
