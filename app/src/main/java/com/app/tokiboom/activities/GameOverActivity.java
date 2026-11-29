package com.app.tokiboom.activities;
import static com.app.tokiboom.Config.USER_GAME_REWARD_CLAIM_URL;
import static com.app.tokiboom.Config.USER_GAME_REWARD_CANCEL_URL;
import androidx.appcompat.app.AppCompatActivity;
import android.app.Dialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;
import com.android.volley.Request;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.app.tokiboom.MainActivity;
import com.app.tokiboom.R;
import com.app.tokiboom.util.AdsManager;
import com.app.tokiboom.util.Tools;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class GameOverActivity extends AppCompatActivity {
    private TextView txtGameResult;
    private Button btnNextLevel, btnMenuMain;
    private String status, token, email, password;
    private AdsManager adsManager;
    private ProgressDialog claimProgress;
    private boolean claimDone, claimBusy, cancelDone, cancelBusy, expired, authFailed, rewardEarned;
    private int completedLevel;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(R.layout.activity_game_over);
        txtGameResult=findViewById(R.id.txt_game_result); btnNextLevel=findViewById(R.id.btn_next_level); btnMenuMain=findViewById(R.id.btn_main);
        Bundle b=getIntent().getExtras(); status=b==null?"lose":b.getString("gameStatus","lose"); token=b==null?"":b.getString("attemptToken","");
        com.app.tokiboom.util.SecureUserStore.Credentials credentials =
                com.app.tokiboom.util.SecureUserStore.read(this);
        email = credentials.email;
        password = credentials.password;
        authFailed = !credentials.isValid();
        adsManager=new AdsManager(this);
        adsManager.showBannerAdmobAds();
        adsManager.setInterAds();
        adsManager.setRewardedAd();
        if("won".equals(status)) { btnNextLevel.setText("Ödül reklamını izle"); if (authFailed) txtGameResult.setText(getString(R.string.session_expired)); else showDialogAds(); }
        else { txtGameResult.setText(getString(R.string.you_lose)); btnNextLevel.setText(getString(R.string.try_again)); btnNextLevel.setEnabled(false); cancelAttempt(); }
        btnNextLevel.setOnClickListener(v -> {
            if("lose".equals(status)) { if(cancelDone) startNextGame(); else cancelAttempt(); }
            else if(authFailed) { startActivity(new Intent(this,LoginActivity.class)); finish(); }
            else if (claimDone || expired) startNextGame();
            else if (rewardEarned) claimReward();
            else showDialogAds();
        });
        btnMenuMain.setOnClickListener(v -> {
            if (claimBusy) return;
            if (!claimDone && !cancelDone) cancelAttempt();
            Tools.goToActivity(this, MainActivity.class);
            adsManager.showInterstitial();
            finish();
        });
    }

    private void startNextGame() {
        Runnable continueToGame = () -> {
            if (isFinishing() || isDestroyed()) return;
            Tools.goToActivity(this, GameActivity.class);
            finish();
        };
        // Show an interstitial only after every third successful level claim.
        // If it is not loaded, AdsManager continues without blocking progression.
        if ("won".equals(status) && claimDone && completedLevel > 0 && completedLevel % 3 == 0) {
            adsManager.showInterstitial(continueToGame);
        } else {
            continueToGame.run();
        }
    }

    private void claimReward() {
        if(claimBusy || claimDone) return;
        if(!token.matches("[a-fA-F0-9]{64}")) { txtGameResult.setText("Oyun denemesi anahtarı yok; seviyeyi yeniden başlat."); btnNextLevel.setText("Seviyeyi yeniden başlat"); expired=true; btnNextLevel.setEnabled(true); return; }
        claimBusy = true;
        btnNextLevel.setEnabled(false);
        btnMenuMain.setEnabled(false);
        claimProgress = ProgressDialog.show(this, "", getString(R.string.loading), true);
        claimProgress.setCancelable(false);
        StringRequest req=new StringRequest(Request.Method.POST,USER_GAME_REWARD_CLAIM_URL,response -> {
            claimBusy = false;
            dismissClaimProgress();
            if (isFinishing() || isDestroyed()) return;
            try {
                JSONObject json=new JSONObject(response);
                if(!"success".equals(json.optString("status"))) throw new Exception("Claim not successful");
                claimDone=true;
                int points=json.optInt("points",0), level=json.optInt("level",0); completedLevel=level; long balance=json.optLong("balance",0);
                txtGameResult.setText(getString(R.string.congrats_you_earned)+" "+points+" "+getString(R.string.points)+"  •  Level "+level+"  •  Balance "+balance);
                btnNextLevel.setText("Sonraki seviye");
                btnNextLevel.setEnabled(true);
                btnMenuMain.setEnabled(true);
            } catch(Exception e) {
                txtGameResult.setText("Ödül yanıtı okunamadı. Aynı anahtarla tekrar deneyebilirsin.");
                btnNextLevel.setText("Ödülü tekrar dene");
                btnNextLevel.setEnabled(true);
                btnMenuMain.setEnabled(true);
            }
        }, error -> {
            claimBusy = false;
            dismissClaimProgress();
            if (isFinishing() || isDestroyed()) return;
            handleClaimError(error);
        }) {
            @Override protected Map<String,String> getParams() { Map<String,String> p=new HashMap<>(); p.put("email",email); p.put("password",password); p.put("attempt_token",token); return p; }
        };
        req.setShouldCache(false); Volley.newRequestQueue(getApplicationContext()).add(req);
    }

    private void handleClaimError(VolleyError error) {
        int code=error.networkResponse==null?0:error.networkResponse.statusCode; String message=errorText(error);
        if(code==410) { expired=true; txtGameResult.setText("Deneme süresi doldu. Aynı seviyeyi yeniden başlat."); btnNextLevel.setText("Seviyeyi yeniden başlat"); }
        else if(code==409 && message.toLowerCase().contains("duration too short")) { txtGameResult.setText("Ödül için en az 60 saniye geçmeli. Bekleyip aynı isteği tekrar dene."); btnNextLevel.setText("Ödülü tekrar dene"); }
        else if(code==401) { authFailed=true; txtGameResult.setText("Hesap doğrulanamadı. Yeniden giriş yap."); btnNextLevel.setText("Giriş yap"); }
        else if(code==503) { txtGameResult.setText("Ödül servisi hazır değil. Veritabanı migration ve sunucu ayarlarını kontrol et."); btnNextLevel.setText("Tekrar dene"); }
        else { txtGameResult.setText("Ödül doğrulanamadı: "+message+". Aynı istek tekrar denenebilir."); btnNextLevel.setText("Ödülü tekrar dene"); }
        btnNextLevel.setEnabled(true);
        btnMenuMain.setEnabled(true);
    }

    private void dismissClaimProgress() {
        if (claimProgress != null && claimProgress.isShowing()) {
            claimProgress.dismiss();
        }
        claimProgress = null;
    }

    private String errorText(VolleyError error) {
        if(error.networkResponse!=null && error.networkResponse.data!=null) {
            String body=new String(error.networkResponse.data,StandardCharsets.UTF_8);
            try { return new JSONObject(body).optString("error",body); } catch(Exception ignored) { return body; }
        }
        return error.getMessage()==null?"Bağlantı hatası":error.getMessage();
    }

    private void cancelAttempt() {
        if(cancelBusy || cancelDone) return;
        if(!token.matches("[a-fA-F0-9]{64}")) { cancelDone=true; btnNextLevel.setEnabled(true); return; }
        cancelBusy=true;
        StringRequest req=new StringRequest(Request.Method.POST,USER_GAME_REWARD_CANCEL_URL,response -> { cancelBusy=false; cancelDone=true; btnNextLevel.setEnabled(true); },
            error -> {
                cancelBusy = false;
                btnNextLevel.setEnabled(true);
                if (!isFinishing() && !isDestroyed()) {
                    txtGameResult.setText("Deneme kapatılamadı. Yeniden deneyebilirsin; sonraki başlatmada eski kayıt güvenli şekilde yenilenecek.");
                }
            }) {
            @Override protected Map<String,String> getParams() { Map<String,String> p=new HashMap<>(); p.put("email",email); p.put("password",password); p.put("attempt_token",token); return p; }
        };
        req.setShouldCache(false); Volley.newRequestQueue(getApplicationContext()).add(req);
    }

    private void showNetworkAds() {
        btnNextLevel.setEnabled(false);
        adsManager.showRewardsAs(
                () -> {
                    if (!isFinishing() && !isDestroyed()) {
                        rewardEarned = true;
                        claimReward();
                    }
                },
                () -> {
                    if (isFinishing()) return;
                    btnNextLevel.setEnabled(true);
                    btnNextLevel.setText("Reklamı tekrar dene");
                    txtGameResult.setText("Ödül almak için reklam videosunu tamamlamalısın. Reklam hazır değilse tekrar dene.");
                });
    }
    private void showDialogAds() {
        Dialog d=new Dialog(this,R.style.CustomDialog); d.requestWindowFeature(Window.FEATURE_NO_TITLE); d.setContentView(R.layout.dialog_show_ad); d.setCancelable(false);
        d.getWindow().setBackgroundDrawable(new ColorDrawable(android.graphics.Color.TRANSPARENT));
        WindowManager.LayoutParams lp=new WindowManager.LayoutParams(); lp.copyFrom(d.getWindow().getAttributes()); lp.width=WindowManager.LayoutParams.WRAP_CONTENT; lp.height=WindowManager.LayoutParams.WRAP_CONTENT;
        d.findViewById(R.id.bt_ok).setOnClickListener(v -> { d.dismiss(); showNetworkAds(); });
        d.show(); d.getWindow().setAttributes(lp);
    }
    @Override public void onBackPressed() {
        if (claimBusy) return;
        if (!claimDone && !cancelDone) cancelAttempt();
        Tools.goToActivity(this, MainActivity.class);
        finish();
    }

    @Override protected void onDestroy() {
        dismissClaimProgress();
        super.onDestroy();
    }
}
