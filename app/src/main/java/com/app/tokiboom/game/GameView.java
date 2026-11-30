package com.app.tokiboom.game;

import static com.app.tokiboom.game.Constants.cellWidth;
import static com.app.tokiboom.game.Constants.drawX;
import static com.app.tokiboom.game.Constants.drawY;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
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
    public Candies[][] board;
    public static int userPoints;

    private final GameRules rules;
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
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint candyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint effectPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public GameView(Context context, long seed, int targetScore, int maxMoves) {
        super(context);
        rules = new GameRules(seed, targetScore, maxMoves);
        spriteSheet = new SpriteSheet(context);
        board = new Candies[GameRules.SIZE][GameRules.SIZE];
        syncBoard();
        getHolder().addCallback(this);
        thread = new DrawThread(this);
    }

    private void syncBoard() {
        int[][] colors = rules.getBoard();
        for (int row = 0; row < GameRules.SIZE; row++) {
            for (int column = 0; column < GameRules.SIZE; column++) {
                int x = (int) drawX + cellWidth * column;
                int y = (int) drawY + cellWidth * row;
                if (board[row][column] == null) {
                    board[row][column] = new Candies(x, y, colors[row][column]);
                } else {
                    board[row][column].poseX = x;
                    board[row][column].poseY = y;
                    board[row][column].color = colors[row][column];
                }
            }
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
        if (!surfaceAvailable || (thread != null && thread.isAlive())) return;
        thread = new DrawThread(this);
        thread.setRunning(true);
        thread.start();
    }

    @Override
    public void surfaceChanged(@NonNull SurfaceHolder holder, int format, int width, int height) {
    }

    @Override
    public synchronized void surfaceDestroyed(@NonNull SurfaceHolder holder) {
        surfaceAvailable = false;
        final DrawThread oldThread = thread;
        if (oldThread == null) return;
        oldThread.setRunning(false);

        // Never block the UI thread waiting for Surface teardown. If Android recreates
        // the Surface before the old thread exits, restart only after the old thread ends.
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
    public void draw(Canvas canvas) {
        super.draw(canvas);
        canvas.drawColor(Color.WHITE);
        canvas.drawBitmap(spriteSheet.topBG, 0, -cellWidth * 2, null);
        canvas.drawBitmap(spriteSheet.bottomBG, 0, drawY + cellWidth * 9, null);
        canvas.drawBitmap(spriteSheet.bg_middle, 0, drawY, null);

        Paint paint = linePaint;
        paint.setColor(Color.BLACK);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1f);
        paint.setAlpha(255);
        for (int row = 0; row <= GameRules.SIZE; row++) {
            float y = drawY + row * cellWidth;
            canvas.drawLine(drawX, y, drawX + cellWidth * GameRules.SIZE, y, paint);
        }
        for (int column = 0; column <= GameRules.SIZE; column++) {
            float x = drawX + column * cellWidth;
            canvas.drawLine(x, drawY, x, drawY + cellWidth * GameRules.SIZE, paint);
        }
        if (isAnimating && animationFrames != null && animationFrameIndex + 1 < animationFrames.length) {
            float progress = Math.min(1f, (System.nanoTime() - animationFrameStartedAt)
                    / (float) currentAnimationDurationNanos());
            drawAnimationTransition(canvas, animationFrames[animationFrameIndex],
                    animationFrames[animationFrameIndex + 1], progress);
        } else {
            for (Candies[] candyRow : board) {
                for (Candies candy : candyRow) {
                    drawCandy(canvas, candy.color, candy.poseX, candy.poseY, 255);
                }
            }
        }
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
                    float scale = to[row][column] == 0 ? 1f - progress : 1f;
                    int alpha = to[row][column] == 0 ? Math.round(255f * (1f - progress)) : 255;
                    float centerX = drawX + column * cellWidth + cellWidth / 2f;
                    float centerY = drawY + row * cellWidth + cellWidth / 2f;
                    canvas.save();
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
        float baseRadius = cellWidth * 0.20f;
        int candyColor;
        switch (tile % 10) {
            case 1: candyColor = Color.rgb(235, 75, 85); break;
            case 2: candyColor = Color.rgb(65, 145, 245); break;
            case 3: candyColor = Color.rgb(245, 190, 45); break;
            case 4: candyColor = Color.rgb(65, 190, 105); break;
            case 5: candyColor = Color.rgb(175, 90, 220); break;
            case 6: candyColor = Color.rgb(245, 125, 45); break;
            default: candyColor = Color.WHITE;
        }

        Paint effect = effectPaint;
        effect.setStyle(Paint.Style.STROKE);
        effect.setStrokeWidth(Math.max(2f, cellWidth * 0.045f));
        effect.setColor(Color.WHITE);
        effect.setAlpha(Math.round(190f * (1f - progress)));
        canvas.drawCircle(centerX, centerY, baseRadius + cellWidth * 0.34f * progress, effect);

        effect.setStyle(Paint.Style.FILL);
        effect.setColor(candyColor);
        for (int particle = 0; particle < 8; particle++) {
            double angle = (Math.PI * 2d * particle / 8d) + ((row * 7 + column * 3) % 9) * 0.11d;
            float distance = cellWidth * (0.12f + 0.48f * progress);
            float px = centerX + (float) Math.cos(angle) * distance;
            float py = centerY + (float) Math.sin(angle) * distance;
            float size = Math.max(1.5f, cellWidth * 0.055f * (1f - progress * 0.55f));
            effect.setAlpha(Math.round(255f * (1f - progress)));
            canvas.drawCircle(px, py, size, effect);
        }
        effect.setColor(Color.WHITE);
        effect.setAlpha(Math.round(220f * (1f - progress)));
        canvas.drawCircle(centerX, centerY, Math.max(1f, cellWidth * 0.07f * (1f - progress)), effect);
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
        android.graphics.Bitmap bitmap = bitmapForColor(color);
        if (bitmap == null) return;
        Paint paint = candyPaint;
        paint.setAlpha(alpha);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawBitmap(bitmap, x, y, paint);
        if (specialType > 0) drawSpecialOverlay(canvas, specialType, x, y, alpha);
    }

    private void drawSpecialOverlay(Canvas canvas, int type, int x, int y, int alpha) {
        float centerX = x + cellWidth / 2f;
        float centerY = y + cellWidth / 2f;
        float radius = cellWidth * 0.29f;
        Paint marker = markerPaint;
        marker.setAlpha(alpha);
        marker.setStyle(Paint.Style.FILL);
        marker.setTextAlign(Paint.Align.LEFT);
        marker.setTextSize(12f);
        marker.setFakeBoldText(false);
        marker.setStrokeWidth(1f);

        marker.setColor(Color.WHITE);
        marker.setStyle(Paint.Style.FILL);
        canvas.drawCircle(centerX, centerY, radius, marker);
        marker.setStyle(Paint.Style.STROKE);
        marker.setStrokeWidth(Math.max(2f, cellWidth * 0.055f));

        if (type == GameRules.SPECIAL_ROCKET_H || type == GameRules.SPECIAL_ROCKET_V) {
            marker.setColor(type == GameRules.SPECIAL_ROCKET_H ? Color.rgb(235, 65, 65) : Color.rgb(40, 125, 235));
            canvas.drawLine(
                    type == GameRules.SPECIAL_ROCKET_H ? centerX - radius * 0.65f : centerX,
                    type == GameRules.SPECIAL_ROCKET_H ? centerY : centerY - radius * 0.65f,
                    type == GameRules.SPECIAL_ROCKET_H ? centerX + radius * 0.65f : centerX,
                    type == GameRules.SPECIAL_ROCKET_H ? centerY : centerY + radius * 0.65f,
                    marker);
            marker.setStyle(Paint.Style.FILL);
            float arrow = radius * 0.32f;
            if (type == GameRules.SPECIAL_ROCKET_H) {
                canvas.drawCircle(centerX - arrow, centerY, arrow * 0.45f, marker);
                canvas.drawCircle(centerX + arrow, centerY, arrow * 0.45f, marker);
            } else {
                canvas.drawCircle(centerX, centerY - arrow, arrow * 0.45f, marker);
                canvas.drawCircle(centerX, centerY + arrow, arrow * 0.45f, marker);
            }
        } else if (type == GameRules.SPECIAL_BOMB) {
            marker.setStyle(Paint.Style.FILL);
            marker.setColor(Color.rgb(245, 135, 25));
            canvas.drawCircle(centerX, centerY, radius * 0.68f, marker);
            marker.setColor(Color.WHITE);
            marker.setTextAlign(Paint.Align.CENTER);
            marker.setTextSize(radius * 0.82f);
            marker.setFakeBoldText(true);
            canvas.drawText("T", centerX, centerY + radius * 0.29f, marker);
        } else if (type == GameRules.SPECIAL_COLOR) {
            int[] colors = {Color.RED, Color.rgb(255, 145, 0), Color.YELLOW,
                    Color.GREEN, Color.CYAN, Color.BLUE, Color.MAGENTA};
            marker.setStyle(Paint.Style.FILL);
            float dotRadius = radius * 0.22f;
            for (int i = 0; i < colors.length; i++) {
                double angle = (Math.PI * 2d * i / colors.length) - Math.PI / 2d;
                marker.setColor(colors[i]);
                canvas.drawCircle(centerX + (float) Math.cos(angle) * radius * 0.56f,
                        centerY + (float) Math.sin(angle) * radius * 0.56f, dotRadius, marker);
            }
            marker.setColor(Color.WHITE);
            canvas.drawCircle(centerX, centerY, dotRadius * 0.85f, marker);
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
        animationFrames = result.animationFrames;
        animationFrameIndex = 0;
        animationFrameStartedAt = System.nanoTime();
        isAnimating = animationFrames != null && animationFrames.length > 1;
        syncBoard();

        if (GameActivity.scoreTxt != null) {
            GameActivity.scoreTxt.setText(getContext().getString(R.string.score) + " " + result.score);
        }
        if (GameActivity.moveTxt != null) {
            GameActivity.moveTxt.setText(getContext().getString(R.string.move) + " " + result.moves);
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
