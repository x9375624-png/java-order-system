USE payment_system;

-- 创建订单。此过程管理自己的事务，应在调用方的事务外执行。
DROP PROCEDURE IF EXISTS sp_create_order;
DELIMITER //
CREATE PROCEDURE sp_create_order(IN p_order_id VARCHAR(50), IN p_user_id BIGINT, IN p_item_id BIGINT, OUT p_result VARCHAR(50))
BEGIN
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;

    START TRANSACTION;
    UPDATE items SET status = 'RESERVED' WHERE item_id = p_item_id AND status = 'AVAILABLE';
    IF ROW_COUNT() = 1 THEN
        INSERT INTO orders (order_id, user_id, item_id, amount, status)
        SELECT p_order_id, p_user_id, item_id, price, 'PENDING' FROM items WHERE item_id = p_item_id;
        COMMIT;
        SET p_result = 'SUCCESS';
    ELSE
        ROLLBACK;
        SET p_result = 'ITEM_UNAVAILABLE';
    END IF;
END //
DELIMITER ;

-- 2. 更新订单状态存储过程 (Day 2)
DROP PROCEDURE IF EXISTS sp_update_order_status;
DELIMITER //
CREATE PROCEDURE sp_update_order_status(IN p_order_id VARCHAR(50), IN p_status VARCHAR(20))
BEGIN
    UPDATE orders SET status = p_status WHERE order_id = p_order_id;
END //
DELIMITER ;

-- 3. 月度报表存储过程
DROP PROCEDURE IF EXISTS GetMonthlyReport;
DELIMITER //
CREATE PROCEDURE GetMonthlyReport(IN targetYear INT, IN targetMonth INT)
BEGIN
    SELECT
        COUNT(order_id) AS total_orders,
        IFNULL(SUM(amount), 0.0) AS total_amount
    FROM orders
    WHERE YEAR(created_at) = targetYear
      AND MONTH(created_at) = targetMonth;
END //
DELIMITER ;