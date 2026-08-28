-- 阶段二十八：定时清理与预约归档所需字段、索引。
-- 使用 information_schema 判断，脚本可重复执行。
USE eldercare;

SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'appointment'
     AND column_name = 'archived_at') = 0,
  'ALTER TABLE `appointment` ADD COLUMN `archived_at` DATETIME DEFAULT NULL COMMENT ''归档时间，NULL 表示未归档'' AFTER `update_time`',
  'SELECT 1'
);
PREPARE maintenance_stmt FROM @ddl;
EXECUTE maintenance_stmt;
DEALLOCATE PREPARE maintenance_stmt;

SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.statistics
   WHERE table_schema = DATABASE() AND table_name = 'appointment'
     AND index_name = 'idx_appointment_archive') = 0,
  'ALTER TABLE `appointment` ADD KEY `idx_appointment_archive` (`archived_at`, `status`, `id`)',
  'SELECT 1'
);
PREPARE maintenance_stmt FROM @ddl;
EXECUTE maintenance_stmt;
DEALLOCATE PREPARE maintenance_stmt;

SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.statistics
   WHERE table_schema = DATABASE() AND table_name = 'ai_conversation_message'
     AND index_name = 'idx_ai_message_cleanup') = 0,
  'ALTER TABLE `ai_conversation_message` ADD KEY `idx_ai_message_cleanup` (`create_time`, `status`, `id`)',
  'SELECT 1'
);
PREPARE maintenance_stmt FROM @ddl;
EXECUTE maintenance_stmt;
DEALLOCATE PREPARE maintenance_stmt;

SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.statistics
   WHERE table_schema = DATABASE() AND table_name = 'ai_conversation_session'
     AND index_name = 'idx_ai_session_cleanup') = 0,
  'ALTER TABLE `ai_conversation_session` ADD KEY `idx_ai_session_cleanup` (`deleted`, `update_time`, `id`)',
  'SELECT 1'
);
PREPARE maintenance_stmt FROM @ddl;
EXECUTE maintenance_stmt;
DEALLOCATE PREPARE maintenance_stmt;
