package com.app.tokiboom.game;

import org.junit.Test;

import static org.junit.Assert.*;

public class GameRulesTest {
    private int[][] patternedBoard() {
        int[][] board = new int[GameRules.SIZE][GameRules.SIZE];
        for (int row = 0; row < GameRules.SIZE; row++) {
            for (int column = 0; column < GameRules.SIZE; column++) {
                board[row][column] = ((row + column) % 6) + 1;
            }
        }
        return board;
    }

    private boolean hasImmediateMatch(int[][] board) {
        for (int row = 0; row < GameRules.SIZE; row++) {
            for (int column = 0; column < GameRules.SIZE - 2; column++) {
                int color = board[row][column] % 10;
                if (color == board[row][column + 1] % 10
                        && color == board[row][column + 2] % 10) return true;
            }
        }
        for (int column = 0; column < GameRules.SIZE; column++) {
            for (int row = 0; row < GameRules.SIZE - 2; row++) {
                int color = board[row][column] % 10;
                if (color == board[row + 1][column] % 10
                        && color == board[row + 2][column] % 10) return true;
            }
        }
        return false;
    }

    @Test
    public void sameSeedProducesSameInitialBoard() {
        GameRules first = new GameRules(987654321L, 500, 30);
        GameRules second = new GameRules(987654321L, 500, 30);
        assertArrayEquals(first.getBoard(), second.getBoard());
    }

    @Test
    public void initialBoardHasNoAutomaticThreeMatch() {
        GameRules rules = new GameRules(42L, 500, 30);
        int[][] board = rules.getBoard();
        assertEquals(GameRules.SIZE, board.length);
        for (int[] row : board) assertEquals(GameRules.SIZE, row.length);
        assertFalse(hasImmediateMatch(board));
        assertTrue(GameRules.hasLegalMoveForTest(board));
        for (int[] row : board) {
            for (int tile : row) assertTrue(tile >= 1 && tile <= 6);
        }
    }

    @Test
    public void invalidAndNonAdjacentMovesDoNotChangeBoardOrMoveCount() {
        GameRules rules = new GameRules(7L, 500, 30);
        int[][] before = rules.getBoard();

        GameRules.Result invalid = rules.playMove(-1, 0, 0, 0);
        assertEquals(0, invalid.moves);
        assertEquals(0, invalid.comboCount);
        assertArrayEquals(before, rules.getBoard());

        GameRules.Result nonAdjacent = rules.playMove(0, 0, 2, 0);
        assertEquals(0, nonAdjacent.moves);
        assertEquals(0, nonAdjacent.comboCount);
        assertArrayEquals(before, rules.getBoard());
    }

    @Test
    public void horizontalFourCreatesHorizontalRocket() {
        int[][] board = patternedBoard();
        for (int column = 0; column < 4; column++) board[0][column] = 1;
        assertEquals(GameRules.SPECIAL_ROCKET_H,
                GameRules.detectSpecialTypeForTest(board));
    }

    @Test
    public void simultaneousDifferentColorMatchDoesNotChangeFourMatchRocketColor() {
        int[][] board = new int[GameRules.SIZE][GameRules.SIZE];
        // Use a no-match background so only the two intended runs participate.
        for (int row = 0; row < GameRules.SIZE; row++) {
            for (int column = 0; column < GameRules.SIZE; column++) {
                board[row][column] = ((row * 2 + column) % 6) + 1;
            }
        }
        // The swapped/preferred tile belongs to a green triple, while the
        // separate four-run that earns the rocket is blue.
        for (int column = 0; column < 3; column++) board[0][column] = 3;
        for (int column = 2; column < 6; column++) board[3][column] = 5;

        GameRules.Result result = GameRules.resolveMatchesForTest(board, 24680L);
        boolean foundBlueRocket = false;
        boolean foundGreenRocket = false;
        for (int[][] frame : result.animationFrames) {
            for (int[] row : frame) {
                for (int tile : row) {
                    foundBlueRocket |= tile == 15;
                    foundGreenRocket |= tile == 13;
                }
            }
        }
        assertTrue("Four blue gems must create a blue rocket", foundBlueRocket);
        assertFalse("A separate green match must not recolor the blue rocket", foundGreenRocket);
    }

    @Test
    public void verticalFourCreatesVerticalRocket() {
        int[][] board = patternedBoard();
        for (int row = 2; row < 6; row++) board[row][2] = 1;
        assertEquals(GameRules.SPECIAL_ROCKET_V,
                GameRules.detectSpecialTypeForTest(board));
    }

    @Test
    public void fiveOrMoreInStraightLineCreatesColorBomb() {
        int[][] horizontal = patternedBoard();
        for (int column = 0; column < 5; column++) horizontal[0][column] = 1;
        assertEquals(GameRules.SPECIAL_COLOR,
                GameRules.detectSpecialTypeForTest(horizontal));

        int[][] vertical = patternedBoard();
        for (int row = 1; row < 6; row++) vertical[row][5] = 2;
        assertEquals(GameRules.SPECIAL_COLOR,
                GameRules.detectSpecialTypeForTest(vertical));
    }

    @Test
    public void tAndLIntersectionsCreateWrappedBomb() {
        int[][] tShape = patternedBoard();
        for (int column = 3; column <= 5; column++) tShape[4][column] = 1;
        for (int row = 3; row <= 5; row++) tShape[row][4] = 1;
        assertEquals(GameRules.SPECIAL_BOMB,
                GameRules.detectSpecialTypeForTest(tShape));

        int[][] lShape = patternedBoard();
        for (int row = 2; row <= 4; row++) lShape[row][2] = 3;
        for (int column = 2; column <= 4; column++) lShape[4][column] = 3;
        assertEquals(GameRules.SPECIAL_BOMB,
                GameRules.detectSpecialTypeForTest(lShape));
    }

    @Test
    public void fallingCandiesMatchingRocketActivateItInCascade() {
        int[][] board = patternedBoard();

        // A separate horizontal match clears the gap above the rocket.
        board[1][3] = 6;
        board[1][4] = 6;
        board[1][5] = 6;

        // The green candies are separated before gravity, then become
        // a vertical three-match with the horizontal green rocket.
        board[0][4] = 2;
        board[2][4] = 12; // horizontal rocket, base color green (2)
        board[3][4] = 2;

        GameRules.Result result = GameRules.resolveMatchesForTest(board, 24680L);

        assertTrue("The initial match and rocket cascade should both resolve",
                result.comboCount >= 2);
        assertTrue("The rocket's row blast should clear additional candies",
                result.score >= 14);
    }

    @Test
    public void adjacentRocketsCanBeSwappedAndCombined() {
        int[][] board = patternedBoard();
        board[4][4] = 12; // green horizontal rocket
        board[4][5] = 22; // blue horizontal rocket

        GameRules.Result result = GameRules.playSpecialSwapForTest(board, 4, 4, 4, 5, 13579L);

        assertEquals(1, result.moves);
        assertTrue("Rocket combo should resolve its cross blasts", result.comboCount >= 1);
        assertTrue("Both rocket rows and columns should score a large clear", result.score >= 25);
    }

    @Test
    public void adjacentBombsCanBeSwappedAndCombined() {
        int[][] board = patternedBoard();
        board[4][4] = 32;
        board[4][5] = 42;

        GameRules.Result result = GameRules.playSpecialSwapForTest(board, 4, 4, 4, 5, 21L);

        assertEquals(1, result.moves);
        assertTrue("Two bombs should clear both blast areas", result.score >= 20);
    }

    @Test
    public void rocketAndBombCanBeSwappedAndCombined() {
        int[][] board = patternedBoard();
        board[4][4] = 12;
        board[4][5] = 32;

        GameRules.Result result = GameRules.playSpecialSwapForTest(board, 4, 4, 4, 5, 22L);

        assertEquals(1, result.moves);
        assertTrue("Rocket and bomb effects should both resolve", result.score >= 15);
    }

    @Test
    public void colorBombAndRocketCanBeSwappedAndCombined() {
        int[][] board = patternedBoard();
        board[4][4] = 42;
        board[4][5] = 12;

        GameRules.Result result = GameRules.playSpecialSwapForTest(board, 4, 4, 4, 5, 23L);

        assertEquals(1, result.moves);
        assertTrue("Color bomb should clear the rocket color and activate its effect",
                result.score >= 9);
    }

    @Test
    public void colorBombAndWrappedBombCanBeSwappedAndCombined() {
        int[][] board = patternedBoard();
        board[4][4] = 42;
        board[4][5] = 32;

        GameRules.Result result = GameRules.playSpecialSwapForTest(board, 4, 4, 4, 5, 24L);

        assertEquals(1, result.moves);
        assertTrue("Color bomb and wrapped bomb should trigger together", result.score >= 9);
    }

    @Test
    public void colorBombCanBeSwappedWithAnyOfTheSixNormalColors() {
        for (int color = 1; color <= 6; color++) {
            int[][] board = patternedBoard();
            board[4][4] = 42; // color bomb
            board[4][5] = color; // any ordinary gem color

            GameRules.Result result = GameRules.playSpecialSwapForTest(
                    board, 4, 4, 4, 5, 300L + color);

            assertEquals("A color bomb should consume exactly one move for color " + color,
                    1, result.moves);
            assertTrue("Color bomb should activate with ordinary color " + color,
                    result.score >= 9);
        }
    }

    @Test
    public void twoColorBombsCanBeSwappedAndClearTheBoard() {
        int[][] board = patternedBoard();
        board[4][4] = 42;
        board[4][5] = 41;

        GameRules.Result result = GameRules.playSpecialSwapForTest(board, 4, 4, 4, 5, 25L);

        assertEquals(1, result.moves);
        assertTrue("Two color bombs should clear the full board", result.score >= 81);
    }

    @Test
    public void deadBoardIsShuffledIntoPlayableMatchFreeBoard() {
        int[][] dead = patternedBoard();
        assertFalse(GameRules.hasLegalMoveForTest(dead));
        int[][] shuffled = GameRules.shuffleBoardForTest(dead, 4242L);
        assertFalse(hasImmediateMatch(shuffled));
        assertTrue(GameRules.hasLegalMoveForTest(shuffled));
    }

    @Test
    public void finalAllowedMoveEndsTheGameWithoutAnExtraMove() {
        GameRules.Result result = GameRules.playFirstLegalMoveForTest(77L, Integer.MAX_VALUE, 1);
        assertEquals(1, result.moves);
        assertTrue(result.lost);
        GameRules.Result extra = GameRules.playFirstLegalMoveForTest(77L, Integer.MAX_VALUE, 1);
        assertEquals(1, extra.moves);
        assertTrue(extra.lost);
    }

    @Test
    public void boardGetterReturnsIndependentCopy() {
        GameRules rules = new GameRules(19L, 500, 30);
        int[][] first = rules.getBoard();
        int original = first[0][0];
        first[0][0] = 99;
        assertEquals(original, rules.getBoard()[0][0]);
    }
}
