-- 阶段二十五至二十七：健康评测、AI 健康指导、AI 会话补偿与状态追踪
-- 本脚本为一次性增量迁移，请在 eldercare 数据库执行一次。
USE eldercare;

-- 评测先落库再调用 AI；request_id 防止前端重复点击产生两份答卷。
ALTER TABLE `assessment_result`
  ADD COLUMN `request_id` VARCHAR(64) DEFAULT NULL COMMENT '客户端请求幂等 ID' AFTER `questionnaire_id`,
  ADD COLUMN `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/SUCCESS/FAILED' AFTER `ai_suggestion`,
  ADD COLUMN `last_error` VARCHAR(500) DEFAULT NULL COMMENT '最近一次 AI 失败摘要' AFTER `status`,
  ADD COLUMN `completed_time` DATETIME DEFAULT NULL COMMENT 'AI 评分完成时间' AFTER `last_error`,
  ADD UNIQUE KEY `uk_assessment_request` (`user_id`, `request_id`),
  ADD KEY `idx_assessment_status` (`status`, `id`);

UPDATE `assessment_result`
SET `status` = 'SUCCESS', `completed_time` = COALESCE(`update_time`, `create_time`)
WHERE `ai_score` IS NOT NULL AND `ai_suggestion` IS NOT NULL;

-- 健康指导与具体健康记录、异常指标和日期绑定；唯一索引完成同日去重。
ALTER TABLE `health_guidance`
  MODIFY COLUMN `content` TEXT DEFAULT NULL COMMENT 'AI 健康指导，待生成时为空',
  ADD COLUMN `health_record_id` BIGINT DEFAULT NULL COMMENT '来源健康记录 ID' AFTER `user_id`,
  ADD COLUMN `indicator` VARCHAR(30) DEFAULT NULL COMMENT '异常指标' AFTER `health_record_id`,
  ADD COLUMN `abnormal_date` DATE DEFAULT NULL COMMENT '异常发生日期' AFTER `indicator`,
  ADD COLUMN `trigger_snapshot` JSON DEFAULT NULL COMMENT '异常指标最小化快照' AFTER `abnormal_date`,
  ADD COLUMN `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/SUCCESS/FAILED' AFTER `content`,
  ADD COLUMN `last_error` VARCHAR(500) DEFAULT NULL COMMENT '最近一次 AI 失败摘要' AFTER `status`,
  ADD UNIQUE KEY `uk_guidance_daily_indicator` (`user_id`, `indicator`, `abnormal_date`),
  ADD KEY `idx_guidance_record` (`health_record_id`),
  ADD KEY `idx_guidance_status` (`status`, `id`);

UPDATE `health_guidance`
SET `status` = 'SUCCESS'
WHERE `content` IS NOT NULL AND TRIM(`content`) != '';

-- 外部 AI 调用不能加入 MySQL 本地事务，通过任务表记录失败并自动/手动补偿。
CREATE TABLE `ai_task` (
  `id`              BIGINT        NOT NULL AUTO_INCREMENT COMMENT 'AI 任务 ID',
  `user_id`         BIGINT        NOT NULL COMMENT '所属用户 ID，仅用于本地归属',
  `biz_type`        VARCHAR(40)   NOT NULL COMMENT 'ASSESSMENT_SCORE/HEALTH_GUIDANCE',
  `biz_id`          BIGINT        NOT NULL COMMENT '评测结果或健康指导 ID',
  `idempotency_key` VARCHAR(100)  NOT NULL COMMENT '业务幂等键',
  `status`          VARCHAR(20)   NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/PROCESSING/SUCCESS/FAILED',
  `retry_count`     INT           NOT NULL DEFAULT 0 COMMENT '失败次数',
  `next_retry_time` DATETIME      DEFAULT NULL COMMENT '下次允许重试时间',
  `last_error`      VARCHAR(500)  DEFAULT NULL COMMENT '安全的失败摘要',
  `create_time`     DATETIME      DEFAULT CURRENT_TIMESTAMP,
  `update_time`     DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ai_task_idempotency` (`idempotency_key`),
  UNIQUE KEY `uk_ai_task_business` (`biz_type`, `biz_id`),
  KEY `idx_ai_task_dispatch` (`status`, `next_retry_time`, `retry_count`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI 调用任务与失败补偿表';

-- 对话流建立后无论成功、断连、超时还是失败，都保存可追踪状态。
ALTER TABLE `ai_conversation_message`
  ADD COLUMN `error_message` VARCHAR(500) DEFAULT NULL COMMENT '失败或中断摘要' AFTER `status`,
  ADD COLUMN `first_token_ms` BIGINT DEFAULT NULL COMMENT 'AI 首字符耗时毫秒' AFTER `error_message`,
  ADD KEY `idx_session_message` (`session_id`, `id`);
