package com.app.tokiboom.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.util.Log;
import android.widget.ImageView;

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.WeakHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Loads cached UI artwork away from the main thread. */
public final class UiAssetLoader {
    private static final String TAG = "UiAssetLoader";
    private static final ExecutorService DECODER = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final WeakHashMap<ImageView, Object> REQUESTS = new WeakHashMap<>();

    private UiAssetLoader() { }

    public static void setFullScreenBackground(Context context, ImageView target) {
        if (context == null || target == null) return;
        DisplayMetrics metrics = context.getResources().getDisplayMetrics();
        float density = Math.max(0.1f, metrics.density);
        int widthDp = Math.max(1, Math.round(metrics.widthPixels / density));
        int heightDp = Math.max(1, Math.round(metrics.heightPixels / density));
        setImage(context, target, "tokiboom_world_background.png", widthDp, heightDp,
                ImageView.ScaleType.CENTER_CROP);
    }

    public static void setLogo(Context context, ImageView target) {
        setImage(context, target, "tokiboom_logo.png", 320, 240,
                ImageView.ScaleType.FIT_CENTER);
    }

    public static void setImage(Context context, ImageView target, String fileName,
                                int targetWidthDp, int targetHeightDp) {
        setImage(context, target, fileName, targetWidthDp, targetHeightDp,
                ImageView.ScaleType.FIT_CENTER);
    }

    public static void setImage(Context context, ImageView target, String fileName,
                                int targetWidthDp, int targetHeightDp,
                                ImageView.ScaleType scaleType) {
        if (context == null || target == null || fileName == null) return;

        String cacheName = fileName.endsWith(".png")
                ? fileName.substring(0, fileName.length() - 4) + ".webp"
                : fileName;
        Context appContext = context.getApplicationContext();
        float density = appContext.getResources().getDisplayMetrics().density;
        int targetWidth = Math.max(1, Math.round(targetWidthDp * density));
        int targetHeight = Math.max(1, Math.round(targetHeightDp * density));
        ImageView.ScaleType resolvedScaleType = scaleType == null
                ? ImageView.ScaleType.FIT_CENTER : scaleType;
        Object requestToken = new Object();
        WeakReference<ImageView> targetRef = new WeakReference<>(target);

        synchronized (REQUESTS) {
            REQUESTS.put(target, requestToken);
        }
        target.setScaleType(resolvedScaleType);

        DECODER.execute(() -> {
            Bitmap bitmap = null;
            String error = null;
            try {
                File cachedFile = AssetCache.getCachedFile(appContext, cacheName);
                if (cachedFile == null) {
                    error = "Remote UI image is missing from cache: " + cacheName;
                } else {
                    BitmapFactory.Options bounds = new BitmapFactory.Options();
                    bounds.inJustDecodeBounds = true;
                    BitmapFactory.decodeFile(cachedFile.getAbsolutePath(), bounds);
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                        error = "Invalid UI asset dimensions: " + cacheName;
                    } else {
                        int sampleSize = 1;
                        while (bounds.outWidth / sampleSize > targetWidth * 2
                                || bounds.outHeight / sampleSize > targetHeight * 2) {
                            sampleSize *= 2;
                        }
                        BitmapFactory.Options options = new BitmapFactory.Options();
                        options.inSampleSize = sampleSize;
                        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
                        bitmap = BitmapFactory.decodeFile(cachedFile.getAbsolutePath(), options);
                        if (bitmap == null) error = "Could not decode UI asset: " + cacheName;
                    }
                }
            } catch (RuntimeException exception) {
                error = "UI asset decode failed for " + cacheName + ": " + exception.getMessage();
            }

            final Bitmap decoded = bitmap;
            final String decodeError = error;
            MAIN.post(() -> {
                ImageView imageView = targetRef.get();
                boolean isCurrent = false;
                if (imageView != null) {
                    synchronized (REQUESTS) {
                        isCurrent = REQUESTS.get(imageView) == requestToken;
                        if (isCurrent) REQUESTS.remove(imageView);
                    }
                }
                if (!isCurrent) {
                    if (decoded != null && !decoded.isRecycled()) decoded.recycle();
                    return;
                }
                if (decodeError != null) {
                    Log.e(TAG, decodeError);
                    return;
                }
                imageView.setImageBitmap(decoded);
            });
        });
    }
}
