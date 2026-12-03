package com.app.tokiboom.game;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertNotNull;

public class LevelsTest {
    @Test
    public void rejectsUnsupportedLevels() {
        assertNull(Levels.getRequirements(0));
        assertNull(Levels.getRequirements(201));
    }

    @Test
    public void supportsTwoHundredProgressivelyHarderLevels() {
        assertRequirements(1, 50, 30);
        assertRequirements(100, 99, 26);
        assertRequirements(200, 149, 20);
        assertNull(Levels.getRequirements(201));
    }

    @Test
    public void targetScoreNeverDecreasesAndMovesNeverIncrease() {
        int previousScore = 0;
        int previousMoves = Integer.MAX_VALUE;
        for (int level = 1; level <= 200; level++) {
            Levels.Requirements requirements = Levels.getRequirements(level);
            assertNotNull(requirements);
            if (level > 1) {
                org.junit.Assert.assertTrue(requirements.targetScore >= previousScore);
                org.junit.Assert.assertTrue(requirements.maxMoves <= previousMoves);
            }
            previousScore = requirements.targetScore;
            previousMoves = requirements.maxMoves;
        }
    }

    private void assertRequirements(int level, int targetScore, int maxMoves) {
        Levels.Requirements requirements = Levels.getRequirements(level);
        assertNotNull(requirements);
        assertEquals(targetScore, requirements.targetScore);
        assertEquals(maxMoves, requirements.maxMoves);
    }
}
