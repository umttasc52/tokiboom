package com.app.tokiboom.util;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.app.tokiboom.R;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Prepares the bundled, offline-ready WebP game artwork in app-private storage. */
public final class AssetCache {
    public interface Callback {
        void onComplete(boolean success, String message);
    }

    private static final long MAX_ASSET_BYTES = 10L * 1024L * 1024L;
    private static final String[] BUNDLED_ASSETS = {
            "back_button.webp",
            "bomb_blue.webp",
            "bomb_green.webp",
            "bomb_orange.webp",
            "bomb_purple.webp",
            "bomb_red.webp",
            "bomb_yellow.webp",
            "coin_digit_0.webp",
            "coin_digit_1.webp",
            "coin_digit_2.webp",
            "coin_digit_3.webp",
            "coin_digit_4.webp",
            "coin_digit_5.webp",
            "coin_digit_6.webp",
            "coin_digit_7.webp",
            "coin_digit_8.webp",
            "coin_digit_9.webp",
            "color_bomb.webp",
            "gem_amethyst.webp",
            "gem_citrine.webp",
            "gem_emerald.webp",
            "gem_ruby.webp",
            "gem_sapphire.webp",
            "gem_topaz.webp",
            "level_stars_frame.webp",
            "play_button.webp",
            "rocket_h_blue.webp",
            "rocket_h_green.webp",
            "rocket_h_orange.webp",
            "rocket_h_purple.webp",
            "rocket_h_red.webp",
            "rocket_h_yellow.webp",
            "rocket_v_blue.webp",
            "rocket_v_green.webp",
            "rocket_v_orange.webp",
            "rocket_v_purple.webp",
            "rocket_v_red.webp",
            "rocket_v_yellow.webp",
            "settings.webp",
            "settings_header.webp",
            "settings_menu_icons_transparent.webp",
            "star_gold.webp",
            "star_silver.webp",
            "tokiboom_logo.webp",
            "wallet_coin_frame.webp",
            "wallet_header.webp",
            "wallet_payout_info_large_fields.webp",
            "tokiboom_world_background.webp"
    };

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private AssetCache() { }

    public static void prepare(Context context, Callback callback) {
        final Context appContext = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            boolean success = false;
            String message = "Bundled game resources could not be prepared.";
            try {
                prepareInternal(appContext);
                success = true;
                message = "Bundled game resources are ready.";
            } catch (Exception exception) {
                message = exception.getMessage() == null
                        ? "Bundled game resource preparation failed." : exception.getMessage();
            }

            final boolean result = success;
            final String resultMessage = message;
            new Handler(Looper.getMainLooper()).post(() -> {
                if (callback != null) callback.onComplete(result, resultMessage);
            });
        });
    }

    private static void prepareInternal(Context context) throws IOException {
        File directory = new File(context.getFilesDir(), "remote_assets");
        if (!directory.isDirectory() && !directory.mkdirs()) {
            throw new IOException("Could not create the local game resource directory.");
        }

        Set<String> retainedFiles = new HashSet<>();
        for (String fileName : BUNDLED_ASSETS) {
            if (!retainedFiles.add(fileName)) {
                throw new IOException("Duplicate bundled game resource: " + fileName);
            }

            File destination = new File(directory, fileName);
            if (isValidWebp(destination)) continue;

            File temporary = new File(directory, fileName + ".download");
            if (temporary.exists() && !temporary.delete()) {
                throw new IOException("Could not clear temporary game resource: " + fileName);
            }

            try (InputStream input = openBundledAsset(context, fileName);
                 FileOutputStream output = new FileOutputStream(temporary)) {
                byte[] buffer = new byte[16384];
                long total = 0L;
                int count;
                while ((count = input.read(buffer)) != -1) {
                    total += count;
                    if (total > MAX_ASSET_BYTES) {
                        throw new IOException("Bundled game resource is unexpectedly large: " + fileName);
                    }
                    output.write(buffer, 0, count);
                }
                output.flush();
                output.getFD().sync();
            } catch (IOException exception) {
                if (temporary.exists()) temporary.delete();
                throw exception;
            }

            if (!isValidWebp(temporary)) {
                temporary.delete();
                throw new IOException("Bundled game resource is not a valid WebP file: " + fileName);
            }

            File backup = new File(directory, fileName + ".backup");
            if (backup.exists()) backup.delete();
            boolean hadPrevious = destination.isFile();
            if (hadPrevious && !destination.renameTo(backup)) {
                temporary.delete();
                throw new IOException("Could not safely replace local game resource: " + fileName);
            }
            if (!temporary.renameTo(destination)) {
                if (hadPrevious) backup.renameTo(destination);
                temporary.delete();
                throw new IOException("Could not install local game resource: " + fileName);
            }
            if (backup.exists()) backup.delete();
        }

        File[] cachedFiles = directory.listFiles();
        if (cachedFiles != null) {
            for (File cachedFile : cachedFiles) {
                String name = cachedFile.getName();
                if ((name.endsWith(".webp") && !retainedFiles.contains(name))
                        || name.endsWith(".download") || name.endsWith(".backup")) {
                    cachedFile.delete();
                }
            }
        }
    }

    private static InputStream openBundledAsset(Context context, String fileName) throws IOException {
        if ("tokiboom_world_background.webp".equals(fileName)) {
            return context.getResources().openRawResource(R.drawable.tokiboom_world_background);
        }
        return context.getAssets().open("game/" + fileName);
    }

    private static boolean isValidWebp(File file) {
        if (!file.isFile() || file.length() < 12L || file.length() > MAX_ASSET_BYTES) return false;
        byte[] header = new byte[12];
        try (FileInputStream input = new FileInputStream(file)) {
            if (input.read(header) != header.length) return false;
            return header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                    && header[8] == 'W' && header[9] == 'E'
                    && header[10] == 'B' && header[11] == 'P';
        } catch (IOException ignored) {
            return false;
        }
    }

    public static File getCachedFile(Context context, String fileName) {
        if (context == null || fileName == null || !fileName.matches("[a-z0-9_-]+\\.webp")) {
            return null;
        }
        File file = new File(new File(context.getApplicationContext().getFilesDir(), "remote_assets"),
                fileName);
        return isValidWebp(file) ? file : null;
    }
}