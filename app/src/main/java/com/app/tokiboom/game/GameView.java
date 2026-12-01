package com.app.tokiboom.game;

import static com.app.tokiboom.game.Constants.cellWidth;
import static com.app.tokiboom.game.Constants.drawX;
import static com.app.tokiboom.game.Constants.drawY;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.LinearGradient;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import androidx.annotation.NonNull;

import com.app.tokiboom.R;
import com.app.tokiboom.activities.GameActivity;
import com.app.tokiboom.activities.GameOverActivity;

import org.json.JSONArray;

public class GameView extends SurfaceView implements SurfaceHolder.Callback {
    public DrawThread thread;
    public SpriteSheet spriteSheet;
    public static int userPoints;

    private final GameRules rules;
    private final int[][] boardFrame = new int[GameRules.SIZE][GameRules.SIZE];
    private final JSONArray moveHistory = new JSONArray();
    private volatile boolean resultScreenOpened;
    private boolean trackingTouch;
    private float touchStartX;
    private float touchStartY;
    private volatile int[][][] animationFrames;
    private int animationFrameIndex;
    private long animationFrameStartedAt;
    private volatile boolean isAnimating;
    private volatile String pendingResultStatus;
    private volatile boolean surfaceAvailable;
    private volatile boolean renderingEnabled = true;
    private volatile int comboDisplayCount;
    private long comboDisplayStartedAt;
    private final Bitmap fantasyBackground;
    private final Rect backgroundSourceRect = new Rect();
    private final Rect backgroundDestinationRect = new Rect();
    private final Rect candyDestinationRect = new Rect();
    private final Paint backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint candyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint effectPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path specialPath = new Path();
    private final Shader specialGoldShader = new LinearGradient(22, 18, 106, 110,
            new int[]{0xFFFFF6C9, 0xFFFFD05A, 0xFFB86A12},
            null, Shader.TileMode.CLAMP);
    private final Shader specialSapphireShader = new RadialGradient(58, 55, 25,
            new int[]{0xFFFFFFFF, 0xFF66DFFF, 0xFF0755A8},
            null, Shader.TileMode.CLAMP);
    private final Shader specialBombShader = new RadialGradient(49, 43, 58,
            new int[]{0xFFFFF4B6, 0xFFFFB52E, 0xFFDF4D16},
            null, Shader.TileMode.CLAMP);
    private final Shader specialRainbowShader = new SweepGradient(64, 64,
            new int[]{Color.RED, 0xFFFFB52E, Color.YELLOW, Color.GREEN,
                    Color.CYAN, Color.BLUE, Color.MAGENTA, Color.RED},
            null);
    private final Shader specialColorCoreShader = new RadialGradient(57, 54, 35,
            new int[]{Color.WHITE, 0xFFFFF1B9, 0xFFFFB62C},
            null, Shader.TileMode.CLAMP);

    public GameView(Context context, long seed, int targetScore, int maxMoves) {
        super(context);
        fantasyBackground = loadBackground(context);
        rules = new GameRules(seed, targetScore, maxMoves);
        syncBoardFrame();
        spriteSheet = new SpriteSheet(context);
        getHolder().addCallback(this);
        thread = new DrawThread(this);
    }

    private Bitmap loadBackground(Context context) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeResource(context.getResources(), R.drawable.tokiboom_world_background, bounds);
        int targetWidth = Math.max(1, context.getResources().getDisplayMetrics().widthPixels);
        int targetHeight = Math.max(1, context.getResources().getDisplayMetrics().heightPixels);
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 1;
        while (bounds.outWidth / (options.inSampleSize * 2) >= targetWidth
                && bounds.outHeight / (options.inSampleSize * 2) >= targetHeight) {
            options.inSampleSize *= 2;
        }
        options.inPreferredConfig = Bitmap.Config.RGB_565;
        return BitmapFactory.decodeResource(context.getResources(),
                R.drawable.tokiboom_world_background, options);
    }

    private void syncBoardFrame() {
        int[][] currentBoard = rules.getBoard();
        for (int row = 0; row < GameRules.SIZE; row++) {
            System.arraycopy(currentBoard[row], 0, boardFrame[row], 0, GameRules.SIZE);
        }
    }

    /** GameRules resolves the move immediately; this loop only animates its recorded visual states. */
    public void update() {
        if (!isAnimating || animationFrames == null) return;
        long now = System.nanoTime();
        long duration = currentAnimationDurationNanos();
        if (now - animationFrameStartedAt < duration) return;

        animationFrameIndex++;
        animationFrameStartedAt = now;
        if (animationFrameIndex >= animationFrames.length - 1) {
            isAnimating = false;
            animationFrames = null;
            final String result = pendingResultStatus;
            if (result != null) post(() -> {
                pendingResultStatus = null;
                showGameResult(result);
            });
        }
    }

    private long currentAnimationDurationNanos() {
        if (animationFrames == null || animationFrameIndex + 1 >= animationFrames.length) {
            return 120_000_000L;
        }
        int[][] next = animationFrames[animationFrameIndex + 1];
        for (int[] row : next) {
            for (int color : row) {
                if (color == 0) return 240_000_000L;
            }
        }
        return 190_000_000L;
    }

    @Override
    public synchronized void surfaceCreated(@NonNull SurfaceHolder holder) {
        surfaceAvailable = true;
        startDrawThreadIfNeeded();
    }

    private synchronized void startDrawThreadIfNeeded() {
        if (!surfaceAvailable || !renderingEnabled || (thread != null && thread.isAlive())) return;
        thread = new DrawThread(this);
        thread.setRunning(true);
        thread.start();
    }

    public synchronized void pauseRendering() {
        renderingEnabled = false;
        stopDrawThread();
    }

    public synchronized void resumeRendering() {
        renderingEnabled = true;
        startDrawThreadIfNeeded();
    }

    private synchronized void stopDrawThread() {
        final DrawThread oldThread = thread;
        if (oldThread == null) return;
        oldThread.setRunning(false);

        // Wait off the UI thread, then restart only if both Activity and Surface are active.
        Thread cleanupThread = new Thread(() -> {
            boolean interrupted = false;
            while (oldThread.isAlive()) {
                try {
                    oldThread.join();
                } catch (InterruptedException e) {
                    interrupted = true;
                    oldThread.setRunning(false);
                }
            }
            if (interrupted) Thread.currentThread().interrupt();
            post(() -> {
                synchronized (GameView.this) {
                    if (thread == oldThread) thread = null;
                    startDrawThreadIfNeeded();
                }
            });
        }, "TokıBoomSurfaceCleanup");
        cleanupThread.setDaemon(true);
        cleanupThread.start();
    }

    @Override
    public void surfaceChanged(@NonNull SurfaceHolder holder, int format, int width, int height) {
    }

    @Override
    public synchronized void surfaceDestroyed(@NonNull SurfaceHolder holder) {
        surfaceAvailable = false;
        stopDrawThread();
    }

    @Override
    public void draw(Canvas canvas) {
        super.draw(canvas);

        Paint paint = linePaint;
        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(255);
        if (fantasyBackground != null && getWidth() > 0 && getHeight() > 0) {
    float scale = Math.max(getWidth() / (float) fantasyBackground.getWidth(),
            getHeight() / (float) fantasyBackground.getHeight());
    float sourceWidth = getWidth() / scale;
    float sourceHeight = getHeight() / scale;
    int sourceLeft = Math.max(0, Math.round((fantasyBackground.getWidth() - sourceWidth) / 2f));
    int sourceTop = Math.max(0, Math.round((fantasyBackground.getHeight() - sourceHeight) / 2f));
    backgroundSourceRect.set(sourceLeft, sourceTop,
            Math.min(fantasyBackground.getWidth(), Math.round(sourceLeft + sourceWidth)),
            Math.min(fantasyBackground.getHeight(), Math.round(sourceTop + sourceHeight)));
    backgroundDestinationRect.set(0, 0, getWidth(), getHeight());
    canvas.drawBitmap(fantasyBackground, backgroundSourceRect, backgroundDestinationRect, backgroundPaint);
    paint.setColor(0x080E3C9B);
    canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
} else {
            paint.setShader(new LinearGradient(0f, 0f, 0f, getHeight(),
                    new int[]{0xFF376CC1, 0xFF536CB6, 0xFF254982},
                    null, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
            paint.setShader(null);
        }
        paint.setShader(null);
        drawAmbientAtmosphere(canvas);

        float boardPadding = Math.max(5f, cellWidth * 0.13f);
        float boardLeft = drawX - boardPadding;
        float boardTop = drawY - boardPadding;
        float boardRight = drawX + cellWidth * GameRules.SIZE + boardPadding;
        float boardBottom = drawY + cellWidth * GameRules.SIZE + boardPadding;

        // A warm gold setting makes the board feel like a crystal game board.
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(boardLeft, boardTop, boardRight, boardBottom,
                new int[]{0xFFB8A5FF, 0xFF673DE0, 0xFF28146E},
                null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(boardLeft - 3f, boardTop - 3f, boardRight + 3f, boardBottom + 3f,
                cellWidth * 0.22f, cellWidth * 0.22f, paint);
        paint.setShader(null);
        paint.setColor(0xF20A1642);
        canvas.drawRoundRect(boardLeft, boardTop, boardRight, boardBottom,
                cellWidth * 0.19f, cellWidth * 0.19f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1.5f, cellWidth * 0.025f));
        paint.setColor(0xCCB9A5FF);
        canvas.drawRoundRect(boardLeft + 1f, boardTop + 1f, boardRight - 1f, boardBottom - 1f,
                cellWidth * 0.18f, cellWidth * 0.18f, paint);
        paint.setStyle(Paint.Style.FILL);

        float cellInset = Math.max(1.5f, cellWidth * 0.035f);
        float cellRadius = cellWidth * 0.075f;
        for (int row = 0; row < GameRules.SIZE; row++) {
            for (int column = 0; column < GameRules.SIZE; column++) {
                float left = drawX + column * cellWidth + cellInset;
                float top = drawY + row * cellWidth + cellInset;
                float right = drawX + (column + 1) * cellWidth - cellInset;
                float bottom = drawY + (row + 1) * cellWidth - cellInset;
                paint.setColor(((row + column) & 1) == 0 ? 0xFF142B62 : 0xFF0D214F);
                canvas.drawRoundRect(left, top, right, bottom,
                        cellRadius, cellRadius, paint);
            }
        }

        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(0x887BA8FF);
        paint.setStrokeWidth(Math.max(1f, cellWidth * 0.018f));
        for (int row = 0; row <= GameRules.SIZE; row++) {
            float y = drawY + row * cellWidth;
            canvas.drawLine(drawX, y, drawX + cellWidth * GameRules.SIZE, y, paint);
        }
        for (int column = 0; column <= GameRules.SIZE; column++) {
            float x = drawX + column * cellWidth;
            canvas.drawLine(x, drawY, x, drawY + cellWidth * GameRules.SIZE, paint);
        }
        paint.setShader(null);
        if (isAnimating && animationFrames != null && animationFrameIndex + 1 < animationFrames.length) {
            float progress = Math.min(1f, (System.nanoTime() - animationFrameStartedAt)
                    / (float) currentAnimationDurationNanos());
            drawAnimationTransition(canvas, animationFrames[animationFrameIndex],
                    animationFrames[animationFrameIndex + 1], progress);
        } else {
            drawBoardFrame(canvas, boardFrame, 255);
        }
        drawComboOverlay(canvas);
    }

    private void drawComboOverlay(Canvas canvas) {
        int combo = comboDisplayCount;
        if (combo < 2) return;
        float elapsed = (System.nanoTime() - comboDisplayStartedAt) / 1_000_000_000f;
        if (elapsed >= 1.35f) {
            comboDisplayCount = 0;
            return;
        }

        float entrance = Math.min(1f, elapsed / 0.20f);
        float pop = 1f + (float) Math.sin(entrance * Math.PI) * 0.22f;
        float fade = elapsed <= 0.92f ? 1f : Math.max(0f, (1.35f - elapsed) / 0.43f);
        float centerX = drawX + cellWidth * GameRules.SIZE / 2f;
        float centerY = drawY + cellWidth * GameRules.SIZE / 2f;
        Paint paint = effectPaint;
        paint.setShader(null);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(android.graphics.Typeface.create("sans-serif-black", android.graphics.Typeface.BOLD));
        paint.setTextSize(cellWidth * 0.78f);
        paint.setStyle(Paint.Style.FILL);
        paint.setShadowLayer(cellWidth * 0.16f, 0f, cellWidth * 0.035f, 0xFFFFA51F);
        paint.setColor(0xFFFFF4C5);
        paint.setAlpha(Math.round(255f * fade));

        canvas.save();
        canvas.scale(pop, pop, centerX, centerY);
        String label = "COMBO x" + combo;
        canvas.drawText(label, centerX, centerY, paint);
        paint.clearShadowLayer();
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1.5f, cellWidth * 0.035f));
        paint.setColor(0xFFFF9B25);
        paint.setAlpha(Math.round(245f * fade));
        canvas.drawText(label, centerX, centerY, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setTextSize(cellWidth * 0.20f);
        paint.setColor(0xFFFFFFFF);
        paint.setAlpha(Math.round(220f * fade));
        paint.setShadowLayer(cellWidth * 0.08f, 0f, 0f, 0xFF65DFFF);
        canvas.drawText("CHAIN REACTION!", centerX, centerY + cellWidth * 0.34f, paint);
        paint.clearShadowLayer();
        canvas.restore();
        paint.setAlpha(255);
        paint.setTextAlign(Paint.Align.LEFT);
    }

    private void drawAmbientAtmosphere(Canvas canvas) {
        Paint paint = linePaint;
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new RadialGradient(getWidth() * 0.18f, getHeight() * 0.30f,
                getWidth() * 0.58f,
                new int[]{0x443F72D8, 0x163C55A0, 0x003C55A0},
                new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(getWidth() * 0.18f, getHeight() * 0.30f,
                getWidth() * 0.58f, paint);
        paint.setShader(new RadialGradient(getWidth() * 0.84f, getHeight() * 0.78f,
                getWidth() * 0.48f,
                new int[]{0x3326BFAE, 0x1026BFAE, 0x0026BFAE},
                null, Shader.TileMode.CLAMP));
        canvas.drawCircle(getWidth() * 0.84f, getHeight() * 0.78f,
                getWidth() * 0.48f, paint);
        paint.setShader(null);

        for (int i = 0; i < 34; i++) {
            float x = (i * 97f + 31f) % Math.max(1, getWidth());
            float y = (i * 173f + 47f) % Math.max(1, getHeight());
            if (x > drawX - cellWidth && x < drawX + cellWidth * GameRules.SIZE
                    && y > drawY - cellWidth && y < drawY + cellWidth * GameRules.SIZE) {
                continue;
            }
            paint.setColor(i % 4 == 0 ? 0xAAFFE8A5 : 0x5579CFFF);
            float radius = i % 5 == 0 ? 2.4f : 1.3f;
            canvas.drawCircle(x, y, radius, paint);
            if (i % 7 == 0) {
                canvas.drawLine(x - 5f, y, x + 5f, y, paint);
                canvas.drawLine(x, y - 5f, x, y + 5f, paint);
            }
        }

        float lowerY = Math.min(getHeight() - 105f,
                drawY + cellWidth * GameRules.SIZE + 118f);
        drawAmbientGem(canvas, getWidth() * 0.13f, lowerY, cellWidth * 0.43f, 0xFF36B8F4);
        drawAmbientGem(canvas, getWidth() * 0.87f, lowerY + 34f, cellWidth * 0.34f, 0xFFB978F0);
    }

    private void drawAmbientGem(Canvas canvas, float centerX, float centerY, float size, int color) {
        Path gem = new Path();
        gem.moveTo(centerX, centerY - size);
        gem.lineTo(centerX + size * 0.72f, centerY - size * 0.28f);
        gem.lineTo(centerX + size * 0.52f, centerY + size * 0.62f);
        gem.lineTo(centerX, centerY + size);
        gem.lineTo(centerX - size * 0.52f, centerY + size * 0.62f);
        gem.lineTo(centerX - size * 0.72f, centerY - size * 0.28f);
        gem.close();
        Paint paint = effectPaint;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        paint.setAlpha(38);
        canvas.drawPath(gem, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2f);
        paint.setColor(0x66D8E8FF);
        canvas.drawPath(gem, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(255);
    }

    private void drawAnimationTransition(Canvas canvas, int[][] from, int[][] to, float progress) {
        boolean hasEmptyTarget = false;
        boolean hasEmptySource = false;
        for (int row = 0; row < GameRules.SIZE; row++) {
            for (int column = 0; column < GameRules.SIZE; column++) {
                hasEmptyTarget |= to[row][column] == 0;
                hasEmptySource |= from[row][column] == 0;
            }
        }

        if (hasEmptyTarget) {
            // Matched candies shrink and fade before the refill begins.
            for (int row = 0; row < GameRules.SIZE; row++) {
                for (int column = 0; column < GameRules.SIZE; column++) {
                    int color = from[row][column];
                    if (color == 0) continue;
                    float centerX = drawX + column * cellWidth + cellWidth / 2f;
                    float centerY = drawY + row * cellWidth + cellWidth / 2f;
                    float eased = progress * progress * (3f - 2f * progress);
                    float scale = to[row][column] == 0
                            ? Math.max(0f, 1f - eased + (float) Math.sin(progress * Math.PI) * 0.10f)
                            : 1f;
                    int alpha = to[row][column] == 0 ? Math.round(255f * (1f - eased)) : 255;
                    canvas.save();
                    if (to[row][column] == 0) {
                        canvas.rotate(progress * 32f, centerX, centerY);
                    }
                    canvas.scale(scale, scale, centerX, centerY);
                    drawCandy(canvas, color, (int) (drawX + column * cellWidth),
                            (int) (drawY + row * cellWidth), alpha);
                    canvas.restore();
                    if (to[row][column] == 0) {
                        drawMatchBurst(canvas, color, row, column, progress);
                    }
                }
            }
            return;
        }

        if (hasEmptySource) {
            // Existing candies fall to their stable gravity destinations; new ones enter above the board.
            for (int column = 0; column < GameRules.SIZE; column++) {
                int emptyCount = 0;
                for (int row = 0; row < GameRules.SIZE; row++) {
                    if (from[row][column] == 0) emptyCount++;
                }
                int oldIndex = 0;
                for (int row = 0; row < GameRules.SIZE; row++) {
                    int color = from[row][column];
                    if (color == 0) continue;
                    int destinationRow = emptyCount + oldIndex++;
                    float y = drawY + (row + (destinationRow - row) * progress) * cellWidth;
                    drawCandy(canvas, color, (int) (drawX + column * cellWidth), (int) y, 255);
                }
                for (int row = 0; row < emptyCount; row++) {
                    float startY = drawY - (emptyCount - row) * cellWidth;
                    float y = startY + (drawY + row * cellWidth - startY) * progress;
                    drawCandy(canvas, to[row][column], (int) (drawX + column * cellWidth), (int) y, 255);
                }
            }
            return;
        }

        // Adjacent swap (or swap-back when no match is made).
        boolean[][] changed = new boolean[GameRules.SIZE][GameRules.SIZE];
        for (int row = 0; row < GameRules.SIZE; row++) {
            for (int column = 0; column < GameRules.SIZE; column++) {
                changed[row][column] = from[row][column] != to[row][column];
            }
        }
        boolean drewSwap = false;
        for (int row = 0; row < GameRules.SIZE; row++) {
            for (int column = 0; column < GameRules.SIZE; column++) {
                if (!changed[row][column]) {
                    drawCandy(canvas, from[row][column], (int) (drawX + column * cellWidth),
                            (int) (drawY + row * cellWidth), 255);
                    continue;
                }
                int destinationRow = -1;
                int destinationColumn = -1;
                for (int otherRow = 0; otherRow < GameRules.SIZE; otherRow++) {
                    for (int otherColumn = 0; otherColumn < GameRules.SIZE; otherColumn++) {
                        if ((otherRow != row || otherColumn != column)
                                && changed[otherRow][otherColumn]
                                && to[otherRow][otherColumn] == from[row][column]) {
                            destinationRow = otherRow;
                            destinationColumn = otherColumn;
                        }
                    }
                }
                if (destinationRow >= 0) {
                    float x = drawX + (column + (destinationColumn - column) * progress) * cellWidth;
                    float y = drawY + (row + (destinationRow - row) * progress) * cellWidth;
                    drawCandy(canvas, from[row][column], (int) x, (int) y, 255);
                    drewSwap = true;
                }
            }
        }
        if (!drewSwap) drawBoardFrame(canvas, to, 255);
    }


    private void drawMatchBurst(Canvas canvas, int tile, int row, int column, float progress) {
        float centerX = drawX + column * cellWidth + cellWidth / 2f;
        float centerY = drawY + row * cellWidth + cellWidth / 2f;
        int candyColor;
        switch (tile % 10) {
            case 1: candyColor = Color.rgb(235, 55, 75); break;
            case 2: candyColor = Color.rgb(45, 155, 255); break;
            case 3: candyColor = Color.rgb(255, 195, 35); break;
            case 4: candyColor = Color.rgb(45, 220, 105); break;
            case 5: candyColor = Color.rgb(190, 75, 255); break;
            case 6: candyColor = Color.rgb(255, 125, 35); break;
            default: candyColor = Color.WHITE;
        }

        // Premium crystal release: a bright flash, layered shock rings and flying shards.
        float eased = progress * progress * (3f - 2f * progress);
        float fade = 1f - eased;
        Paint effect = effectPaint;
        effect.setShader(null);
        effect.setStrokeCap(Paint.Cap.ROUND);
        effect.setStrokeJoin(Paint.Join.ROUND);

        effect.setStyle(Paint.Style.STROKE);
        effect.setStrokeWidth(Math.max(2f, cellWidth * 0.065f));
        effect.setColor(0xFFFFD66E);
        effect.setAlpha(Math.round(230f * fade));
        canvas.drawCircle(centerX, centerY,
                cellWidth * (0.16f + 0.62f * eased), effect);

        effect.setStrokeWidth(Math.max(1.2f, cellWidth * 0.025f));
        effect.setColor(Color.WHITE);
        effect.setAlpha(Math.round(210f * fade));
        canvas.drawCircle(centerX, centerY,
                cellWidth * (0.10f + 0.42f * eased), effect);

        // Eight radiant spokes make the first instant of a match feel explosive.
        effect.setStrokeWidth(Math.max(1f, cellWidth * 0.022f));
        for (int ray = 0; ray < 8; ray++) {
            double angle = Math.PI * 2d * ray / 8d + progress * 0.22d;
            float inner = cellWidth * (0.20f + 0.12f * eased);
            float outer = cellWidth * (0.34f + 0.52f * eased);
            effect.setColor(ray % 2 == 0 ? 0xFFFFF4C7 : 0xFFFFB7F2);
            effect.setAlpha(Math.round(210f * fade));
            canvas.drawLine(centerX + (float) Math.cos(angle) * inner,
                    centerY + (float) Math.sin(angle) * inner,
                    centerX + (float) Math.cos(angle) * outer,
                    centerY + (float) Math.sin(angle) * outer, effect);
        }

        // Sixteen faceted splinters spiral outward in the matched gem's own color.
        effect.setStyle(Paint.Style.FILL);
        for (int particle = 0; particle < 16; particle++) {
            double angle = Math.PI * 2d * particle / 16d
                    + ((row * 7 + column * 3) % 9) * 0.11d
                    + progress * (particle % 2 == 0 ? 0.75d : -0.55d);
            float travel = cellWidth * (0.16f + 0.70f * eased);
            float px = centerX + (float) Math.cos(angle) * travel;
            float py = centerY + (float) Math.sin(angle) * travel;
            float shardSize = Math.max(1.2f,
                    cellWidth * 0.085f * (1f - progress * 0.72f));
            effect.setColor(particle % 4 == 0 ? 0xFFFFE9A8
                    : particle % 4 == 1 ? Color.WHITE
                    : particle % 4 == 2 ? candyColor : 0xFFFF9FE8);
            effect.setAlpha(Math.round(255f * fade));

            canvas.save();
            canvas.translate(px, py);
            canvas.rotate(35f + particle * 23f + progress * 150f);
            canvas.drawRoundRect(-shardSize * 0.48f, -shardSize,
                    shardSize * 0.48f, shardSize, shardSize * 0.22f,
                    shardSize * 0.22f, effect);
            canvas.restore();
        }

        // A four-point star flare collapses into the center as the crystal disappears.
        effect.setColor(Color.WHITE);
        effect.setAlpha(Math.round(245f * fade));
        float flare = Math.max(1f, cellWidth * (0.12f + 0.20f * (1f - progress)));
        effect.setStyle(Paint.Style.STROKE);
        effect.setStrokeWidth(Math.max(1.3f, cellWidth * 0.03f));
        canvas.drawLine(centerX - flare, centerY, centerX + flare, centerY, effect);
        canvas.drawLine(centerX, centerY - flare, centerX, centerY + flare, effect);
        effect.setStyle(Paint.Style.FILL);
        canvas.drawCircle(centerX, centerY, Math.max(1f, cellWidth * 0.045f * fade), effect);
        effect.setAlpha(255);
    }

    private void drawBoardFrame(Canvas canvas, int[][] colors, int alpha) {
        for (int row = 0; row < GameRules.SIZE; row++) {
            for (int column = 0; column < GameRules.SIZE; column++) {
                drawCandy(canvas, colors[row][column], (int) (drawX + column * cellWidth),
                        (int) (drawY + row * cellWidth), alpha);
            }
        }
    }

    private void drawCandy(Canvas canvas, int tile, int x, int y, int alpha) {
        if (tile <= 0 || alpha <= 0) return;
        int color = tile % 10;
        int specialType = tile / 10;
        android.graphics.Bitmap bitmap = specialType == 0
                ? bitmapForColor(color) : bitmapForSpecial(specialType);
        if (bitmap == null) return;
        Paint paint = candyPaint;
        paint.setAlpha(alpha);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        candyDestinationRect.set(x, y, x + Math.max(1, (int) cellWidth),
                y + Math.max(1, (int) cellWidth));
        canvas.drawBitmap(bitmap, null, candyDestinationRect, paint);
    }

    private void drawSpecialOverlay(Canvas canvas, int type, int x, int y, int alpha) {
        canvas.save();
        canvas.translate(x, y);
        canvas.scale(cellWidth / 128f, cellWidth / 128f);

        Paint marker = markerPaint;
        marker.setAlpha(alpha);
        marker.setAntiAlias(true);
        marker.setStrokeCap(Paint.Cap.ROUND);
        marker.setStrokeJoin(Paint.Join.ROUND);
        marker.setShader(null);

        if (type == GameRules.SPECIAL_ROCKET_H || type == GameRules.SPECIAL_ROCKET_V) {
            // A double-ended gold arrow clearly communicates the rocket direction.
            specialPath.reset();
            if (type == GameRules.SPECIAL_ROCKET_H) {
                specialPath.moveTo(18, 64);
                specialPath.lineTo(39, 47);
                specialPath.lineTo(39, 57);
                specialPath.lineTo(89, 57);
                specialPath.lineTo(89, 47);
                specialPath.lineTo(110, 64);
                specialPath.lineTo(89, 81);
                specialPath.lineTo(89, 71);
                specialPath.lineTo(39, 71);
                specialPath.lineTo(39, 81);
            } else {
                specialPath.moveTo(64, 18);
                specialPath.lineTo(81, 39);
                specialPath.lineTo(71, 39);
                specialPath.lineTo(71, 89);
                specialPath.lineTo(81, 89);
                specialPath.lineTo(64, 110);
                specialPath.lineTo(47, 89);
                specialPath.lineTo(57, 89);
                specialPath.lineTo(57, 39);
                specialPath.lineTo(47, 39);
            }
            specialPath.close();

            marker.setStyle(Paint.Style.STROKE);
            marker.setStrokeWidth(10f);
            marker.setColor(0xCC54250A);
            canvas.drawPath(specialPath, marker);
            marker.setStyle(Paint.Style.FILL);
            marker.setShader(specialGoldShader);
            canvas.drawPath(specialPath, marker);
            marker.setShader(null);

            // Small sapphire core ties the power-up back to the board's crystal style.
            specialPath.reset();
            specialPath.moveTo(64, 48);
            specialPath.lineTo(78, 64);
            specialPath.lineTo(64, 80);
            specialPath.lineTo(50, 64);
            specialPath.close();
            marker.setShader(specialSapphireShader);
            canvas.drawPath(specialPath, marker);
            marker.setShader(null);
            marker.setStyle(Paint.Style.STROKE);
            marker.setStrokeWidth(2.2f);
            marker.setColor(0xFFFFE8A0);
            canvas.drawPath(specialPath, marker);
        } else if (type == GameRules.SPECIAL_BOMB) {
            // Wrapped bomb: a faceted sunburst with a bright golden rim.
            specialPath.reset();
            for (int point = 0; point < 16; point++) {
                double angle = -Math.PI / 2d + Math.PI * point / 8d;
                float radius = point % 2 == 0 ? 37f : 25f;
                float px = 64f + (float) Math.cos(angle) * radius;
                float py = 64f + (float) Math.sin(angle) * radius;
                if (point == 0) specialPath.moveTo(px, py);
                else specialPath.lineTo(px, py);
            }
            specialPath.close();

            marker.setStyle(Paint.Style.FILL);
            marker.setShader(specialBombShader);
            canvas.drawPath(specialPath, marker);
            marker.setShader(null);
            marker.setStyle(Paint.Style.STROKE);
            marker.setStrokeWidth(4f);
            marker.setColor(0xFFFFE7A0);
            canvas.drawPath(specialPath, marker);

            specialPath.reset();
            specialPath.moveTo(64, 45);
            specialPath.lineTo(70, 59);
            specialPath.lineTo(84, 64);
            specialPath.lineTo(70, 69);
            specialPath.lineTo(64, 83);
            specialPath.lineTo(58, 69);
            specialPath.lineTo(44, 64);
            specialPath.lineTo(58, 59);
            specialPath.close();
            marker.setStyle(Paint.Style.FILL);
            marker.setColor(Color.WHITE);
            canvas.drawPath(specialPath, marker);
            canvas.drawCircle(64, 25, 4, marker);
        } else if (type == GameRules.SPECIAL_COLOR) {
            // Color bomb: a bright rainbow ring with a faceted white center.
            marker.setStyle(Paint.Style.STROKE);
            marker.setStrokeWidth(13f);
            marker.setColor(0xCC4D1D70);
            canvas.drawCircle(64, 64, 34, marker);
            marker.setStrokeWidth(9f);
            marker.setShader(specialRainbowShader);
            canvas.drawCircle(64, 64, 34, marker);
            marker.setShader(null);

            specialPath.reset();
            specialPath.moveTo(64, 43);
            specialPath.lineTo(83, 64);
            specialPath.lineTo(64, 85);
            specialPath.lineTo(45, 64);
            specialPath.close();
            marker.setStyle(Paint.Style.FILL);
            marker.setShader(specialColorCoreShader);
            canvas.drawPath(specialPath, marker);
            marker.setShader(null);
            marker.setStyle(Paint.Style.STROKE);
            marker.setStrokeWidth(2f);
            marker.setColor(0xFFFFE9A8);
            canvas.drawPath(specialPath, marker);
        }

        marker.setShader(null);
        marker.setAlpha(255);
        marker.setStyle(Paint.Style.FILL);
        canvas.restore();
    }

    private android.graphics.Bitmap bitmapForSpecial(int type) {
        switch (type) {
            case GameRules.SPECIAL_ROCKET_H: return spriteSheet.rocketHorizontal;
            case GameRules.SPECIAL_ROCKET_V: return spriteSheet.rocketVertical;
            case GameRules.SPECIAL_BOMB: return spriteSheet.bomb;
            case GameRules.SPECIAL_COLOR: return spriteSheet.colorBomb;
            default: return null;
        }
    }

    private android.graphics.Bitmap bitmapForColor(int color) {
        switch (color) {
            case 1: return spriteSheet.candy1;
            case 2: return spriteSheet.candy2;
            case 3: return spriteSheet.candy3;
            case 4: return spriteSheet.candy4;
            case 5: return spriteSheet.candy5;
            case 6: return spriteSheet.candy6;
            default: return null;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (resultScreenOpened || isAnimating || pendingResultStatus != null) return true;

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                trackingTouch = false;
                touchStartX = event.getX();
                touchStartY = event.getY();
                float right = drawX + cellWidth * GameRules.SIZE;
                float bottom = drawY + cellWidth * GameRules.SIZE;
                trackingTouch = cellWidth > 0
                        && touchStartX >= drawX && touchStartX < right
                        && touchStartY >= drawY && touchStartY < bottom;
                return true;

            case MotionEvent.ACTION_MOVE:
                if (!trackingTouch) return true;
                float deltaX = event.getX() - touchStartX;
                float deltaY = event.getY() - touchStartY;
                if (Math.abs(deltaX) <= 30 && Math.abs(deltaY) <= 30) return true;
                trackingTouch = false;

                int row = (int) ((touchStartY - drawY) / cellWidth);
                int column = (int) ((touchStartX - drawX) / cellWidth);
                int nextRow = row;
                int nextColumn = column;
                if (Math.abs(deltaX) >= Math.abs(deltaY)) {
                    nextColumn += deltaX > 0 ? 1 : -1;
                } else {
                    nextRow += deltaY > 0 ? 1 : -1;
                }
                if (nextRow < 0 || nextRow >= GameRules.SIZE
                        || nextColumn < 0 || nextColumn >= GameRules.SIZE) {
                    return true;
                }
                playSwipe(row, column, nextRow, nextColumn);
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                trackingTouch = false;
                return true;
        }
        return true;
    }

    private void playSwipe(int row, int column, int nextRow, int nextColumn) {
        JSONArray move = new JSONArray();
        move.put(row);
        move.put(column);
        move.put(nextRow);
        move.put(nextColumn);
        moveHistory.put(move);

        GameRules.Result result = rules.playMove(row, column, nextRow, nextColumn);
        comboDisplayCount = result.comboCount;
        comboDisplayStartedAt = System.nanoTime();
        syncBoardFrame();
        animationFrames = result.animationFrames;
        animationFrameIndex = 0;
        animationFrameStartedAt = System.nanoTime();
        isAnimating = animationFrames != null && animationFrames.length > 1;

        if (GameActivity.scoreTxt != null) {
            GameActivity.scoreTxt.setText(String.valueOf(result.score));
        }
        if (GameActivity.moveTxt != null) {
            GameActivity.moveTxt.setText(String.valueOf(result.moves));
        }
        if (GameActivity.goalTxt != null) {
            GameActivity.goalTxt.setText(Math.min(result.score, GameActivity.levelScore) + " / " + GameActivity.levelScore);
        }
        if (GameActivity.goalProgress != null) {
            GameActivity.goalProgress.setProgress(Math.min(result.score, GameActivity.levelScore));
        }

        if (result.won) pendingResultStatus = "won";
        else if (result.lost) pendingResultStatus = "lose";
        if (!isAnimating && pendingResultStatus != null) {
            final String status = pendingResultStatus;
            post(() -> {
                pendingResultStatus = null;
                showGameResult(status);
            });
        }
        invalidate();
    }

    private void showGameResult(String status) {
        if (resultScreenOpened) return;
        resultScreenOpened = true;
        if (!(getContext() instanceof Activity)) return;
        Activity activity = (Activity) getContext();
        if (activity.isFinishing() || activity.isDestroyed()) return;

        Bundle bundle = new Bundle();
        bundle.putString("gameStatus", status);
        bundle.putString("gamePoints", String.valueOf(userPoints));
        bundle.putString("attemptToken", GameActivity.attemptToken);
        bundle.putString("movesJson", moveHistory.toString());
        Intent intent = new Intent(activity, GameOverActivity.class);
        intent.putExtras(bundle);
        activity.startActivity(intent);
    }
}
