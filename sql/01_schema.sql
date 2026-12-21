-- Sudee 数据库结构（可重复执行）
-- 使用管理员账号执行：建库、应用账号、建表。应用账号 sudee_app 仅拥有 DML 权限。

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS `sudee`
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

CREATE USER IF NOT EXISTS 'sudee_app'@'localhost' IDENTIFIED BY 'sudee261220';
ALTER USER 'sudee_app'@'localhost' IDENTIFIED BY 'sudee261220';
GRANT SELECT, INSERT, UPDATE, DELETE ON `sudee`.* TO 'sudee_app'@'localhost';

USE `sudee`;

CREATE TABLE IF NOT EXISTS `users` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `phone` VARCHAR(20) NOT NULL COMMENT '登录手机号，全局唯一',
  `password_hash` VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码哈希',
  `nickname` VARCHAR(50) NOT NULL COMMENT '昵称 / 展示名',
  `role` VARCHAR(20) NOT NULL COMMENT 'SENDER / RIDER / ADMIN',
  `sender_type` VARCHAR(20) DEFAULT NULL COMMENT '仅寄件人有值：INDIVIDUAL / MERCHANT',
  `rider_status` VARCHAR(20) DEFAULT NULL COMMENT '仅骑手有值：PENDING / APPROVED / REJECTED',
  `status` VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE / DISABLED',
  `created_at` DATETIME NOT NULL COMMENT '创建时间（Asia/Shanghai）',
  `updated_at` DATETIME NOT NULL COMMENT '更新时间（Asia/Shanghai）',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_users_phone` (`phone`),
  KEY `idx_users_role` (`role`),
  KEY `idx_users_rider_status` (`rider_status`),
  CONSTRAINT `chk_users_role` CHECK (`role` IN ('SENDER', 'RIDER', 'ADMIN')),
  CONSTRAINT `chk_users_role_fields` CHECK (
    (`role` = 'SENDER' AND `sender_type` IN ('INDIVIDUAL', 'MERCHANT') AND `rider_status` IS NULL)
    OR (`role` = 'RIDER' AND `sender_type` IS NULL AND `rider_status` IN ('PENDING', 'APPROVED', 'REJECTED'))
    OR (`role` = 'ADMIN' AND `sender_type` IS NULL AND `rider_status` IS NULL)
  ),
  CONSTRAINT `chk_users_status` CHECK (`status` IN ('ACTIVE', 'DISABLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='账号';

CREATE TABLE IF NOT EXISTS `districts` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键，种子数据固定为 1–8',
  `name` VARCHAR(50) NOT NULL COMMENT '区域名称，唯一',
  `latitude` DECIMAL(10, 6) NOT NULL COMMENT '模拟纬度',
  `longitude` DECIMAL(10, 6) NOT NULL COMMENT '模拟经度',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_districts_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='区域';

CREATE TABLE IF NOT EXISTS `orders` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  `sender_id` BIGINT NOT NULL COMMENT '寄件人账号',
  `rider_id` BIGINT DEFAULT NULL COMMENT '接单骑手账号',
  `pickup_district_id` BIGINT NOT NULL COMMENT '取件区域',
  `delivery_district_id` BIGINT NOT NULL COMMENT '收件区域',
  `pickup_address` VARCHAR(200) NOT NULL COMMENT '取件地址详情',
  `pickup_contact` VARCHAR(50) NOT NULL COMMENT '取件联系人',
  `pickup_phone` VARCHAR(20) NOT NULL COMMENT '取件联系电话',
  `delivery_address` VARCHAR(200) NOT NULL COMMENT '收件地址详情',
  `receiver_name` VARCHAR(50) NOT NULL COMMENT '收件人姓名',
  `receiver_phone` VARCHAR(20) NOT NULL COMMENT '收件人电话',
  `expected_pickup_time` DATETIME DEFAULT NULL COMMENT '预约取件时间；NULL 表示尽快取件',
  `item_category` VARCHAR(20) NOT NULL COMMENT 'DOCUMENT / FOOD / DAILY / OTHER',
  `item_description` VARCHAR(200) NOT NULL COMMENT '物品描述',
  `weight_kg` DECIMAL(5, 2) NOT NULL COMMENT '重量（kg）',
  `note` VARCHAR(200) DEFAULT NULL COMMENT '备注',
  `distance_km` INT NOT NULL COMMENT '模拟距离（整公里，最小 1）',
  `distance_fee` INT NOT NULL COMMENT '距离费（分）',
  `weight_fee` INT NOT NULL COMMENT '重量费（分）',
  `total_amount` INT NOT NULL COMMENT '订单金额（分）= distance_fee + weight_fee',
  `status` VARCHAR(20) NOT NULL COMMENT 'OrderStatus',
  `payment_status` VARCHAR(20) NOT NULL COMMENT 'PaymentStatus',
  `paid_at` DATETIME DEFAULT NULL COMMENT '支付时间',
  `refunded_at` DATETIME DEFAULT NULL COMMENT '退款时间',
  `accepted_at` DATETIME DEFAULT NULL COMMENT '抢单时间',
  `picked_up_at` DATETIME DEFAULT NULL COMMENT '取件时间',
  `delivered_at` DATETIME DEFAULT NULL COMMENT '送达时间',
  `completed_at` DATETIME DEFAULT NULL COMMENT '签收完成时间',
  `cancelled_at` DATETIME DEFAULT NULL COMMENT '取消时间',
  `cancelled_by` BIGINT DEFAULT NULL COMMENT '取消操作人账号',
  `cancel_reason` VARCHAR(200) DEFAULT NULL COMMENT '取消原因',
  `created_at` DATETIME NOT NULL COMMENT '创建时间（Asia/Shanghai）',
  `updated_at` DATETIME NOT NULL COMMENT '更新时间（Asia/Shanghai）',
  PRIMARY KEY (`id`),
  KEY `idx_orders_sender_created` (`sender_id`, `created_at`),
  KEY `idx_orders_rider_created` (`rider_id`, `created_at`),
  KEY `idx_orders_status_created` (`status`, `created_at`),
  KEY `idx_orders_payment_status` (`payment_status`),
  CONSTRAINT `fk_orders_sender` FOREIGN KEY (`sender_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_orders_rider` FOREIGN KEY (`rider_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_orders_cancelled_by` FOREIGN KEY (`cancelled_by`) REFERENCES `users` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_orders_pickup_district` FOREIGN KEY (`pickup_district_id`) REFERENCES `districts` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_orders_delivery_district` FOREIGN KEY (`delivery_district_id`) REFERENCES `districts` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `chk_orders_weight` CHECK (`weight_kg` >= 0.10 AND `weight_kg` <= 50.00),
  CONSTRAINT `chk_orders_distance` CHECK (`distance_km` >= 1),
  CONSTRAINT `chk_orders_total_amount` CHECK (`total_amount` = `distance_fee` + `weight_fee`),
  CONSTRAINT `chk_orders_item_category` CHECK (`item_category` IN ('DOCUMENT', 'FOOD', 'DAILY', 'OTHER')),
  CONSTRAINT `chk_orders_status` CHECK (`status` IN (
    'PENDING_PAYMENT', 'WAITING_RIDER', 'ACCEPTED', 'PICKED_UP', 'DELIVERED', 'COMPLETED', 'CANCELLED'
  )),
  CONSTRAINT `chk_orders_payment_status` CHECK (`payment_status` IN ('UNPAID', 'PAID', 'REFUNDED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单';
