-- =============================================
-- Database & Tables Initialization for ElectroMart
-- =============================================

CREATE DATABASE IF NOT EXISTS `electronic_mart`
CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE `electronic_mart`;

-- 1. Table: role
CREATE TABLE IF NOT EXISTS `role` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `ten_role` VARCHAR(50) NOT NULL UNIQUE,
    `mo_ta` VARCHAR(255) NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Table: users
CREATE TABLE IF NOT EXISTS `users` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `ho_ten` VARCHAR(100) NOT NULL,
    `email` VARCHAR(150) NOT NULL UNIQUE,
    `password` VARCHAR(255) NOT NULL,
    `dien_thoai` VARCHAR(20) NULL,
    `dia_chi` VARCHAR(255) NULL,
    `role_id` BIGINT NOT NULL,
    `trang_thai` BOOLEAN NOT NULL DEFAULT TRUE,
    `email_da_xac_thuc` BOOLEAN NOT NULL DEFAULT FALSE,
    `reset_password_token` VARCHAR(100) NULL,
    `token_expiry_date` DATETIME NULL,
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT `fk_users_role` FOREIGN KEY (`role_id`) REFERENCES `role`(`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Seed Roles
INSERT INTO `role` (`id`, `ten_role`, `mo_ta`)
VALUES
    (1, 'ADMIN', 'Quản trị viên hệ thống'),
    (2, 'CUSTOMER', 'Khách hàng')
ON DUPLICATE KEY UPDATE `mo_ta` = VALUES(`mo_ta`);

-- 4. Seed Default Admin (Password: admin123)
-- BCrypt hash for "admin123": $2a$10$wN1g1W3/oR3iEcvf0B5rM.m0O20kS1cQx4m2Gj7XJ3N/rU.U9r12y
INSERT INTO `users` (`ho_ten`, `email`, `password`, `dien_thoai`, `dia_chi`, `role_id`, `trang_thai`, `email_da_xac_thuc`)
SELECT 'Quản trị viên (Admin)', 'nhutuan21102005@gmail.com', '$2a$10$wN1g1W3/oR3iEcvf0B5rM.m0O20kS1cQx4m2Gj7XJ3N/rU.U9r12y', '0987654321', 'Hà Nội, Việt Nam', 1, TRUE, TRUE
WHERE NOT EXISTS (SELECT 1 FROM `users` WHERE `email` = 'nhutuan21102005@gmail.com');
