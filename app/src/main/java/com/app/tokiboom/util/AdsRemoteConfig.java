package com.app.tokiboom.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.app.tokiboom.Config;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Cached, remotely managed AdMob unit IDs and interstitial frequency settings. */
public final class AdsRemoteConfig {
    private static final String PREFS = "tokiboom_ads_config";
    private static final long REFRESH_INTERVAL_MS = 15L * 60L * 1000L;
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static volatile String bannerId = "";
    private static volatile String interstitialId = "";
    private static volatile String rewardedId = "";
    private static volatile int interstitialEvery = 3;
    private static volatile int interstitialCooldownSeconds = 120;
    private static volatile boolean loaded;
    private static volatile boolean remoteConfigured;
    private static volatile boolean refreshing;

    private AdsRemoteConfig() {}

    public static void refresh(Context context) {
        Context app = context.getApplicationContext();
        SharedPreferences prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        synchronized (AdsRemoteConfig.class) {
            if (!loaded) {
                bannerId = prefs.getString("banner_id", "");
                interstitialId = prefs.getString("interstitial_id", "");
                rewardedId = prefs.getString("rewarded_id", "");
                interstitialEvery = Math.max(0, prefs.getInt("interstitial_every", 3));
                interstitialCooldownSeconds = Math.max(0, prefs.getInt("interstitial_cooldown", 120));
                remoteConfigured = prefs.getBoolean("configured", false);
                loaded = true;
            }
            long updated = prefs.getLong("updated_at", 0L);
            if (refreshing || System.currentTimeMillis() - updated < REFRESH_INTERVAL_MS) return;
            refreshing = true;
        }
        EXECUTOR.execute(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(Config.APP_SETTINGS_URL).openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(8000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(new byte[0]);
                }
                if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) return;
                StringBuilder body = new StringBuilder();
                try (InputStream input = connection.getInputStream();
                     BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) body.append(line);
                }
                JSONObject root = new JSONObject(body.toString());
                if (!"success".equals(root.optString("status"))) return;
                JSONObject ads = root.optJSONObject("settings");
                if (ads == null) return;
                JSONObject values = ads.optJSONObject("ads");
                if (values == null) return;
                String newBanner = values.optString("banner_id", "");
                String newInterstitial = values.optString("interstitial_id", "");
                String newRewarded = values.optString("rewarded_id", "");
                int newEvery = Math.max(0, Math.min(3600, values.optInt("interstitial_every", 3)));
                int newCooldown = Math.max(0, Math.min(3600, values.optInt("interstitial_cooldown_seconds", 120)));
                bannerId = newBanner;
                interstitialId = newInterstitial;
                rewardedId = newRewarded;
                interstitialEvery = newEvery;
                interstitialCooldownSeconds = newCooldown;
                prefs.edit().putString("banner_id", newBanner)
                        .putString("interstitial_id", newInterstitial)
                        .putString("rewarded_id", newRewarded)
                        .putInt("interstitial_every", newEvery)
                        .putInt("interstitial_cooldown", newCooldown)
                        .putBoolean("configured", true)
                        .putLong("updated_at", System.currentTimeMillis()).apply();
                remoteConfigured = true;
            } catch (Exception exception) {
                Log.w("AdMob", "Remote ad settings could not be refreshed; cached settings remain active.", exception);
            } finally {
                if (connection != null) connection.disconnect();
                refreshing = false;
            }
        });
    }

    public static String bannerId(Context context) {
        if (com.app.tokiboom.BuildConfig.DEBUG) {
            return context.getString(com.app.tokiboom.R.string.admob_banner_id);
        }
        String value = bannerId;
        return remoteConfigured ? value : (value.isEmpty() ? context.getString(com.app.tokiboom.R.string.admob_banner_id) : value);
    }

    public static String interstitialId(Context context) {
        if (com.app.tokiboom.BuildConfig.DEBUG) {
            return context.getString(com.app.tokiboom.R.string.admob_interstitial_id);
        }
        String value = interstitialId;
        return remoteConfigured ? value : (value.isEmpty() ? context.getString(com.app.tokiboom.R.string.admob_interstitial_id) : value);
    }

    public static String rewardedId(Context context) {
        if (com.app.tokiboom.BuildConfig.DEBUG) {
            return context.getString(com.app.tokiboom.R.string.admob_reward_id);
        }
        String value = rewardedId;
        return remoteConfigured ? value : (value.isEmpty() ? context.getString(com.app.tokiboom.R.string.admob_reward_id) : value);
    }

    public static boolean bannerEnabled() {
        return com.app.tokiboom.BuildConfig.DEBUG || !remoteConfigured || !bannerId.isEmpty();
    }
    public static boolean interstitialEnabled(Context context) {
        return (com.app.tokiboom.BuildConfig.DEBUG || interstitialEvery > 0)
                && !interstitialId(context).isEmpty();
    }
    public static boolean rewardedEnabled(Context context) {
        return !rewardedId(context).isEmpty();
    }

    public static boolean shouldShowInterstitial(Context context) {
        if (!interstitialEnabled(context)) return false;
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        int count = prefs.getInt("interstitial_count", 0) + 1;
        if (count < interstitialEvery) {
            prefs.edit().putInt("interstitial_count", count).apply();
            return false;
        }
        long now = System.currentTimeMillis();
        long last = prefs.getLong("interstitial_last_shown", 0L);
        if (interstitialCooldownSeconds > 0
                && now - last < interstitialCooldownSeconds * 1000L) {
            prefs.edit().putInt("interstitial_count", interstitialEvery).apply();
            return false;
        }
        prefs.edit().putInt("interstitial_count", 0)
                .putLong("interstitial_last_shown", now).apply();
        return true;
    }
}
