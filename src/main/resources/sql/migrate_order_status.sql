USE payment_system;

START TRANSACTION;

UPDATE orders SET status = 'PENDING' WHERE status = '0';
UPDATE orders SET status = 'PAID' WHERE status = '1';
UPDATE orders SET status = 'CANCELLED' WHERE status IN ('2', 'CANCELED');

UPDATE items SET status = 'RESERVED' WHERE status = '0';

-- 旧演示数据或存储过程可能已写单，但未占用商品。
UPDATE items AS item
JOIN (SELECT DISTINCT item_id FROM orders WHERE status IN ('PENDING', 'PAID')) AS active_order
    ON active_order.item_id = item.item_id
SET item.status = 'RESERVED'
WHERE item.status = 'AVAILABLE';

COMMIT;
