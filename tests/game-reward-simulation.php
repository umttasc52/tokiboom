<?php
require_once __DIR__ . '/../tokıboom/includes/game-reward.php';

function game_reward_test_assert(bool $condition, string $message): void {
    if (!$condition) {
        fwrite(STDERR, "FAIL: " . $message . PHP_EOL);
        exit(1);
    }
}

if (($argv[1] ?? '') === '--vector') {
    $moves = [
        [0, 0, 0, 1],
        [4, 4, 4, 5],
        [8, 8, 7, 8],
        [2, 3, 2, 4],
        [5, 2, 5, 3]
    ];
    $result = app_game_reward_verify_moves(1, 123456789, $moves);
    echo json_encode([
        'board' => $result['board'],
        'score' => $result['score'],
        'moves' => $result['moves']
    ], JSON_UNESCAPED_SLASHES);
    exit;
}

// Special-pattern rules: 4/5/6 runs and T/L intersections.
function game_reward_patterned_board(): array {
    $board = [];
    for ($row = 0; $row < 9; $row++) {
        $board[$row] = [];
        for ($column = 0; $column < 9; $column++) {
            $board[$row][$column] = (($row + $column) % 6) + 1;
        }
    }
    return $board;
}
if (($argv[1] ?? '') === '--shuffle-vector') {
    $seed = 4242 ^ 25214903917;
    $seed &= 281474976710655;
    app_game_reward_initial_board($seed); // Match the constructor's Java Random consumption.
    $board = game_reward_patterned_board();
    game_reward_test_assert(
        app_game_reward_shuffle_board($board, $seed),
        'deterministic shuffle fixture becomes playable'
    );
    echo json_encode(['board' => $board], JSON_UNESCAPED_SLASHES);
    exit;
}

$four = game_reward_patterned_board();
for ($column = 0; $column < 4; $column++) $four[0][$column] = 1;
game_reward_test_assert(app_game_reward_choose_special_type(app_game_reward_find_matches($four)) === 1, 'four horizontal candies create a horizontal rocket');
$five = game_reward_patterned_board();
for ($column = 0; $column < 5; $column++) $five[0][$column] = 1;
game_reward_test_assert(app_game_reward_choose_special_type(app_game_reward_find_matches($five)) === 4, 'five horizontal candies create a color bomb');
$six = game_reward_patterned_board();
for ($column = 0; $column < 6; $column++) $six[0][$column] = 1;
game_reward_test_assert(app_game_reward_choose_special_type(app_game_reward_find_matches($six)) === 4, 'six horizontal candies create a color bomb');
$vertical = game_reward_patterned_board();
for ($row = 2; $row < 6; $row++) $vertical[$row][2] = 1;
game_reward_test_assert(app_game_reward_choose_special_type(app_game_reward_find_matches($vertical)) === 2, 'four vertical candies create a vertical rocket');
$tShape = game_reward_patterned_board();
for ($column = 3; $column <= 5; $column++) $tShape[4][$column] = 1;
for ($row = 3; $row <= 5; $row++) $tShape[$row][4] = 1;
game_reward_test_assert(app_game_reward_choose_special_type(app_game_reward_find_matches($tShape)) === 3, 'T/L intersection creates a wrapped bomb');
 
// Special-special and color-bomb swaps are legal without a normal 3-match.
$specialSwap = game_reward_patterned_board();
$specialSwap[4][4] = 12; // green horizontal rocket
$specialSwap[4][5] = 22; // blue vertical rocket
game_reward_test_assert(app_game_reward_has_legal_move($specialSwap), 'adjacent special tiles count as a legal move');

$rocketComboScore = 0;
$comboSeed = 12345 ^ 25214903917;
$comboSeed &= 281474976710655;
app_game_reward_resolve_special_swap($specialSwap, $comboSeed, $rocketComboScore, 4, 4, 4, 5);
game_reward_test_assert($rocketComboScore >= 25, 'rocket-to-rocket swap resolves both row and column blasts');

$colorSwap = game_reward_patterned_board();
$colorSwap[4][4] = 42; // color bomb
$colorSwap[4][5] = 6;  // orange normal tile
game_reward_test_assert(app_game_reward_has_legal_move($colorSwap), 'color bomb can swap with a normal tile without a 3-match');

$colorComboScore = 0;
$colorSeed = 54321 ^ 25214903917;
$colorSeed &= 281474976710655;
app_game_reward_resolve_special_swap($colorSwap, $colorSeed, $colorComboScore, 4, 4, 4, 5);
game_reward_test_assert($colorComboScore >= 9, 'color bomb plus normal color clears matching color candies');


// java.util.Random(0).nextInt(6) reference vector.
$javaSeed = 25214903917;
$expected = [0, 4, 1, 5, 5, 5, 5, 3, 3, 2];
$actual = [];
for ($i = 0; $i < count($expected); $i++) {
    $actual[] = app_game_reward_random_int($javaSeed, 6);
}
game_reward_test_assert($actual === $expected, 'PHP random stream must match java.util.Random');

$boardSeed = 25214903917;
$board = app_game_reward_initial_board($boardSeed);
game_reward_test_assert(count($board) === 9, 'initial board must have 9 rows');
foreach ($board as $row) {
    game_reward_test_assert(count($row) === 9, 'initial board rows must have 9 cells');
}
game_reward_test_assert(
    app_game_reward_find_matches($board)['count'] === 0,
    'initial board must not contain free matches'
);
game_reward_test_assert(
    app_game_reward_has_legal_move($board),
    'initial board must contain at least one legal move'
);

// Find a genuinely legal first swipe on the deterministic seed-0 board.
$fixtureSeed = 25214903917;
$fixtureBoard = app_game_reward_initial_board($fixtureSeed);
$legalSwipe = null;
for ($row = 0; $row < 9 && $legalSwipe === null; $row++) {
    for ($column = 0; $column < 9 && $legalSwipe === null; $column++) {
        foreach ([[0, 1], [1, 0]] as [$dr, $dc]) {
            $nextRow = $row + $dr;
            $nextColumn = $column + $dc;
            if ($nextRow >= 9 || $nextColumn >= 9) continue;
            $first = $fixtureBoard[$row][$column];
            $second = $fixtureBoard[$nextRow][$nextColumn];
            $fixtureBoard[$row][$column] = $second;
            $fixtureBoard[$nextRow][$nextColumn] = $first;
            $matches = app_game_reward_find_matches($fixtureBoard);
            $isSpecialCombo = app_game_reward_is_special($first) && app_game_reward_is_special($second);
            $isColorBombSwap = app_game_reward_special_type($first) === 4
                || app_game_reward_special_type($second) === 4;
            if ($isSpecialCombo || $isColorBombSwap
                || ($matches['count'] > 0
                    && ($matches['matrix'][$row][$column] || $matches['matrix'][$nextRow][$nextColumn]))) {
                $legalSwipe = [$row, $column, $nextRow, $nextColumn];
                $fixtureBoard[$row][$column] = $first;
                $fixtureBoard[$nextRow][$nextColumn] = $second;
                break;
            }
            $fixtureBoard[$row][$column] = $first;
            $fixtureBoard[$nextRow][$nextColumn] = $second;
        }
    }
}
game_reward_test_assert($legalSwipe !== null, 'deterministic starting board must expose a legal swipe');
$validAttempt = app_game_reward_verify_moves(1, 0, [$legalSwipe]);
game_reward_test_assert(
    !empty($validAttempt['moves']) && $validAttempt['moves'] === 1,
    'a genuinely legal swipe must be replayed'
);
game_reward_test_assert(empty($validAttempt['won']), 'one swipe must not grant an unearned level win');

$invalidAttempt = app_game_reward_verify_moves(1, 0, [[-1, 0, 0, 0]]);
game_reward_test_assert(
    isset($invalidAttempt['error']) && $invalidAttempt['error'] === 'Invalid move history',
    'out-of-board swipes must be rejected'
);

// A fully alternating board has no possible 3+ match until it is shuffled.
$lockedBoard = game_reward_patterned_board();
game_reward_test_assert(!app_game_reward_has_legal_move($lockedBoard), 'dead board is detected');
$shuffleSeed = 4242 ^ 25214903917;
$shuffleSeed &= 281474976710655;
game_reward_test_assert(app_game_reward_shuffle_board($lockedBoard, $shuffleSeed), 'dead board can be shuffled into a playable board');
game_reward_test_assert(app_game_reward_find_matches($lockedBoard)['count'] === 0, 'shuffled board has no free matches');
game_reward_test_assert(app_game_reward_has_legal_move($lockedBoard), 'shuffled board has at least one legal move');

$oversizedHistory = array_fill(0, 1001, [0, 0, 0, 1]);
$oversizedResult = app_game_reward_verify_moves(1, 0, $oversizedHistory);
game_reward_test_assert(isset($oversizedResult['error']), 'server rejects excessively large replay histories');

$rules = app_game_reward_level_rules(1);
game_reward_test_assert($rules['score'] === 50 && $rules['moves'] === 30, 'level 1 rules must match Android');
$middleRules = app_game_reward_level_rules(100);
game_reward_test_assert($middleRules['score'] === 99 && $middleRules['moves'] === 26, 'level 100 rules must match Android');
$finalRules = app_game_reward_level_rules(200);
game_reward_test_assert($finalRules['score'] === 149 && $finalRules['moves'] === 20, 'level 200 rules must match Android');
game_reward_test_assert(app_game_reward_generate_points(1) >= 1 && app_game_reward_generate_points(1) <= 50, 'random level reward must be between 1 and 50');
try {
    app_game_reward_level_rules(201);
    game_reward_test_assert(false, 'level 201 must be rejected');
} catch (InvalidArgumentException $expected) {
    game_reward_test_assert(true, 'level 201 is outside supported range');
}

echo "Game reward simulation tests passed." . PHP_EOL;
