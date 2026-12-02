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
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import androidx.annotation.NonNull;

import com.app.tokiboom.util.AssetCache;

import java.io.File;
import com.app.tokiboom.activities.GameActivity;
import com.app.tokiboom.activities.GameOverActivity;

import org.json.JSONArray;

public class GameView extends SurfaceView implements SurfaceHolder.Callback {
    public DrawThread thread;
    public SpriteSheet spriteSheet;
    public static int userPoints;

    private final GameRules rules;
    private final int maxMoves;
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
    private final Paint effectPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path ambientGemPath = new Path();
    private final Shader boardFrameShader;
    private Shader fallbackBackgroundShader;
    private int fallbackBackgroundHeight = -1;
    private Shader ambientLeftShader;
    private Shader ambientRightShader;
    private int ambientShaderWidth = -1;
    private int ambientShaderHeight = -1;

    public GameView(Context context, long seed, int targetScore, int maxMoves) {
        super(context);
        float boardPadding = Math.max(5f, cellWidth * 0.13f);
        float boardLeft = drawX - boardPadding;
        float boardTop = drawY - boardPadding;
        float boardRight = drawX + cellWidth * GameRules.SIZE + boardPadding;
        float boardBottom = drawY + cellWidth * GameRules.SIZE + boardPadding;
        boardFrameShader = new LinearGradient(boardLeft, boardTop, boardRight, boardBottom,
                new int[]{0xFFB8A5FF, 0xFF673DE0, 0xFF28146E},
                null, Shader.TileMode.CLAMP);
        fantasyBackground = loadBackground(context);
        this.maxMoves = maxMoves;
        rules = new GameRules(seed, targetScore, maxMoves);
        syncBoardFrame();
        spriteSheet = new SpriteSheet(context);
        getHolder().addCallback(this);
        thread = new DrawThread(this);
    }

    private Bitmap loadBackground(Context context) {
        File cachedFile = AssetCache.getCachedFile(context, "tokiboom_world_background.webp");
        if (cachedFile == null) return null;

        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(cachedFile.getAbsolutePath(), bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

        int targetWidth = Math.max(1, context.getResources().getDisplayMetrics().widthPixels);
        int targetHeight = Math.max(1, context.getResources().getDisplayMetrics().heightPixels);
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 1;
        while (bounds.outWidth / (options.inSampleSize * 2) >= targetWidth
                && bounds.outHeight / (options.inSampleSize * 2) >= targetHeight) {
            options.inSampleSize *= 2;
        }
        options.inPreferredConfig = Bitmap.Config.RGB_565;
        return BitmapFactory.decodeFile(cachedFile.getAbsolutePath(), options);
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
            return 180_000_000L;
        }
        int[][] next = animationFrames[animationFrameIndex + 1];
        for (int[] row : next) {
            for (int color : row) {
                if (color == 0) return 360_000_000L;
            }
        }
        return 300_000_000L;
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
            if (fallbackBackgroundShader == null || fallbackBackgroundHeight != getHeight()) {
                fallbackBackgroundHeight = getHeight();
                fallbackBackgroundShader = new LinearGradient(0f, 0f, 0f, Math.max(1, getHeight()),
                        new int[]{0xFF376CC1, 0xFF536CB6, 0xFF254982},
                        null, Shader.TileMode.CLAMP);
            }
            paint.setShader(fallbackBackgroundShader);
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
        paint.setShader(boardFrameShader);
        canvas.drawRoundRect(boardLeft - 3f, boardTop - 3f, boardRight + 3f, boardBottom + 3f,
                cellWidth * 0.22f, cellWidth * 0.22f, paint);
        paint.setShader(null);
        paint.setColor(0x55101638);
        canvas.drawRoundRect(boardLeft, boardTop, boardRight, boardBottom,
                cellWidth * 0.19f, cellWidth * 0.19f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1.5f, cellWidth * 0.025f));
        paint.setColor(0xCCB9A5FF);
        canvas.drawRoundRect(boardLeft + 1f, boardTop + 1f, boardRight - 1f, boardBottom - 1f,
                cellWidth * 0.18f, cellWidth * 0.18f, paint);
        paint.setStyle(Paint.Style.FILL);

        // Clean crystal board: keep the tile field visually open with no per-cell plates or grid.
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);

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
        if (elapsed >= 2.15f) {
            comboDisplayCount = 0;
            return;
        }

        float entrance = Math.min(1f, elapsed / 0.34f);
        float rise = Math.min(1f, elapsed / 1.8f);
        float fade = elapsed <= 1.55f ? 1f : Math.max(0f, (2.15f - elapsed) / 0.60f);
        float centerX = drawX + cellWidth * GameRules.SIZE / 2f;
        float centerY = drawY + cellWidth * GameRules.SIZE / 2f - rise * cellWidth * 0.30f;
        Paint paint = effectPaint;
        paint.setShader(null);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        paint.setTextSize(cellWidth * 0.46f);
        paint.setStyle(Paint.Style.FILL);
        paint.setShadowLayer(cellWidth * 0.055f, 0f, cellWidth * 0.025f, 0xAA17265C);
        paint.setColor(0xFFF8F5FF);
        paint.setAlpha(Math.round(238f * fade));

        canvas.save();
        float scale = 0.96f + 0.04f * entrance;
        canvas.scale(scale, scale, centerX, centerY);
        String label = "KOMBO  ×" + combo;
        canvas.drawText(label, centerX, centerY, paint);
        paint.clearShadowLayer();
        canvas.restore();
        paint.setAlpha(255);
        paint.setTextAlign(Paint.Align.LEFT);
    }

    private void drawAmbientAtmosphere(Canvas canvas) {
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) return;
        if (ambientShaderWidth != width || ambientShaderHeight != height) {
            ambientShaderWidth = width;
            ambientShaderHeight = height;
            ambientLeftShader = new RadialGradient(width * 0.18f, height * 0.30f,
                    width * 0.58f,
                    new int[]{0x443F72D8, 0x163C55A0, 0x003C55A0},
                    new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP);
            ambientRightShader = new RadialGradient(width * 0.84f, height * 0.78f,
                    width * 0.48f,
                    new int[]{0x3326BFAE, 0x1026BFAE, 0x0026BFAE},
                    null, Shader.TileMode.CLAMP);
        }
        Paint paint = linePaint;
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(ambientLeftShader);
        canvas.drawCircle(width * 0.18f, height * 0.30f, width * 0.58f, paint);
        paint.setShader(ambientRightShader);
        canvas.drawCircle(width * 0.84f, height * 0.78f, width * 0.48f, paint);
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
        Path gem = ambientGemPath;
        gem.reset();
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
        float easedProgress = easeInOut(progress);
        boolean hasEmptyTarget = false;
        boolean hasEmptySource = false;
        for (int row = 0; row < GameRules.SIZE; row++) {
            for (int column = 0; column < GameRules.SIZE; column++) {
                hasEmptyTarget |= to[row][column] == 0;
                hasEmptySource |= from[row][column] == 0;
            }
        }

        if (hasEmptyTarget) {
            // Special tiles use restrained, readable activation trails.
            drawSpecialActivationEffects(canvas, from, to, progress);
            // Matched candies shrink and fade before the refill begins.
            for (int row = 0; row < GameRules.SIZE; row++) {
                for (int column = 0; column < GameRules.SIZE; column++) {
                    int color = from[row][column];
                    if (color == 0) continue;
                    int left = (int) (drawX + column * cellWidth);
                    int top = (int) (drawY + row * cellWidth);
                    if (to[row][column] != 0) {
                        // Unchanged candies need no matrix stack or transform operations.
                        drawCandy(canvas, color, left, top, 255);
                        continue;
                    }

                    float centerX = drawX + column * cellWidth + cellWidth / 2f;
                    float centerY = drawY + row * cellWidth + cellWidth / 2f;
                    float eased = progress * progress * (3f - 2f * progress);
                    float scale = 1f - eased * 0.18f;
                    int alpha = Math.round(255f * (1f - eased));
                    canvas.save();
                    canvas.rotate(progress * 4f, centerX, centerY);
                    canvas.scale(scale, scale, centerX, centerY);
                    drawCandy(canvas, color, left, top, alpha);
                    canvas.restore();
                    drawMatchBurst(canvas, color, row, column, progress);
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
                    float y = drawY + (row + (destinationRow - row) * easedProgress) * cellWidth;
                    drawCandy(canvas, color, (int) (drawX + column * cellWidth), (int) y, 255);
                }
                for (int row = 0; row < emptyCount; row++) {
                    float startY = drawY - (emptyCount - row) * cellWidth;
                    float y = startY + (drawY + row * cellWidth - startY) * easedProgress;
                    drawCandy(canvas, to[row][column], (int) (drawX + column * cellWidth), (int) y, 255);
                }
            }
            return;
        }

        // Adjacent swap (or swap-back when no match is made).
        int firstRow = -1, firstColumn = -1, secondRow = -1, secondColumn = -1;
        int changedCount = 0;
        for (int row = 0; row < GameRules.SIZE; row++) {
            for (int column = 0; column < GameRules.SIZE; column++) {
                if (from[row][column] != to[row][column]) {
                    changedCount++;
                    if (changedCount == 1) {
                        firstRow = row;
                        firstColumn = column;
                    } else if (changedCount == 2) {
                        secondRow = row;
                        secondColumn = column;
                    }
                }
            }
        }

        // A normal adjacent swap changes exactly two cells; avoid allocating and scanning
        // an 9x9 boolean matrix for every animation frame.
        if (changedCount == 2) {
            for (int row = 0; row < GameRules.SIZE; row++) {
                for (int column = 0; column < GameRules.SIZE; column++) {
                    if ((row == firstRow && column == firstColumn)
                            || (row == secondRow && column == secondColumn)) continue;
                    drawCandy(canvas, from[row][column], (int) (drawX + column * cellWidth),
                            (int) (drawY + row * cellWidth), 255);
                }
            }
            float firstX = drawX + (firstColumn
                    + (secondColumn - firstColumn) * easedProgress) * cellWidth;
            float firstY = drawY + (firstRow
                    + (secondRow - firstRow) * easedProgress) * cellWidth;
            float secondX = drawX + (secondColumn
                    + (firstColumn - secondColumn) * easedProgress) * cellWidth;
            float secondY = drawY + (secondRow
                    + (firstRow - secondRow) * easedProgress) * cellWidth;
            drawCandy(canvas, from[firstRow][firstColumn], (int) firstX, (int) firstY, 255);
            drawCandy(canvas, from[secondRow][secondColumn], (int) secondX, (int) secondY, 255);
            return;
        }

        // A shuffle can change many cells; render that uncommon transition without
        // constructing per-frame lookup matrices.
        drawBoardFrame(canvas, to, 255);
    }


    private float easeInOut(float progress) {
        float value = Math.max(0f, Math.min(1f, progress));
        return value * value * (3f - 2f * value);
    }

    private void drawSpecialActivationEffects(Canvas canvas, int[][] from, int[][] to,
                                              float progress) {
        drawColorBombLightning(canvas, from, to, progress);
        for (int row = 0; row < GameRules.SIZE; row++) {
            for (int column = 0; column < GameRules.SIZE; column++) {
                int tile = from[row][column];
                if (tile < 10 || to[row][column] != 0) continue;

                int type = tile / 10;
                if (type == GameRules.SPECIAL_ROCKET_H || type == GameRules.SPECIAL_ROCKET_V) {
                    drawRocketActivation(canvas, row, column, type, progress);
                } else if (type == GameRules.SPECIAL_BOMB) {
                    drawBombActivation(canvas, row, column, progress);
                }
            }
        }
    }

    private void drawRocketActivation(Canvas canvas, int row, int column,
                                      int type, float progress) {
        float centerX = drawX + column * cellWidth + cellWidth * 0.5f;
        float centerY = drawY + row * cellWidth + cellWidth * 0.5f;
        float travel = easeInOut(Math.min(1f, progress * 1.12f));
        float alpha = 118f * (1f - progress * 0.48f);
        Paint paint = effectPaint;
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);

        float boardLeft = drawX;
        float boardTop = drawY;
        float boardRight = drawX + cellWidth * GameRules.SIZE;
        float boardBottom = drawY + cellWidth * GameRules.SIZE;
        float firstX = centerX;
        float firstY = centerY;
        float secondX = centerX;
        float secondY = centerY;
        if (type == GameRules.SPECIAL_ROCKET_H) {
            firstX = boardLeft;
            secondX = boardRight;
        } else {
            firstY = boardTop;
            secondY = boardBottom;
        }

        paint.setStrokeWidth(Math.max(2f, cellWidth * 0.035f));
        paint.setColor(0xFF8BDFFF);
        paint.setAlpha(Math.round(alpha * 0.42f));
        canvas.drawLine(centerX, centerY,
                centerX + (firstX - centerX) * travel,
                centerY + (firstY - centerY) * travel, paint);
        canvas.drawLine(centerX, centerY,
                centerX + (secondX - centerX) * travel,
                centerY + (secondY - centerY) * travel, paint);

        paint.setStrokeWidth(Math.max(1f, cellWidth * 0.012f));
        paint.setColor(0xFFEAFBFF);
        paint.setAlpha(Math.round(alpha));
        canvas.drawLine(centerX, centerY,
                centerX + (firstX - centerX) * travel,
                centerY + (firstY - centerY) * travel, paint);
        canvas.drawLine(centerX, centerY,
                centerX + (secondX - centerX) * travel,
                centerY + (secondY - centerY) * travel, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setStrokeCap(Paint.Cap.BUTT);
        paint.setAlpha(255);
    }

    private void drawBombActivation(Canvas canvas, int row, int column, float progress) {
        float centerX = drawX + column * cellWidth + cellWidth * 0.5f;
        float centerY = drawY + row * cellWidth + cellWidth * 0.5f;
        float eased = easeInOut(progress);
        Paint paint = effectPaint;
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(Math.max(1.4f, cellWidth * 0.022f));
        paint.setColor(0xFFFFD99A);
        paint.setAlpha(Math.round(128f * (1f - eased)));
        canvas.drawCircle(centerX, centerY, cellWidth * (0.18f + 1.38f * eased), paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setStrokeCap(Paint.Cap.BUTT);
        paint.setAlpha(255);
    }

    private void drawColorBombLightning(Canvas canvas, int[][] from, int[][] to, float progress) {
        int sourceRow = -1;
        int sourceColumn = -1;
        for (int row = 0; row < GameRules.SIZE && sourceRow < 0; row++) {
            for (int column = 0; column < GameRules.SIZE; column++) {
                int tile = from[row][column];
                if (tile >= GameRules.SPECIAL_COLOR * 10
                        && tile < (GameRules.SPECIAL_COLOR + 1) * 10
                        && to[row][column] == 0) {
                    sourceRow = row;
                    sourceColumn = column;
                    break;
                }
            }
        }
        if (sourceRow < 0) return;

        float startX = drawX + sourceColumn * cellWidth + cellWidth * 0.5f;
        float startY = drawY + sourceRow * cellWidth + cellWidth * 0.5f;
        float travel = easeInOut(Math.min(1f, progress * 1.12f));
        Paint paint = effectPaint;
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(Math.max(1.2f, cellWidth * 0.022f));
        paint.setColor(0xFF8DEBFF);
        paint.setAlpha(Math.round(92f * (1f - progress * 0.40f)));

        for (int row = 0; row < GameRules.SIZE; row++) {
            for (int column = 0; column < GameRules.SIZE; column++) {
                if ((row == sourceRow && column == sourceColumn)
                        || from[row][column] == 0 || to[row][column] != 0) continue;
                float endX = drawX + column * cellWidth + cellWidth * 0.5f;
                float endY = drawY + row * cellWidth + cellWidth * 0.5f;
                canvas.drawLine(startX, startY,
                        startX + (endX - startX) * travel,
                        startY + (endY - startY) * travel, paint);
            }
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setStrokeCap(Paint.Cap.BUTT);
        paint.setAlpha(255);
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

        float eased = easeInOut(progress);
        float fade = 1f - eased;
        Paint effect = effectPaint;
        effect.setShader(null);
        effect.setStrokeCap(Paint.Cap.ROUND);
        effect.setStyle(Paint.Style.STROKE);
        effect.setStrokeWidth(Math.max(1.1f, cellWidth * 0.018f));
        effect.setColor(candyColor);
        effect.setAlpha(Math.round(112f * fade));
        canvas.drawCircle(centerX, centerY, cellWidth * (0.12f + 0.34f * eased), effect);

        effect.setStyle(Paint.Style.FILL);
        for (int particle = 0; particle < 4; particle++) {
            double angle = Math.PI * 2d * particle / 4d
                    + ((row * 5 + column * 3) % 7) * 0.08d;
            float travel = cellWidth * (0.10f + 0.27f * eased);
            float px = centerX + (float) Math.cos(angle) * travel;
            float py = centerY + (float) Math.sin(angle) * travel;
            float radius = Math.max(1f, cellWidth * 0.025f * (1f - progress * 0.35f));
            effect.setColor(particle % 2 == 0 ? Color.WHITE : candyColor);
            effect.setAlpha(Math.round(138f * fade));
            canvas.drawCircle(px, py, radius, effect);
        }
        effect.setStyle(Paint.Style.FILL);
        effect.setStrokeCap(Paint.Cap.BUTT);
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
                ? bitmapForColor(color) : bitmapForSpecial(specialType, color);
        if (bitmap == null) return;

        Paint paint = candyPaint;
        paint.setAlpha(alpha);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        paint.setColorFilter(null);

        // Keep the original sprite proportions instead of stretching horizontal rockets.
        float maxSide = Math.max(1f, cellWidth);
        float scale = maxSide / Math.max(bitmap.getWidth(), bitmap.getHeight());
        int width = Math.max(1, Math.round(bitmap.getWidth() * scale));
        int height = Math.max(1, Math.round(bitmap.getHeight() * scale));
        int left = x + ((int) cellWidth - width) / 2;
        int top = y + ((int) cellWidth - height) / 2;
        candyDestinationRect.set(left, top, left + width, top + height);
        if (specialType > 0) {
            double phase = System.nanoTime() / 1_800_000_000d + (x + y * 3) * 0.006d;
            float pulse = 1f + 0.012f * (0.5f + 0.5f * (float) Math.sin(phase));
            float centerX = left + width * 0.5f;
            float centerY = top + height * 0.5f;
            canvas.save();
            canvas.scale(pulse, pulse, centerX, centerY);
            canvas.drawBitmap(bitmap, null, candyDestinationRect, paint);
            canvas.restore();
        } else {
            canvas.drawBitmap(bitmap, null, candyDestinationRect, paint);
        }
    }

    private android.graphics.Bitmap bitmapForSpecial(int type, int color) {
        if (color < 1 || color > 6) return null;
        switch (type) {
            case GameRules.SPECIAL_ROCKET_H: return spriteSheet.rocketHorizontal[color];
            case GameRules.SPECIAL_ROCKET_V: return spriteSheet.rocketVertical[color];
            case GameRules.SPECIAL_BOMB: return spriteSheet.bomb[color];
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
            GameActivity.moveTxt.setText(String.valueOf(Math.max(0, maxMoves - result.moves)));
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
        int finalScore = 0;
        if (GameActivity.scoreTxt != null) {
            try {
                finalScore = Integer.parseInt(GameActivity.scoreTxt.getText().toString());
            } catch (NumberFormatException ignored) {
                finalScore = 0;
            }
        }
        bundle.putInt("gameScore", finalScore);
        bundle.putInt("targetScore", GameActivity.levelScore);
        Intent intent = new Intent(activity, GameOverActivity.class);
        intent.putExtras(bundle);
        activity.startActivity(intent);
        // The result screen owns the next step; do not leave the finished game
        // Activity underneath it and create stacked GameActivity instances.
        activity.finish();
    }
}
