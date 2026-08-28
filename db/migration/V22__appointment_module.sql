-- 阶段 22：体检套餐、时段和预约并发控制。
-- 本脚本可重复执行；唯一索引是防止重复预约/重复时段的最终数据库防线。

SET @schema_name = DATABASE();

SET @sql = IF((SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='appointment' AND COLUMN_NAME='points_cost')=0,
    'ALTER TABLE appointment ADD COLUMN points_cost INT NOT NULL DEFAULT 0 COMMENT ''预约时套餐积分价格快照'' AFTER package_id',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF((SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='appointment' AND COLUMN_NAME='request_id')=0,
    'ALTER TABLE appointment ADD COLUMN request_id VARCHAR(64) NULL COMMENT ''客户端幂等请求ID'' AFTER points_cost',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF((SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='appointment' AND COLUMN_NAME='cancel_time')=0,
    'ALTER TABLE appointment ADD COLUMN cancel_time DATETIME NULL COMMENT ''取消时间'' AFTER status',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF((SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='appointment' AND COLUMN_NAME='cancel_reason')=0,
    'ALTER TABLE appointment ADD COLUMN cancel_reason VARCHAR(255) NULL COMMENT ''取消原因'' AFTER cancel_time',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

UPDATE appointment a
JOIN appointment_package p ON p.id = a.package_id
SET a.points_cost = p.price
WHERE a.points_cost = 0;

SET @sql = IF((SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='appointment' AND COLUMN_NAME='active_booking')=0,
    'ALTER TABLE appointment ADD COLUMN active_booking TINYINT GENERATED ALWAYS AS (CASE WHEN deleted=0 AND status IN (''PENDING'',''CONFIRMED'') THEN 1 ELSE NULL END) STORED COMMENT ''有效预约唯一约束辅助列''',
    'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF((SELECT COUNT(*) FROM information_schema.STATISTICS
               WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='appointment' AND INDEX_NAME='uk_appointment_user_request')=0,
    'ALTER TABLE appointment ADD UNIQUE KEY uk_appointment_user_request (user_id, request_id)', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF((SELECT COUNT(*) FROM information_schema.STATISTICS
               WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='appointment' AND INDEX_NAME='uk_appointment_user_slot_active')=0,
    'ALTER TABLE appointment ADD UNIQUE KEY uk_appointment_user_slot_active (user_id, slot_id, active_booking)', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF((SELECT COUNT(*) FROM information_schema.STATISTICS
               WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='appointment_slot' AND INDEX_NAME='uk_slot_package_date_range')=0,
    'ALTER TABLE appointment_slot ADD UNIQUE KEY uk_slot_package_date_range (package_id, appoint_date, time_range)', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF((SELECT COUNT(*) FROM information_schema.STATISTICS
               WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='appointment' AND INDEX_NAME='idx_appointment_user_create')=0,
    'ALTER TABLE appointment ADD KEY idx_appointment_user_create (user_id, create_time, id)', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF((SELECT COUNT(*) FROM information_schema.STATISTICS
               WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='appointment_slot' AND INDEX_NAME='idx_slot_date_status')=0,
    'ALTER TABLE appointment_slot ADD KEY idx_slot_date_status (appoint_date, status, id)', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = IF((SELECT COUNT(*) FROM information_schema.STATISTICS
               WHERE TABLE_SCHEMA=@schema_name AND TABLE_NAME='appointment_package' AND INDEX_NAME='idx_package_status')=0,
    'ALTER TABLE appointment_package ADD KEY idx_package_status (status, id)', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
