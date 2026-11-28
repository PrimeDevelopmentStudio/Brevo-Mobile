<?php
declare(strict_types=1);
// Shared by index.php and admin.php.

/**
 * The game server (brp.pwn, LauncherAuth) reads these tables too and needs some extra columns
 * (sex, skin, nationality, game_pid, status, used_ip, spawn). Tables made earlier by another launcher
 * may miss ours (slot, gender, region, char_key, password_hash). Add whatever is missing.
 */
function ensureColumns(PDO $db): void {
    $need = [
        'launcher_accounts' => [
            'password_hash' => "VARCHAR(255) NOT NULL DEFAULT ''",
            'status'        => 'TINYINT NOT NULL DEFAULT 0',
        ],
        'launcher_characters' => [
            'slot'        => 'TINYINT UNSIGNED NOT NULL DEFAULT 0',
            'gender'      => 'TINYINT UNSIGNED NOT NULL DEFAULT 1',
            'region'      => 'TINYINT UNSIGNED NOT NULL DEFAULT 1',
            'char_key'    => "CHAR(24) NOT NULL DEFAULT ''",
            'sex'         => 'TINYINT NOT NULL DEFAULT 1',
            'skin'        => 'INT NOT NULL DEFAULT 0',
            'nationality' => 'TINYINT NOT NULL DEFAULT 1',
            'game_pid'    => 'INT NULL DEFAULT NULL',
            'last_played' => 'DATETIME NULL',
        ],
        'launcher_tickets' => [
            'used_at' => 'DATETIME NULL',
            'used_ip' => 'VARCHAR(45) NULL DEFAULT NULL',
            'spawn'   => 'TINYINT NOT NULL DEFAULT -1',
        ],
    ];
    $q = $db->prepare('SELECT COLUMN_NAME FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ?');
    foreach ($need as $table => $cols) {
        $q->execute([$table]);
        $have = array_map('strtolower', $q->fetchAll(PDO::FETCH_COLUMN));
        foreach ($cols as $col => $def) {
            if (!in_array(strtolower($col), $have, true)) $db->exec("ALTER TABLE `$table` ADD COLUMN `$col` $def");
        }
    }
}
