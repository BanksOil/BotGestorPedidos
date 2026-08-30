USE db_orders;

START TRANSACTION;

INSERT INTO flavors (name, active, price)
VALUES
    ('Jamaica', b'1', 22.00),
    ('Horchata', b'1', 24.00),
    ('Limon', b'1', 23.00),
    ('Tamarindo', b'1', 25.00),
    ('Mango', b'1', 26.00),
    ('Fresa', b'1', 27.00)
ON DUPLICATE KEY UPDATE
    active = VALUES(active),
    price = VALUES(price);

SET @jamaica_id = (SELECT id FROM flavors WHERE LOWER(name) = LOWER('Jamaica') LIMIT 1);
SET @horchata_id = (SELECT id FROM flavors WHERE LOWER(name) = LOWER('Horchata') LIMIT 1);
SET @limon_id = (SELECT id FROM flavors WHERE LOWER(name) = LOWER('Limon') LIMIT 1);
SET @tamarindo_id = (SELECT id FROM flavors WHERE LOWER(name) = LOWER('Tamarindo') LIMIT 1);
SET @mango_id = (SELECT id FROM flavors WHERE LOWER(name) = LOWER('Mango') LIMIT 1);
SET @fresa_id = (SELECT id FROM flavors WHERE LOWER(name) = LOWER('Fresa') LIMIT 1);

INSERT INTO orders (
    order_number,
    customer_name,
    whatsapp_user_id,
    whatsapp_phone,
    status,
    total_bottles,
    delivery_address,
    delivery_latitude,
    delivery_longitude,
    delivery_location_source,
    created_at,
    delivered_at,
    updated_at
) VALUES (
    'PED-9001',
    'Cliente Prueba Uno',
    'demo-user-9001',
    '5215550009001',
    'NEW',
    5,
    'Av. Reforma 222, Juarez, Ciudad de Mexico',
    19.426000,
    -99.167610,
    'WHATSAPP_LOCATION',
    '2026-07-29 09:10:00',
    NULL,
    '2026-07-29 09:10:00'
);
SET @order_1 = LAST_INSERT_ID();

INSERT INTO order_items (
    order_id,
    flavor_id,
    flavor_name_snapshot,
    quantity,
    unit_price_snapshot,
    created_at
) VALUES
    (@order_1, @jamaica_id, 'Jamaica', 3, 22.00, '2026-07-29 09:10:00'),
    (@order_1, @horchata_id, 'Horchata', 2, 24.00, '2026-07-29 09:10:00');

INSERT INTO orders (
    order_number,
    customer_name,
    whatsapp_user_id,
    whatsapp_phone,
    status,
    total_bottles,
    delivery_address,
    delivery_latitude,
    delivery_longitude,
    delivery_location_source,
    created_at,
    delivered_at,
    updated_at
) VALUES (
    'PED-9002',
    'Cliente Prueba Dos',
    'demo-user-9002',
    '5215550009002',
    'NEW',
    7,
    'Insurgentes Sur 1602, Credito Constructor, Ciudad de Mexico',
    19.395315,
    -99.171563,
    'WHATSAPP_LOCATION',
    '2026-07-29 10:25:00',
    NULL,
    '2026-07-29 10:25:00'
);
SET @order_2 = LAST_INSERT_ID();

INSERT INTO order_items (
    order_id,
    flavor_id,
    flavor_name_snapshot,
    quantity,
    unit_price_snapshot,
    created_at
) VALUES
    (@order_2, @limon_id, 'Limon', 4, 23.00, '2026-07-29 10:25:00'),
    (@order_2, @mango_id, 'Mango', 3, 26.00, '2026-07-29 10:25:00');

INSERT INTO orders (
    order_number,
    customer_name,
    whatsapp_user_id,
    whatsapp_phone,
    status,
    total_bottles,
    delivery_address,
    delivery_latitude,
    delivery_longitude,
    delivery_location_source,
    created_at,
    delivered_at,
    updated_at
) VALUES (
    'PED-9003',
    'Cliente Prueba Tres',
    'demo-user-9003',
    '5215550009003',
    'DELIVERED',
    6,
    'Calzada de Tlalpan 938, Nativitas, Ciudad de Mexico',
    19.382354,
    -99.140583,
    'WHATSAPP_LOCATION',
    '2026-07-28 16:40:00',
    '2026-07-28 18:05:00',
    '2026-07-28 18:05:00'
);
SET @order_3 = LAST_INSERT_ID();

INSERT INTO order_items (
    order_id,
    flavor_id,
    flavor_name_snapshot,
    quantity,
    unit_price_snapshot,
    created_at
) VALUES
    (@order_3, @tamarindo_id, 'Tamarindo', 2, 25.00, '2026-07-28 16:40:00'),
    (@order_3, @fresa_id, 'Fresa', 4, 27.00, '2026-07-28 16:40:00');

COMMIT;
