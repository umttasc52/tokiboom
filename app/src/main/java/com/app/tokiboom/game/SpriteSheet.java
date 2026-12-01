package com.app.tokiboom.game;

import static com.app.tokiboom.game.Constants.cellWidth;
import static com.app.tokiboom.game.Constants.screenWidth;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;

import java.io.IOException;
import java.io.InputStream;

public class SpriteSheet {
    private static final String TAG = "TokıBoomSpriteSheet";

    public Bitmap topBG;
    public Bitmap bottomBG;
    public Bitmap bg_middle;
    public Bitmap candy1;
    public Bitmap candy2;
    public Bitmap candy3;
    public Bitmap candy4;
    public Bitmap candy5;
    public Bitmap candy6;

    public SpriteSheet(android.content.Context context) {
        AssetManager assets = context.getAssets();
        try {
            topBG = loadScaled(assets, "playbg_top.png", screenWidth, cellWidth * 5);

            Bitmap bottomSource = loadBitmap(assets, "playbg_bottom.png");
            bottomBG = Bitmap.createScaledBitmap(
                    bottomSource, screenWidth, bottomSource.getHeight(), false);
            recycleIfReplaced(bottomSource, bottomBG);

            bg_middle = loadScaled(assets, "bg_middle.png", screenWidth, cellWidth * 9);
            // Generate the board gems once at the current cell size.
            // GameView reuses these bitmaps for every frame.
            candy1 = FantasyGemRenderer.createGem(cellWidth, 1);
            candy2 = FantasyGemRenderer.createGem(cellWidth, 2);
            candy3 = FantasyGemRenderer.createGem(cellWidth, 3);
            candy4 = FantasyGemRenderer.createGem(cellWidth, 4);
            candy5 = FantasyGemRenderer.createGem(cellWidth, 5);
            candy6 = FantasyGemRenderer.createGem(cellWidth, 6);
        } catch (IOException | RuntimeException exception) {
            Log.e(TAG, "Could not load game image assets", exception);
        }
    }

    private static Bitmap loadBitmap(AssetManager assets, String name) throws IOException {
        try (InputStream input = assets.open(name)) {
            Bitmap bitmap = BitmapFactory.decodeStream(input);
            if (bitmap == null) throw new IOException("Invalid bitmap asset: " + name);
            return bitmap;
        }
    }

    private static Bitmap loadScaled(AssetManager assets, String name,
                                     int width, int height) throws IOException {
        Bitmap source = loadBitmap(assets, name);
        Bitmap scaled = Bitmap.createScaledBitmap(source, width, height, false);
        recycleIfReplaced(source, scaled);
        return scaled;
    }

    private static void recycleIfReplaced(Bitmap source, Bitmap result) {
        if (source != null && source != result && !source.isRecycled()) source.recycle();
    }
}
