package com.app.tokiboom.game;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;

import java.io.IOException;
import java.io.InputStream;

/** Loads and caches the bundled crystal and power-up artwork. */
public class SpriteSheet {
    private static final String TAG = "TokıBoomSpriteSheet";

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
        candy1 = load(context, "gem_ruby.png");
        candy2 = load(context, "gem_sapphire.png");
        candy3 = load(context, "gem_citrine.png");
        candy4 = load(context, "gem_emerald.png");
        candy5 = load(context, "gem_amethyst.png");
        candy6 = load(context, "gem_topaz.png");
        rocketHorizontal = load(context, "special_rocket_horizontal.png");
        rocketVertical = load(context, "special_rocket_vertical.png");
        bomb = load(context, "special_bomb.png");
        colorBomb = load(context, "special_color_bomb.png");
    }

    private Bitmap load(android.content.Context context, String fileName) {
        Bitmap decoded = null;
        try (InputStream stream = context.getAssets().open("images/" + fileName)) {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            // Decode once more below; asset streams cannot be rewound.
        } catch (IOException exception) {
            Log.e(TAG, "Could not open game image: " + fileName, exception);
            return null;
        }

        try (InputStream stream = context.getAssets().open("images/" + fileName)) {
            decoded = BitmapFactory.decodeStream(stream);
        } catch (IOException exception) {
            Log.e(TAG, "Could not decode game image: " + fileName, exception);
            return null;
        }
        if (decoded == null) {
            Log.e(TAG, "Unsupported game image: " + fileName);
            return null;
        }

        int targetSize = Math.max(1, cellWidth);
        Bitmap scaled = Bitmap.createScaledBitmap(decoded, targetSize, targetSize, true);
        if (scaled != decoded) decoded.recycle();
        return scaled;
    }
}
