SET @orders_channel_user_id_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'orders'
      AND COLUMN_NAME = 'channel_user_id'
);
SET @orders_whatsapp_user_id_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'orders'
      AND COLUMN_NAME = 'whatsapp_user_id'
);
SET @orders_channel_user_id_sql = IF(
    @orders_channel_user_id_exists = 0 AND @orders_whatsapp_user_id_exists = 1,
    'ALTER TABLE orders CHANGE COLUMN whatsapp_user_id channel_user_id VARCHAR(120) NOT NULL',
    'SELECT 1'
);
PREPARE orders_channel_user_id_stmt FROM @orders_channel_user_id_sql;
EXECUTE orders_channel_user_id_stmt;
DEALLOCATE PREPARE orders_channel_user_id_stmt;

SET @orders_channel_contact_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'orders'
      AND COLUMN_NAME = 'channel_contact'
);
SET @orders_whatsapp_phone_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'orders'
      AND COLUMN_NAME = 'whatsapp_phone'
);
SET @orders_channel_contact_sql = IF(
    @orders_channel_contact_exists = 0 AND @orders_whatsapp_phone_exists = 1,
    'ALTER TABLE orders CHANGE COLUMN whatsapp_phone channel_contact VARCHAR(120) NULL',
    'SELECT 1'
);
PREPARE orders_channel_contact_stmt FROM @orders_channel_contact_sql;
EXECUTE orders_channel_contact_stmt;
DEALLOCATE PREPARE orders_channel_contact_stmt;

SET @orders_channel_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'orders'
      AND COLUMN_NAME = 'channel'
);
SET @orders_channel_sql = IF(
    @orders_channel_exists = 0,
    'ALTER TABLE orders ADD COLUMN channel VARCHAR(20) NOT NULL DEFAULT ''WHATSAPP'' AFTER customer_name',
    'SELECT 1'
);
PREPARE orders_channel_stmt FROM @orders_channel_sql;
EXECUTE orders_channel_stmt;
DEALLOCATE PREPARE orders_channel_stmt;

UPDATE orders
SET channel = 'WHATSAPP'
WHERE channel IS NULL OR channel = '';

SET @conversation_channel_user_id_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'conversation_sessions'
      AND COLUMN_NAME = 'channel_user_id'
);
SET @conversation_whatsapp_user_id_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'conversation_sessions'
      AND COLUMN_NAME = 'whatsapp_user_id'
);
SET @conversation_channel_user_id_sql = IF(
    @conversation_channel_user_id_exists = 0 AND @conversation_whatsapp_user_id_exists = 1,
    'ALTER TABLE conversation_sessions CHANGE COLUMN whatsapp_user_id channel_user_id VARCHAR(120) NOT NULL',
    'SELECT 1'
);
PREPARE conversation_channel_user_id_stmt FROM @conversation_channel_user_id_sql;
EXECUTE conversation_channel_user_id_stmt;
DEALLOCATE PREPARE conversation_channel_user_id_stmt;

SET @conversation_channel_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'conversation_sessions'
      AND COLUMN_NAME = 'channel'
);
SET @conversation_channel_sql = IF(
    @conversation_channel_exists = 0,
    'ALTER TABLE conversation_sessions ADD COLUMN channel VARCHAR(20) NOT NULL DEFAULT ''WHATSAPP'' AFTER id',
    'SELECT 1'
);
PREPARE conversation_channel_stmt FROM @conversation_channel_sql;
EXECUTE conversation_channel_stmt;
DEALLOCATE PREPARE conversation_channel_stmt;

UPDATE conversation_sessions
SET channel = 'WHATSAPP'
WHERE channel IS NULL OR channel = '';

SET @conversation_single_user_unique = (
    SELECT INDEX_NAME
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'conversation_sessions'
      AND NON_UNIQUE = 0
    GROUP BY INDEX_NAME
    HAVING COUNT(*) = 1
       AND SUM(CASE WHEN COLUMN_NAME = 'channel_user_id' THEN 1 ELSE 0 END) = 1
    LIMIT 1
);
SET @conversation_drop_single_user_unique_sql = IF(
    @conversation_single_user_unique IS NOT NULL,
    CONCAT('ALTER TABLE conversation_sessions DROP INDEX ', @conversation_single_user_unique),
    'SELECT 1'
);
PREPARE conversation_drop_single_user_unique_stmt FROM @conversation_drop_single_user_unique_sql;
EXECUTE conversation_drop_single_user_unique_stmt;
DEALLOCATE PREPARE conversation_drop_single_user_unique_stmt;

SET @conversation_composite_unique_exists = (
    SELECT COUNT(*)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'conversation_sessions'
      AND INDEX_NAME = 'uk_conversation_sessions_channel_user'
);
SET @conversation_composite_unique_sql = IF(
    @conversation_composite_unique_exists = 0,
    'ALTER TABLE conversation_sessions ADD CONSTRAINT uk_conversation_sessions_channel_user UNIQUE (channel, channel_user_id)',
    'SELECT 1'
);
PREPARE conversation_composite_unique_stmt FROM @conversation_composite_unique_sql;
EXECUTE conversation_composite_unique_stmt;
DEALLOCATE PREPARE conversation_composite_unique_stmt;
