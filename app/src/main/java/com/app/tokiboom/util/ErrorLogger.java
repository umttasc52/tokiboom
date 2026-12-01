package com.app.tokiboom.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONArray;
import org.json.JSONObject;
import com.app.tokiboom.Config;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class ErrorLogger {
    private static final String TAG = "TokıBoomErrorLogger";
    private static final String FILE_NAME = "TokıBoom_error.log";
    private static final long MAX_BYTES = 1024L * 1024L;
    private static boolean installed = false;
    private static Context appContext;

    private ErrorLogger() {}

    public static synchronized void install(Context context) {
        if (installed) return;
        installed = true;
        appContext = context.getApplicationContext();
        flushPending();
        final Context appContext = context.getApplicationContext() != null
                ? context.getApplicationContext() : context;
        log(appContext, "SYSTEM", "Logger initialized. Android=" + Build.VERSION.RELEASE
                + ", app=" + getVersion(appContext));

        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            log(appContext, "CRASH", "Uncaught exception on thread " + thread.getName(), throwable);
            report("CRASH", "Uncaught exception on thread " + thread.getName(), "", 0, throwable);
            if (previous != null) previous.uncaughtException(thread, throwable);
        });
    }

    public static void log(Context context, String area, String message) {
        log(context, area, message, null);
    }

    public static synchronized void log(Context context, String area, String message, Throwable throwable) {
        try {
            // App-scoped storage works without broad storage permissions on every Android version.
            File externalFiles = context.getExternalFilesDir(null);
            File folder = new File(
                    externalFiles != null ? externalFiles : context.getFilesDir(),
                    "app");
            if (!folder.exists() && !folder.mkdirs()) {
                Log.e(TAG, "Could not create log folder: " + folder);
                return;
            }
            File file = new File(folder, FILE_NAME);
            if (file.exists() && file.length() >= MAX_BYTES) {
                File backup = new File(folder, FILE_NAME + ".old");
                if (backup.exists()) backup.delete();
                if (!file.renameTo(backup)) file.delete();
            }
            String stamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
            StringBuilder entry = new StringBuilder()
                    .append("\n[").append(stamp).append("] [").append(area).append("] ")
                    .append(message == null ? "" : message).append("\n");
            if (throwable != null) {
                entry.append(Log.getStackTraceString(throwable)).append("\n");
            }
            try (FileOutputStream out = new FileOutputStream(file, true)) {
                out.write(entry.toString().getBytes("UTF-8"));
                out.flush();
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to write log", e);
        }
    }

    public static void report(String area, String message, String endpoint, int status, Throwable error) {
        Context context = appContext;
        if (context == null) return;
        try {
            JSONObject item = new JSONObject();
            item.put("area", area);
            item.put("message", message);
            item.put("endpoint", safePath(endpoint));
            item.put("http_status", status);
            item.put("exception", error == null ? "" : error.getClass().getSimpleName() + ": " + error.getMessage());
            item.put("stack", error == null ? "" : Log.getStackTraceString(error));
            item.put("android", Build.VERSION.RELEASE);
            item.put("app_version", getVersion(context));
            SharedPreferences prefs = context.getSharedPreferences("app_error_reports", Context.MODE_PRIVATE);
            JSONArray queue = new JSONArray(prefs.getString("pending", "[]"));
            if (queue.length() >= 25) {
                JSONArray trimmed = new JSONArray();
                for (int i = Math.max(0, queue.length() - 24); i < queue.length(); i++) trimmed.put(queue.get(i));
                queue = trimmed;
            }
            queue.put(item);
            prefs.edit().putString("pending", queue.toString()).apply();
            log(context, area, message + "; HTTP " + status, error);
            flushPending();
        } catch (Exception ignored) { log(context, area, message, error); }
    }

    private static String safePath(String endpoint) {
        try { return new java.net.URL(endpoint).getPath(); } catch (Exception ignored) { return ""; }
    }

    private static synchronized void flushPending() {
        final Context context = appContext;
        if (context == null) return;
        new Thread(() -> {
            SharedPreferences prefs = context.getSharedPreferences("app_error_reports", Context.MODE_PRIVATE);
            JSONArray old;
            try { old = new JSONArray(prefs.getString("pending", "[]")); } catch (Exception e) { old = new JSONArray(); }
            JSONArray remaining = new JSONArray();
            for (int i = 0; i < old.length(); i++) {
                JSONObject item = old.optJSONObject(i);
                if (item == null || !sendReport(item)) { if (item != null) remaining.put(item); }
            }
            prefs.edit().putString("pending", remaining.toString()).apply();
        }, "android-error-upload").start();
    }

    private static boolean sendReport(JSONObject item) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(Config.API_URL + "/api/report-app-error.php").openConnection();
            connection.setConnectTimeout(7000); connection.setReadTimeout(7000);
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            connection.setRequestProperty("User-Agent", "Tokiboom-Android");
            connection.setDoOutput(true);
            try (OutputStream out = connection.getOutputStream()) { out.write(item.toString().getBytes("UTF-8")); }
            int status = connection.getResponseCode();
            return status >= 200 && status < 300;
        } catch (Exception ignored) { return false; }
        finally { if (connection != null) connection.disconnect(); }
    }

    private static String getVersion(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (Exception ignored) {
            return "unknown";
        }
    }
}
