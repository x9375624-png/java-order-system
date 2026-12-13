USE payment_system;

-- 1. 用户表 (10条)
INSERT IGNORE INTO `users` (`user_id`, `username`, `password`, `email`, `role`) VALUES
(1, 'alex_db', 'e10adc3949ba59abbe56e057f20f883e', 'alex@example.com', 'USER'),
(2, 'admin_test', '96e79218965eb72c92a549dd5a330112', 'admin@example.com', 'ADMIN'),
(3, 'user03', 'pwd3', 'u3@example.com', 'USER'),
(4, 'user04', 'pwd4', 'u4@example.com', 'USER'),
(5, 'user05', 'pwd5', 'u5@example.com', 'USER'),
(6, 'user06', 'pwd6', 'u6@example.com', 'USER'),
(7, 'user07', 'pwd7', 'u7@example.com', 'USER'),
(8, 'user08', 'pwd8', 'u8@example.com', 'USER'),
(9, 'user09', 'pwd9', 'u9@example.com', 'USER'),
(10, 'user10', 'pwd10', 'u10@example.com', 'USER');

-- 2. 分类表 (12条)
INSERT IGNORE INTO `categories` (`category_id`, `category_name`, `parent_id`) VALUES
(10, '线上充值', NULL), (11, '增值服务', NULL), (12, '游戏道具', NULL),
(13, '生活缴费', NULL), (14, '话费流量', NULL), (15, '视频会员', NULL),
(16, '音乐会员', NULL), (17, '云存储', NULL), (18, '教育课程', NULL),
(19, '咨询服务', NULL), (20, '教育培训', NULL), (21, '医疗健康', NULL);

-- 3. 商品表 (10条)
INSERT IGNORE INTO `items` (`item_id`, `title`, `category_id`, `price`, `status`) VALUES
(101, '游戏月卡充值', 10, 30.00, 'RESERVED'),
(102, 'VIP专属特权包', 11, 99.00, 'RESERVED'),
(103, '高级游戏皮肤', 12, 68.00, 'RESERVED'),
(104, '电费充值100元', 13, 100.00, 'RESERVED'),
(105, '移动5G流量包', 14, 50.00, 'RESERVED'),
(106, '爱奇艺年卡', 15, 178.00, 'RESERVED'),
(107, '网易云黑胶VIP', 16, 158.00, 'AVAILABLE'),
(108, '百度网盘超级会员', 17, 268.00, 'RESERVED'),
(109, '考研数学辅导', 18, 999.00, 'RESERVED'),
(110, '1对1心理咨询', 19, 299.00, 'RESERVED');

-- 4. 订单表 (10条)
INSERT IGNORE INTO `orders` (`order_id`, `user_id`, `item_id`, `amount`, `status`) VALUES
('ORD202607060001', 1, 101, 30.00, 'PAID'),
('ORD202607060002', 2, 102, 99.00, 'PAID'),
('ORD202607060003', 3, 103, 68.00, 'PAID'),
('ORD202607060004', 4, 104, 100.00, 'PENDING'),
('ORD202607060005', 5, 105, 50.00, 'PAID'),
('ORD202607060006', 6, 106, 178.00, 'PAID'),
('ORD202607060007', 7, 107, 158.00, 'CANCELLED'),
('ORD202607060008', 8, 108, 268.00, 'PAID'),
('ORD202607060009', 9, 109, 999.00, 'PAID'),
('ORD202607060010', 10, 110, 299.00, 'PENDING');

-- 5. 用户档案表
UPDATE `profiles` SET `real_name` = '张三', `address` = '上海市张江高科技园区' WHERE `user_id` = 1 AND `real_name` IS NULL;
UPDATE `profiles` SET `real_name` = '李四', `address` = '北京市海淀区' WHERE `user_id` = 2 AND `real_name` IS NULL;
UPDATE `profiles` SET `real_name` = '王五', `address` = '深圳市南山区' WHERE `user_id` = 3 AND `real_name` IS NULL;

