package com.app.tokiboom.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;
import android.widget.ImageView;

import java.io.File;

/** Loads UI sprites from the verified remote asset cache. */
public final class UiAssetLoader {
    private static final String TAG = "UiAssetLoader";

    private UiAssetLoader() { }

    public static void setImage(Context context, ImageView target, String fileName,
                                int targetWidthDp, int targetHeightDp) {
        if (context == null || target == null || fileName == null) return;
        float density = context.getResources().getDisplayMetrics().density;
        int targetWidth = Math.max(1, Math.round(targetWidthDp * density));
        int targetHeight = Math.max(1, Math.round(targetHeightDp * density));
        String cacheName = fileName.replace(".png", ".webp");
        File cachedFile = AssetCache.getCachedFile(context, cacheName);
        if (cachedFile == null) {
            Log.e(TAG, "Remote UI image is missing from cache: " + cacheName);
            return;
        }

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
            target.setScaleType(ImageView.ScaleType.FIT_CENTER);
            target.setImageBitmap(bitmap);
        } else {
            Log.e(TAG, "Could not decode UI asset: " + cacheName);
        }
    }
}
