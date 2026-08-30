ALTER TABLE flavors
    ADD COLUMN price DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER active;

ALTER TABLE order_items
    ADD COLUMN unit_price_snapshot DECIMAL(10,2) NOT NULL DEFAULT 0.00 AFTER quantity;

UPDATE order_items oi
LEFT JOIN flavors f ON f.id = oi.flavor_id
SET oi.unit_price_snapshot = COALESCE(f.price, 0.00)
WHERE oi.unit_price_snapshot = 0.00;
