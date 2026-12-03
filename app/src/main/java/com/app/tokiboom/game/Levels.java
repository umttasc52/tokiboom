package com.app.tokiboom.game;

import android.content.Context;

import com.app.tokiboom.R;
import com.app.tokiboom.activities.GameActivity;

/** Supplies the client-side display requirements for the 70 supported levels. */
public final class Levels {
    private static final int[] TARGET_SCORES = {
        50, // Level 1
        100, // Level 2
        130, // Level 3
        140, // Level 4
        150, // Level 5
        160, // Level 6
        170, // Level 7
        180, // Level 8
        190, // Level 9
        200, // Level 10
        210, // Level 11
        220, // Level 12
        230, // Level 13
        240, // Level 14
        250, // Level 15
        260, // Level 16
        270, // Level 17
        280, // Level 18
        290, // Level 19
        300, // Level 20
        310, // Level 21
        320, // Level 22
        330, // Level 23
        340, // Level 24
        350, // Level 25
        360, // Level 26
        370, // Level 27
        380, // Level 28
        390, // Level 29
        400, // Level 30
        410, // Level 31
        420, // Level 32
        430, // Level 33
        440, // Level 34
        450, // Level 35
        460, // Level 36
        470, // Level 37
        480, // Level 38
        490, // Level 39
        500, // Level 40
        510, // Level 41
        520, // Level 42
        530, // Level 43
        540, // Level 44
        550, // Level 45
        560, // Level 46
        570, // Level 47
        580, // Level 48
        590, // Level 49
        600, // Level 50
        610, // Level 51
        620, // Level 52
        630, // Level 53
        640, // Level 54
        650, // Level 55
        660, // Level 56
        670, // Level 57
        680, // Level 58
        690, // Level 59
        700, // Level 60
        705, // Level 61
        710, // Level 62
        715, // Level 63
        720, // Level 64
        725, // Level 65
        730, // Level 66
        735, // Level 67
        740, // Level 68
        750, // Level 69
        755, // Level 70
    };

    private static final int[] MAX_MOVES = {
        30, // Level 1
        40, // Level 2
        45, // Level 3
        50, // Level 4
        60, // Level 5
        70, // Level 6
        80, // Level 7
        80, // Level 8
        80, // Level 9
        80, // Level 10
        80, // Level 11
        80, // Level 12
        85, // Level 13
        85, // Level 14
        85, // Level 15
        90, // Level 16
        90, // Level 17
        90, // Level 18
        90, // Level 19
        90, // Level 20
        90, // Level 21
        90, // Level 22
        100, // Level 23
        100, // Level 24
        120, // Level 25
        120, // Level 26
        120, // Level 27
        120, // Level 28
        120, // Level 29
        120, // Level 30
        120, // Level 31
        130, // Level 32
        130, // Level 33
        130, // Level 34
        150, // Level 35
        150, // Level 36
        150, // Level 37
        160, // Level 38
        170, // Level 39
        200, // Level 40
        210, // Level 41
        220, // Level 42
        230, // Level 43
        240, // Level 44
        250, // Level 45
        250, // Level 46
        250, // Level 47
        250, // Level 48
        250, // Level 49
        260, // Level 50
        270, // Level 51
        280, // Level 52
        290, // Level 53
        300, // Level 54
        315, // Level 55
        315, // Level 56
        310, // Level 57
        310, // Level 58
        310, // Level 59
        320, // Level 60
        330, // Level 61
        340, // Level 62
        350, // Level 63
        360, // Level 64
        370, // Level 65
        380, // Level 66
        390, // Level 67
        400, // Level 68
        400, // Level 69
        400, // Level 70
    };

    private Levels() {
    }

    static Requirements getRequirements(int level) {
        if (level < 1 || level > TARGET_SCORES.length) {
            return null;
        }

        int index = level - 1;
        return new Requirements(TARGET_SCORES[index], MAX_MOVES[index], level + 9);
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
        GameView.userPoints = requirements.rewardPoints;
    }

    static final class Requirements {
        final int targetScore;
        final int maxMoves;
        final int rewardPoints;

        Requirements(int targetScore, int maxMoves, int rewardPoints) {
            this.targetScore = targetScore;
            this.maxMoves = maxMoves;
            this.rewardPoints = rewardPoints;
        }
    }
}
