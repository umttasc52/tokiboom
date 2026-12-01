package com.app.tokiboom.game;

import static com.app.tokiboom.game.Constants.cellWidth;

import android.graphics.Bitmap;
import android.util.Log;

/** Creates and caches the six crystal sprites used by the match-three board. */
public class SpriteSheet {
    private static final String TAG = "TokıBoomSpriteSheet";

    public Bitmap candy1;
    public Bitmap candy2;
    public Bitmap candy3;
    public Bitmap candy4;
    public Bitmap candy5;
    public Bitmap candy6;

    public SpriteSheet(android.content.Context context) {
        try {
            candy1 = FantasyGemRenderer.createGem(cellWidth, 1);
            candy2 = FantasyGemRenderer.createGem(cellWidth, 2);
            candy3 = FantasyGemRenderer.createGem(cellWidth, 3);
            candy4 = FantasyGemRenderer.createGem(cellWidth, 4);
            candy5 = FantasyGemRenderer.createGem(cellWidth, 5);
            candy6 = FantasyGemRenderer.createGem(cellWidth, 6);
        } catch (RuntimeException exception) {
            Log.e(TAG, "Could not create game crystal assets", exception);
        }
    }
}
