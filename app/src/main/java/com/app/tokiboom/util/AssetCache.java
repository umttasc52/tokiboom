package com.app.tokiboom.util;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.app.tokiboom.Config;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Downloads verified remote game artwork into app-private storage. */
public final class AssetCache {
    public interface Callback {
        void onComplete(boolean success, String message);
    }

    private static final int CONNECT_TIMEOUT_MS = 15000;
    private static final int READ_TIMEOUT_MS = 30000;
    private static final int MAX_MANIFEST_BYTES = 1024 * 1024;
    private static final long MAX_ASSET_BYTES = 10L * 1024L * 1024L;
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private AssetCache() { }

    public static void prepare(Context context, Callback callback) {
        final Context appContext = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            boolean success = false;
            String message = "Game resources could not be prepared.";
            try {
                prepareInternal(appContext);
                success = true;
                message = "Game resources are ready.";
            } catch (Exception exception) {
                message = exception.getMessage() == null
                        ? "Game resource download failed." : exception.getMessage();
            }

            final boolean result = success;
            final String resultMessage = message;
            new Handler(Looper.getMainLooper()).post(() -> {
                if (callback != null) callback.onComplete(result, resultMessage);
            });
        });
    }

    private static void prepareInternal(Context context) throws Exception {
        JSONObject manifest = new JSONObject(readText(Config.ASSET_MANIFEST_URL));
        if (!"success".equals(manifest.optString("status"))) {
            throw new IOException("The game resource manifest is unavailable.");
        }

        JSONArray assets = manifest.optJSONArray("assets");
        if (assets == null || assets.length() == 0 || assets.length() > 100) {
            throw new IOException("The game resource manifest is invalid.");
        }

        File directory = new File(context.getFilesDir(), "remote_assets");
        if (!directory.isDirectory() && !directory.mkdirs()) {
            throw new IOException("Could not create the game resource cache.");
        }

        Set<String> retainedFiles = new HashSet<>();
        for (int index = 0; index < assets.length(); index++) {
            JSONObject item = assets.optJSONObject(index);
            if (item == null) throw new IOException("The game resource manifest contains an invalid entry.");

            String fileName = item.optString("file", "");
            String expectedHash = item.optString("sha256", "").toLowerCase(java.util.Locale.ROOT);
            long expectedSize = item.optLong("size", -1L);

            if (!fileName.matches("[a-z0-9_-]+\\.webp")
                    || !expectedHash.matches("[a-f0-9]{64}")
                    || expectedSize < 12L || expectedSize > MAX_ASSET_BYTES
                    || !retainedFiles.add(fileName)) {
                throw new IOException("The game resource manifest contains unsafe or invalid metadata.");
            }

            File destination = new File(directory, fileName);
            if (!isMatchingFile(destination, expectedSize, expectedHash)) {
                downloadAsset(directory, destination, fileName, expectedSize, expectedHash);
            }
        }

        File[] cachedFiles = directory.listFiles();
        if (cachedFiles != null) {
            for (File cachedFile : cachedFiles) {
                String name = cachedFile.getName();
                if (name.endsWith(".webp") && !retainedFiles.contains(name)) {
                    cachedFile.delete();
                } else if (name.endsWith(".download") || name.endsWith(".backup")) {
                    cachedFile.delete();
                }
            }
        }
    }

    private static String readText(String address) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
        connection.setReadTimeout(READ_TIMEOUT_MS);
        connection.setUseCaches(false);
        connection.setInstanceFollowRedirects(false);
        connection.setRequestProperty("Accept", "application/json");

        try {
            int status = connection.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) {
                throw new IOException("The game resource manifest returned HTTP " + status + ".");
            }
            return new String(readBounded(connection.getInputStream(), MAX_MANIFEST_BYTES),
                    StandardCharsets.UTF_8);
        } finally {
            connection.disconnect();
        }
    }

    private static void downloadAsset(File directory, File destination, String fileName,
                                      long expectedSize, String expectedHash) throws Exception {
        String address = Config.ASSET_IMAGES_URL + fileName + "?v=" + expectedHash;
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
        connection.setReadTimeout(READ_TIMEOUT_MS);
        connection.setUseCaches(false);
        connection.setInstanceFollowRedirects(false);
        connection.setRequestProperty("Accept", "image/webp");

        File temporary = new File(directory, fileName + ".download");
        File backup = new File(directory, fileName + ".backup");
        if (temporary.exists()) temporary.delete();
        if (backup.exists()) backup.delete();

        try {
            int status = connection.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) {
                throw new IOException("Could not download " + fileName + " (HTTP " + status + ").");
            }

            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            long total = 0L;
            byte[] buffer = new byte[16384];
            try (InputStream input = connection.getInputStream();
                 FileOutputStream fileOutput = new FileOutputStream(temporary)) {
                int count;
                while ((count = input.read(buffer)) != -1) {
                    total += count;
                    if (total > expectedSize || total > MAX_ASSET_BYTES) {
                        throw new IOException("Downloaded game resource has an unexpected size: " + fileName);
                    }
                    digest.update(buffer, 0, count);
                    fileOutput.write(buffer, 0, count);
                }
                fileOutput.flush();
                fileOutput.getFD().sync();
            }

            if (total != expectedSize || !toHex(digest.digest()).equals(expectedHash)) {
                throw new IOException("Downloaded game resource failed integrity verification: " + fileName);
            }

            boolean hadPreviousFile = destination.isFile();
            if (hadPreviousFile && !destination.renameTo(backup)) {
                throw new IOException("Could not safely replace cached game resource: " + fileName);
            }
            if (!temporary.renameTo(destination)) {
                if (hadPreviousFile) backup.renameTo(destination);
                throw new IOException("Could not save downloaded game resource: " + fileName);
            }
            if (backup.exists()) backup.delete();
        } finally {
            connection.disconnect();
            if (temporary.exists()) temporary.delete();
        }
    }

    private static byte[] readBounded(InputStream input, int maximumBytes) throws IOException {
        try (InputStream source = input; ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int total = 0;
            int count;
            while ((count = source.read(buffer)) != -1) {
                total += count;
                if (total > maximumBytes) throw new IOException("Game resource response is too large.");
                output.write(buffer, 0, count);
            }
            return output.toByteArray();
        }
    }

    private static boolean isMatchingFile(File file, long expectedSize, String expectedHash) {
        if (!file.isFile() || file.length() != expectedSize) return false;
        try {
            return expectedHash.equals(sha256(file));
        } catch (Exception ignored) {
            return false;
        }
    }

    private static String sha256(File file) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream input = new FileInputStream(file)) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) digest.update(buffer, 0, count);
        }
        return toHex(digest.digest());
    }

    private static String toHex(byte[] bytes) {
        StringBuilder result = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            result.append(String.format(java.util.Locale.ROOT, "%02x", value & 0xff));
        }
        return result.toString();
    }

    public static File getCachedFile(Context context, String fileName) {
        if (context == null || fileName == null || !fileName.matches("[a-z0-9_-]+\\.webp")) {
            return null;
        }
        File file = new File(new File(context.getApplicationContext().getFilesDir(), "remote_assets"),
                fileName);
        return file.isFile() && file.length() > 0L ? file : null;
    }
}
