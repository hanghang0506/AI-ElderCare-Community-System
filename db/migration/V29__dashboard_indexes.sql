-- 阶段二十九：管理端仪表盘计数查询索引。
-- 使用元数据判断，脚本重复执行不会重复创建索引。
USE eldercare;

SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.statistics
   WHERE table_schema = DATABASE() AND table_name = 'user'
     AND index_name = 'idx_dashboard_member_create') = 0,
  'ALTER TABLE `user` ADD KEY `idx_dashboard_member_create` (`role`, `deleted`, `create_time`)',
  'SELECT 1'
);
PREPARE dashboard_stmt FROM @ddl;
EXECUTE dashboard_stmt;
DEALLOCATE PREPARE dashboard_stmt;

SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.statistics
   WHERE table_schema = DATABASE() AND table_name = 'appointment'
     AND index_name = 'idx_dashboard_appointment_create') = 0,
  'ALTER TABLE `appointment` ADD KEY `idx_dashboard_appointment_create` (`deleted`, `create_time`)',
  'SELECT 1'
);
PREPARE dashboard_stmt FROM @ddl;
EXECUTE dashboard_stmt;
DEALLOCATE PREPARE dashboard_stmt;

SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.statistics
   WHERE table_schema = DATABASE() AND table_name = 'appointment'
     AND index_name = 'idx_dashboard_appointment_status') = 0,
  'ALTER TABLE `appointment` ADD KEY `idx_dashboard_appointment_status` (`deleted`, `status`)',
  'SELECT 1'
);
PREPARE dashboard_stmt FROM @ddl;
EXECUTE dashboard_stmt;
DEALLOCATE PREPARE dashboard_stmt;

SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.statistics
   WHERE table_schema = DATABASE() AND table_name = 'activity_registration'
     AND index_name = 'idx_dashboard_registration_create') = 0,
  'ALTER TABLE `activity_registration` ADD KEY `idx_dashboard_registration_create` (`deleted`, `create_time`)',
  'SELECT 1'
);
PREPARE dashboard_stmt FROM @ddl;
EXECUTE dashboard_stmt;
DEALLOCATE PREPARE dashboard_stmt;
