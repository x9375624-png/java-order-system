CREATE DATABASE IF NOT EXISTS payment_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE payment_system;

-- 1. 用户表
CREATE TABLE IF NOT EXISTS `users` (
    `user_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户ID，主键',
    `username` VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    `password` VARCHAR(100) NOT NULL COMMENT '加密后的密码',
    `email` VARCHAR(100) UNIQUE COMMENT '邮箱',
    `phone` VARCHAR(20) COMMENT '手机号',
    `role` VARCHAR(20) DEFAULT 'USER' COMMENT '角色：USER/ADMIN',
    `status` TINYINT DEFAULT 1 COMMENT '状态:1正常,0禁用',
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`user_id`),
    INDEX `idx_email` (`email`) -- 【Day 7 新增索引】
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 2. 分类表
CREATE TABLE IF NOT EXISTS `categories` (
    `category_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '分类ID，主键',
    `category_name` VARCHAR(50) NOT NULL COMMENT '分类名称',
    `parent_id` BIGINT DEFAULT NULL COMMENT '父分类ID，支持父子关联',
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`category_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='分类表';

-- 3. 核心业务表
CREATE TABLE IF NOT EXISTS `items` (
    `item_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '业务项ID，主键',
    `title` VARCHAR(100) NOT NULL COMMENT '标题',
    `category_id` BIGINT COMMENT '分类外键',
    `price` DECIMAL(10,2) NOT NULL COMMENT '价格/金额',
    `status` VARCHAR(20) DEFAULT 'AVAILABLE' COMMENT '状态',
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`item_id`),
    INDEX `idx_status` (`status`),
    INDEX `idx_category_id` (`category_id`), -- 【Day 7 新增索引】
    CONSTRAINT `fk_item_category` FOREIGN KEY (`category_id`) REFERENCES `categories` (`category_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='核心业务表';

-- 4. 订单表
CREATE TABLE IF NOT EXISTS `orders` (
    `order_id` VARCHAR(50) NOT NULL COMMENT '订单号，主键',
    `user_id` BIGINT NOT NULL COMMENT '用户外键',
    `item_id` BIGINT NOT NULL COMMENT '业务项外键',
    `amount` DECIMAL(10,2) NOT NULL COMMENT '交易金额',
    `status` VARCHAR(20) DEFAULT 'PENDING' COMMENT '订单状态',
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`order_id`),
    INDEX `idx_created_at` (`created_at`),
    INDEX `idx_user_id` (`user_id`), -- 【Day 7 新增索引】
    CONSTRAINT `fk_order_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`),
    CONSTRAINT `fk_order_item` FOREIGN KEY (`item_id`) REFERENCES `items` (`item_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

-- 5. 用户档案表
CREATE TABLE IF NOT EXISTS `profiles` (
    `profile_id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '档案ID，主键',
    `user_id` BIGINT NOT NULL UNIQUE COMMENT '用户外键',
    `real_name` VARCHAR(50) COMMENT '真实姓名',
    `id_card` VARCHAR(18) COMMENT '身份证号',
    `address` VARCHAR(255) COMMENT '联系地址',
    `notes` TEXT COMMENT '备注信息',
    PRIMARY KEY (`profile_id`),
    CONSTRAINT `fk_profile_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户档案表';