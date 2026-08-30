SET @flavors_seasonal_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'flavors'
      AND COLUMN_NAME = 'seasonal'
);

SET @flavors_seasonal_sql = IF(
    @flavors_seasonal_exists = 0,
    'ALTER TABLE flavors ADD COLUMN seasonal BIT NOT NULL DEFAULT 0 AFTER color_hex',
    'SELECT 1'
);

PREPARE flavors_seasonal_stmt FROM @flavors_seasonal_sql;
EXECUTE flavors_seasonal_stmt;
DEALLOCATE PREPARE flavors_seasonal_stmt;
