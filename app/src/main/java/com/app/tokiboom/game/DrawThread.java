package com.app.tokiboom.game;

import android.graphics.Canvas;
import android.os.Build;
import android.util.Log;
import android.view.SurfaceHolder;

import java.util.concurrent.locks.LockSupport;

public class DrawThread extends Thread {
    private static final String TAG = "TokıBoomDrawThread";
    private static final int MAX_FPS = 60;
    private static final int MAX_UPS = 60;
    private static final long MAX_ELAPSED_NANOS = 100_000_000L;

    public final GameView gameView;
    private volatile boolean running = false;

    public DrawThread(GameView gameView) {
        this.gameView = gameView;
        setName("TokıBoomRender");
        setPriority(Thread.NORM_PRIORITY);
    }

    public void setRunning(boolean run) {
        running = run;
        if (!run) interrupt();
    }

    @Override
    public void run() {
        final long frameInterval = 1_000_000_000L / MAX_FPS;
        final long updateInterval = 1_000_000_000L / MAX_UPS;
        long updateAccumulator = 0L;
        long frameAccumulator = 0L;
        long previousFrameTime = System.nanoTime();
        SurfaceHolder holder = gameView.getHolder();

        while (running && !isInterrupted()) {
            long now = System.nanoTime();
            long elapsed = Math.min(now - previousFrameTime, MAX_ELAPSED_NANOS);
            previousFrameTime = now;
            updateAccumulator += elapsed;
            frameAccumulator += elapsed;

            while (running && updateAccumulator >= updateInterval) {
                try {
                    gameView.update();
                } catch (RuntimeException exception) {
                    Log.e(TAG, "Game update failed; stopping render thread", exception);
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
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            try {
                                // lockCanvas() is CPU/software rendering. Prefer the GPU-backed
                                // surface canvas on supported Android versions.
                                canvas = holder.lockHardwareCanvas();
                            } catch (IllegalStateException hardwareUnavailable) {
                                Log.w(TAG, "Hardware canvas unavailable; using software fallback",
                                        hardwareUnavailable);
                                canvas = holder.lockCanvas();
                            }
                        } else {
                            canvas = holder.lockCanvas();
                        }
                        if (canvas != null && running && holder.getSurface().isValid()) {
                            gameView.draw(canvas);
                        }
                    }
                } catch (RuntimeException exception) {
                    Log.w(TAG, "Surface became unavailable during frame", exception);
                    running = false;
                } finally {
                    if (canvas != null) {
                        try {
                            holder.unlockCanvasAndPost(canvas);
                        } catch (RuntimeException exception) {
                            Log.w(TAG, "Could not post frame because Surface was released", exception);
                            running = false;
                        }
                    }
                }
                frameAccumulator %= frameInterval;
            }

            if (running) {
                long untilNextFrame = frameInterval - frameAccumulator;
                long untilNextUpdate = updateInterval - updateAccumulator;
                long waitNanos = Math.max(250_000L, Math.min(untilNextFrame, untilNextUpdate));
                LockSupport.parkNanos(waitNanos);
            }
        }
    }
}
