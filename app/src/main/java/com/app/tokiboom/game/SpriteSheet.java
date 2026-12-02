package com.app.tokiboom.game;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;

import java.io.IOException;
import java.io.InputStream;

/** Loads small, cached board-sized sprites from the bundled artwork. */
public class SpriteSheet {
    private static final String TAG = "TokıBoomSpriteSheet";
    private static final int MAX_SPRITE_SIZE = 160;

    public final Bitmap candy1;
    public final Bitmap candy2;
    public final Bitmap candy3;
    public final Bitmap candy4;
    public final Bitmap candy5;
    public final Bitmap candy6;
    public final Bitmap rocketHorizontal;
    public final Bitmap rocketVertical;
    public final Bitmap bomb;
    public final Bitmap colorBomb;

    public SpriteSheet(android.content.Context context) {
        int targetSize = Math.max(64, Math.min(MAX_SPRITE_SIZE,
                Math.round(Constants.cellWidth * 2f)));
        // Keep the numeric color IDs aligned with the canonical gem palette:
        // 1 amethyst (purple), 2 citrine (yellow), 3 emerald (green),
        // 4 ruby (red), 5 sapphire (blue), 6 topaz (orange).
        candy1 = load(context, "gem_amethyst.png", targetSize);
        candy2 = load(context, "gem_citrine.png", targetSize);
        candy3 = load(context, "gem_emerald.png", targetSize);
        candy4 = load(context, "gem_ruby.png", targetSize);
        candy5 = load(context, "gem_sapphire.png", targetSize);
        candy6 = load(context, "gem_topaz.png", targetSize);
        rocketHorizontal = load(context, "special_rocket_horizontal.png", targetSize);
        rocketVertical = load(context, "special_rocket_vertical.png", targetSize);
        bomb = load(context, "special_bomb.png", targetSize);
        colorBomb = load(context, "special_color_bomb.png", targetSize);
    }

    private Bitmap load(android.content.Context context, String fileName, int targetSize) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream stream = context.getAssets().open("images/" + fileName)) {
            BitmapFactory.decodeStream(stream, null, bounds);
        } catch (IOException exception) {
            Log.e(TAG, "Could not inspect game image: " + fileName, exception);
            return null;
        }

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            Log.e(TAG, "Invalid game image dimensions: " + fileName);
            return null;
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 1;
        while (bounds.outWidth / (options.inSampleSize * 2) >= targetSize
                && bounds.outHeight / (options.inSampleSize * 2) >= targetSize) {
            options.inSampleSize *= 2;
        }
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        options.inScaled = false;

        try (InputStream stream = context.getAssets().open("images/" + fileName)) {
            Bitmap decoded = BitmapFactory.decodeStream(stream, null, options);
            if (decoded == null) {
                Log.e(TAG, "Unsupported game image: " + fileName);
                return null;
            }
            Bitmap scaled = Bitmap.createScaledBitmap(decoded, targetSize, targetSize, true);
            if (scaled != decoded) decoded.recycle();
            return scaled;
        } catch (IOException exception) {
            Log.e(TAG, "Could not load game image: " + fileName, exception);
            return null;
        }
    }
}
