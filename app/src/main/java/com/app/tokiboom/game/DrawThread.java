package com.app.tokiboom.game;

import android.graphics.Canvas;
import android.view.SurfaceHolder;
import android.util.Log;

public class DrawThread extends Thread {
    private static final String TAG = "TokıBoomDrawThread";
    private static final int MAX_FPS = 60;
    private static final int MAX_UPS = 60;

    public final GameView gameView;
    private volatile boolean running = false;

    public DrawThread(GameView gameView) {
        this.gameView = gameView;
    }

    public void setRunning(boolean run) {
        running = run;
        if (!run) interrupt();
    }

    @Override
    public void run() {
        final long frameInterval = 1000000000L / MAX_FPS;
        final long updateInterval = 1000000000L / MAX_UPS;

        long updateAccumulator = 0L;
        long frameAccumulator = 0L;
        long previousFrameTime = System.nanoTime();
        SurfaceHolder holder = gameView.getHolder();

        while (running && !isInterrupted()) {
            long currentFrameTime = System.nanoTime();
            long elapsed = currentFrameTime - previousFrameTime;
            previousFrameTime = currentFrameTime;
            updateAccumulator += elapsed;
            frameAccumulator += elapsed;

            while (running && updateAccumulator >= updateInterval) {
                try {
                    gameView.update();
                } catch (RuntimeException e) {
                    Log.e(TAG, "Game update failed; stopping draw thread", e);
                    running = false;
                    break;
                }
                updateAccumulator -= updateInterval;
            }

            if (!running) break;

            if (frameAccumulator >= frameInterval) {
                Canvas canvas = null;
                try {
                    if (holder.getSurface() != null && holder.getSurface().isValid()) {
                        canvas = holder.lockCanvas();
                        if (canvas != null && running && holder.getSurface().isValid()) {
                            synchronized (holder) {
                                gameView.draw(canvas);
                            }
                        }
                    }
                } catch (RuntimeException e) {
                    // The Surface can be released between isValid() and lock/draw.
                    Log.w(TAG, "Surface became unavailable during frame", e);
                    running = false;
                } finally {
                    if (canvas != null) {
                        try {
                            holder.unlockCanvasAndPost(canvas);
                        } catch (RuntimeException e) {
                            // Always attempt to unlock, but never crash after Surface teardown.
                            Log.w(TAG, "Could not post frame because Surface was released", e);
                            running = false;
                        }
                    }
                }
                frameAccumulator %= frameInterval;
            }

            // Avoid a busy loop when no frame/update is due.
            if (running) {
                try {
                    Thread.sleep(1);
                } catch (InterruptedException e) {
                    interrupt();
                    break;
                }
            }
        }
    }
}
