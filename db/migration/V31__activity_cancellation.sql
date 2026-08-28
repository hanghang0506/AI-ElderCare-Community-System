-- 阶段 21 补充：活动取消与重新报名。
-- 唯一键 uk_user_activity 继续保留；取消不删除记录，重新报名复用同一行。

SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'activity_registration'
     AND column_name = 'registration_status') = 0,
  'ALTER TABLE `activity_registration` ADD COLUMN `registration_status` VARCHAR(20) NOT NULL DEFAULT ''REGISTERED'' COMMENT ''报名状态：REGISTERED 已报名/CANCELLED 已取消'' AFTER `activity_id`',
  'SELECT 1'
);
PREPARE activity_cancel_stmt FROM @ddl;
EXECUTE activity_cancel_stmt;
DEALLOCATE PREPARE activity_cancel_stmt;

SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'activity_registration'
     AND column_name = 'cancel_time') = 0,
  'ALTER TABLE `activity_registration` ADD COLUMN `cancel_time` DATETIME DEFAULT NULL COMMENT ''最近一次取消时间'' AFTER `check_in_time`',
  'SELECT 1'
);
PREPARE activity_cancel_stmt FROM @ddl;
EXECUTE activity_cancel_stmt;
DEALLOCATE PREPARE activity_cancel_stmt;

-- 兼容升级前已有报名数据。
UPDATE activity_registration
SET registration_status = 'REGISTERED'
WHERE registration_status IS NULL OR registration_status = '';

SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.statistics
   WHERE table_schema = DATABASE() AND table_name = 'activity_registration'
     AND index_name = 'idx_activity_registration_status') = 0,
  'ALTER TABLE `activity_registration` ADD KEY `idx_activity_registration_status` (`activity_id`, `registration_status`, `deleted`)',
  'SELECT 1'
);
PREPARE activity_cancel_stmt FROM @ddl;
EXECUTE activity_cancel_stmt;
DEALLOCATE PREPARE activity_cancel_stmt;
