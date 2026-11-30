package com.app.tokiboom.game;

public final class GameRulesParityTest {
    public static void main(String[] args) {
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
