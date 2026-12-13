-- 1. 显式切换到小写的数据库
USE payment_system;

-- 2. 创建视图 1：订单详情扩展视图
CREATE OR REPLACE VIEW view_order_details AS SELECT
    o.order_id,
    u.username,
    i.title AS item_title,
    o.amount,
    o.status,
    o.created_at
FROM orders o
JOIN users u ON o.user_id = u.user_id
JOIN items i ON o.item_id = i.item_id;

-- 3. 创建视图 2：商品销售统计视图
CREATE OR REPLACE VIEW view_item_sales_summary AS
SELECT
    i.item_id,
    i.title,
    COUNT(o.order_id) AS total_orders,
    IFNULL(SUM(o.amount), 0) AS total_sales
FROM items i
LEFT JOIN orders o ON i.item_id = o.item_id AND o.status = 'PAID'
GROUP BY i.item_id, i.title;