CREATE TABLE IF NOT EXISTS messaging_configs (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    channel VARCHAR(20) NOT NULL UNIQUE,
    enabled BIT NOT NULL DEFAULT 0,
    whatsapp_verify_token VARCHAR(255) NULL,
    whatsapp_api_version VARCHAR(30) NULL,
    whatsapp_access_token VARCHAR(500) NULL,
    whatsapp_phone_number_id VARCHAR(120) NULL,
    whatsapp_business_account_id VARCHAR(120) NULL,
    telegram_bot_token VARCHAR(255) NULL,
    telegram_webhook_secret VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

INSERT INTO messaging_configs (
    channel,
    enabled,
    whatsapp_api_version
)
SELECT 'WHATSAPP', 0, 'v20.0'
WHERE NOT EXISTS (
    SELECT 1
    FROM messaging_configs
    WHERE channel = 'WHATSAPP'
);

INSERT INTO messaging_configs (
    channel,
    enabled
)
SELECT 'TELEGRAM', 0
WHERE NOT EXISTS (
    SELECT 1
    FROM messaging_configs
    WHERE channel = 'TELEGRAM'
);
