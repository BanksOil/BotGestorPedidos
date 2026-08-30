SET @orders_delivery_address_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'orders'
      AND COLUMN_NAME = 'delivery_address'
);
SET @orders_delivery_address_sql = IF(
    @orders_delivery_address_exists = 0,
    'ALTER TABLE orders ADD COLUMN delivery_address VARCHAR(255) NULL AFTER total_bottles',
    'SELECT 1'
);
PREPARE orders_delivery_address_stmt FROM @orders_delivery_address_sql;
EXECUTE orders_delivery_address_stmt;
DEALLOCATE PREPARE orders_delivery_address_stmt;

SET @orders_delivery_latitude_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'orders'
      AND COLUMN_NAME = 'delivery_latitude'
);
SET @orders_delivery_latitude_sql = IF(
    @orders_delivery_latitude_exists = 0,
    'ALTER TABLE orders ADD COLUMN delivery_latitude DOUBLE NULL AFTER delivery_address',
    'SELECT 1'
);
PREPARE orders_delivery_latitude_stmt FROM @orders_delivery_latitude_sql;
EXECUTE orders_delivery_latitude_stmt;
DEALLOCATE PREPARE orders_delivery_latitude_stmt;

SET @orders_delivery_longitude_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'orders'
      AND COLUMN_NAME = 'delivery_longitude'
);
SET @orders_delivery_longitude_sql = IF(
    @orders_delivery_longitude_exists = 0,
    'ALTER TABLE orders ADD COLUMN delivery_longitude DOUBLE NULL AFTER delivery_latitude',
    'SELECT 1'
);
PREPARE orders_delivery_longitude_stmt FROM @orders_delivery_longitude_sql;
EXECUTE orders_delivery_longitude_stmt;
DEALLOCATE PREPARE orders_delivery_longitude_stmt;

SET @orders_delivery_location_source_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'orders'
      AND COLUMN_NAME = 'delivery_location_source'
);
SET @orders_delivery_location_source_sql = IF(
    @orders_delivery_location_source_exists = 0,
    'ALTER TABLE orders ADD COLUMN delivery_location_source VARCHAR(40) NULL AFTER delivery_longitude',
    'SELECT 1'
);
PREPARE orders_delivery_location_source_stmt FROM @orders_delivery_location_source_sql;
EXECUTE orders_delivery_location_source_stmt;
DEALLOCATE PREPARE orders_delivery_location_source_stmt;

SET @conversation_delivery_address_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'conversation_sessions'
      AND COLUMN_NAME = 'delivery_address'
);
SET @conversation_delivery_address_sql = IF(
    @conversation_delivery_address_exists = 0,
    'ALTER TABLE conversation_sessions ADD COLUMN delivery_address VARCHAR(255) NULL AFTER temporary_items',
    'SELECT 1'
);
PREPARE conversation_delivery_address_stmt FROM @conversation_delivery_address_sql;
EXECUTE conversation_delivery_address_stmt;
DEALLOCATE PREPARE conversation_delivery_address_stmt;

SET @conversation_delivery_latitude_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'conversation_sessions'
      AND COLUMN_NAME = 'delivery_latitude'
);
SET @conversation_delivery_latitude_sql = IF(
    @conversation_delivery_latitude_exists = 0,
    'ALTER TABLE conversation_sessions ADD COLUMN delivery_latitude DOUBLE NULL AFTER delivery_address',
    'SELECT 1'
);
PREPARE conversation_delivery_latitude_stmt FROM @conversation_delivery_latitude_sql;
EXECUTE conversation_delivery_latitude_stmt;
DEALLOCATE PREPARE conversation_delivery_latitude_stmt;

SET @conversation_delivery_longitude_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'conversation_sessions'
      AND COLUMN_NAME = 'delivery_longitude'
);
SET @conversation_delivery_longitude_sql = IF(
    @conversation_delivery_longitude_exists = 0,
    'ALTER TABLE conversation_sessions ADD COLUMN delivery_longitude DOUBLE NULL AFTER delivery_latitude',
    'SELECT 1'
);
PREPARE conversation_delivery_longitude_stmt FROM @conversation_delivery_longitude_sql;
EXECUTE conversation_delivery_longitude_stmt;
DEALLOCATE PREPARE conversation_delivery_longitude_stmt;

SET @conversation_delivery_location_source_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'conversation_sessions'
      AND COLUMN_NAME = 'delivery_location_source'
);
SET @conversation_delivery_location_source_sql = IF(
    @conversation_delivery_location_source_exists = 0,
    'ALTER TABLE conversation_sessions ADD COLUMN delivery_location_source VARCHAR(40) NULL AFTER delivery_longitude',
    'SELECT 1'
);
PREPARE conversation_delivery_location_source_stmt FROM @conversation_delivery_location_source_sql;
EXECUTE conversation_delivery_location_source_stmt;
DEALLOCATE PREPARE conversation_delivery_location_source_stmt;
