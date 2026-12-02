package com.app.tokiboom.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.util.Log;

import com.app.tokiboom.util.AssetCache;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;

/**
 * Loads game sprites from the shared texture atlas.
 * The individual cached WebP files remain as a safe fallback during the first test.
 */
public class SpriteSheet {
    private static final String TAG = "TokıBoomSpriteSheet";
    private static final int MAX_SPRITE_SIZE = 160;
    private static final String ATLAS_IMAGE = "tokiboom_game_atlas.webp";
    private static final String ATLAS_METADATA = "tokiboom_game_atlas.json";

    public static final class SpriteRegion {
        public final Rect sourceRect;
        public final Bitmap fallbackBitmap;
        public final int width;
        public final int height;

        private SpriteRegion(Rect sourceRect, Bitmap fallbackBitmap, int width, int height) {
            this.sourceRect = sourceRect;
            this.fallbackBitmap = fallbackBitmap;
            this.width = width;
            this.height = height;
        }
    }

    public final Bitmap atlas;
    public final SpriteRegion candy1, candy2, candy3, candy4, candy5, candy6;
    public final SpriteRegion[] rocketHorizontal = new SpriteRegion[7];
    public final SpriteRegion[] rocketVertical = new SpriteRegion[7];
    public final SpriteRegion[] bomb = new SpriteRegion[7];
    public final SpriteRegion colorBomb;

    public SpriteSheet(Context context) {
        int targetSize = Math.max(64, Math.min(MAX_SPRITE_SIZE,
                Math.round(Constants.cellWidth * 2f)));

        JSONObject metadata = loadMetadata(context);
        Bitmap loadedAtlas = metadata == null ? null : loadAtlas(context, targetSize);
        if (loadedAtlas == null || metadata == null) {
            if (loadedAtlas != null && !loadedAtlas.isRecycled()) loadedAtlas.recycle();
            loadedAtlas = null;
            metadata = null;
            Log.w(TAG, "Sprite atlas unavailable; using the individual cached WebP fallback.");
        }
        atlas = loadedAtlas;

        JSONObject frames = metadata == null ? null : metadata.optJSONObject("frames");
        candy1 = createRegion(context, "gem_amethyst", targetSize, frames, metadata);
        candy2 = createRegion(context, "gem_citrine", targetSize, frames, metadata);
        candy3 = createRegion(context, "gem_emerald", targetSize, frames, metadata);
        candy4 = createRegion(context, "gem_ruby", targetSize, frames, metadata);
        candy5 = createRegion(context, "gem_sapphire", targetSize, frames, metadata);
        candy6 = createRegion(context, "gem_topaz", targetSize, frames, metadata);

        // GameRules color IDs: 1 purple, 2 yellow, 3 green, 4 red, 5 blue, 6 orange.
        String[] colors = {"", "purple", "yellow", "green", "red", "blue", "orange"};
        for (int color = 1; color <= 6; color++) {
            String suffix = colors[color];
            rocketHorizontal[color] = createRegion(context, "rocket_h_" + suffix,
                    targetSize, frames, metadata);
            rocketVertical[color] = createRegion(context, "rocket_v_" + suffix,
                    targetSize, frames, metadata);
            bomb[color] = createRegion(context, "bomb_" + suffix,
                    targetSize, frames, metadata);
        }
        colorBomb = createRegion(context, "color_bomb", targetSize, frames, metadata);
    }

    public void draw(Canvas canvas, SpriteRegion sprite, Rect destination, android.graphics.Paint paint) {
        if (sprite == null) return;
        if (atlas != null && sprite.sourceRect != null) {
            canvas.drawBitmap(atlas, sprite.sourceRect, destination, paint);
        } else if (sprite.fallbackBitmap != null) {
            canvas.drawBitmap(sprite.fallbackBitmap, null, destination, paint);
        }
    }

    private SpriteRegion createRegion(Context context, String key, int targetSize,
                                      JSONObject frames, JSONObject metadata) {
        if (atlas != null && frames != null) {
            JSONObject frame = frames.optJSONObject(key);
            if (frame != null) {
                int x = frame.optInt("x", -1);
                int y = frame.optInt("y", -1);
                int width = frame.optInt("w", 0);
                int height = frame.optInt("h", 0);
                int sourceWidth = metadata.optInt("image_width", 0);
                int sourceHeight = metadata.optInt("image_height", 0);
                if (x >= 0 && y >= 0 && width > 0 && height > 0
                        && sourceWidth > 0 && sourceHeight > 0) {
                    float scaleX = atlas.getWidth() / (float) sourceWidth;
                    float scaleY = atlas.getHeight() / (float) sourceHeight;
                    Rect source = new Rect(
                            Math.round(x * scaleX),
                            Math.round(y * scaleY),
                            Math.round((x + width) * scaleX),
                            Math.round((y + height) * scaleY));
                    if (source.left >= 0 && source.top >= 0
                            && source.right <= atlas.getWidth()
                            && source.bottom <= atlas.getHeight()
                            && source.width() > 0 && source.height() > 0) {
                        return new SpriteRegion(source, null, source.width(), source.height());
                    }
                }
            }
        }

        Bitmap fallback = load(context, key + ".webp", targetSize);
        if (fallback == null) {
            Log.e(TAG, "Sprite is missing from both atlas and fallback cache: " + key);
            return null;
        }
        return new SpriteRegion(null, fallback, fallback.getWidth(), fallback.getHeight());
    }

    private JSONObject loadMetadata(Context context) {
        try (InputStream input = context.getAssets().open(ATLAS_METADATA);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            return new JSONObject(output.toString("UTF-8"));
        } catch (Exception exception) {
            Log.e(TAG, "Could not read sprite atlas metadata.", exception);
            return null;
        }
    }

    private Bitmap loadAtlas(Context context, int targetSize) {
        try (InputStream input = context.getAssets().open(ATLAS_IMAGE)) {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream boundsInput = context.getAssets().open(ATLAS_IMAGE)) {
                BitmapFactory.decodeStream(boundsInput, null, bounds);
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = 1;
            // Keep each source sprite at or above the same target resolution used by the old loader.
            while (256 / (options.inSampleSize * 2) >= targetSize) {
                options.inSampleSize *= 2;
            }
            options.inPreferredConfig = Bitmap.Config.ARGB_8888;
            options.inScaled = false;
            return BitmapFactory.decodeStream(input, null, options);
        } catch (Exception exception) {
            Log.e(TAG, "Could not decode sprite atlas image.", exception);
            return null;
        }
    }

    private Bitmap load(Context context, String fileName, int targetSize) {
        File cachedFile = AssetCache.getCachedFile(context, fileName);
        if (cachedFile == null) {
            Log.e(TAG, "Fallback game image is missing from cache: " + fileName);
            return null;
        }

        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(cachedFile.getAbsolutePath(), bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            Log.e(TAG, "Invalid fallback game image dimensions: " + fileName);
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

        Bitmap decoded = BitmapFactory.decodeFile(cachedFile.getAbsolutePath(), options);
        if (decoded == null) {
            Log.e(TAG, "Unsupported fallback game image: " + fileName);
            return null;
        }

        float scale = targetSize / (float) Math.max(decoded.getWidth(), decoded.getHeight());
        int width = Math.max(1, Math.round(decoded.getWidth() * scale));
        int height = Math.max(1, Math.round(decoded.getHeight() * scale));
        Bitmap scaled = Bitmap.createScaledBitmap(decoded, width, height, true);
        if (scaled != decoded) decoded.recycle();
        return scaled;
    }
}
