package com.app.tokiboom.game;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/**
 * Builds the six board gems in the TokıBoom fantasy-crystal art style.
 * The bitmaps are generated once when the game view is created, not per frame.
 */
public final class FantasyGemRenderer {
    private static final int DESIGN_SIZE = 128;
    private static final int[][] PALETTES = {
            {0xFF79152D, 0xFFD51E42, 0xFFFF5B72, 0xFFFFD6DC, 0xFF5C1028},
            {0xFF063B88, 0xFF087DD1, 0xFF40C8FF, 0xFFD7F7FF, 0xFF06295F},
            {0xFF965006, 0xFFE99A12, 0xFFFFD34F, 0xFFFFF4C2, 0xFF713704},
            {0xFF07502F, 0xFF0B9A58, 0xFF49D78A, 0xFFD9FFE9, 0xFF063C28},
            {0xFF45106F, 0xFF8228C5, 0xFFC16AF4, 0xFFF4D9FF, 0xFF31094F},
            {0xFF8A2B09, 0xFFD95A12, 0xFFFFA13D, 0xFFFFE6B4, 0xFF602006}
    };

    private static final float[][] SHAPES = {
            // Ruby: broad octagonal cushion cut.
            {64, 8, 96, 19, 116, 47, 109, 84, 64, 120, 19, 84, 12, 47, 32, 19},
            // Sapphire: tall brilliant-cut diamond.
            {64, 7, 109, 44, 64, 120, 19, 44},
            // Citrine: clipped rectangular emerald cut.
            {38, 8, 90, 8, 118, 36, 118, 90, 90, 118, 38, 118, 10, 90, 10, 36},
            // Emerald: pointed shield cut.
            {64, 6, 96, 20, 118, 57, 97, 98, 64, 120, 31, 98, 10, 57, 32, 20},
            // Amethyst: rounded kite cut.
            {64, 8, 94, 27, 112, 62, 96, 99, 64, 120, 32, 99, 16, 62, 34, 27},
            // Topaz: soft square cushion cut.
            {35, 10, 93, 10, 118, 35, 118, 93, 93, 118, 35, 118, 10, 93, 10, 35}
    };

    private static final int[] GOLD = {
            0xFF6F3508, 0xFFD98A19, 0xFFFFE6A0, 0xFFFFF7D3, 0xFFB96A0D
    };

    private FantasyGemRenderer() {
    }

    public static Bitmap createGem(int size, int colorIndex) {
        if (size <= 0) throw new IllegalArgumentException("Gem size must be positive.");
        if (colorIndex < 1 || colorIndex > PALETTES.length) {
            throw new IllegalArgumentException("Unsupported gem color: " + colorIndex);
        }

        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        float scale = size / (float) DESIGN_SIZE;
        canvas.scale(scale, scale);

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        int[] palette = PALETTES[colorIndex - 1];
        float[] points = SHAPES[colorIndex - 1];
        Path outerPath = createShapePath(points, 1f);
        Path gemPath = createShapePath(points, 0.84f);

        // A faint colored aura keeps the gold frame readable against dark board cells.
        paint.setShader(new RadialGradient(64, 64, 63,
                new int[]{0x3CFFFFFF, 0x18FFFFFF, 0x00000000},
                new float[]{0f, 0.58f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(64, 64, 63, paint);
        paint.setShader(null);

        // Soft shadow under the metal setting.
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(8f);
        paint.setColor(0xB9000612);
        paint.setShadowLayer(7f, 0f, 5f, 0xD9000000);
        canvas.drawPath(outerPath, paint);
        paint.clearShadowLayer();

        // Sculpted gold bezel.
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(18, 8, 106, 121,
                new int[]{GOLD[3], GOLD[2], GOLD[1], GOLD[0], GOLD[4]},
                new float[]{0f, 0.22f, 0.48f, 0.78f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawPath(outerPath, paint);
        paint.setShader(null);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.2f);
        paint.setColor(0xFF6E3609);
        canvas.drawPath(outerPath, paint);

        // The crystal body has a deep lower edge and a bright crown.
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(29, 13, 98, 118,
                new int[]{palette[3], palette[2], palette[1], palette[0]},
                new float[]{0f, 0.24f, 0.62f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawPath(gemPath, paint);
        paint.setShader(null);

        int saveCount = canvas.save();
        canvas.clipPath(gemPath);

        // Broad internal planes create the faceted gemstone appearance.
        paint.setStyle(Paint.Style.FILL);
        float[] insetPoints = insetPoints(points, 0.84f);
        int facetCount = insetPoints.length / 2;
        int[] facets = {
                0x70FFFFFF, 0x25000000, 0x48FFFFFF, 0x30000000,
                0x60FFFFFF, 0x22000000, 0x42FFFFFF, 0x35000000
        };
        for (int i = 0; i < facetCount; i++) {
            int next = (i + 1) % facetCount;
            Path facet = new Path();
            facet.moveTo(64, 62);
            facet.lineTo(insetPoints[i * 2], insetPoints[i * 2 + 1]);
            facet.lineTo(insetPoints[next * 2], insetPoints[next * 2 + 1]);
            facet.close();
            paint.setColor(facets[i % facets.length]);
            canvas.drawPath(facet, paint);
        }

        // A translucent central glow gives the crystal its glass-like depth.
        paint.setShader(new RadialGradient(47, 34, 53,
                new int[]{0xAFFFFFFF, 0x35FFFFFF, 0x00FFFFFF},
                new float[]{0f, 0.42f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(47, 34, 53, paint);
        paint.setShader(null);

        // Fine facet seams.
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.15f);
        paint.setColor(0x78FFFFFF);
        for (int i = 0; i < facetCount; i++) {
            Path seam = new Path();
            seam.moveTo(64, 62);
            seam.lineTo(insetPoints[i * 2], insetPoints[i * 2 + 1]);
            canvas.drawPath(seam, paint);
        }

        // Signature white glints, kept small enough to survive board scaling.
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xEFFFFFFF);
        drawFourPointStar(canvas, 39, 29, 9, 2.2f, paint);
        paint.setColor(0xCFFFFFFF);
        drawFourPointStar(canvas, 91, 39, 5, 1.4f, paint);
        paint.setColor(0x9FFFFFFF);
        canvas.drawCircle(48, 20, 2.1f, paint);
        canvas.restoreToCount(saveCount);

        // Polished inner gold lip and a pair of tiny setting highlights.
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.8f);
        paint.setColor(0xFFFFE9A8);
        canvas.drawPath(gemPath, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFFFF1C7);
        canvas.drawCircle(30, 27, 2.2f, paint);
        paint.setColor(0xFFD98A19);
        canvas.drawCircle(98, 98, 2.1f, paint);

        return bitmap;
    }

    private static Path createShapePath(float[] points, float inset) {
        float[] adjusted = insetPoints(points, inset);
        Path path = new Path();
        path.moveTo(adjusted[0], adjusted[1]);
        for (int i = 2; i < adjusted.length; i += 2) {
            path.lineTo(adjusted[i], adjusted[i + 1]);
        }
        path.close();
        return path;
    }

    private static float[] insetPoints(float[] points, float inset) {
        float[] adjusted = new float[points.length];
        for (int i = 0; i < points.length; i += 2) {
            adjusted[i] = 64f + (points[i] - 64f) * inset;
            adjusted[i + 1] = 64f + (points[i + 1] - 64f) * inset;
        }
        return adjusted;
    }

    private static void drawFourPointStar(Canvas canvas, float centerX, float centerY,
                                          float radius, float innerRadius, Paint paint) {
        Path star = new Path();
        star.moveTo(centerX, centerY - radius);
        star.quadTo(centerX + innerRadius, centerY - innerRadius,
                centerX + radius, centerY);
        star.quadTo(centerX + innerRadius, centerY + innerRadius,
                centerX, centerY + radius);
        star.quadTo(centerX - innerRadius, centerY + innerRadius,
                centerX - radius, centerY);
        star.quadTo(centerX - innerRadius, centerY - innerRadius,
                centerX, centerY - radius);
        star.close();
        canvas.drawPath(star, paint);
    }
}
