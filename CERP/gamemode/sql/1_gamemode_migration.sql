-- Run ONCE on the GAMEMODE database (scriptfiles/mysql_settingsbyshtorm.ini).
-- If you already ran the previous version (launcher_account_id exists), run ONLY the second statement.

-- links a game account to the launcher account that owns it (launcher database mode)
ALTER TABLE `accounts`
  ADD COLUMN `launcher_account_id` INT UNSIGNED NOT NULL DEFAULT 0,
  ADD INDEX `idx_launcher_account` (`launcher_account_id`);

-- character key from the launcher (hashed with the account salt): automatic login, no password dialog
ALTER TABLE `accounts`
  ADD COLUMN `launcher_key` VARCHAR(65) NOT NULL DEFAULT '';

-- Existing players: the first time they join through the launcher they enter their old game password ONCE,
-- after that the character key logs them in automatically.
