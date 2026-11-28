package com.example.match3game2.activities;
import static com.example.match3game2.Config.ADS_NETWORK;
import static com.example.match3game2.Config.USER_ACHIEVEMENTS_URL;
import static com.example.match3game2.Config.USER_PROFILE;
import static com.example.match3game2.Config.USER_GAME_REWARD_START_URL;
import static com.example.match3game2.Config.USER_GAME_REWARD_CANCEL_URL;
import static com.example.match3game2.game.Constants.cellWidth;
import static com.example.match3game2.game.Constants.drawX;
import static com.example.match3game2.game.Constants.drawY;
import static com.example.match3game2.game.Constants.screenHeight;
import static com.example.match3game2.game.Constants.screenWidth;
import androidx.appcompat.app.AppCompatActivity;
import android.annotation.SuppressLint;
import android.app.Dialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;
import com.android.volley.Request;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.example.match3game2.MainActivity;
import com.example.match3game2.R;
import com.example.match3game2.game.GameView;
import com.example.match3game2.game.Levels;
import com.example.match3game2.util.AdsManager;
import com.example.match3game2.util.Tools;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class GameActivity extends AppCompatActivity {
    @SuppressLint("StaticFieldLeak")
    public static TextView scoreTxt, moveTxt, levelTxt, gameLevelTxt, gameLevelRequireTxt;
    public static String attemptToken = "";
    public String email, password;
    private ProgressDialog pDialog;
    private FrameLayout rootLayout;
    private boolean gameCreated = false;
    public static int levelScore, levelMoves;
    private AdsManager adsManager;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        DisplayMetrics dm = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getMetrics(dm);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        screenWidth = dm.widthPixels; screenHeight = dm.heightPixels;
        cellWidth = screenWidth / 9; drawX = (float)(screenWidth - cellWidth * 9) / 2; drawY = cellWidth * 3;
        setContentView(R.layout.activity_game);
        scoreTxt = findViewById(R.id.scoreTxt); moveTxt = findViewById(R.id.moveTxt); levelTxt = findViewById(R.id.levelTxt);
        rootLayout = findViewById(R.id.root_layout);
        SharedPreferences prefs = getSharedPreferences("User", Context.MODE_PRIVATE);
        email = prefs.getString("userEmail", ""); password = prefs.getString("userPassword", "");
        adsManager = new AdsManager(this);
        if (ADS_NETWORK.equals("admob")) adsManager.showBannerAdmobAds();
        else if (ADS_NETWORK.equals("applovin")) adsManager.initApplovinAds();
        attemptToken = ""; openProgressBar(); getGameLevel();
    }

    @SuppressLint("SetTextI18n")
    private void showDialogGameLevel(String level) {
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
        gameLevelTxt.setText("Level: " + level);
        dialog.findViewById(R.id.bt_ok).setOnClickListener(v -> dialog.dismiss());
        dialog.findViewById(R.id.bt_close).setOnClickListener(v -> { cancelRewardAttempt(); dialog.dismiss(); finish(); });
        dialog.show(); dialog.getWindow().setAttributes(lp);
    }

    private void getGameLevel() {
        StringRequest req = new StringRequest(Request.Method.POST, USER_PROFILE, response -> {
            Matcher m = Pattern.compile("L1(.*?)L2").matcher(response);
            if (!m.find()) { closeProgressBar(); Toast.makeText(this, "Profil/seviye alınamadı. Hesabını kontrol et.", Toast.LENGTH_LONG).show(); return; }
            try {
                int level = Integer.parseInt(m.group(1));
                if (level < 1 || level > 70) { closeProgressBar(); Toast.makeText(this, "Desteklenen tüm seviyeler tamamlandı.", Toast.LENGTH_LONG).show(); return; }
                checkAchievements(level); requestRewardAttempt(level);
            } catch (NumberFormatException e) { closeProgressBar(); Toast.makeText(this, "Geçersiz seviye bilgisi.", Toast.LENGTH_LONG).show(); }
        }, error -> { closeProgressBar(); Toast.makeText(this, "Profil alınamadı: " + apiError(error), Toast.LENGTH_LONG).show(); }) {
            @Override protected Map<String,String> getParams() { Map<String,String> p=new HashMap<>(); p.put("email",email); p.put("password",password); return p; }
        };
        req.setShouldCache(false); Volley.newRequestQueue(this).add(req);
    }

    private void requestRewardAttempt(final int profileLevel) {
        StringRequest req = new StringRequest(Request.Method.POST, USER_GAME_REWARD_START_URL, response -> {
            try {
                JSONObject json = new JSONObject(response);
                String token = json.optString("attempt_token", "");
                int level = json.optInt("level", 0), reward = json.optInt("points", -1);
                if (!token.matches("[a-fA-F0-9]{64}") || level != profileLevel || reward < 0) { closeProgressBar(); Toast.makeText(this, "Geçersiz oyun denemesi yanıtı.", Toast.LENGTH_LONG).show(); return; }
                attemptToken = token; levelTxt.setText(String.valueOf(level));
                showDialogGameLevel(String.valueOf(level));
                Levels.setGameLevelDetails(getApplicationContext(), level);
                GameView.userPoints = reward;
                attachGameView(); closeProgressBar();
            } catch (Exception e) { closeProgressBar(); Toast.makeText(this, "Ödül yanıtı okunamadı.", Toast.LENGTH_LONG).show(); }
        }, error -> {
            closeProgressBar();
            int code = error.networkResponse == null ? 0 : error.networkResponse.statusCode;
            String message = apiError(error);
            if (code == 409 && message.toLowerCase().contains("active")) message = "Bu seviyede açık bir deneme var; bitmesini veya 20 dakika dolmasını bekle.";
            if (code == 503) message = "Ödül tabloları kurulmamış olabilir; veritabanı migration gerekli.";
            Toast.makeText(this, "Oyun başlatılamadı: " + message, Toast.LENGTH_LONG).show();
        }) {
            @Override protected Map<String,String> getParams() { Map<String,String> p=new HashMap<>(); p.put("email",email); p.put("password",password); return p; }
        };
        req.setShouldCache(false); Volley.newRequestQueue(this).add(req);
    }

    private void attachGameView() {
        if (gameCreated) return;
        GameView view = new GameView(this);
        rootLayout.addView(view, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        gameCreated = true;
    }

    private void checkAchievements(int level) {
        int completed = level - 1;
        if (completed >= 5) sendAchievement("1");
        if (completed >= 25) sendAchievement("2");
        if (completed >= 50) sendAchievement("3");
    }

    private void sendAchievement(String id) {
        StringRequest req = new StringRequest(Request.Method.POST, USER_ACHIEVEMENTS_URL, response -> { },
            error -> Toast.makeText(this, "Başarım kaydedilemedi.", Toast.LENGTH_SHORT).show()) {
            @Override protected Map<String,String> getParams() {
                Map<String,String> p=new HashMap<>();
                p.put("email",email); p.put("password",password); p.put("action","Set"); p.put("achID",id);
                return p;
            }
        };
        req.setShouldCache(false); Volley.newRequestQueue(this).add(req);
    }

    private String apiError(VolleyError error) {
        if (error.networkResponse != null && error.networkResponse.data != null) {
            String body=new String(error.networkResponse.data, StandardCharsets.UTF_8);
            try { return new JSONObject(body).optString("error",body); } catch (Exception ignored) { return body; }
        }
        return error.getMessage()==null ? "Bağlantı hatası" : error.getMessage();
    }

    private void cancelRewardAttempt() {
        if (attemptToken==null || attemptToken.isEmpty()) return;
        final String token=attemptToken;
        StringRequest req=new StringRequest(Request.Method.POST,USER_GAME_REWARD_CANCEL_URL,response -> attemptToken="",error -> { }) {
            @Override protected Map<String,String> getParams() { Map<String,String> p=new HashMap<>(); p.put("email",email); p.put("password",password); p.put("attempt_token",token); return p; }
        };
        req.setShouldCache(false); Volley.newRequestQueue(this).add(req);
    }

    @Override public void onBackPressed() { cancelRewardAttempt(); Tools.goToActivity(this, MainActivity.class); finish(); }
    private void openProgressBar() { pDialog=new ProgressDialog(this); pDialog.setMessage(getString(R.string.loading)); pDialog.setCancelable(false); pDialog.setCanceledOnTouchOutside(false); pDialog.show(); }
    private void closeProgressBar() { if (pDialog!=null && pDialog.isShowing()) pDialog.dismiss(); }
}
