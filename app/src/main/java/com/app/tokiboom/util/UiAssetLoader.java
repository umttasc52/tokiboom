package com.app.tokiboom.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;
import android.widget.ImageView;

import java.io.File;

import java.io.IOException;
import java.io.InputStream;

/** Loads optimized PNG UI sprites from app/src/main/assets/images. */
public final class UiAssetLoader {
    private static final String TAG = "UiAssetLoader";

    private UiAssetLoader() { }

    public static void setImage(Context context, ImageView target, String fileName,
                                int targetWidthDp, int targetHeightDp) {
        if (context == null || target == null || fileName == null) return;
        float density = context.getResources().getDisplayMetrics().density;
        int targetWidth = Math.max(1, Math.round(targetWidthDp * density));
        int targetHeight = Math.max(1, Math.round(targetHeightDp * density));
        String assetPath = "images/" + fileName;
        File cachedFile = AssetCache.getCachedFile(context, fileName.replace(".png", ".webp"));

        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        if (cachedFile != null) {
            BitmapFactory.decodeFile(cachedFile.getAbsolutePath(), bounds);
        } else {
            try (InputStream input = context.getAssets().open(assetPath)) {
                BitmapFactory.decodeStream(input, null, bounds);
            } catch (IOException exception) {
                Log.e(TAG, "Could not inspect UI asset: " + assetPath, exception);
                return;
            }
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            Log.e(TAG, "Invalid UI asset dimensions: " + assetPath);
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
        try {
            Bitmap bitmap;
            if (cachedFile != null) {
                bitmap = BitmapFactory.decodeFile(cachedFile.getAbsolutePath(), options);
            } else {
                try (InputStream input = context.getAssets().open(assetPath)) {
                    bitmap = BitmapFactory.decodeStream(input, null, options);
                }
            }
            if (bitmap != null) {
                target.setScaleType(ImageView.ScaleType.FIT_CENTER);
                target.setImageBitmap(bitmap);
            } else {
                Log.e(TAG, "Could not decode UI asset: " + assetPath);
            }
        } catch (IOException exception) {
            Log.e(TAG, "Could not load UI asset: " + assetPath, exception);
        }
    }
}
