SET @flavors_color_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'flavors'
      AND COLUMN_NAME = 'color_hex'
);

SET @flavors_color_sql = IF(
    @flavors_color_exists = 0,
    'ALTER TABLE flavors ADD COLUMN color_hex VARCHAR(7) NULL AFTER price',
    'SELECT 1'
);

PREPARE flavors_color_stmt FROM @flavors_color_sql;
EXECUTE flavors_color_stmt;
DEALLOCATE PREPARE flavors_color_stmt;
