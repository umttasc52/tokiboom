<?php
declare(strict_types=1);

/** Server-owned reward curve matching the current 70 Android levels: level + 9. */
function app_game_reward_points(int $level): int {
    if ($level < 1 || $level > 70) {
        throw new InvalidArgumentException('Unsupported game level');
    }
    return $level + 9;
}

function app_game_reward_json(array $data): void {
    header('Content-Type: application/json; charset=utf-8');
    echo json_encode($data, JSON_UNESCAPED_SLASHES);
}
