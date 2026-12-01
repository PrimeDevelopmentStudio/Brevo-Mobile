-- Preserve saved exit points after renaming the game-mode table.
SET @old_exists = (
  SELECT COUNT(*) FROM information_schema.tables
  WHERE table_schema = DATABASE() AND table_name = 'razx_exitpos'
);
SET @new_exists = (
  SELECT COUNT(*) FROM information_schema.tables
  WHERE table_schema = DATABASE() AND table_name = 'brevomobile_exitpos'
);
SET @rename_sql = IF(
  @old_exists = 1 AND @new_exists = 0,
  'RENAME TABLE `razx_exitpos` TO `brevomobile_exitpos`',
  'SELECT 1'
);
PREPARE rename_table_stmt FROM @rename_sql;
EXECUTE rename_table_stmt;
DEALLOCATE PREPARE rename_table_stmt;
