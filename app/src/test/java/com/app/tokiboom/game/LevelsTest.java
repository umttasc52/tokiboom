package com.app.tokiboom.game;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertNotNull;

public class LevelsTest {

    @Test
    public void rejectsUnsupportedLevels() {
        assertNull(Levels.getRequirements(0));
        assertNull(Levels.getRequirements(71));
    }

    @Test
    public void preservesRepresentativeScoreAndMoveRequirements() {
        assertRequirements(1, 50, 30);
        assertRequirements(13, 230, 85);
        assertRequirements(25, 350, 120);
        assertRequirements(35, 450, 150);
        assertRequirements(40, 500, 200);
        assertRequirements(57, 670, 310);
        assertRequirements(70, 755, 400);
    }

    @Test
    public void rewardPointsMatchTheServerLevelSchedule() {
        for (int level = 1; level <= 70; level++) {
            Levels.Requirements requirements = Levels.getRequirements(level);
            assertNotNull(requirements);
            assertEquals(level + 9, requirements.rewardPoints);
        }
    }

    private void assertRequirements(int level, int targetScore, int maxMoves) {
        Levels.Requirements requirements = Levels.getRequirements(level);
        assertNotNull(requirements);
        assertEquals(targetScore, requirements.targetScore);
        assertEquals(maxMoves, requirements.maxMoves);
    }
}
