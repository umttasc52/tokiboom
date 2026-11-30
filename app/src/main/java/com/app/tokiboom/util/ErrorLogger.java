package com.app.tokiboom.util;

import android.content.Context;
import android.os.Build;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class ErrorLogger {
    private static final String TAG = "TokıBoomErrorLogger";
    private static final String FILE_NAME = "TokıBoom_error.log";
    private static final long MAX_BYTES = 1024L * 1024L;
    private static boolean installed = false;

    private ErrorLogger() {}

    public static synchronized void install(Context context) {
        if (installed) return;
        installed = true;
        final Context appContext = context.getApplicationContext() != null
                ? context.getApplicationContext() : context;
        log(appContext, "SYSTEM", "Logger initialized. Android=" + Build.VERSION.RELEASE
                + ", app=" + getVersion(appContext));

        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            log(appContext, "CRASH", "Uncaught exception on thread " + thread.getName(), throwable);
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

    private static String getVersion(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (Exception ignored) {
            return "unknown";
        }
    }
}
