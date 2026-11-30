package com.app.tokiboom.game;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Deterministic match-3 rules shared with the PHP reward verifier.
 * Keep board generation, match detection, gravity and refill order in sync
 * with tokıboom/includes/game-reward.php.
 */
public final class GameRules {
    public static final int SIZE = 9;

    public static final class Result {
        public final int score;
        public final int moves;
        public final boolean won;
        public final boolean lost;
        public final int[][][] animationFrames;

        private Result(int score, int moves, boolean won, boolean lost, int[][][] animationFrames) {
            this.score = score;
            this.moves = moves;
            this.won = won;
            this.lost = lost;
            this.animationFrames = animationFrames;
        }
    }

    private final Random random;
    private final int targetScore;
    private final int maxMoves;
    private final int[][] board = new int[SIZE][SIZE];
    private int score;
    private int moves;
    private boolean finished;

    public GameRules(long seed, int targetScore, int maxMoves) {
        this.random = new Random(seed);
        this.targetScore = targetScore;
        this.maxMoves = maxMoves;
        createInitialBoard();
    }

    private void createInitialBoard() {
        for (int row = 0; row < SIZE; row++) {
            for (int column = 0; column < SIZE; column++) {
                int color;
                do {
                    color = random.nextInt(6) + 1;
                } while (
                        (column >= 2
                                && board[row][column - 1] == color
                                && board[row][column - 2] == color)
                                || (row >= 2
                                && board[row - 1][column] == color
                                && board[row - 2][column] == color)
                );
                board[row][column] = color;
            }
        }
    }

    public Result playMove(int row, int column, int nextRow, int nextColumn) {
        if (finished
                || row < 0 || row >= SIZE || column < 0 || column >= SIZE
                || nextRow < 0 || nextRow >= SIZE || nextColumn < 0 || nextColumn >= SIZE
                || Math.abs(row - nextRow) + Math.abs(column - nextColumn) != 1) {
            return result();
        }

        List<int[][]> frames = new ArrayList<>();
        frames.add(getBoard());
        moves++;
        swap(row, column, nextRow, nextColumn);
        boolean[][] matches = findMatches();
        if (!hasMatches(matches)) {
            frames.add(getBoard());
            swap(row, column, nextRow, nextColumn);
            frames.add(getBoard());
        } else {
            frames.add(getBoard());
            while (hasMatches(matches)) {
                clearMatches(matches);
                frames.add(getBoard());
                applyGravityAndRefill();
                frames.add(getBoard());
                matches = findMatches();
            }
        }

        boolean won = score >= targetScore;
        boolean lost = !won && moves > maxMoves;
        finished = won || lost;
        return new Result(score, moves, won, lost, frames.toArray(new int[frames.size()][][]));
    }

    private void swap(int row, int column, int nextRow, int nextColumn) {
        int value = board[row][column];
        board[row][column] = board[nextRow][nextColumn];
        board[nextRow][nextColumn] = value;
    }

    private boolean[][] findMatches() {
        boolean[][] matched = new boolean[SIZE][SIZE];

        for (int row = 0; row < SIZE; row++) {
            int start = 0;
            while (start < SIZE) {
                int color = board[row][start];
                int end = start + 1;
                if (color > 0) {
                    while (end < SIZE && board[row][end] == color) end++;
                }
                if (color > 0 && end - start >= 3) {
                    for (int column = start; column < end; column++) {
                        matched[row][column] = true;
                    }
                }
                start = end;
            }
        }

        for (int column = 0; column < SIZE; column++) {
            int start = 0;
            while (start < SIZE) {
                int color = board[start][column];
                int end = start + 1;
                if (color > 0) {
                    while (end < SIZE && board[end][column] == color) end++;
                }
                if (color > 0 && end - start >= 3) {
                    for (int row = start; row < end; row++) {
                        matched[row][column] = true;
                    }
                }
                start = end;
            }
        }
        return matched;
    }

    private boolean hasMatches(boolean[][] matches) {
        for (int row = 0; row < SIZE; row++) {
            for (int column = 0; column < SIZE; column++) {
                if (matches[row][column]) return true;
            }
        }
        return false;
    }

    private void clearMatches(boolean[][] matches) {
        for (int row = 0; row < SIZE; row++) {
            for (int column = 0; column < SIZE; column++) {
                if (matches[row][column]) {
                    board[row][column] = 0;
                    score++;
                }
            }
        }
    }

    private void applyGravityAndRefill() {
        // Stable gravity first, then refill top-to-bottom, column-by-column.
        // The PHP verifier uses this exact order for the same Random stream.
        for (int column = 0; column < SIZE; column++) {
            int write = SIZE - 1;
            for (int row = SIZE - 1; row >= 0; row--) {
                if (board[row][column] != 0) {
                    board[write][column] = board[row][column];
                    write--;
                }
            }
            while (write >= 0) {
                board[write][column] = random.nextInt(6) + 1;
                write--;
            }
        }
    }

    public int[][] getBoard() {
        int[][] copy = new int[SIZE][SIZE];
        for (int row = 0; row < SIZE; row++) {
            System.arraycopy(board[row], 0, copy[row], 0, SIZE);
        }
        return copy;
    }

    public int getScore() {
        return score;
    }

    public int getMoves() {
        return moves;
    }

    private Result result() {
        return new Result(score, moves, false, finished, new int[][][]{getBoard()});
    }
}
