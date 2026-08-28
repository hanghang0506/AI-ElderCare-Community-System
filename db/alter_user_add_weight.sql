-- =============================================================
-- 已存在数据库的增量脚本：user 表新增 weight 字段
-- 适用：已经执行过初始化 DDL 的数据库
-- =============================================================

ALTER TABLE `user`
    ADD COLUMN `weight` DECIMAL(4,1) DEFAULT NULL COMMENT '体重（kg），用于计算 BMI' AFTER `height`;
