package com.app.tokiboom.game;

import android.graphics.Canvas;
import android.view.SurfaceHolder;

public class DrawThread extends Thread {

    public final GameView gameView;
    private volatile boolean running = false;
    public static int fps;
    public static int ups;

    public DrawThread(GameView gameView) {
        this.gameView = gameView;
    }

    public void setRunning(boolean run) {
        running = run;
        if (!run) interrupt();
    }

    @Override
    public void run() {
        final int MAX_FPS = 60;
        final int MAX_UPS = 60;
        final long fOPTIMAL_TIME = 1000000000L / MAX_FPS;
        final long uOPTIMAL_TIME = 1000000000L / MAX_UPS;

        long uDeltaTime = 0, fDeltaTime = 0;
        int frames = 0, updates = 0;
        long startTime = System.nanoTime();
        long timer = System.currentTimeMillis();
        SurfaceHolder holder = gameView.getHolder();

        while (running && !isInterrupted()) {
            long currentTime = System.nanoTime();
            long elapsed = currentTime - startTime;
            startTime = currentTime;
            uDeltaTime += elapsed;
            fDeltaTime += elapsed;

            while (running && uDeltaTime >= uOPTIMAL_TIME) {
                try {
                    gameView.update();
                } catch (RuntimeException e) {
                    running = false;
                    break;
                }
                updates++;
                uDeltaTime -= uOPTIMAL_TIME;
            }

            if (!running) break;

            if (fDeltaTime >= fOPTIMAL_TIME) {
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
                } catch (IllegalStateException | IllegalArgumentException e) {
                    // Surface may have been destroyed while drawing; exit safely.
                    running = false;
                } finally {
                    if (canvas != null) {
                        try {
                            holder.unlockCanvasAndPost(canvas);
                        } catch (IllegalStateException | IllegalArgumentException e) {
                            // Surface was released during the frame.
                            running = false;
                        }
                    }
                }
                if (running) frames++;
                fDeltaTime %= fOPTIMAL_TIME;
            }

            if (System.currentTimeMillis() - timer >= 1000) {
                fps = frames;
                ups = updates;
                updates = 0;
                frames = 0;
                timer += 1000;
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
