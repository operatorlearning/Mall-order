-- ========================================
-- MallOrder - 高并发电商订单系统
-- 数据库初始化脚本
-- ========================================

CREATE DATABASE IF NOT EXISTS `mall_order` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `mall_order`;

-- ==================== 用户表 ====================
DROP TABLE IF EXISTS `t_user`;
CREATE TABLE `t_user` (
    `id` BIGINT NOT NULL COMMENT '用户ID',
    `username` VARCHAR(50) NOT NULL COMMENT '用户名',
    `password` VARCHAR(100) NOT NULL COMMENT '密码(BCrypt)',
    `nickname` VARCHAR(50) DEFAULT '' COMMENT '昵称',
    `phone` VARCHAR(20) DEFAULT '' COMMENT '手机号',
    `email` VARCHAR(100) DEFAULT '' COMMENT '邮箱',
    `avatar` VARCHAR(255) DEFAULT '' COMMENT '头像URL',
    `role` VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT '角色: ADMIN/USER',
    `balance` BIGINT NOT NULL DEFAULT 0 COMMENT '账户余额(分)',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 0-禁用 1-正常',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    KEY `idx_phone` (`phone`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ==================== 商品分类表 ====================
DROP TABLE IF EXISTS `t_product_category`;
CREATE TABLE `t_product_category` (
    `id` BIGINT NOT NULL COMMENT '分类ID',
    `name` VARCHAR(100) NOT NULL COMMENT '分类名称',
    `parent_id` BIGINT NOT NULL DEFAULT 0 COMMENT '父分类ID',
    `sort` INT NOT NULL DEFAULT 0 COMMENT '排序',
    `icon` VARCHAR(255) DEFAULT '' COMMENT '图标',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 0-禁用 1-启用',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_parent_id` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品分类表';

-- ==================== 商品表 ====================
DROP TABLE IF EXISTS `t_product`;
CREATE TABLE `t_product` (
    `id` BIGINT NOT NULL COMMENT '商品ID',
    `name` VARCHAR(200) NOT NULL COMMENT '商品名称',
    `description` VARCHAR(500) DEFAULT '' COMMENT '商品描述',
    `category_id` BIGINT DEFAULT NULL COMMENT '分类ID',
    `price` DECIMAL(10,2) NOT NULL COMMENT '售价(元)',
    `original_price` DECIMAL(10,2) DEFAULT NULL COMMENT '原价(元)',
    `stock` INT NOT NULL DEFAULT 0 COMMENT '库存',
    `sales` INT NOT NULL DEFAULT 0 COMMENT '销量',
    `main_image` VARCHAR(255) DEFAULT '' COMMENT '主图URL',
    `images` TEXT COMMENT '图片列表(JSON)',
    `detail` TEXT COMMENT '商品详情(富文本)',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 0-下架 1-上架',
    `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_category_id` (`category_id`),
    KEY `idx_status` (`status`),
    KEY `idx_sales` (`sales`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品表';

-- ==================== 订单表 ====================
DROP TABLE IF EXISTS `t_order`;
CREATE TABLE `t_order` (
    `id` BIGINT NOT NULL COMMENT '订单ID',
    `order_no` VARCHAR(64) NOT NULL COMMENT '订单号(雪花算法)',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `total_amount` DECIMAL(10,2) NOT NULL COMMENT '总金额(元)',
    `pay_amount` DECIMAL(10,2) NOT NULL COMMENT '实付金额(元)',
    `freight` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '运费(元)',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '订单状态: 0待支付 1已支付 2已发货 3已收货 4已完成 5已取消 6退款中 7已退款',
    `pay_type` TINYINT DEFAULT NULL COMMENT '支付方式: 1支付宝 2微信 3余额',
    `pay_time` DATETIME DEFAULT NULL COMMENT '支付时间',
    `ship_time` DATETIME DEFAULT NULL COMMENT '发货时间',
    `receive_time` DATETIME DEFAULT NULL COMMENT '收货时间',
    `address` VARCHAR(255) DEFAULT '' COMMENT '收货地址',
    `receiver` VARCHAR(50) DEFAULT '' COMMENT '收货人',
    `receiver_phone` VARCHAR(20) DEFAULT '' COMMENT '收货人电话',
    `remark` VARCHAR(200) DEFAULT '' COMMENT '备注',
    `seckill` TINYINT NOT NULL DEFAULT 0 COMMENT '是否秒杀订单',
    `seckill_id` BIGINT DEFAULT NULL COMMENT '秒杀活动ID',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_status` (`status`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

-- ==================== 订单项表 ====================
DROP TABLE IF EXISTS `t_order_item`;
CREATE TABLE `t_order_item` (
    `id` BIGINT NOT NULL COMMENT '订单项ID',
    `order_id` BIGINT NOT NULL COMMENT '订单ID',
    `order_no` VARCHAR(64) NOT NULL COMMENT '订单号',
    `product_id` BIGINT NOT NULL COMMENT '商品ID',
    `product_name` VARCHAR(200) NOT NULL COMMENT '商品名称',
    `product_image` VARCHAR(255) DEFAULT '' COMMENT '商品图片',
    `price` DECIMAL(10,2) NOT NULL COMMENT '商品单价(元)',
    `quantity` INT NOT NULL COMMENT '购买数量',
    `subtotal` DECIMAL(10,2) NOT NULL COMMENT '小计金额(元)',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_order_id` (`order_id`),
    KEY `idx_order_no` (`order_no`),
    KEY `idx_product_id` (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单项表';

-- ==================== 秒杀活动表 ====================
DROP TABLE IF EXISTS `t_seckill_activity`;
CREATE TABLE `t_seckill_activity` (
    `id` BIGINT NOT NULL COMMENT '活动ID',
    `name` VARCHAR(200) NOT NULL COMMENT '活动名称',
    `product_id` BIGINT NOT NULL COMMENT '商品ID',
    `seckill_price` DECIMAL(10,2) NOT NULL COMMENT '秒杀价(元)',
    `original_price` DECIMAL(10,2) NOT NULL COMMENT '原价(元)',
    `stock_count` INT NOT NULL COMMENT '秒杀库存',
    `sold_count` INT NOT NULL DEFAULT 0 COMMENT '已售数量',
    `limit_count` INT NOT NULL DEFAULT 1 COMMENT '每人限购',
    `start_time` DATETIME NOT NULL COMMENT '开始时间',
    `end_time` DATETIME NOT NULL COMMENT '结束时间',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态: 0未开始 1进行中 2已结束',
    `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_product_id` (`product_id`),
    KEY `idx_start_time` (`start_time`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='秒杀活动表';

-- ==================== 支付记录表 ====================
DROP TABLE IF EXISTS `t_payment_record`;
CREATE TABLE `t_payment_record` (
    `id` BIGINT NOT NULL COMMENT '支付记录ID',
    `payment_no` VARCHAR(64) NOT NULL COMMENT '支付流水号',
    `order_no` VARCHAR(64) NOT NULL COMMENT '订单号',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `amount` DECIMAL(10,2) NOT NULL COMMENT '支付金额(元)',
    `pay_type` TINYINT NOT NULL COMMENT '支付方式: 1支付宝 2微信 3余额',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '支付状态: 0待支付 1成功 2失败 3已退款 4已关闭',
    `trade_no` VARCHAR(100) DEFAULT '' COMMENT '第三方支付流水号',
    `pay_time` DATETIME DEFAULT NULL COMMENT '支付时间',
    `callback_time` DATETIME DEFAULT NULL COMMENT '回调时间',
    `callback_content` TEXT COMMENT '回调内容',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_payment_no` (`payment_no`),
    KEY `idx_order_no` (`order_no`),
    KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付记录表';

-- ==================== 操作日志表 ====================
DROP TABLE IF EXISTS `t_operation_log`;
CREATE TABLE `t_operation_log` (
    `id` BIGINT NOT NULL COMMENT '日志ID',
    `module` VARCHAR(50) DEFAULT '' COMMENT '操作模块',
    `operation` VARCHAR(50) DEFAULT '' COMMENT '操作类型',
    `method` VARCHAR(200) DEFAULT '' COMMENT '请求方法',
    `url` VARCHAR(255) DEFAULT '' COMMENT '请求URL',
    `params` TEXT COMMENT '请求参数',
    `user_id` BIGINT DEFAULT NULL COMMENT '操作人ID',
    `username` VARCHAR(50) DEFAULT '' COMMENT '操作人用户名',
    `ip` VARCHAR(50) DEFAULT '' COMMENT 'IP地址',
    `duration` BIGINT DEFAULT 0 COMMENT '执行耗时(ms)',
    `status` TINYINT DEFAULT 0 COMMENT '状态: 0失败 1成功',
    `error_msg` TEXT COMMENT '错误信息',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';

-- ========================================
-- 初始化数据
-- ========================================

-- 管理员账号 (密码: admin123, BCrypt加密)
INSERT INTO `t_user` (`id`, `username`, `password`, `nickname`, `phone`, `role`, `balance`, `status`)
VALUES (1, 'admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '管理员', '13800000000', 'ADMIN', 0, 1);

-- 测试用户 (密码: 123456)
INSERT INTO `t_user` (`id`, `username`, `password`, `nickname`, `phone`, `role`, `balance`, `status`)
VALUES (2, 'testuser', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '测试用户', '13800000001', 'USER', 10000000, 1);

-- 商品分类
INSERT INTO `t_product_category` (`id`, `name`, `parent_id`, `sort`, `status`) VALUES
(1, '手机数码', 0, 1, 1),
(2, '电脑办公', 0, 2, 1),
(3, '家用电器', 0, 3, 1),
(4, '服装鞋包', 0, 4, 1);

-- 商品数据
INSERT INTO `t_product` (`id`, `name`, `description`, `category_id`, `price`, `original_price`, `stock`, `sales`, `main_image`, `status`, `version`) VALUES
(1, 'iPhone 15 Pro Max 256GB', '苹果最新旗舰手机, A17 Pro芯片, 钛金属设计', 1, 9999.00, 10999.00, 500, 128, '/images/iphone15.jpg', 1, 0),
(2, 'MacBook Pro 14寸 M3 Pro', '专业级笔记本, M3 Pro芯片, 18GB内存', 2, 14999.00, 16999.00, 200, 56, '/images/macbook.jpg', 1, 0),
(3, '华为 Mate 60 Pro', '鸿蒙4.0旗舰手机, 麒麟9000S芯片', 1, 6999.00, 7999.00, 800, 326, '/images/mate60.jpg', 1, 0),
(4, 'Sony WH-1000XM5 降噪耳机', '行业标杆降噪耳机, 30小时续航', 1, 2499.00, 2999.00, 1000, 89, '/images/sony-xm5.jpg', 1, 0),
(5, '戴森 V15 Detect 吸尘器', '激光探测灰尘, 整机密封HEPA过滤', 3, 4990.00, 5990.00, 300, 42, '/images/dyson-v15.jpg', 1, 0),
(6, 'ThinkPad X1 Carbon Gen11', '商务轻薄本, 14英寸2.8K OLED屏', 2, 11999.00, 13999.00, 150, 33, '/images/thinkpad-x1.jpg', 1, 0),
(7, 'AirPods Pro 2代', '主动降噪, 自适应通透模式, USB-C充电', 1, 1799.00, 1999.00, 2000, 567, '/images/airpods-pro2.jpg', 1, 0),
(8, '小米14 Ultra', '徕卡光学Summilux镜头, 骁龙8 Gen3', 1, 5999.00, 6499.00, 600, 245, '/images/mi14ultra.jpg', 1, 0);

-- 秒杀活动
INSERT INTO `t_seckill_activity` (`id`, `name`, `product_id`, `seckill_price`, `original_price`, `stock_count`, `sold_count`, `limit_count`, `start_time`, `end_time`, `status`, `version`) VALUES
(1, 'iPhone 15 Pro Max 限时秒杀', 1, 7999.00, 9999.00, 100, 0, 1, '2024-01-01 10:00:00', '2026-12-31 23:59:59', 1, 0),
(2, 'AirPods Pro 2 超值秒杀', 7, 999.00, 1799.00, 200, 0, 1, '2024-01-01 14:00:00', '2026-12-31 23:59:59', 1, 0);
