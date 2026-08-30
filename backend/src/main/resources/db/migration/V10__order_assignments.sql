SET @orders_assigned_user_exists = (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'orders'
      AND COLUMN_NAME = 'assigned_user_id'
);

SET @orders_assigned_user_sql = IF(
    @orders_assigned_user_exists = 0,
    'ALTER TABLE orders ADD COLUMN assigned_user_id BIGINT NULL AFTER total_bottles',
    'SELECT 1'
);

PREPARE orders_assigned_user_stmt FROM @orders_assigned_user_sql;
EXECUTE orders_assigned_user_stmt;
DEALLOCATE PREPARE orders_assigned_user_stmt;

SET @orders_assigned_user_fk_exists = (
    SELECT COUNT(*)
    FROM information_schema.TABLE_CONSTRAINTS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'orders'
      AND CONSTRAINT_NAME = 'fk_orders_assigned_user'
);

SET @orders_assigned_user_fk_sql = IF(
    @orders_assigned_user_fk_exists = 0,
    'ALTER TABLE orders ADD CONSTRAINT fk_orders_assigned_user FOREIGN KEY (assigned_user_id) REFERENCES users(id) ON DELETE SET NULL',
    'SELECT 1'
);

PREPARE orders_assigned_user_fk_stmt FROM @orders_assigned_user_fk_sql;
EXECUTE orders_assigned_user_fk_stmt;
DEALLOCATE PREPARE orders_assigned_user_fk_stmt;
