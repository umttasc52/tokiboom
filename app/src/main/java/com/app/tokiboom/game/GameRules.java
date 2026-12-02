package com.app.tokiboom.game;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Deterministic match-3 rules shared with tokıboom/includes/game-reward.php.
 * Tile values 1..6 are normal candies. Special values are type*10+color:
 * 1=horizontal rocket, 2=vertical rocket, 3=wrapped bomb, 4=color bomb.
 */
public final class GameRules {
    public static final int SIZE = 9;
    public static final int SPECIAL_ROCKET_H = 1;
    public static final int SPECIAL_ROCKET_V = 2;
    public static final int SPECIAL_BOMB = 3;
    public static final int SPECIAL_COLOR = 4;

    public static final class Result {
        public final int score;
        public final int moves;
        public final int comboCount;
        public final boolean won;
        public final boolean lost;
        public final int[][][] animationFrames;

        private Result(int score, int moves, int comboCount, boolean won, boolean lost, int[][][] animationFrames) {
            this.score = score;
            this.moves = moves;
            this.comboCount = comboCount;
            this.won = won;
            this.lost = lost;
            this.animationFrames = animationFrames;
        }
    }

    private static final class MatchInfo {
        final boolean[][] cells = new boolean[SIZE][SIZE];
        int count;
        int horizontalMax;
        int verticalMax;
        int intersectionRow = -1;
        int intersectionColumn = -1;
        int horizontalAnchorRow = -1;
        int horizontalAnchorColumn = -1;
        int verticalAnchorRow = -1;
        int verticalAnchorColumn = -1;
    }

    private final Random random;
    private final int targetScore;
    private final int maxMoves;
    private final int[][] board = new int[SIZE][SIZE];
    private int score;
    private int moves;
    private int resolvedMatchWaves;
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
                } while ((column >= 2 && baseColor(board[row][column - 1]) == color
                        && baseColor(board[row][column - 2]) == color)
                        || (row >= 2 && baseColor(board[row - 1][column]) == color
                        && baseColor(board[row - 2][column]) == color));
                board[row][column] = color;
            }
        }
        if (!hasLegalMove()) shuffleBoard();
    }

    public Result playMove(int row, int column, int nextRow, int nextColumn) {
        if (finished || row < 0 || row >= SIZE || column < 0 || column >= SIZE
                || nextRow < 0 || nextRow >= SIZE || nextColumn < 0 || nextColumn >= SIZE
                || Math.abs(row - nextRow) + Math.abs(column - nextColumn) != 1) {
            return result();
        }

        resolvedMatchWaves = 0;
        List<int[][]> frames = new ArrayList<>();
        frames.add(getBoard());
        swap(row, column, nextRow, nextColumn);
        int first = board[row][column];
        int second = board[nextRow][nextColumn];

        boolean colorBombSwap = specialType(first) == SPECIAL_COLOR
                || specialType(second) == SPECIAL_COLOR;
        if ((isSpecial(first) && isSpecial(second)) || colorBombSwap) {
            moves++;
            frames.add(getBoard());
            resolveSpecialSwap(row, column, nextRow, nextColumn, frames);
        } else {
            MatchInfo matches = findMatches();
            boolean swappedTileMatched = matches.cells[row][column] || matches.cells[nextRow][nextColumn];
            if (matches.count == 0 || !swappedTileMatched) {
            // Special tiles obey the same match-3 rule as every other tile.
            // A swap alone never activates a special; it must be part of a real match.
            frames.add(getBoard());
            swap(row, column, nextRow, nextColumn);
            frames.add(getBoard());
            } else {
                moves++;
                frames.add(getBoard());
                resolveMatches(matches, nextRow, nextColumn, frames);
            }
        }

        boolean won = score >= targetScore;
        boolean lost = !won && moves >= maxMoves;
        finished = won || lost;
        if (!finished && !hasLegalMove()) {
            shuffleBoard();
            frames.add(getBoard());
        }
        return new Result(score, moves, resolvedMatchWaves, won, lost, frames.toArray(new int[frames.size()][][]));
    }

    private void resolveMatches(MatchInfo matches, int preferredRow, int preferredColumn, List<int[][]> frames) {
        while (matches.count > 0) {
            resolvedMatchWaves++;
            int specialType = chooseSpecialType(matches);
            int anchorRow = -1;
            int anchorColumn = -1;
            if (specialType != 0) {
                // Never overwrite an already-existing special tile with a newly
                // generated one. Existing specials in the match must be queued
                // below so their effects are activated.
                int preferredColor = isMatchedNormal(matches, preferredRow, preferredColumn)
                        ? baseColor(board[preferredRow][preferredColumn]) : 0;
                int targetColor = 0;
                int targetRow = -1;
                int targetColumn = -1;
                if (specialType == SPECIAL_BOMB && matches.intersectionRow >= 0) {
                    targetRow = matches.intersectionRow;
                    targetColumn = matches.intersectionColumn;
                } else if (specialType == SPECIAL_ROCKET_H) {
                    targetRow = matches.horizontalAnchorRow;
                    targetColumn = matches.horizontalAnchorColumn;
                } else if (specialType == SPECIAL_ROCKET_V) {
                    targetRow = matches.verticalAnchorRow;
                    targetColumn = matches.verticalAnchorColumn;
                } else if (specialType == SPECIAL_COLOR) {
                    if (matches.horizontalMax >= 5) {
                        targetRow = matches.horizontalAnchorRow;
                        targetColumn = matches.horizontalAnchorColumn;
                    }
                    if (matches.verticalMax >= 5 && (targetRow < 0
                            || matches.verticalMax > matches.horizontalMax)) {
                        targetRow = matches.verticalAnchorRow;
                        targetColumn = matches.verticalAnchorColumn;
                    }
                }
                if (targetRow >= 0 && isMatchedNormal(matches, targetRow, targetColumn)) {
                    targetColor = baseColor(board[targetRow][targetColumn]);
                }
                // A swapped tile may belong to a different simultaneous match.
                // Only preserve it as the special anchor when its color is the
                // color of the run/intersection that actually creates this special.
                if (preferredColor > 0 && (preferredColor == targetColor
                        || (specialType == SPECIAL_COLOR
                        && matches.horizontalMax >= 5 && preferredColor == baseColor(board[matches.horizontalAnchorRow][matches.horizontalAnchorColumn])
                        || matches.verticalMax >= 5 && preferredColor == baseColor(board[matches.verticalAnchorRow][matches.verticalAnchorColumn])))) {
                    anchorRow = preferredRow;
                    anchorColumn = preferredColumn;
                } else if (targetRow >= 0 && isMatchedNormal(matches, targetRow, targetColumn)) {
                    anchorRow = targetRow;
                    anchorColumn = targetColumn;
                } else {
                    outer: for (int r = 0; r < SIZE; r++) {
                        for (int c = 0; c < SIZE; c++) {
                            if (isMatchedNormal(matches, r, c)) {
                                anchorRow = r;
                                anchorColumn = c;
                                break outer;
                            }
                        }
                    }
                }
            }

            boolean[][] clear = copyMask(matches.cells);
            if (anchorRow >= 0) {
                int color = baseColor(board[anchorRow][anchorColumn]);
                board[anchorRow][anchorColumn] = specialType * 10 + color;
                clear[anchorRow][anchorColumn] = false;
            }
            ArrayDeque<int[]> queue = new ArrayDeque<>();
            for (int r = 0; r < SIZE; r++) {
                for (int c = 0; c < SIZE; c++) {
                    if (clear[r][c] && isSpecial(board[r][c])) queue.add(new int[]{r, c});
                }
            }
            applySpecialEffects(clear, queue, 0);
            clearAndScore(clear);
            frames.add(getBoard());
            applyGravityAndRefill();
            frames.add(getBoard());
            matches = findMatches();
        }
    }

    private boolean isMatchedNormal(MatchInfo matches, int row, int column) {
        return row >= 0 && row < SIZE && column >= 0 && column < SIZE
                && matches.cells[row][column] && !isSpecial(board[row][column]);
    }

    private int chooseSpecialType(MatchInfo matches) {
        if (matches.horizontalMax >= 5 || matches.verticalMax >= 5) return SPECIAL_COLOR;
        if (matches.intersectionRow >= 0) return SPECIAL_BOMB;
        if (matches.horizontalMax >= 4) return SPECIAL_ROCKET_H;
        if (matches.verticalMax >= 4) return SPECIAL_ROCKET_V;
        return 0;
    }

    private void resolveSpecialSwap(int row, int column, int nextRow, int nextColumn, List<int[][]> frames) {
        resolvedMatchWaves++;
        int first = board[row][column];
        int second = board[nextRow][nextColumn];
        boolean[][] clear = new boolean[SIZE][SIZE];
        if (isSpecial(first) && isSpecial(second)) {
            int firstType = specialType(first);
            int secondType = specialType(second);
            if (firstType == SPECIAL_COLOR && secondType == SPECIAL_COLOR) {
                for (int r = 0; r < SIZE; r++) for (int c = 0; c < SIZE; c++) clear[r][c] = true;
            } else if ((firstType == SPECIAL_ROCKET_H || firstType == SPECIAL_ROCKET_V)
                    && (secondType == SPECIAL_ROCKET_H || secondType == SPECIAL_ROCKET_V)) {
                markRow(clear, row);
                markColumn(clear, column);
                markRow(clear, nextRow);
                markColumn(clear, nextColumn);
            } else if (firstType == SPECIAL_BOMB && secondType == SPECIAL_BOMB) {
                markArea(clear, row, column, 2);
                markArea(clear, nextRow, nextColumn, 2);
            } else {
                ArrayDeque<int[]> queue = new ArrayDeque<>();
                queue.add(new int[]{row, column});
                queue.add(new int[]{nextRow, nextColumn});
                int target = baseColor(firstType == SPECIAL_COLOR ? second : first);
                applySpecialEffects(clear, queue, target);
            }
            if (!(firstType == SPECIAL_COLOR && secondType == SPECIAL_COLOR)
                    && ((firstType == SPECIAL_ROCKET_H || firstType == SPECIAL_ROCKET_V)
                    && (secondType == SPECIAL_ROCKET_H || secondType == SPECIAL_ROCKET_V)
                    || (firstType == SPECIAL_BOMB && secondType == SPECIAL_BOMB))) {
                ArrayDeque<int[]> chain = new ArrayDeque<>();
                for (int r = 0; r < SIZE; r++) {
                    for (int c = 0; c < SIZE; c++) {
                        if (clear[r][c] && isSpecial(board[r][c])) chain.add(new int[]{r, c});
                    }
                }
                applySpecialEffects(clear, chain, 0);
            }
        } else {
            ArrayDeque<int[]> queue = new ArrayDeque<>();
            int specialRow = isSpecial(first) ? row : nextRow;
            int specialColumn = isSpecial(first) ? column : nextColumn;
            int partner = isSpecial(first) ? second : first;
            clear[row][column] = true;
            clear[nextRow][nextColumn] = true;
            queue.add(new int[]{specialRow, specialColumn});
            applySpecialEffects(clear, queue, baseColor(partner));
        }
        clearAndScore(clear);
        frames.add(getBoard());
        applyGravityAndRefill();
        frames.add(getBoard());
        MatchInfo matches = findMatches();
        if (matches.count > 0) resolveMatches(matches, nextRow, nextColumn, frames);
    }

    private void applySpecialEffects(boolean[][] clear, ArrayDeque<int[]> queue, int targetColor) {
        boolean[][] processed = new boolean[SIZE][SIZE];
        while (!queue.isEmpty()) {
            int[] position = queue.removeFirst();
            int row = position[0];
            int column = position[1];
            if (row < 0 || row >= SIZE || column < 0 || column >= SIZE || processed[row][column]) continue;
            int tile = board[row][column];
            if (!isSpecial(tile)) continue;
            processed[row][column] = true;
            clear[row][column] = true;
            int type = specialType(tile);
            if (type == SPECIAL_ROCKET_H) {
                markRowAndQueue(clear, queue, row);
            } else if (type == SPECIAL_ROCKET_V) {
                markColumnAndQueue(clear, queue, column);
            } else if (type == SPECIAL_BOMB) {
                markAreaAndQueue(clear, queue, row, column, 1);
            } else if (type == SPECIAL_COLOR) {
                int color = targetColor > 0 ? targetColor : baseColor(tile);
                for (int r = 0; r < SIZE; r++) {
                    for (int c = 0; c < SIZE; c++) {
                        if (baseColor(board[r][c]) == color) markCellAndQueue(clear, queue, r, c);
                    }
                }
            }
        }
    }

    private void markRowAndQueue(boolean[][] clear, ArrayDeque<int[]> queue, int row) {
        for (int c = 0; c < SIZE; c++) markCellAndQueue(clear, queue, row, c);
    }

    private void markColumnAndQueue(boolean[][] clear, ArrayDeque<int[]> queue, int column) {
        for (int r = 0; r < SIZE; r++) markCellAndQueue(clear, queue, r, column);
    }

    private void markAreaAndQueue(boolean[][] clear, ArrayDeque<int[]> queue, int row, int column, int radius) {
        for (int r = Math.max(0, row - radius); r <= Math.min(SIZE - 1, row + radius); r++)
            for (int c = Math.max(0, column - radius); c <= Math.min(SIZE - 1, column + radius); c++)
                markCellAndQueue(clear, queue, r, c);
    }

    private void markCellAndQueue(boolean[][] clear, ArrayDeque<int[]> queue, int row, int column) {
        clear[row][column] = true;
        if (isSpecial(board[row][column])) queue.add(new int[]{row, column});
    }

    private void markRow(boolean[][] clear, int row) {
        for (int c = 0; c < SIZE; c++) clear[row][c] = true;
    }

    private void markColumn(boolean[][] clear, int column) {
        for (int r = 0; r < SIZE; r++) clear[r][column] = true;
    }

    private void markArea(boolean[][] clear, int row, int column, int radius) {
        for (int r = Math.max(0, row - radius); r <= Math.min(SIZE - 1, row + radius); r++)
            for (int c = Math.max(0, column - radius); c <= Math.min(SIZE - 1, column + radius); c++)
                clear[r][c] = true;
    }

    private void clearAndScore(boolean[][] clear) {
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                if (clear[r][c] && board[r][c] != 0) {
                    board[r][c] = 0;
                    score++;
                }
            }
        }
    }

    private MatchInfo findMatches() {
        MatchInfo info = new MatchInfo();
        for (int row = 0; row < SIZE; row++) {
            int start = 0;
            while (start < SIZE) {
                int color = baseColor(board[row][start]);
                int end = start + 1;
                if (color > 0) while (end < SIZE && baseColor(board[row][end]) == color) end++;
                int length = end - start;
                if (color > 0 && length >= 3) {
                    for (int c = start; c < end; c++) info.cells[row][c] = true;
                    if (length > info.horizontalMax) {
                        info.horizontalMax = length;
                        info.horizontalAnchorRow = row;
                        info.horizontalAnchorColumn = start + length / 2;
                    }
                }
                start = end;
            }
        }
        for (int column = 0; column < SIZE; column++) {
            int start = 0;
            while (start < SIZE) {
                int color = baseColor(board[start][column]);
                int end = start + 1;
                if (color > 0) while (end < SIZE && baseColor(board[end][column]) == color) end++;
                int length = end - start;
                if (color > 0 && length >= 3) {
                    for (int r = start; r < end; r++) {
                        info.cells[r][column] = true;
                        if (info.intersectionRow < 0 && hasHorizontalAt(info.cells, r, column)) {
                            info.intersectionRow = r;
                            info.intersectionColumn = column;
                        }
                    }
                    if (length > info.verticalMax) {
                        info.verticalMax = length;
                        info.verticalAnchorRow = start + length / 2;
                        info.verticalAnchorColumn = column;
                    }
                }
                start = end;
            }
        }
        for (int r = 0; r < SIZE; r++) for (int c = 0; c < SIZE; c++) if (info.cells[r][c]) info.count++;
        return info;
    }

    private boolean hasHorizontalAt(boolean[][] cells, int row, int column) {
        int left = column - 1;
        while (left >= 0 && cells[row][left]) left--;
        int right = column + 1;
        while (right < SIZE && cells[row][right]) right++;
        return right - left - 1 >= 3;
    }

    private static int baseColor(int tile) { return tile <= 0 ? 0 : tile % 10; }
    private static boolean isSpecial(int tile) { return tile >= 11; }
    private static int specialType(int tile) { return tile / 10; }

    private static boolean[][] copyMask(boolean[][] source) {
        boolean[][] copy = new boolean[SIZE][SIZE];
        for (int r = 0; r < SIZE; r++) System.arraycopy(source[r], 0, copy[r], 0, SIZE);
        return copy;
    }

    private void swap(int row, int column, int nextRow, int nextColumn) {
        int value = board[row][column];
        board[row][column] = board[nextRow][nextColumn];
        board[nextRow][nextColumn] = value;
    }

    private void applyGravityAndRefill() {
        for (int column = 0; column < SIZE; column++) {
            int write = SIZE - 1;
            for (int row = SIZE - 1; row >= 0; row--) {
                if (board[row][column] != 0) board[write--][column] = board[row][column];
            }
            while (write >= 0) board[write--][column] = random.nextInt(6) + 1;
        }
    }

    /** A board is playable when at least one adjacent swap can make a match. */
    private boolean hasLegalMove() {
        for (int row = 0; row < SIZE; row++) {
            for (int column = 0; column < SIZE; column++) {
                if (column + 1 < SIZE && isLegalSwap(row, column, row, column + 1)) return true;
                if (row + 1 < SIZE && isLegalSwap(row, column, row + 1, column)) return true;
            }
        }
        return false;
    }

    private boolean isLegalSwap(int row, int column, int nextRow, int nextColumn) {
        swap(row, column, nextRow, nextColumn);
        int first = board[row][column];
        int second = board[nextRow][nextColumn];
        boolean bothSpecial = isSpecial(first) && isSpecial(second);
        boolean colorBombSwap = specialType(first) == SPECIAL_COLOR
                || specialType(second) == SPECIAL_COLOR;
        MatchInfo matches = (bothSpecial || colorBombSwap) ? null : findMatches();
        boolean legal = bothSpecial || colorBombSwap || (matches.count > 0
                && (matches.cells[row][column] || matches.cells[nextRow][nextColumn]));
        swap(row, column, nextRow, nextColumn);
        return legal;
    }

    /** Shuffle the existing tiles, preserving special candies and the shared RNG stream. */
    private void shuffleBoard() {
        int[] tiles = new int[SIZE * SIZE];
        int index = 0;
        for (int[] row : board) for (int tile : row) tiles[index++] = tile;

        for (int attempt = 0; attempt < 500; attempt++) {
            int[] candidate = tiles.clone();
            for (int i = candidate.length - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                int value = candidate[i];
                candidate[i] = candidate[j];
                candidate[j] = value;
            }
            index = 0;
            for (int row = 0; row < SIZE; row++) {
                for (int column = 0; column < SIZE; column++) board[row][column] = candidate[index++];
            }
            if (findMatches().count == 0 && hasLegalMove()) return;
        }

        // Do not destroy the existing board if a rare shuffle cannot find a valid layout.
        index = 0;
        for (int row = 0; row < SIZE; row++) {
            for (int column = 0; column < SIZE; column++) board[row][column] = tiles[index++];
        }
    }

    static Result playSpecialSwapForTest(int[][] input, int row, int column,
                                           int nextRow, int nextColumn, long seed) {
        GameRules probe = new GameRules(seed, Integer.MAX_VALUE, 400);
        for (int r = 0; r < SIZE; r++) {
            System.arraycopy(input[r], 0, probe.board[r], 0, SIZE);
        }
        return probe.playMove(row, column, nextRow, nextColumn);
    }

    static Result playFirstLegalMoveForTest(long seed, int targetScore, int maxMoves) {
        GameRules probe = new GameRules(seed, targetScore, maxMoves);
        for (int row = 0; row < SIZE; row++) {
            for (int column = 0; column < SIZE; column++) {
                if (column + 1 < SIZE && probe.isLegalSwap(row, column, row, column + 1))
                    return probe.playMove(row, column, row, column + 1);
                if (row + 1 < SIZE && probe.isLegalSwap(row, column, row + 1, column))
                    return probe.playMove(row, column, row + 1, column);
            }
        }
        return probe.result();
    }

    static Result resolveMatchesForTest(int[][] input, long seed) {
        GameRules probe = new GameRules(seed, Integer.MAX_VALUE, 400);
        for (int row = 0; row < SIZE; row++) {
            System.arraycopy(input[row], 0, probe.board[row], 0, SIZE);
        }
        List<int[][]> frames = new ArrayList<>();
        frames.add(probe.getBoard());
        probe.resolvedMatchWaves = 0;
        MatchInfo matches = probe.findMatches();
        probe.resolveMatches(matches, 0, 0, frames);
        return new Result(probe.score, probe.moves, probe.resolvedMatchWaves,
                false, false, frames.toArray(new int[frames.size()][][]));
    }

    static boolean hasLegalMoveForTest(int[][] input) {
        GameRules probe = new GameRules(0L, Integer.MAX_VALUE, 400);
        for (int row = 0; row < SIZE; row++) System.arraycopy(input[row], 0, probe.board[row], 0, SIZE);
        return probe.hasLegalMove();
    }

    static int[][] shuffleBoardForTest(int[][] input, long seed) {
        GameRules probe = new GameRules(seed, Integer.MAX_VALUE, 400);
        for (int row = 0; row < SIZE; row++) System.arraycopy(input[row], 0, probe.board[row], 0, SIZE);
        probe.shuffleBoard();
        return probe.getBoard();
    }

    static int detectSpecialTypeForTest(int[][] testBoard) {
        GameRules probe = new GameRules(0L, Integer.MAX_VALUE, 400);
        for (int row = 0; row < SIZE; row++) {
            System.arraycopy(testBoard[row], 0, probe.board[row], 0, SIZE);
        }
        return probe.chooseSpecialType(probe.findMatches());
    }

    public int[][] getBoard() {
        int[][] copy = new int[SIZE][SIZE];
        for (int row = 0; row < SIZE; row++) System.arraycopy(board[row], 0, copy[row], 0, SIZE);
        return copy;
    }

    public int getScore() { return score; }
    public int getMoves() { return moves; }

    private Result result() {
        return new Result(score, moves, 0, false, finished, new int[][][]{getBoard()});
    }
}
