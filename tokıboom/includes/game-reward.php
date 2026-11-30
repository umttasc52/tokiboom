<?php
declare(strict_types=1);

/** Server-owned reward curve matching the Android reward policy. */
function app_game_reward_points(int $level): int {
    if ($level < 1 || $level > 70) {
        throw new InvalidArgumentException('Unsupported game level');
    }
    return $level + 9;
}

/** Authoritative win thresholds copied from the Android level definitions. */
function app_game_reward_level_rules(int $level): array {
    static $scores = [
        50,100,130,140,150,160,170,180,190,200,
        210,220,230,240,250,260,270,280,290,300,
        310,320,330,340,350,360,370,380,390,400,
        410,420,430,440,450,460,470,480,490,500,
        510,520,530,540,550,560,570,580,590,600,
        610,620,630,640,650,660,670,680,690,700,
        705,710,715,720,725,730,735,740,750,755
    ];
    static $moves = [
        30,40,45,50,60,70,80,80,80,80,
        80,80,85,85,85,90,90,90,90,90,
        90,90,100,100,120,120,120,120,120,120,
        120,130,130,130,150,150,150,160,170,200,
        210,220,230,240,250,250,250,250,250,260,
        270,280,290,300,315,315,310,310,310,320,
        330,340,350,360,370,380,390,400,400,400
    ];
    if ($level < 1 || $level > 70) {
        throw new InvalidArgumentException('Unsupported game level');
    }
    return ['score' => $scores[$level - 1], 'moves' => $moves[$level - 1]];
}

/**
 * A deterministic 48-bit Java Random stream. Split multiplication keeps every
 * intermediate inside signed 64-bit PHP integers while preserving Java's bits.
 */
function app_game_reward_random_next(int &$seed, int $bits): int {
    $multiplier = 25214903917;
    $lowMask = 16777215;
    $low = $seed & $lowMask;
    $high = $seed >> 24;
    $lowProduct = $low * $multiplier + 11;
    $nextLow = $lowProduct & $lowMask;
    $carry = $lowProduct >> 24;
    $nextHigh = ($high * $multiplier + $carry) & $lowMask;
    $seed = ($nextHigh << 24) | $nextLow;
    return $seed >> (48 - $bits);
}

function app_game_reward_random_int(int &$seed, int $bound): int {
    if ($bound <= 0) {
        throw new InvalidArgumentException('Random bound must be positive');
    }
    if (($bound & (-$bound)) === $bound) {
        return (int)(($bound * app_game_reward_random_next($seed, 31)) >> 31);
    }
    do {
        $bits = app_game_reward_random_next($seed, 31);
        $value = $bits % $bound;
    } while (($bits - $value + ($bound - 1)) >= 2147483648);
    return $value;
}

/** Build the same 9x9 match-free starting board as GameRules.java. */
function app_game_reward_initial_board(int &$seed): array {
    $board = [];
    for ($row = 0; $row < 9; $row++) {
        $board[$row] = [];
        for ($column = 0; $column < 9; $column++) {
            do {
                $color = app_game_reward_random_int($seed, 6) + 1;
            } while (
                ($column >= 2 && $board[$row][$column - 1] === $color && $board[$row][$column - 2] === $color)
                || ($row >= 2 && $board[$row - 1][$column] === $color && $board[$row - 2][$column] === $color)
            );
            $board[$row][$column] = $color;
        }
    }
    return $board;
}

/** Return a boolean match matrix, counting crossing cells only once. */
function app_game_reward_find_matches(array $board): array {
    $matched = array_fill(0, 9, array_fill(0, 9, false));
    for ($row = 0; $row < 9; $row++) {
        $start = 0;
        while ($start < 9) {
            $color = $board[$row][$start];
            $end = $start + 1;
            if ($color > 0) {
                while ($end < 9 && $board[$row][$end] === $color) $end++;
            }
            if ($color > 0 && $end - $start >= 3) {
                for ($column = $start; $column < $end; $column++) $matched[$row][$column] = true;
            }
            $start = $end;
        }
    }
    for ($column = 0; $column < 9; $column++) {
        $start = 0;
        while ($start < 9) {
            $color = $board[$start][$column];
            $end = $start + 1;
            if ($color > 0) {
                while ($end < 9 && $board[$end][$column] === $color) $end++;
            }
            if ($color > 0 && $end - $start >= 3) {
                for ($row = $start; $row < $end; $row++) $matched[$row][$column] = true;
            }
            $start = $end;
        }
    }
    $count = 0;
    for ($row = 0; $row < 9; $row++) {
        for ($column = 0; $column < 9; $column++) {
            if ($matched[$row][$column]) $count++;
        }
    }
    return ['matrix' => $matched, 'count' => $count];
}

/** Replay every submitted swipe using the server's own board and random stream. */
function app_game_reward_verify_moves(int $level, int $seed, array $moves): array {
    $rules = app_game_reward_level_rules($level);
    if (count($moves) < 1 || count($moves) > $rules['moves'] + 1) {
        return ['won' => false, 'error' => 'Invalid move history'];
    }

    // Match java.util.Random(long): scramble the external seed before first draw.
    $seed = ($seed ^ 25214903917) & 281474976710655;
    $board = app_game_reward_initial_board($seed);
    $score = 0;
    $moveCount = 0;
    $won = false;
    $lost = false;

    foreach ($moves as $move) {
        if ($won || $lost || !is_array($move) || count($move) !== 4 || array_keys($move) !== [0, 1, 2, 3]) {
            return ['won' => false, 'error' => 'Invalid move history'];
        }
        $values = array_values($move);
        foreach ($values as $value) {
            if (!is_int($value)) return ['won' => false, 'error' => 'Invalid move history'];
        }
        [$row, $column, $nextRow, $nextColumn] = $values;
        if ($row < 0 || $row > 8 || $column < 0 || $column > 8
            || $nextRow < 0 || $nextRow > 8 || $nextColumn < 0 || $nextColumn > 8
            || abs($row - $nextRow) + abs($column - $nextColumn) !== 1) {
            return ['won' => false, 'error' => 'Invalid move history'];
        }

        $moveCount++;
        $temporary = $board[$row][$column];
        $board[$row][$column] = $board[$nextRow][$nextColumn];
        $board[$nextRow][$nextColumn] = $temporary;
        $matches = app_game_reward_find_matches($board);
        if ($matches['count'] === 0) {
            $temporary = $board[$row][$column];
            $board[$row][$column] = $board[$nextRow][$nextColumn];
            $board[$nextRow][$nextColumn] = $temporary;
        } else {
            // Resolve every cascade before checking the level result, matching Android.
            while ($matches['count'] > 0) {
                $matrix = $matches['matrix'];
                $score += $matches['count'];
                for ($r = 0; $r < 9; $r++) {
                    for ($c = 0; $c < 9; $c++) {
                        if ($matrix[$r][$c]) $board[$r][$c] = 0;
                    }
                }
                for ($c = 0; $c < 9; $c++) {
                    $write = 8;
                    for ($r = 8; $r >= 0; $r--) {
                        if ($board[$r][$c] !== 0) {
                            $board[$write][$c] = $board[$r][$c];
                            $write--;
                        }
                    }
                    while ($write >= 0) {
                        $board[$write][$c] = app_game_reward_random_int($seed, 6) + 1;
                        $write--;
                    }
                }
                $matches = app_game_reward_find_matches($board);
            }
        }

        $won = $score >= $rules['score'];
        $lost = !$won && $moveCount > $rules['moves'];
    }

    return [
        'won' => $won,
        'lost' => $lost,
        'score' => $score,
        'moves' => $moveCount,
        'board' => $board
    ];
}

function app_game_reward_json(array $data): void {
    header('Content-Type: application/json; charset=utf-8');
    header('Cache-Control: no-store, private');
    header('Pragma: no-cache');
    echo json_encode($data, JSON_UNESCAPED_SLASHES);
}
