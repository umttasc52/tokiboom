package com.app.tokiboom.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.util.Log;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/**
 * Loads gameplay sprites from the bundled texture atlas in app/src/main/assets/game/atlas.
 * All gameplay sprites are required to be present in the atlas; loose-file fallbacks are not used.
 */
public class SpriteSheet {
    private static final String TAG = "TokıBoomSpriteSheet";
    private static final String ATLAS_IMAGE =
            "game/atlas/tokiboom_game_atlas.webp";
    private static final String ATLAS_METADATA =
            "game/atlas/tokiboom_game_atlas.json";
    private static final Object ATLAS_LOCK = new Object();
    // The atlas is immutable and shared by every game session in this app process.
    // Keeping one decoded copy avoids repeating asset I/O and a 1360x1360 bitmap decode.
    private static volatile Bitmap sharedAtlas;

    public static final class SpriteRegion {
        public final Rect sourceRect;
        public final int width;
        public final int height;

        private SpriteRegion(Rect sourceRect) {
            this.sourceRect = sourceRect;
            this.width = sourceRect.width();
            this.height = sourceRect.height();
        }
    }

    public final Bitmap atlas;
    public final SpriteRegion candy1, candy2, candy3, candy4, candy5, candy6;
    public final SpriteRegion[] rocketHorizontal = new SpriteRegion[7];
    public final SpriteRegion[] rocketVertical = new SpriteRegion[7];
    public final SpriteRegion[] bomb = new SpriteRegion[7];
    public final SpriteRegion colorBomb;

    public SpriteSheet(Context context) {
        JSONObject metadata = loadMetadata(context);
        if (metadata == null) {
            throw new IllegalStateException("Could not load bundled gameplay atlas metadata.");
        }

        JSONObject frames = metadata.optJSONObject("frames");
        int sourceWidth = metadata.optInt("image_width", 0);
        int sourceHeight = metadata.optInt("image_height", 0);
        if (frames == null || sourceWidth <= 0 || sourceHeight <= 0) {
            throw new IllegalStateException("Gameplay atlas metadata is missing dimensions or frames.");
        }

        Bitmap loadedAtlas = loadAtlas(context);
        if (loadedAtlas == null) {
            throw new IllegalStateException("Could not decode bundled gameplay atlas image.");
        }
        if (loadedAtlas.getWidth() != sourceWidth || loadedAtlas.getHeight() != sourceHeight) {
            int actualWidth = loadedAtlas.getWidth();
            int actualHeight = loadedAtlas.getHeight();
            loadedAtlas.recycle();
            throw new IllegalStateException("Gameplay atlas size does not match metadata: "
                    + actualWidth + "x" + actualHeight + " instead of "
                    + sourceWidth + "x" + sourceHeight + ".");
        }
        atlas = loadedAtlas;

        candy1 = createRegion(frames, "gem_amethyst", sourceWidth, sourceHeight);
        candy2 = createRegion(frames, "gem_citrine", sourceWidth, sourceHeight);
        candy3 = createRegion(frames, "gem_emerald", sourceWidth, sourceHeight);
        candy4 = createRegion(frames, "gem_ruby", sourceWidth, sourceHeight);
        candy5 = createRegion(frames, "gem_sapphire", sourceWidth, sourceHeight);
        candy6 = createRegion(frames, "gem_topaz", sourceWidth, sourceHeight);

        // GameRules color IDs: 1 purple, 2 yellow, 3 green, 4 red, 5 blue, 6 orange.
        String[] colors = {"", "purple", "yellow", "green", "red", "blue", "orange"};
        for (int color = 1; color <= 6; color++) {
            String suffix = colors[color];
            rocketHorizontal[color] = createRegion(frames, "rocket_h_" + suffix,
                    sourceWidth, sourceHeight);
            rocketVertical[color] = createRegion(frames, "rocket_v_" + suffix,
                    sourceWidth, sourceHeight);
            bomb[color] = createRegion(frames, "bomb_" + suffix, sourceWidth, sourceHeight);
        }
        colorBomb = createRegion(frames, "color_bomb", sourceWidth, sourceHeight);
    }

    public void draw(Canvas canvas, SpriteRegion sprite, Rect destination,
                     android.graphics.Paint paint) {
        if (sprite != null) {
            canvas.drawBitmap(atlas, sprite.sourceRect, destination, paint);
        }
    }

    private SpriteRegion createRegion(JSONObject frames, String key,
                                       int sourceWidth, int sourceHeight) {
        JSONObject frame = frames.optJSONObject(key);
        if (frame == null) {
            throw new IllegalStateException("Gameplay atlas is missing required sprite: " + key);
        }

        int x = frame.optInt("x", -1);
        int y = frame.optInt("y", -1);
        int width = frame.optInt("w", 0);
        int height = frame.optInt("h", 0);
        long right = (long) x + width;
        long bottom = (long) y + height;
        if (x < 0 || y < 0 || width <= 0 || height <= 0
                || right > sourceWidth || bottom > sourceHeight) {
            throw new IllegalStateException("Gameplay atlas contains invalid bounds for sprite: " + key);
        }

        return new SpriteRegion(new Rect(x, y, (int) right, (int) bottom));
    }

    private JSONObject loadMetadata(Context context) {
        try (InputStream input = context.getAssets().open(ATLAS_METADATA);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            return new JSONObject(output.toString("UTF-8"));
        } catch (Exception exception) {
            Log.e(TAG, "Could not read gameplay atlas metadata from " + ATLAS_METADATA, exception);
            return null;
        }
    }

    private Bitmap loadAtlas(Context context) {
        Bitmap cached = sharedAtlas;
        if (cached != null && !cached.isRecycled()) return cached;

        synchronized (ATLAS_LOCK) {
            cached = sharedAtlas;
            if (cached != null && !cached.isRecycled()) return cached;

            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inPreferredConfig = Bitmap.Config.ARGB_8888;
            options.inScaled = false;
            try (InputStream input = context.getAssets().open(ATLAS_IMAGE)) {
                Bitmap bitmap = BitmapFactory.decodeStream(input, null, options);
                if (bitmap == null) {
                    Log.e(TAG, "Android could not decode the gameplay atlas image: " + ATLAS_IMAGE);
                    return null;
                }
                sharedAtlas = bitmap;
                return bitmap;
            } catch (Exception exception) {
                Log.e(TAG, "Could not load gameplay atlas image from " + ATLAS_IMAGE, exception);
                return null;
            }
        }
    }
}
