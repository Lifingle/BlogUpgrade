-- 添加account_id字段到user表
ALTER TABLE `user` ADD COLUMN `account_id` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '用户账号ID（随机生成，唯一）' AFTER `id`;

-- 添加唯一索引
ALTER TABLE `user` ADD UNIQUE INDEX `account_id`(`account_id` ASC) USING BTREE;

-- 添加普通索引
ALTER TABLE `user` ADD INDEX `idx_account_id`(`account_id` ASC) USING BTREE COMMENT '账号ID索引';

-- 为现有用户生成account_id（可选，如果需要为现有用户生成account_id）
-- UPDATE `user` SET `account_id` = CONCAT(
--     CHAR(65 + FLOOR(RAND() * 26)),
--     CHAR(65 + FLOOR(RAND() * 26)),
--     CHAR(65 + FLOOR(RAND() * 26)),
--     CHAR(65 + FLOOR(RAND() * 26)),
--     FLOOR(RAND() * 10),
--     FLOOR(RAND() * 10),
--     FLOOR(RAND() * 10),
--     FLOOR(RAND() * 10)
-- ) WHERE `account_id` IS NULL;
