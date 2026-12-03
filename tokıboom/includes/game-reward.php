<?php
declare(strict_types=1);

/** Returns a random reward in the supported per-level range. */
function app_game_reward_generate_points(int $level): int {
    if ($level < 1 || $level > 200) {
        throw new InvalidArgumentException('Unsupported game level');
    }
    return random_int(1, 50);
}

/**
 * Gets or creates the immutable reward assigned to one user's level.
 * Call inside the caller's transaction after locking the user row.
 */
function app_game_reward_get_or_create_points(PDO $dbh, int $userId, int $level): int {
    if ($userId <= 0 || $level < 1 || $level > 200) {
        throw new InvalidArgumentException('Invalid user level reward');
    }
    $find = $dbh->prepare(
        'SELECT points FROM game_user_level_rewards WHERE user_id=:uid AND level=:level FOR UPDATE'
    );
    $find->execute(['uid' => $userId, 'level' => $level]);
    $points = $find->fetchColumn();
    if ($points !== false) return (int)$points;

    $points = app_game_reward_generate_points($level);
    $insert = $dbh->prepare(
        'INSERT INTO game_user_level_rewards(user_id,level,points,created_at)
         VALUES(:uid,:level,:points,UTC_TIMESTAMP())'
    );
    $insert->execute(['uid' => $userId, 'level' => $level, 'points' => $points]);
    return $points;
}

/** Authoritative win thresholds mirrored by Android Levels.java. */
function app_game_reward_level_rules(int $level): array {
    if ($level < 1 || $level > 200) {
        throw new InvalidArgumentException('Unsupported game level');
    }
    $progress = $level - 1;
    return [
        'score' => 50 + intdiv($progress * 99, 199),
        'moves' => 30 - intdiv($progress * 10, 199)
    ];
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
    if (!app_game_reward_has_legal_move($board)) {
        app_game_reward_shuffle_board($board, $seed);
    }
    return $board;
}

/** Special tiles use type*10+baseColor; normal candies remain 1..6. */
function app_game_reward_base_color(int $tile): int {
    return $tile <= 0 ? 0 : $tile % 10;
}
function app_game_reward_is_special(int $tile): bool {
    return $tile >= 11;
}
function app_game_reward_special_type(int $tile): int {
    return intdiv($tile, 10);
}
function app_game_reward_has_horizontal_at(array $cells, int $row, int $column): bool {
    $left = $column - 1;
    while ($left >= 0 && $cells[$row][$left]) $left--;
    $right = $column + 1;
    while ($right < 9 && $cells[$row][$right]) $right++;
    return $right - $left - 1 >= 3;
}

/** Find match runs and the shape needed to create a special tile. */
function app_game_reward_find_matches(array $board): array {
    $cells = array_fill(0, 9, array_fill(0, 9, false));
    $horizontalMax = 0;
    $verticalMax = 0;
    $hAnchorRow = -1;
    $hAnchorColumn = -1;
    $vAnchorRow = -1;
    $vAnchorColumn = -1;
    $intersectionRow = -1;
    $intersectionColumn = -1;

    for ($row = 0; $row < 9; $row++) {
        $start = 0;
        while ($start < 9) {
            $color = app_game_reward_base_color($board[$row][$start]);
            $end = $start + 1;
            if ($color > 0) {
                while ($end < 9 && app_game_reward_base_color($board[$row][$end]) === $color) $end++;
            }
            $length = $end - $start;
            if ($color > 0 && $length >= 3) {
                for ($c = $start; $c < $end; $c++) $cells[$row][$c] = true;
                if ($length > $horizontalMax) {
                    $horizontalMax = $length;
                    $hAnchorRow = $row;
                    $hAnchorColumn = $start + intdiv($length, 2);
                }
            }
            $start = $end;
        }
    }

    for ($column = 0; $column < 9; $column++) {
        $start = 0;
        while ($start < 9) {
            $color = app_game_reward_base_color($board[$start][$column]);
            $end = $start + 1;
            if ($color > 0) {
                while ($end < 9 && app_game_reward_base_color($board[$end][$column]) === $color) $end++;
            }
            $length = $end - $start;
            if ($color > 0 && $length >= 3) {
                for ($r = $start; $r < $end; $r++) {
                    $cells[$r][$column] = true;
                    if ($intersectionRow < 0 && app_game_reward_has_horizontal_at($cells, $r, $column)) {
                        $intersectionRow = $r;
                        $intersectionColumn = $column;
                    }
                }
                if ($length > $verticalMax) {
                    $verticalMax = $length;
                    $vAnchorRow = $start + intdiv($length, 2);
                    $vAnchorColumn = $column;
                }
            }
            $start = $end;
        }
    }

    $count = 0;
    for ($r = 0; $r < 9; $r++) for ($c = 0; $c < 9; $c++) if ($cells[$r][$c]) $count++;
    return [
        'matrix' => $cells, 'count' => $count,
        'horizontal_max' => $horizontalMax, 'vertical_max' => $verticalMax,
        'intersection_row' => $intersectionRow, 'intersection_column' => $intersectionColumn,
        'horizontal_anchor_row' => $hAnchorRow, 'horizontal_anchor_column' => $hAnchorColumn,
        'vertical_anchor_row' => $vAnchorRow, 'vertical_anchor_column' => $vAnchorColumn
    ];
}

function app_game_reward_choose_special_type(array $matches): int {
    if ($matches['horizontal_max'] >= 5 || $matches['vertical_max'] >= 5) return 4;
    if ($matches['intersection_row'] >= 0) return 3;
    if ($matches['horizontal_max'] >= 4) return 1;
    if ($matches['vertical_max'] >= 4) return 2;
    return 0;
}

function app_game_reward_mark_cell(array &$clear, array &$queue, array $board, int $row, int $column): void {
    $clear[$row][$column] = true;
    if (app_game_reward_is_special($board[$row][$column])) $queue[] = [$row, $column];
}
function app_game_reward_mark_row(array &$clear, int $row): void {
    for ($c = 0; $c < 9; $c++) $clear[$row][$c] = true;
}
function app_game_reward_mark_column(array &$clear, int $column): void {
    for ($r = 0; $r < 9; $r++) $clear[$r][$column] = true;
}
function app_game_reward_mark_area(array &$clear, int $row, int $column, int $radius): void {
    for ($r = max(0, $row - $radius); $r <= min(8, $row + $radius); $r++) {
        for ($c = max(0, $column - $radius); $c <= min(8, $column + $radius); $c++) $clear[$r][$c] = true;
    }
}

/** Resolve activated specials, including secondary specials hit by their blast. */
function app_game_reward_apply_special_effects(array $board, array &$clear, array $queue, int $targetColor): void {
    $processed = array_fill(0, 9, array_fill(0, 9, false));
    while (count($queue) > 0) {
        $position = array_shift($queue);
        [$row, $column] = $position;
        if ($row < 0 || $row > 8 || $column < 0 || $column > 8 || $processed[$row][$column]) continue;
        $tile = $board[$row][$column];
        if (!app_game_reward_is_special($tile)) continue;
        $processed[$row][$column] = true;
        $clear[$row][$column] = true;
        $type = app_game_reward_special_type($tile);
        if ($type === 1) {
            for ($c = 0; $c < 9; $c++) app_game_reward_mark_cell($clear, $queue, $board, $row, $c);
        } elseif ($type === 2) {
            for ($r = 0; $r < 9; $r++) app_game_reward_mark_cell($clear, $queue, $board, $r, $column);
        } elseif ($type === 3) {
            for ($r = max(0, $row - 1); $r <= min(8, $row + 1); $r++) {
                for ($c = max(0, $column - 1); $c <= min(8, $column + 1); $c++) {
                    app_game_reward_mark_cell($clear, $queue, $board, $r, $c);
                }
            }
        } elseif ($type === 4) {
            $color = $targetColor > 0 ? $targetColor : app_game_reward_base_color($tile);
            for ($r = 0; $r < 9; $r++) {
                for ($c = 0; $c < 9; $c++) {
                    if (app_game_reward_base_color($board[$r][$c]) === $color) {
                        app_game_reward_mark_cell($clear, $queue, $board, $r, $c);
                    }
                }
            }
        }
    }
}

function app_game_reward_clear_and_score(array &$board, array $clear, int &$score): void {
    for ($r = 0; $r < 9; $r++) {
        for ($c = 0; $c < 9; $c++) {
            if ($clear[$r][$c] && $board[$r][$c] !== 0) {
                $board[$r][$c] = 0;
                $score++;
            }
        }
    }
}
function app_game_reward_gravity(array &$board, int &$seed): void {
    for ($c = 0; $c < 9; $c++) {
        $write = 8;
        for ($r = 8; $r >= 0; $r--) {
            if ($board[$r][$c] !== 0) $board[$write--][$c] = $board[$r][$c];
        }
        while ($write >= 0) $board[$write--][$c] = app_game_reward_random_int($seed, 6) + 1;
    }
}

/** Return true when at least one adjacent swap can create a match or special combo. */
function app_game_reward_has_legal_move(array $board): bool {
    for ($row = 0; $row < 9; $row++) {
        for ($column = 0; $column < 9; $column++) {
            foreach ([[0, 1], [1, 0]] as [$dr, $dc]) {
                $nextRow = $row + $dr;
                $nextColumn = $column + $dc;
                if ($nextRow >= 9 || $nextColumn >= 9) continue;
                $first = $board[$row][$column];
                $second = $board[$nextRow][$nextColumn];
                $board[$row][$column] = $second;
                $board[$nextRow][$nextColumn] = $first;
                $first = $board[$row][$column];
                $second = $board[$nextRow][$nextColumn];
                $bothSpecial = app_game_reward_is_special($first) && app_game_reward_is_special($second);
                $colorBombSwap = app_game_reward_special_type($first) === 4
                    || app_game_reward_special_type($second) === 4;
                $matches = ($bothSpecial || $colorBombSwap)
                    ? ['count' => 0, 'matrix' => array_fill(0, 9, array_fill(0, 9, false))]
                    : app_game_reward_find_matches($board);
                $legal = $bothSpecial || $colorBombSwap || ($matches['count'] > 0
                    && ($matches['matrix'][$row][$column] || $matches['matrix'][$nextRow][$nextColumn]));
                $board[$row][$column] = $first;
                $board[$nextRow][$nextColumn] = $second;
                if ($legal) return true;
            }
        }
    }
    return false;
}

/** Shuffle existing tiles with the same Java Random stream used by Android. */
function app_game_reward_shuffle_board(array &$board, int &$seed): bool {
    $tiles = [];
    for ($row = 0; $row < 9; $row++) {
        for ($column = 0; $column < 9; $column++) $tiles[] = $board[$row][$column];
    }
    for ($attempt = 0; $attempt < 500; $attempt++) {
        $candidate = $tiles;
        for ($i = count($candidate) - 1; $i > 0; $i--) {
            $j = app_game_reward_random_int($seed, $i + 1);
            [$candidate[$i], $candidate[$j]] = [$candidate[$j], $candidate[$i]];
        }
        $index = 0;
        for ($row = 0; $row < 9; $row++) {
            for ($column = 0; $column < 9; $column++) $board[$row][$column] = $candidate[$index++];
        }
        if (app_game_reward_find_matches($board)['count'] === 0
            && app_game_reward_has_legal_move($board)) return true;
    }
    $index = 0;
    for ($row = 0; $row < 9; $row++) {
        for ($column = 0; $column < 9; $column++) $board[$row][$column] = $tiles[$index++];
    }
    return false;
}

function app_game_reward_resolve_matches(array &$board, int &$seed, int &$score, array $matches, int $preferredRow, int $preferredColumn): void {
    while ($matches['count'] > 0) {
        $specialType = app_game_reward_choose_special_type($matches);
        $anchorRow = -1;
        $anchorColumn = -1;
        if ($specialType !== 0) {
            $preferredIsNormal = $matches['matrix'][$preferredRow][$preferredColumn]
                && !app_game_reward_is_special($board[$preferredRow][$preferredColumn]);
            $preferredColor = $preferredIsNormal
                ? app_game_reward_base_color($board[$preferredRow][$preferredColumn]) : 0;
            $targetRow = -1;
            $targetColumn = -1;
            if ($specialType === 3 && $matches['intersection_row'] >= 0) {
                $targetRow = $matches['intersection_row'];
                $targetColumn = $matches['intersection_column'];
            } elseif ($specialType === 1) {
                $targetRow = $matches['horizontal_anchor_row'];
                $targetColumn = $matches['horizontal_anchor_column'];
            } elseif ($specialType === 2) {
                $targetRow = $matches['vertical_anchor_row'];
                $targetColumn = $matches['vertical_anchor_column'];
            } elseif ($specialType === 4) {
                if ($matches['horizontal_max'] >= 5) {
                    $targetRow = $matches['horizontal_anchor_row'];
                    $targetColumn = $matches['horizontal_anchor_column'];
                }
                if ($matches['vertical_max'] >= 5 && ($targetRow < 0
                    || $matches['vertical_max'] > $matches['horizontal_max'])) {
                    $targetRow = $matches['vertical_anchor_row'];
                    $targetColumn = $matches['vertical_anchor_column'];
                }
            }
            $targetColor = $targetRow >= 0
                ? app_game_reward_base_color($board[$targetRow][$targetColumn]) : 0;
            $preferredMatchesTarget = $preferredColor > 0 && (
                $preferredColor === $targetColor
                || ($specialType === 4 && (
                    ($matches['horizontal_max'] >= 5
                        && $preferredColor === app_game_reward_base_color($board[$matches['horizontal_anchor_row']][$matches['horizontal_anchor_column']]))
                    || ($matches['vertical_max'] >= 5
                        && $preferredColor === app_game_reward_base_color($board[$matches['vertical_anchor_row']][$matches['vertical_anchor_column']]))
                ))
            );
            if ($preferredMatchesTarget) {
                $anchorRow = $preferredRow;
                $anchorColumn = $preferredColumn;
            } elseif ($targetRow >= 0 && $matches['matrix'][$targetRow][$targetColumn]
                && !app_game_reward_is_special($board[$targetRow][$targetColumn])) {
                $anchorRow = $targetRow;
                $anchorColumn = $targetColumn;
            } else {
                for ($r = 0; $r < 9 && $anchorRow < 0; $r++) {
                    for ($c = 0; $c < 9; $c++) {
                        if ($matches['matrix'][$r][$c] && !app_game_reward_is_special($board[$r][$c])) {
                            $anchorRow = $r;
                            $anchorColumn = $c;
                            break;
                        }
                    }
                }
            }
        }

        $clear = $matches['matrix'];
        if ($anchorRow >= 0) {
            $board[$anchorRow][$anchorColumn] = $specialType * 10 + app_game_reward_base_color($board[$anchorRow][$anchorColumn]);
            $clear[$anchorRow][$anchorColumn] = false;
        }
        $queue = [];
        for ($r = 0; $r < 9; $r++) {
            for ($c = 0; $c < 9; $c++) {
                if ($clear[$r][$c] && app_game_reward_is_special($board[$r][$c])) $queue[] = [$r, $c];
            }
        }
        app_game_reward_apply_special_effects($board, $clear, $queue, 0);
        app_game_reward_clear_and_score($board, $clear, $score);
        app_game_reward_gravity($board, $seed);
        $matches = app_game_reward_find_matches($board);
    }
}

function app_game_reward_resolve_special_swap(array &$board, int &$seed, int &$score, int $row, int $column, int $nextRow, int $nextColumn): void {
    $first = $board[$row][$column];
    $second = $board[$nextRow][$nextColumn];
    $clear = array_fill(0, 9, array_fill(0, 9, false));
    if (app_game_reward_is_special($first) && app_game_reward_is_special($second)) {
        $firstType = app_game_reward_special_type($first);
        $secondType = app_game_reward_special_type($second);
        if ($firstType === 4 && $secondType === 4) {
            $clear = array_fill(0, 9, array_fill(0, 9, true));
        } elseif (($firstType === 1 || $firstType === 2) && ($secondType === 1 || $secondType === 2)) {
            app_game_reward_mark_row($clear, $row);
            app_game_reward_mark_column($clear, $column);
            app_game_reward_mark_row($clear, $nextRow);
            app_game_reward_mark_column($clear, $nextColumn);
        } elseif ($firstType === 3 && $secondType === 3) {
            app_game_reward_mark_area($clear, $row, $column, 2);
            app_game_reward_mark_area($clear, $nextRow, $nextColumn, 2);
        } else {
            $queue = [[$row, $column], [$nextRow, $nextColumn]];
            $target = app_game_reward_base_color($firstType === 4 ? $second : $first);
            app_game_reward_apply_special_effects($board, $clear, $queue, $target);
        }
        if (!(($firstType === 4 && $secondType === 4))
            && ((($firstType === 1 || $firstType === 2) && ($secondType === 1 || $secondType === 2))
                || ($firstType === 3 && $secondType === 3))) {
            $chain = [];
            for ($r = 0; $r < 9; $r++) {
                for ($c = 0; $c < 9; $c++) {
                    if ($clear[$r][$c] && app_game_reward_is_special($board[$r][$c])) $chain[] = [$r, $c];
                }
            }
            app_game_reward_apply_special_effects($board, $clear, $chain, 0);
        }
    } else {
        $specialRow = app_game_reward_is_special($first) ? $row : $nextRow;
        $specialColumn = app_game_reward_is_special($first) ? $column : $nextColumn;
        $partner = app_game_reward_is_special($first) ? $second : $first;
        $clear[$row][$column] = true;
        $clear[$nextRow][$nextColumn] = true;
        $queue = [[$specialRow, $specialColumn]];
        app_game_reward_apply_special_effects($board, $clear, $queue, app_game_reward_base_color($partner));
    }
    app_game_reward_clear_and_score($board, $clear, $score);
    app_game_reward_gravity($board, $seed);
    $matches = app_game_reward_find_matches($board);
    app_game_reward_resolve_matches($board, $seed, $score, $matches, $nextRow, $nextColumn);
}

/** Replay every swipe with the same special-tile rules and Java Random stream. */
function app_game_reward_verify_moves(int $level, int $seed, array $moves): array {
    $rules = app_game_reward_level_rules($level);
    // Invalid swipes are recorded by Android for replay, but do not consume a move.
    // Keep a generous history bound to prevent oversized submissions.
    if (count($moves) < 1 || count($moves) > 1000) {
        return ['won' => false, 'error' => 'Invalid move history'];
    }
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
        foreach ($move as $value) if (!is_int($value)) return ['won' => false, 'error' => 'Invalid move history'];
        [$row, $column, $nextRow, $nextColumn] = $move;
        if ($row < 0 || $row > 8 || $column < 0 || $column > 8
            || $nextRow < 0 || $nextRow > 8 || $nextColumn < 0 || $nextColumn > 8
            || abs($row - $nextRow) + abs($column - $nextColumn) !== 1) {
            return ['won' => false, 'error' => 'Invalid move history'];
        }

        $temporary = $board[$row][$column];
        $board[$row][$column] = $board[$nextRow][$nextColumn];
        $board[$nextRow][$nextColumn] = $temporary;
        $first = $board[$row][$column];
        $second = $board[$nextRow][$nextColumn];
        $bothSpecial = app_game_reward_is_special($first) && app_game_reward_is_special($second);
        $colorBombSwap = app_game_reward_special_type($first) === 4
            || app_game_reward_special_type($second) === 4;

        if ($bothSpecial || $colorBombSwap) {
            $moveCount++;
            app_game_reward_resolve_special_swap($board, $seed, $score,
                $row, $column, $nextRow, $nextColumn);
        } else {
            $matches = app_game_reward_find_matches($board);
            $swappedTileMatched = $matches['matrix'][$row][$column] || $matches['matrix'][$nextRow][$nextColumn];
            if ($matches['count'] === 0 || !$swappedTileMatched) {
                $temporary = $board[$row][$column];
                $board[$row][$column] = $board[$nextRow][$nextColumn];
                $board[$nextRow][$nextColumn] = $temporary;
            } else {
                $moveCount++;
                app_game_reward_resolve_matches($board, $seed, $score, $matches, $nextRow, $nextColumn);
            }
        }

        $won = $score >= $rules['score'];
        $lost = !$won && $moveCount >= $rules['moves'];
        if (!$won && !$lost && !app_game_reward_has_legal_move($board)) {
            app_game_reward_shuffle_board($board, $seed);
        }
    }

    return ['won' => $won, 'lost' => $lost, 'score' => $score, 'moves' => $moveCount, 'board' => $board];
}

function app_game_reward_json(array $data): void {
    require_once __DIR__ . '/api-response.php';
    app_api_json($data);
}
