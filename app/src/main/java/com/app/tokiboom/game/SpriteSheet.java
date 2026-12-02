package com.app.tokiboom.game;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;

import com.app.tokiboom.util.AssetCache;

import java.io.File;

import java.io.IOException;
import java.io.InputStream;

/** Loads cached, color-specific special sprites and the six normal gems. */
public class SpriteSheet {
    private static final String TAG = "TokıBoomSpriteSheet";
    private static final int MAX_SPRITE_SIZE = 160;

    public final Bitmap candy1, candy2, candy3, candy4, candy5, candy6;
    public final Bitmap[] rocketHorizontal = new Bitmap[7];
    public final Bitmap[] rocketVertical = new Bitmap[7];
    public final Bitmap[] bomb = new Bitmap[7];
    public final Bitmap colorBomb;

    public SpriteSheet(android.content.Context context) {
        int targetSize = Math.max(64, Math.min(MAX_SPRITE_SIZE,
                Math.round(Constants.cellWidth * 2f)));
        candy1 = load(context, "gem_amethyst.png", targetSize);
        candy2 = load(context, "gem_citrine.png", targetSize);
        candy3 = load(context, "gem_emerald.png", targetSize);
        candy4 = load(context, "gem_ruby.png", targetSize);
        candy5 = load(context, "gem_sapphire.png", targetSize);
        candy6 = load(context, "gem_topaz.png", targetSize);

        // GameRules color IDs: 1 purple, 2 yellow, 3 green, 4 red, 5 blue, 6 orange.
        String[] colors = {"", "purple", "yellow", "green", "red", "blue", "orange"};
        for (int color = 1; color <= 6; color++) {
            String suffix = colors[color];
            rocketHorizontal[color] = load(context, "rocket_h_" + suffix + ".png", targetSize);
            rocketVertical[color] = load(context, "rocket_v_" + suffix + ".png", targetSize);
            bomb[color] = load(context, "bomb_" + suffix + ".png", targetSize);
        }
        colorBomb = load(context, "color_bomb.png", targetSize);
    }

    private Bitmap load(android.content.Context context, String fileName, int targetSize) {
        File cachedFile = AssetCache.getCachedFile(context, fileName.replace(".png", ".webp"));
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        if (cachedFile != null) {
            BitmapFactory.decodeFile(cachedFile.getAbsolutePath(), bounds);
        } else {
            try (InputStream stream = context.getAssets().open("images/" + fileName)) {
                BitmapFactory.decodeStream(stream, null, bounds);
            } catch (IOException exception) {
                Log.e(TAG, "Could not inspect game image: " + fileName, exception);
                return null;
            }
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            Log.e(TAG, "Invalid game image dimensions: " + fileName);
            return null;
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 1;
        int longestSide = Math.max(bounds.outWidth, bounds.outHeight);
        while (longestSide / (options.inSampleSize * 2) >= targetSize) {
            options.inSampleSize *= 2;
        }
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        options.inScaled = false;

        try {
            Bitmap decoded;
            if (cachedFile != null) {
                decoded = BitmapFactory.decodeFile(cachedFile.getAbsolutePath(), options);
            } else {
                try (InputStream stream = context.getAssets().open("images/" + fileName)) {
                    decoded = BitmapFactory.decodeStream(stream, null, options);
                }
            }
            if (decoded == null) {
                Log.e(TAG, "Unsupported game image: " + fileName);
                return null;
            }
            float scale = targetSize / (float) Math.max(decoded.getWidth(), decoded.getHeight());
            int width = Math.max(1, Math.round(decoded.getWidth() * scale));
            int height = Math.max(1, Math.round(decoded.getHeight() * scale));
            Bitmap scaled = Bitmap.createScaledBitmap(decoded, width, height, true);
            if (scaled != decoded) decoded.recycle();
            return scaled;
        } catch (IOException exception) {
            Log.e(TAG, "Could not load game image: " + fileName, exception);
            return null;
        }
    }
}
