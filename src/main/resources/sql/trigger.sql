USE payment_system;

DROP TRIGGER IF EXISTS tg_after_user_insert;
DELIMITER //
CREATE TRIGGER tg_after_user_insert AFTER INSERT ON users FOR EACH ROW
BEGIN
    INSERT INTO profiles (user_id, real_name, id_card, address) VALUES (NEW.user_id, NULL, NULL, NULL);
END //
DELIMITER ;

DROP TRIGGER IF EXISTS tg_before_item_update;
DELIMITER //
CREATE TRIGGER tg_before_item_update BEFORE UPDATE ON items FOR EACH ROW
BEGIN
    IF NEW.price < 0 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '商品价格不能为负数！'; END IF;
END //
DELIMITER ;