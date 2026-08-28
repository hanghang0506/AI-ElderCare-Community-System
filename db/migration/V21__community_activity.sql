-- 阶段二十一：社区活动地点、签到时间与列表查询索引
USE eldercare;

-- MySQL 8 没有统一可用的 ADD COLUMN IF NOT EXISTS，使用元数据判断保证脚本可重复执行。
SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'community_activity'
     AND column_name = 'location') = 0,
  'ALTER TABLE `community_activity` ADD COLUMN `location` VARCHAR(255) DEFAULT NULL COMMENT ''活动地点'' AFTER `content`',
  'SELECT 1'
);
PREPARE activity_stmt FROM @ddl;
EXECUTE activity_stmt;
DEALLOCATE PREPARE activity_stmt;

SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'activity_registration'
     AND column_name = 'check_in_time') = 0,
  'ALTER TABLE `activity_registration` ADD COLUMN `check_in_time` DATETIME DEFAULT NULL COMMENT ''签到时间'' AFTER `check_in_status`',
  'SELECT 1'
);
PREPARE activity_stmt FROM @ddl;
EXECUTE activity_stmt;
DEALLOCATE PREPARE activity_stmt;

SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.statistics
   WHERE table_schema = DATABASE() AND table_name = 'community_activity'
     AND index_name = 'idx_status_start') = 0,
  'ALTER TABLE `community_activity` ADD KEY `idx_status_start` (`status`, `activity_start`, `id`)',
  'SELECT 1'
);
PREPARE activity_stmt FROM @ddl;
EXECUTE activity_stmt;
DEALLOCATE PREPARE activity_stmt;

SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.statistics
   WHERE table_schema = DATABASE() AND table_name = 'activity_registration'
     AND index_name = 'idx_user_create') = 0,
  'ALTER TABLE `activity_registration` ADD KEY `idx_user_create` (`user_id`, `create_time`, `id`)',
  'SELECT 1'
);
PREPARE activity_stmt FROM @ddl;
EXECUTE activity_stmt;
DEALLOCATE PREPARE activity_stmt;

SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.statistics
   WHERE table_schema = DATABASE() AND table_name = 'activity_registration'
     AND index_name = 'idx_activity_checkin') = 0,
  'ALTER TABLE `activity_registration` ADD KEY `idx_activity_checkin` (`activity_id`, `check_in_status`, `create_time`, `id`)',
  'SELECT 1'
);
PREPARE activity_stmt FROM @ddl;
EXECUTE activity_stmt;
DEALLOCATE PREPARE activity_stmt;
