CREATE TABLE IF NOT EXISTS customer_profiles (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    channel VARCHAR(20) NOT NULL,
    channel_user_id VARCHAR(120) NOT NULL,
    channel_contact VARCHAR(120) NULL,
    customer_name VARCHAR(150) NULL,
    preferential_pricing BIT(1) NOT NULL DEFAULT b'0',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_customer_profiles_channel_user UNIQUE (channel, channel_user_id)
);

INSERT INTO customer_profiles (channel, channel_user_id, channel_contact, customer_name, preferential_pricing)
SELECT o.channel,
       o.channel_user_id,
       MAX(o.channel_contact),
       MAX(o.customer_name),
       b'0'
FROM orders o
LEFT JOIN customer_profiles cp
       ON cp.channel = o.channel
      AND cp.channel_user_id = o.channel_user_id
WHERE cp.id IS NULL
GROUP BY o.channel, o.channel_user_id;

SET @orders_customer_profile_exists = (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'orders'
      AND COLUMN_NAME = 'customer_profile_id'
);

SET @orders_customer_profile_sql = IF(
    @orders_customer_profile_exists = 0,
    'ALTER TABLE orders ADD COLUMN customer_profile_id BIGINT NULL AFTER channel_contact',
    'SELECT 1'
);

PREPARE orders_customer_profile_stmt FROM @orders_customer_profile_sql;
EXECUTE orders_customer_profile_stmt;
DEALLOCATE PREPARE orders_customer_profile_stmt;

UPDATE orders o
INNER JOIN customer_profiles cp
        ON cp.channel = o.channel
       AND cp.channel_user_id = o.channel_user_id
SET o.customer_profile_id = cp.id
WHERE o.customer_profile_id IS NULL;

SET @orders_customer_profile_fk_exists = (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS
    WHERE CONSTRAINT_SCHEMA = DATABASE()
      AND TABLE_NAME = 'orders'
      AND CONSTRAINT_NAME = 'fk_orders_customer_profile'
);

SET @orders_customer_profile_fk_sql = IF(
    @orders_customer_profile_fk_exists = 0,
    'ALTER TABLE orders ADD CONSTRAINT fk_orders_customer_profile FOREIGN KEY (customer_profile_id) REFERENCES customer_profiles(id) ON DELETE SET NULL',
    'SELECT 1'
);

PREPARE orders_customer_profile_fk_stmt FROM @orders_customer_profile_fk_sql;
EXECUTE orders_customer_profile_fk_stmt;
DEALLOCATE PREPARE orders_customer_profile_fk_stmt;

CREATE TABLE IF NOT EXISTS pricing_settings (
    id BIGINT PRIMARY KEY,
    normal_bottle_price DECIMAL(10,2) NULL,
    preferential_bottle_price DECIMAL(10,2) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

INSERT INTO pricing_settings (id, normal_bottle_price, preferential_bottle_price)
SELECT 1, NULL, NULL
WHERE NOT EXISTS (
    SELECT 1
    FROM pricing_settings
    WHERE id = 1
);
