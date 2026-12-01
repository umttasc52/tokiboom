package com.app.tokiboom.game;

public final class GameRulesParityTest {
    private static void assertSpecialPattern(int runLength, int expectedType) {
        int[][] board = patternedBoard();
        for (int column = 0; column < runLength; column++) board[0][column] = 1;
        int actual = GameRules.detectSpecialTypeForTest(board);
        if (actual != expectedType) throw new AssertionError("Expected special type " + expectedType + " for run " + runLength + ", got " + actual);
    }

    private static void assertVerticalSpecialPattern(int runLength, int expectedType) {
        int[][] board = patternedBoard();
        for (int row = 2; row < 2 + runLength; row++) board[row][2] = 1;
        int actual = GameRules.detectSpecialTypeForTest(board);
        if (actual != expectedType) throw new AssertionError("Expected vertical special type " + expectedType + ", got " + actual);
    }

    private static void assertTJunction(int expectedType) {
        int[][] board = patternedBoard();
        for (int column = 3; column <= 5; column++) board[4][column] = 1;
        for (int row = 3; row <= 5; row++) board[row][4] = 1;
        int actual = GameRules.detectSpecialTypeForTest(board);
        if (actual != expectedType) throw new AssertionError("Expected T/L bomb type " + expectedType + ", got " + actual);
    }

    private static int[][] patternedBoard() {
        int[][] board = new int[GameRules.SIZE][GameRules.SIZE];
        for (int row = 0; row < GameRules.SIZE; row++)
            for (int column = 0; column < GameRules.SIZE; column++)
                board[row][column] = (row + column) % 6 + 1;
        return board;
    }

    private static void printBoardVector(int[][] board) {
        StringBuilder json = new StringBuilder();
        json.append("{\"board\":[");
        for (int row = 0; row < GameRules.SIZE; row++) {
            if (row > 0) json.append(',');
            json.append('[');
            for (int column = 0; column < GameRules.SIZE; column++) {
                if (column > 0) json.append(',');
                json.append(board[row][column]);
            }
            json.append(']');
        }
        json.append("]}");
        System.out.print(json);
    }

    public static void main(String[] args) {
        if (args.length > 0 && "--shuffle-vector".equals(args[0])) {
            printBoardVector(GameRules.shuffleBoardForTest(patternedBoard(), 4242L));
            return;
        }

        assertSpecialPattern(4, GameRules.SPECIAL_ROCKET_H);
        assertSpecialPattern(5, GameRules.SPECIAL_COLOR);
        assertSpecialPattern(6, GameRules.SPECIAL_COLOR);
        assertVerticalSpecialPattern(4, GameRules.SPECIAL_ROCKET_V);
        assertTJunction(GameRules.SPECIAL_BOMB);

        GameRules rules = new GameRules(123456789L, 50, 30);
        int[][] moves = {
                {0, 0, 0, 1},
                {4, 4, 4, 5},
                {8, 8, 7, 8},
                {2, 3, 2, 4},
                {5, 2, 5, 3}
        };
        GameRules.Result result = null;
        for (int[] move : moves) {
            result = rules.playMove(move[0], move[1], move[2], move[3]);
        }
        int[][] board = rules.getBoard();
        StringBuilder json = new StringBuilder();
        json.append("{\"board\":[");
        for (int row = 0; row < GameRules.SIZE; row++) {
            if (row > 0) json.append(',');
            json.append('[');
            for (int column = 0; column < GameRules.SIZE; column++) {
                if (column > 0) json.append(',');
                json.append(board[row][column]);
            }
            json.append(']');
        }
        json.append("],\"score\":").append(result.score);
        json.append(",\"moves\":").append(result.moves).append('}');
        System.out.print(json);
    }
}
