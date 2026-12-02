package com.app.tokiboom.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public final class SpriteSheetInstrumentedTest {
    @Test
    public void atlasLoadsAndAllGameplaySpritesCanBeDrawn() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        SpriteSheet sheet = new SpriteSheet(context);

        assertNotNull(sheet.atlas);
        assertEquals(1360, sheet.atlas.getWidth());
        assertEquals(1360, sheet.atlas.getHeight());

        List<SpriteSheet.SpriteRegion> sprites = new ArrayList<>();
        Collections.addAll(sprites,
                sheet.candy1, sheet.candy2, sheet.candy3,
                sheet.candy4, sheet.candy5, sheet.candy6);
        for (int color = 1; color <= 6; color++) {
            sprites.add(sheet.rocketHorizontal[color]);
            sprites.add(sheet.rocketVertical[color]);
            sprites.add(sheet.bomb[color]);
        }
        sprites.add(sheet.colorBomb);
        assertEquals("The runtime atlas must expose all 25 gameplay sprites.", 25, sprites.size());

        final int tileSize = 112;
        Bitmap preview = Bitmap.createBitmap(tileSize * 5, tileSize * 5, Bitmap.Config.ARGB_8888);
        try {
            Canvas canvas = new Canvas(preview);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            for (int index = 0; index < sprites.size(); index++) {
                SpriteSheet.SpriteRegion sprite = sprites.get(index);
                assertNotNull("Missing runtime sprite at index " + index, sprite);
                assertTrue(sprite.width > 0);
                assertTrue(sprite.height > 0);
                int column = index % 5;
                int row = index / 5;
                Rect destination = new Rect(column * tileSize, row * tileSize,
                        (column + 1) * tileSize, (row + 1) * tileSize);
                sheet.draw(canvas, sprite, destination, paint);
            }

            int visibleSamples = 0;
            for (int y = 0; y < preview.getHeight(); y += 4) {
                for (int x = 0; x < preview.getWidth(); x += 4) {
                    if (Color.alpha(preview.getPixel(x, y)) > 0) visibleSamples++;
                }
            }
            assertTrue("Atlas regions rendered only transparent pixels.", visibleSamples > 100);
        } finally {
            preview.recycle();
            sheet.atlas.recycle();
        }
    }
}
