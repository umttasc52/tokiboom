package com.app.tokiboom.util;

import android.os.Handler;
import android.os.Looper;

import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Small lifecycle-safe form POST client.
 * Worker tasks hold only a weak callback reference; Activities cancel their handles in onDestroy.
 */
public final class ApiRequestExecutor {
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(3);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final int CONNECT_TIMEOUT_MS = 15000;
    private static final int READ_TIMEOUT_MS = 15000;
    private static final int MAX_RESPONSE_BYTES = 1024 * 1024;

    private ApiRequestExecutor() { }

    public interface Callback {
        void onComplete(Response response);
    }

    public static final class Response {
        public final int statusCode;
        public final String body;
        public final boolean networkError;

        private Response(int statusCode, String body, boolean networkError) {
            this.statusCode = statusCode;
            this.body = body == null ? "" : body;
            this.networkError = networkError;
        }

        public boolean isSuccessful() {
            return statusCode >= 200 && statusCode < 300;
        }
    }

    public static final class RequestHandle {
        private volatile Future<?> future;
        private volatile HttpURLConnection connection;
        private final AtomicBoolean cancelled = new AtomicBoolean(false);

        private RequestHandle() { }

        private void setFuture(Future<?> task) {
            future = task;
            if (cancelled.get()) task.cancel(true);
        }

        private void setConnection(HttpURLConnection active) {
            connection = active;
            if (cancelled.get()) active.disconnect();
        }

        public void cancel() {
            if (!cancelled.compareAndSet(false, true)) return;
            HttpURLConnection active = connection;
            if (active != null) active.disconnect();
            Future<?> task = future;
            if (task != null) task.cancel(true);
        }
    }

    public static RequestHandle post(String endpoint, Map<String, String> parameters, Callback callback) {
        if (endpoint == null || endpoint.trim().isEmpty() || callback == null) {
            throw new IllegalArgumentException("Endpoint and callback are required");
        }
        final Map<String, String> params = new HashMap<>(parameters == null
                ? new HashMap<>() : parameters);
        final WeakReference<Callback> callbackRef = new WeakReference<>(callback);
        final RequestHandle handle = new RequestHandle();

        Future<?> submitted = EXECUTOR.submit(() -> {
            HttpURLConnection connection = null;
            Response response;
            try {
                connection = (HttpURLConnection) new URL(endpoint).openConnection();
                handle.setConnection(connection);
                if (handle.cancelled.get()) return;
                connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
                connection.setReadTimeout(READ_TIMEOUT_MS);
                connection.setRequestMethod("POST");
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
                connection.setRequestProperty("Accept", "application/json");
                // HTTP header values must remain ASCII. The Turkish dotless ı can be rejected
                // by Android's HTTP stack before the request reaches the server.
                connection.setRequestProperty("User-Agent", "Tokiboom-Android");
                connection.setDoInput(true);
                connection.setDoOutput(true);

                String encoded = encode(params);
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(encoded.getBytes(StandardCharsets.UTF_8));
                    output.flush();
                }

                int status = connection.getResponseCode();
                InputStream stream = status >= 200 && status < 400
                        ? connection.getInputStream() : connection.getErrorStream();
                String responseBody = readBody(stream);
                if (status >= 400) {
                    String serverCode = "unknown";
                    try {
                        serverCode = new org.json.JSONObject(responseBody).optString("error", "unknown");
                    } catch (Exception ignored) {
                        serverCode = "non_json_error_response";
                    }
                    ErrorLogger.report("API_HTTP_ERROR", "HTTP " + status + "; server_error=" + serverCode,
                            endpoint, status, null);
                }
                response = new Response(status, responseBody, false);
            } catch (Exception exception) {
                ErrorLogger.report("API_TRANSPORT", "Request failed", endpoint, 0, exception);
                response = new Response(0, "NETWORK_ERROR", true);
            } finally {
                if (connection != null) connection.disconnect();
                handle.connection = null;
            }

            if (Thread.currentThread().isInterrupted() || handle.cancelled.get()) return;
            Response completed = response;
            MAIN.post(() -> {
                Callback target = callbackRef.get();
                if (target != null && !handle.cancelled.get()) target.onComplete(completed);
            });
        });
        handle.setFuture(submitted);
        return handle;
    }

    private static String encode(Map<String, String> params) throws Exception {
        StringBuilder result = new StringBuilder();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (result.length() > 0) result.append('&');
            result.append(URLEncoder.encode(entry.getKey(), "UTF-8"));
            result.append('=');
            result.append(URLEncoder.encode(entry.getValue() == null ? "" : entry.getValue(), "UTF-8"));
        }
        return result.toString();
    }

    private static String readBody(InputStream stream) throws Exception {
        if (stream == null) return "";
        try (InputStream input = stream; ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int total = 0;
            int read;
            while ((read = input.read(buffer)) != -1) {
                total += read;
                if (total > MAX_RESPONSE_BYTES) {
                    throw new java.io.IOException("API response exceeded " + MAX_RESPONSE_BYTES + " bytes");
                }
                output.write(buffer, 0, read);
            }
            return new String(output.toByteArray(), StandardCharsets.UTF_8);
        }
    }
}
