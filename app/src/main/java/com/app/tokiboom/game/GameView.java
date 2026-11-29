package com.app.tokiboom.game;

import static com.app.tokiboom.game.Constants.*;

import android.app.Activity;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Point;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import androidx.annotation.NonNull;

import com.app.tokiboom.R;
import com.app.tokiboom.activities.GameActivity;
import com.app.tokiboom.activities.GameOverActivity;

import java.util.ArrayList;
import java.util.Random;

public class GameView extends SurfaceView implements SurfaceHolder.Callback {

    public DrawThread thread;
    public SpriteSheet spriteSheet;
    public Candies [][] board;
    public float oldX;
    public float oldY;
    public int poseI;
    public int poseJ;
    public String direction;
    public int newPoseI;
    public int newPoseJ;
    public boolean move = false;
    public ArrayList<ArrayList<Point>> search;

    enum GameState{
        swapping, checkSwapping, crushing, update, nothing
    }
    public volatile GameState gameState;
    private volatile boolean resultScreenOpened = false;
    private static final Random RANDOM = new Random();
    public int swapIndex = 8;

    public boolean drop_stop;

    int score, userMoves;

    // 9*9 elements
    public final int [][] level = {
            {generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies()},
            {generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies()},
            {generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies()},
            {generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies()},
            {generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies()},
            {generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies()},
            {generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies()},
            {generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies()},
            {generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies(), generateNewCandies()},

    };
    public Candies[] topBoard;
    public static int userPoints;


    public GameView(Context context) {
        super(context);
        getHolder().addCallback(this);
        thread = new DrawThread(this);
        spriteSheet = new SpriteSheet(getContext());

        // Game State
        gameState = GameState.nothing;

        // Game Points
        search = new ArrayList<>();

        init();
    }

    public void init()
    {
        board = new Candies[level.length][level[0].length];

        for (int i = 0; i < level.length; i++) {
            for (int j = 0; j < level[0].length; j++) {
                int color;
                do {
                    color = generateNewCandies();
                } while (
                        (j >= 2 && board[i][j - 1].color == color && board[i][j - 2].color == color)
                                || (i >= 2 && board[i - 1][j].color == color && board[i - 2][j].color == color)
                );

                // Store the actual starting board so it can never begin with a free match.
                level[i][j] = color;
                board[i][j] = new Candies(
                        (int) drawX + (cellWidth * j),
                        (int) drawY + (cellWidth * i),
                        color
                );
            }
        }

        topBoard = new Candies[board[0].length];
        for (int j = 0; j < board.length; j++)
        {
            topBoard[j] = new Candies( (int) (drawX + j * cellWidth), (int) (drawY - cellWidth), 0);
        }
    }

    public void update()
    {
        switch (gameState)
        {
            case swapping:
                swap();
                break;
            case checkSwapping:
                fillCrushing();
                if (search.isEmpty()) {
                    swap();
                } else {
                    gameState = GameState.crushing;
                }
                break;
            case crushing:
                if (!search.isEmpty()) {
                    ArrayList<Point> matches = search.get(0);
                    for (Point point : matches) {
                        board[point.x][point.y].color = 0;
                    }
                    score += matches.size();
                    final int displayedScore = score;
                    post(() -> {
                        if (GameActivity.scoreTxt != null) {
                            GameActivity.scoreTxt.setText(
                                    getContext().getString(R.string.score) + " " + displayedScore);
                        }
                    });
                }
                search.clear();
                gameState = GameState.update;
                break;
            case update:
                drop();
                fillTopBoard();
                if (checkDrop()) {
                    gameState = GameState.update;
                    break;
                }
                fillCrushing();
                if (!search.isEmpty()) {
                    gameState = GameState.crushing;
                } else {
                    gameState = GameState.nothing;
                    finishLevelIfNeeded();
                }
                drop_stop = false;
                break;
            case nothing:
                finishLevelIfNeeded();
                break;
        }
    }

    private void finishLevelIfNeeded()
    {
        if (resultScreenOpened) return;
        if (score >= GameActivity.levelScore) {
            showYouWonDialog();
        } else if (userMoves > GameActivity.levelMoves) {
            showGameOverDialog();
        }
    }

    private boolean checkDrop()
    {
        boolean drop = false;

        for (Candies[] candies: board) {
            for (Candies candie: candies) {
                if (candie.color == 0) {
                    drop = true;
                    break;
                }
            }
        }

        return drop;
    }

    private void fillTopBoard()
    {
        for (int j = 0; j < topBoard.length; j++) {
            if (topBoard[j].color == 0) {
                // Add new candies after crushing
                topBoard[j].color = generateNewCandies();
                if (j > 0) {
                    if (topBoard[j].color == topBoard[j - 1].color) {
                        topBoard[j].color = topBoard[j].color % 6 + 1;
                    }
                }
            }
        }
    }

    private int generateNewCandies()
    {
        return RANDOM.nextInt(6) + 1;
    }

    private void drop()
    {
        for (int k = 0; k < topBoard.length; k++)
        {
            if (board[0][k].color == 0)
            {
                topBoard[k].poseY += cellWidth/8;
                if ( (int) drawY - topBoard[k].poseY < cellWidth/8)
                {
                    board[0][k].color = topBoard[k].color;
                    topBoard[k].color = 0;
                    topBoard[k].poseY = board[0][k].poseY - cellWidth;
                    topBoard[k].poseX = (int) drawX + k * cellWidth;
                    drop_stop = true;
                }
            }
        }

        for (int i = 0; i < board.length-1; i++) {
            for (int j = 0; j < board[0].length; j++) {
                if (board[i][j].color > 0) {
                    if (board[i+1][j].color == 0) {
                        board[i][j].poseY += cellWidth/8;
                        if (((int) drawY + (i + 1) * cellWidth) - board[i][j].poseY < cellWidth/8) {
                            board[i+1][j].color = board[i][j].color;
                            board[i][j].color = 0;
                            board[i][j].poseY = (int) (drawY) + i * cellWidth;
                            board[i][j].poseX = (int) (drawX) + j * cellWidth;
                            drop_stop = true;
                        }
                    }
                }
            }
        }
    }

    public void fillCrushing()
    {
        search.clear();
        if (board == null || board.length == 0 || checkDrop()) return;

        final int rows = board.length;
        final int columns = board[0].length;
        boolean[][] matched = new boolean[rows][columns];

        // Find complete horizontal runs, including runs longer than three.
        for (int row = 0; row < rows; row++) {
            int start = 0;
            while (start < columns) {
                int color = board[row][start].color;
                int end = start + 1;
                if (color > 0) {
                    while (end < columns && board[row][end].color == color) end++;
                }
                if (color > 0 && end - start >= 3) {
                    for (int column = start; column < end; column++) {
                        matched[row][column] = true;
                    }
                }
                start = end;
            }
        }

        // Find complete vertical runs. The shared matrix deduplicates crossings.
        for (int column = 0; column < columns; column++) {
            int start = 0;
            while (start < rows) {
                int color = board[start][column].color;
                int end = start + 1;
                if (color > 0) {
                    while (end < rows && board[end][column].color == color) end++;
                }
                if (color > 0 && end - start >= 3) {
                    for (int row = start; row < end; row++) {
                        matched[row][column] = true;
                    }
                }
                start = end;
            }
        }

        ArrayList<Point> matches = new ArrayList<>();
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                if (matched[row][column]) matches.add(new Point(row, column));
            }
        }
        if (!matches.isEmpty()) search.add(matches);
    }

    @Override
    public synchronized void surfaceCreated(@NonNull SurfaceHolder surfaceHolder) {
        if (thread == null || !thread.isAlive()) {
            thread = new DrawThread(this);
            thread.setRunning(true);
            thread.start();
        }
    }

    @Override
    public void surfaceChanged(@NonNull SurfaceHolder surfaceHolder, int i, int i1, int i2) {
    }

    @Override
    public synchronized void surfaceDestroyed(@NonNull SurfaceHolder surfaceHolder) {
        DrawThread oldThread = thread;
        if (oldThread == null) return;

        oldThread.setRunning(false);
        boolean interrupted = false;
        while (oldThread.isAlive()) {
            try {
                oldThread.join();
            } catch (InterruptedException e) {
                interrupted = true;
                oldThread.setRunning(false);
            }
        }

        if (thread == oldThread) thread = null;
        if (interrupted) Thread.currentThread().interrupt();
    }

    public void swap(){

            if(swapIndex > 0)
            {
                try {
                    switch (direction){
                        case "right":
                            board[poseI][poseJ + 1].poseX -= cellWidth/ 8;
                            board[poseI][poseJ].poseX += cellWidth/ 8;
                            break;
                        case "left":
                            board[poseI][poseJ - 1].poseX += cellWidth/ 8;
                            board[poseI][poseJ].poseX -= cellWidth/ 8;
                            break;
                        case "up":
                            board[poseI - 1][poseJ].poseY += cellWidth/ 8;
                            board[poseI][poseJ].poseY -= cellWidth/ 8;
                            break;
                        case "down":
                            board[poseI + 1][poseJ].poseY -= cellWidth/ 8;
                            board[poseI][poseJ].poseY += cellWidth/ 8;
                            break;
                    }
                    swapIndex--;
                }catch (Exception e)
                {
                    System.out.println(e.getMessage());
                    swapIndex--;
                }

                //Log.e("SWAP_INDEX_1", "Index: " + swapIndex);

            } else{
                //Log.e("SWAP_INDEX_2", "Index: " + swapIndex);

                try {
                    Candies candies;
                    candies = board[poseI][poseJ];
                    board[poseI][poseJ] = board[newPoseI][newPoseJ];
                    board[newPoseI][newPoseJ] = candies;

                    board[poseI][poseJ].poseX = (int) (poseJ * cellWidth + drawX);
                    board[poseI][poseJ].poseY = (int) (poseI * cellWidth + drawY);
                    board[newPoseI][newPoseJ].poseX = (int) (newPoseJ * cellWidth + drawX);
                    board[newPoseI][newPoseJ].poseY = (int) (newPoseI * cellWidth + drawY);

                    swapIndex = 8;
                }catch (Exception e)
                {
                    System.out.println(e.getMessage());
                    swapIndex = 8;
                }

                if (gameState == GameState.swapping)
                {
                    gameState = GameState.checkSwapping;
                    increaseUserMove();

                }else {
                    gameState = GameState.nothing;
                }
            }
    }

    @Override
    public void draw(Canvas canvas) {
        super.draw(canvas);

        canvas.drawColor(Color.WHITE); // Background Color

        // Create Game top Background
        canvas.drawBitmap(spriteSheet.topBG , 0, - cellWidth * 2, null);
        // Create Game bottom Background
        canvas.drawBitmap(spriteSheet.bottomBG , 0, drawY + cellWidth * 9, null);
        // Create Game middle Background
        canvas.drawBitmap(spriteSheet.bg_middle , 0, drawY, null);

        // Create Game Cells
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.BLACK); // cells color

        for (int row = 0; row <= board.length; row++) {
            float y = drawY + row * cellWidth;
            canvas.drawLine(drawX, y, drawX + board[0].length * cellWidth, y, p);
        }
        for (int column = 0; column <= board[0].length; column++) {
            float x = drawX + column * cellWidth;
            canvas.drawLine(x, drawY, x, drawY + board.length * cellWidth, p);
        }

        for (Candies[] candyRow : board) {
            for (Candies candy : candyRow) {
                candy.drawCandies(canvas, spriteSheet);
            }
        }

        //canvas.drawBitmap(spriteSheet.candiesBMP, candies.poseX, candies.poseY, null);

    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                move = false;
                if (gameState != GameState.nothing || cellWidth <= 0) return true;

                oldX = event.getX();
                oldY = event.getY();
                float boardRight = drawX + board[0].length * cellWidth;
                float boardBottom = drawY + board.length * cellWidth;
                if (oldX < drawX || oldX >= boardRight
                        || oldY < drawY || oldY >= boardBottom) {
                    return true;
                }

                poseI = (int) ((oldY - drawY) / cellWidth);
                poseJ = (int) ((oldX - drawX) / cellWidth);
                move = poseI >= 0 && poseI < board.length
                        && poseJ >= 0 && poseJ < board[0].length;
                break;

            case MotionEvent.ACTION_MOVE:
                if (move && gameState == GameState.nothing) {
                    float newX = event.getX();
                    float newY = event.getY();
                    float deltaX = Math.abs(newX - oldX);
                    float deltaY = Math.abs(newY - oldY);

                    if (deltaX > 30 || deltaY > 30) {
                        move = false;
                        if (deltaX >= deltaY) {
                            direction = newX > oldX ? "right" : "left";
                            newPoseI = poseI;
                            newPoseJ = poseJ + (newX > oldX ? 1 : -1);
                        } else {
                            direction = newY > oldY ? "down" : "up";
                            newPoseI = poseI + (newY > oldY ? 1 : -1);
                            newPoseJ = poseJ;
                        }

                        if (newPoseI >= 0 && newPoseI < board.length
                                && newPoseJ >= 0 && newPoseJ < board[0].length) {
                            swapIndex = 8;
                            gameState = GameState.swapping;
                        }
                    }
                }
                break;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                move = false;
                break;
        }
        return true;
    }


    private void increaseUserMove()
    {
        userMoves++;
        final int displayedMoves = userMoves;
        post(() -> {
            if (GameActivity.moveTxt != null) {
                GameActivity.moveTxt.setText(
                        getContext().getString(R.string.move) + " " + displayedMoves);
            }
        });
    }

    private void showYouWonDialog()
    {
        if (resultScreenOpened) return;
        resultScreenOpened = true;
        post(() -> {
            if (!(getContext() instanceof Activity)) return;
            Activity activity = (Activity) getContext();
            if (activity.isFinishing() || activity.isDestroyed()) return;

            Bundle bundle = new Bundle();
            bundle.putString("gameStatus", "won");
            bundle.putString("gamePoints", String.valueOf(userPoints));
            bundle.putString("attemptToken", GameActivity.attemptToken);
            Intent intent = new Intent(activity, GameOverActivity.class);
            intent.putExtras(bundle);
            activity.startActivity(intent);
        });
    }

    private void showGameOverDialog()
    {
        if (resultScreenOpened) return;
        resultScreenOpened = true;
        post(() -> {
            if (!(getContext() instanceof Activity)) return;
            Activity activity = (Activity) getContext();
            if (activity.isFinishing() || activity.isDestroyed()) return;

            Bundle bundle = new Bundle();
            bundle.putString("gameStatus", "lose");
            bundle.putString("gamePoints", "0");
            bundle.putString("attemptToken", GameActivity.attemptToken);
            Intent intent = new Intent(activity, GameOverActivity.class);
            intent.putExtras(bundle);
            activity.startActivity(intent);
        });
    }

}
