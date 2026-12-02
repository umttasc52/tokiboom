package com.app.tokiboom.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.DisplayMetrics;
import android.util.Log;
import android.widget.ImageView;

import java.io.File;

/** Loads UI artwork from the verified remote WebP asset cache. */
public final class UiAssetLoader {
    private static final String TAG = "UiAssetLoader";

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
        File cachedFile = AssetCache.getCachedFile(context, cacheName);
        if (cachedFile == null) {
            Log.e(TAG, "Remote UI image is missing from cache: " + cacheName);
            return;
        }

        float density = context.getResources().getDisplayMetrics().density;
        int targetWidth = Math.max(1, Math.round(targetWidthDp * density));
        int targetHeight = Math.max(1, Math.round(targetHeightDp * density));
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(cachedFile.getAbsolutePath(), bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            Log.e(TAG, "Invalid UI asset dimensions: " + cacheName);
            return;
        }

        int sampleSize = 1;
        while (bounds.outWidth / sampleSize > targetWidth * 2
                || bounds.outHeight / sampleSize > targetHeight * 2) {
            sampleSize *= 2;
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sampleSize;
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap bitmap = BitmapFactory.decodeFile(cachedFile.getAbsolutePath(), options);
        if (bitmap != null) {
            target.setScaleType(scaleType == null ? ImageView.ScaleType.FIT_CENTER : scaleType);
            target.setImageBitmap(bitmap);
        } else {
            Log.e(TAG, "Could not decode UI asset: " + cacheName);
        }
    }
}
