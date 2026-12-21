-- Sudee 种子数据（可重复执行）
-- 8 个区域（固定 id 1–8）与 5 个演示账号；所有演示账号初始密码为 123456（BCrypt 哈希）。

SET NAMES utf8mb4;
SET time_zone = '+08:00';

USE `sudee`;

INSERT INTO `districts` (`id`, `name`, `latitude`, `longitude`) VALUES
  (1, '中心区', 30.260000, 120.160000),
  (2, '东城区', 30.260000, 120.210000),
  (3, '西城区', 30.260000, 120.110000),
  (4, '南湖区', 30.210000, 120.160000),
  (5, '北站区', 30.310000, 120.160000),
  (6, '大学城', 30.230000, 120.220000),
  (7, '高新区', 30.300000, 120.210000),
  (8, '空港区', 30.330000, 120.100000)
AS `new`
ON DUPLICATE KEY UPDATE
  `name` = `new`.`name`,
  `latitude` = `new`.`latitude`,
  `longitude` = `new`.`longitude`;

INSERT INTO `users`
  (`phone`, `password_hash`, `nickname`, `role`, `sender_type`, `rider_status`, `status`, `created_at`, `updated_at`)
VALUES
  ('13800000000', '$2a$10$2d0EVA4LafaaOfEHsLHOiu7j1U/aSOVW2/w/vSv3hnuUnEyRRhFVe', '平台管理员', 'ADMIN', NULL, NULL, 'ACTIVE', NOW(), NOW()),
  ('13800000001', '$2a$10$ciw1G6RmHPToeiI6FqjAgukh/T981nck8AKapGYYMN8qTHZ0lfoxe', '张三', 'SENDER', 'INDIVIDUAL', NULL, 'ACTIVE', NOW(), NOW()),
  ('13800000002', '$2a$10$1v8wExdg1ZKw/0pjjCjlVuEbreNK5scT0ovaN9CPH6GwrcI.jgUMy', '李四便利店', 'SENDER', 'MERCHANT', NULL, 'ACTIVE', NOW(), NOW()),
  ('13800000003', '$2a$10$u6FWQ0SLfcHgwdpqHIMnj.NpJjgvZZHNXe/o83kgbcHuhmspZ0OU.', '骑手小王', 'RIDER', NULL, 'APPROVED', 'ACTIVE', NOW(), NOW()),
  ('13800000004', '$2a$10$QNaO/Pw6048iMhPBb9CEIu/9Yj3GPFMNifgbGsF07R1nHQxQP6s3O', '骑手待审核', 'RIDER', NULL, 'PENDING', 'ACTIVE', NOW(), NOW())
AS `new`
ON DUPLICATE KEY UPDATE
  `password_hash` = `new`.`password_hash`,
  `nickname` = `new`.`nickname`,
  `role` = `new`.`role`,
  `sender_type` = `new`.`sender_type`,
  `rider_status` = `new`.`rider_status`,
  `status` = `new`.`status`,
  `updated_at` = NOW();
