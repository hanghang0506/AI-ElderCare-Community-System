-- 阶段二十：站内消息统一通知任务、幂等投递和失败补偿
USE eldercare;

CREATE TABLE IF NOT EXISTS `notification_task` (
  `id`              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '通知任务 ID',
  `user_id`         BIGINT        NOT NULL                COMMENT '接收会员 ID',
  `type`            VARCHAR(20)   NOT NULL                COMMENT '站内消息类型',
  `title`           VARCHAR(200)  NOT NULL                COMMENT '消息标题',
  `content`         TEXT          NOT NULL                COMMENT '消息内容',
  `biz_type`        VARCHAR(50)   DEFAULT NULL            COMMENT '来源业务类型',
  `biz_id`          BIGINT        DEFAULT NULL            COMMENT '来源业务 ID',
  `idempotency_key` VARCHAR(100)  NOT NULL                COMMENT '用户维度幂等键',
  `status`          VARCHAR(20)   NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/SUCCESS/FAILED',
  `retry_count`     INT           NOT NULL DEFAULT 0      COMMENT '失败重试次数',
  `next_retry_time` DATETIME      DEFAULT NULL            COMMENT '下次允许重试时间',
  `last_error`      VARCHAR(1000) DEFAULT NULL            COMMENT '最近一次失败原因',
  `create_time`     DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`     DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_idempotency` (`user_id`, `idempotency_key`),
  KEY `idx_dispatch` (`status`, `next_retry_time`, `retry_count`, `id`),
  KEY `idx_user_create` (`user_id`, `create_time`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='统一通知任务表';

-- MySQL 8 没有统一可用的 ADD COLUMN IF NOT EXISTS，使用元数据判断保证脚本可重复执行。
SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'message'
     AND column_name = 'notification_task_id') = 0,
  'ALTER TABLE `message` ADD COLUMN `notification_task_id` BIGINT DEFAULT NULL COMMENT ''通知任务 ID，用于重试防重'' AFTER `id`',
  'SELECT 1'
);
PREPARE notification_stmt FROM @ddl;
EXECUTE notification_stmt;
DEALLOCATE PREPARE notification_stmt;

SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.statistics
   WHERE table_schema = DATABASE() AND table_name = 'message'
     AND index_name = 'uk_notification_task') = 0,
  'ALTER TABLE `message` ADD UNIQUE KEY `uk_notification_task` (`notification_task_id`)',
  'SELECT 1'
);
PREPARE notification_stmt FROM @ddl;
EXECUTE notification_stmt;
DEALLOCATE PREPARE notification_stmt;

SET @ddl = IF(
  (SELECT COUNT(*) FROM information_schema.statistics
   WHERE table_schema = DATABASE() AND table_name = 'message'
     AND index_name = 'idx_user_read_time') = 0,
  'ALTER TABLE `message` ADD KEY `idx_user_read_time` (`user_id`, `is_read`, `create_time`, `id`)',
  'SELECT 1'
);
PREPARE notification_stmt FROM @ddl;
EXECUTE notification_stmt;
DEALLOCATE PREPARE notification_stmt;
