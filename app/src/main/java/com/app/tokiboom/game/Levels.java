package com.app.tokiboom.game;

import android.content.Context;

import com.app.tokiboom.R;
import com.app.tokiboom.activities.GameActivity;

/** Supplies the client-side display requirements for the 200 supported levels. */
public final class Levels {
    private static final int MAX_LEVEL = 200;

    private Levels() {
    }

    static Requirements getRequirements(int level) {
        if (level < 1 || level > MAX_LEVEL) return null;
        int progress = level - 1;
        int targetScore = 50 + (progress * 99 / (MAX_LEVEL - 1));
        int maxMoves = 30 - (progress * 10 / (MAX_LEVEL - 1));
        return new Requirements(targetScore, maxMoves);
    }

    public static void setGameLevelDetails(Context context, int level) {
        Requirements requirements = getRequirements(level);
        if (requirements == null) {
            if (GameActivity.gameLevelRequireTxt != null) {
                GameActivity.gameLevelRequireTxt.setText("Hedef puan yok");
            }
            if (GameActivity.gameLevelMovesTxt != null) {
                GameActivity.gameLevelMovesTxt.setText("Hamle yok");
            }
            return;
        }

        if (GameActivity.gameLevelRequireTxt != null) {
            GameActivity.gameLevelRequireTxt.setText(String.valueOf(requirements.targetScore));
        }
        if (GameActivity.gameLevelMovesTxt != null) {
            GameActivity.gameLevelMovesTxt.setText(String.valueOf(requirements.maxMoves));
        }

        GameActivity.levelScore = requirements.targetScore;
        GameActivity.levelMoves = requirements.maxMoves;
    }

    static final class Requirements {
        final int targetScore;
        final int maxMoves;

        Requirements(int targetScore, int maxMoves) {
            this.targetScore = targetScore;
            this.maxMoves = maxMoves;
        }
    }
}
