-- =============================================================
-- AI 智能养老社区管理系统 - 数据库初始化脚本
-- 数据库: eldercare
-- MySQL : 8.0+ / InnoDB / utf8mb4 / utf8mb4_0900_ai_ci
-- 依据  : 《项目详细设计文档》第 6 章数据库设计
--
-- 本脚本共创建 20 张表（不含短信验证码表 sms_code，含操作日志表 log）。
-- 已确认不接入阿里云短信，消息通知统一走站内消息。
--
-- 相对文档的补充说明：
-- 1. ai_conversation_message 增加 status 字段，对齐详细设计 5.4
--    （AI 回复无论成功、中断或失败均需落库）。
-- 2. appointment 增加报告原始文件名/上传时间/上传管理员字段，
--    对齐详细设计 5.5 体检报告上传要求。
-- 3. message.type 注释补充 HEALTH_REMINDER（健康提醒）。
-- 4. sys_config 补充评测赠送积分、积分有效期两项配置。
-- 5. 新增 points_ledger、points_batch，支持积分审计、幂等和按批次过期。
-- 6. 新增 notification_task，支持站内通知幂等投递、失败记录和补偿。
-- =============================================================

CREATE DATABASE IF NOT EXISTS eldercare
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

USE eldercare;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- -------------------------------------------------------------
-- 清理旧表（按依赖倒序，保证脚本可重复执行）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `message`;
DROP TABLE IF EXISTS `notification_task`;
DROP TABLE IF EXISTS `ai_task`;
DROP TABLE IF EXISTS `ai_conversation_message`;
DROP TABLE IF EXISTS `ai_conversation_session`;
DROP TABLE IF EXISTS `health_guidance`;
DROP TABLE IF EXISTS `activity_registration`;
DROP TABLE IF EXISTS `community_activity`;
DROP TABLE IF EXISTS `appointment`;
DROP TABLE IF EXISTS `appointment_slot`;
DROP TABLE IF EXISTS `appointment_package`;
DROP TABLE IF EXISTS `assessment_result`;
DROP TABLE IF EXISTS `question`;
DROP TABLE IF EXISTS `questionnaire`;
DROP TABLE IF EXISTS `health_record`;
DROP TABLE IF EXISTS `refresh_token`;
DROP TABLE IF EXISTS `points_batch`;
DROP TABLE IF EXISTS `points_ledger`;
DROP TABLE IF EXISTS `user`;
DROP TABLE IF EXISTS `sys_config`;
DROP TABLE IF EXISTS `log`;

-- -------------------------------------------------------------
-- 1. 用户表
-- -------------------------------------------------------------
CREATE TABLE `user` (
  `id`                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户 ID',
  `phone`             VARCHAR(20)  NOT NULL                COMMENT '手机号',
  `email`             VARCHAR(100) DEFAULT NULL            COMMENT '邮箱（用于找回密码）',
  `password`          VARCHAR(255) NOT NULL                COMMENT '密码（Jasypt StrongPasswordEncryptor 加密）',
  `real_name`         VARCHAR(50)  DEFAULT NULL            COMMENT '真实姓名',
  `gender`            VARCHAR(10)  DEFAULT NULL            COMMENT '性别',
  `birth_date`        DATE         DEFAULT NULL            COMMENT '出生日期',
  `height`            DECIMAL(5,1) DEFAULT NULL            COMMENT '身高（cm），用于计算 BMI',
  `weight`            DECIMAL(4,1) DEFAULT NULL            COMMENT '体重（kg），用于计算 BMI',
  `avatar`            VARCHAR(500) DEFAULT NULL            COMMENT '头像 URL',
  `emergency_contact` VARCHAR(20)  DEFAULT NULL            COMMENT '紧急联系人电话',
  `member_level`      VARCHAR(20)  DEFAULT 'NORMAL'        COMMENT '会员等级：NORMAL/SILVER/GOLD/PLATINUM/DIAMOND',
  `points`            INT          DEFAULT 0               COMMENT '积分',
  `status`            VARCHAR(20)  DEFAULT 'ENABLED'       COMMENT '状态：ENABLED/DISABLED',
  `role`              VARCHAR(20)  NOT NULL                COMMENT '角色：MEMBER/ADMIN',
  `create_time`       DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`       DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`           TINYINT      DEFAULT 0               COMMENT '逻辑删除：0 未删除/1 已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_phone` (`phone`),
  KEY `idx_status` (`status`),
  KEY `idx_role` (`role`),
  KEY `idx_dashboard_member_create` (`role`, `deleted`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';

-- -------------------------------------------------------------
-- 2. 积分流水表（不可变业务事实）
-- -------------------------------------------------------------
CREATE TABLE `points_ledger` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '流水 ID',
  `user_id`         BIGINT       NOT NULL                COMMENT '会员用户 ID',
  `change_amount`   INT          NOT NULL                COMMENT '变动积分，增加为正、扣减为负',
  `balance_after`   INT          NOT NULL                COMMENT '本次变动后的积分余额',
  `type`            VARCHAR(40)  NOT NULL                COMMENT 'REGISTER/CHECKIN/ASSESSMENT/APPOINTMENT_DEDUCT/ADMIN_ADJUST/EXPIRE/MIGRATION_INITIAL',
  `biz_id`          BIGINT       DEFAULT NULL            COMMENT '关联业务记录 ID',
  `idempotency_key` VARCHAR(100) NOT NULL                COMMENT '业务幂等键',
  `reason`          VARCHAR(255) DEFAULT NULL            COMMENT '业务原因',
  `operator_id`     BIGINT       DEFAULT NULL            COMMENT '操作管理员 ID，系统操作为空',
  `create_time`     DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_idempotency_key` (`idempotency_key`),
  KEY `idx_user_create` (`user_id`, `create_time`, `id`),
  KEY `idx_type_biz` (`type`, `biz_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='积分流水表';

-- -------------------------------------------------------------
-- 3. 积分获得批次（用于 FIFO 消耗和按批次过期）
-- -------------------------------------------------------------
CREATE TABLE `points_batch` (
  `id`               BIGINT      NOT NULL AUTO_INCREMENT COMMENT '批次 ID',
  `user_id`          BIGINT      NOT NULL                COMMENT '会员用户 ID',
  `source_ledger_id` BIGINT      NOT NULL                COMMENT '产生该批次的正向流水 ID',
  `original_points`  INT         NOT NULL                COMMENT '批次原始积分',
  `remaining_points` INT         NOT NULL                COMMENT '批次剩余可用积分',
  `expires_at`       DATETIME    DEFAULT NULL            COMMENT '过期时间，NULL 表示永不过期',
  `status`           VARCHAR(20) DEFAULT 'ACTIVE'        COMMENT 'ACTIVE/CONSUMED/EXPIRED',
  `create_time`      DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`      DATETIME    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_source_ledger` (`source_ledger_id`),
  KEY `idx_user_available` (`user_id`, `status`, `expires_at`, `id`),
  KEY `idx_expiration` (`status`, `expires_at`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='积分获得批次表';

-- -------------------------------------------------------------
-- 4. 刷新令牌表（登出/注销时物理删除，不设逻辑删除字段）
-- -------------------------------------------------------------
CREATE TABLE `refresh_token` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '记录 ID',
  `user_id`     BIGINT       NOT NULL                COMMENT '用户 ID',
  `token`       VARCHAR(500) NOT NULL                COMMENT 'Refresh Token 值',
  `expire_time` DATETIME     NOT NULL                COMMENT '过期时间',
  `create_time` DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_expire_time` (`expire_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='刷新令牌表';

-- -------------------------------------------------------------
-- 5. 健康记录表
-- -------------------------------------------------------------
CREATE TABLE `health_record` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '记录 ID',
  `user_id`     BIGINT       NOT NULL                COMMENT '用户 ID',
  `systolic`    INT          DEFAULT NULL            COMMENT '收缩压（mmHg）',
  `diastolic`   INT          DEFAULT NULL            COMMENT '舒张压（mmHg）',
  `blood_sugar` DECIMAL(4,1) DEFAULT NULL            COMMENT '血糖（mmol/L）',
  `heart_rate`  INT          DEFAULT NULL            COMMENT '心率（次/分）',
  `weight`      DECIMAL(4,1) DEFAULT NULL            COMMENT '体重（kg）',
  `bmi`         DECIMAL(3,1) DEFAULT NULL            COMMENT 'BMI 指数',
  `memo`        VARCHAR(500) DEFAULT NULL            COMMENT '备注',
  `recorded_at` DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '记录时间',
  `create_time` DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`     TINYINT      DEFAULT 0               COMMENT '逻辑删除：0 未删除/1 已删除',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_user_recorded` (`user_id`, `recorded_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='健康记录表';

-- -------------------------------------------------------------
-- 6. 问卷表
-- -------------------------------------------------------------
CREATE TABLE `questionnaire` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '问卷 ID',
  `title`       VARCHAR(200) NOT NULL                COMMENT '问卷标题',
  `description` VARCHAR(1000) DEFAULT NULL           COMMENT '问卷描述',
  `status`      VARCHAR(20)  DEFAULT 'DRAFT'         COMMENT '状态：DRAFT 草稿/PUBLISHED 已发布',
  `create_time` DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`     TINYINT      DEFAULT 0               COMMENT '逻辑删除：0 未删除/1 已删除',
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='健康评测问卷表';

-- -------------------------------------------------------------
-- 7. 题目表
-- -------------------------------------------------------------
CREATE TABLE `question` (
  `id`               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '题目 ID',
  `questionnaire_id` BIGINT       NOT NULL                COMMENT '问卷 ID',
  `content`          VARCHAR(500) NOT NULL                COMMENT '题目内容',
  `type`             VARCHAR(20)  NOT NULL                COMMENT '类型：SINGLE 单选/MULTIPLE 多选/TEXT 文本',
  `options`          JSON         DEFAULT NULL            COMMENT '选项 JSON 数组，如 ["A.选项1","B.选项2"]',
  `sort_order`       INT          DEFAULT 0               COMMENT '排序号',
  `create_time`      DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`      DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`          TINYINT      DEFAULT 0               COMMENT '逻辑删除：0 未删除/1 已删除',
  PRIMARY KEY (`id`),
  KEY `idx_questionnaire_id` (`questionnaire_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='评测题目表';

-- -------------------------------------------------------------
-- 8. 评测结果表
-- -------------------------------------------------------------
CREATE TABLE `assessment_result` (
  `id`               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '评测结果 ID',
  `user_id`          BIGINT       NOT NULL                COMMENT '用户 ID',
  `questionnaire_id` BIGINT       NOT NULL                COMMENT '问卷 ID',
  `request_id`       VARCHAR(64)  DEFAULT NULL            COMMENT '客户端请求幂等 ID',
  `answers`          JSON         DEFAULT NULL            COMMENT '答案快照 JSON',
  `ai_score`         INT          DEFAULT NULL            COMMENT 'AI 评分（百分制）',
  `ai_suggestion`    TEXT         DEFAULT NULL            COMMENT 'AI 建议',
  `status`           VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/SUCCESS/FAILED',
  `last_error`       VARCHAR(500) DEFAULT NULL            COMMENT '最近一次 AI 失败摘要',
  `completed_time`   DATETIME     DEFAULT NULL            COMMENT 'AI 评分完成时间',
  `create_time`      DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`      DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`          TINYINT      DEFAULT 0               COMMENT '逻辑删除：0 未删除/1 已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_assessment_request` (`user_id`, `request_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_questionnaire_id` (`questionnaire_id`),
  KEY `idx_assessment_status` (`status`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='评测结果表';

-- -------------------------------------------------------------
-- 9. 体检套餐表
-- -------------------------------------------------------------
CREATE TABLE `appointment_package` (
  `id`             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '套餐 ID',
  `name`           VARCHAR(200) NOT NULL                COMMENT '套餐名称',
  `cover_url`      VARCHAR(500) DEFAULT NULL            COMMENT '封面图 URL',
  `description`    TEXT         DEFAULT NULL            COMMENT '套餐描述',
  `price`          INT          DEFAULT 0               COMMENT '价格（积分抵扣）',
  `suitable_people` VARCHAR(200) DEFAULT NULL           COMMENT '适合人群',
  `items`          JSON         DEFAULT NULL            COMMENT '包含项目列表 JSON',
  `status`         VARCHAR(20)  DEFAULT 'ENABLED'       COMMENT '状态：ENABLED/DISABLED',
  `create_time`    DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`    DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`        TINYINT      DEFAULT 0               COMMENT '逻辑删除：0 未删除/1 已删除',
  PRIMARY KEY (`id`),
  KEY `idx_package_status` (`status`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='体检套餐表';

-- -------------------------------------------------------------
-- 10. 预约时段表
-- -------------------------------------------------------------
CREATE TABLE `appointment_slot` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '时间段 ID',
  `package_id`    BIGINT       NOT NULL                COMMENT '套餐 ID',
  `appoint_date`  DATE         NOT NULL                COMMENT '预约日期',
  `time_range`    VARCHAR(50)  NOT NULL                COMMENT '时间段，如 "09:00-10:00"',
  `max_count`     INT          DEFAULT 10              COMMENT '最大预约人数',
  `current_count` INT          DEFAULT 0               COMMENT '当前已预约人数',
  `status`        VARCHAR(20)  DEFAULT 'AVAILABLE'     COMMENT '状态：AVAILABLE 可预约/FULL 已满/CLOSED 已关闭',
  `create_time`   DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`       TINYINT      DEFAULT 0               COMMENT '逻辑删除：0 未删除/1 已删除',
  PRIMARY KEY (`id`),
  KEY `idx_package_date` (`package_id`, `appoint_date`),
  UNIQUE KEY `uk_slot_package_date_range` (`package_id`, `appoint_date`, `time_range`),
  KEY `idx_slot_date_status` (`appoint_date`, `status`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='体检预约时段表';

-- -------------------------------------------------------------
-- 11. 预约表
-- -------------------------------------------------------------
CREATE TABLE `appointment` (
  `id`                  BIGINT       NOT NULL AUTO_INCREMENT COMMENT '预约 ID',
  `user_id`             BIGINT       NOT NULL                COMMENT '用户 ID',
  `slot_id`             BIGINT       NOT NULL                COMMENT '时间段 ID',
  `package_id`          BIGINT       NOT NULL                COMMENT '套餐 ID',
  `points_cost`         INT          NOT NULL DEFAULT 0      COMMENT '预约时套餐积分价格快照',
  `request_id`          VARCHAR(64)  DEFAULT NULL            COMMENT '客户端幂等请求 ID',
  `status`              VARCHAR(20)  DEFAULT 'PENDING'       COMMENT '状态：PENDING 待确认/CONFIRMED 已确认/CANCELED 已取消/COMPLETED 已完成',
  `cancel_time`         DATETIME     DEFAULT NULL            COMMENT '取消时间',
  `cancel_reason`       VARCHAR(255) DEFAULT NULL            COMMENT '取消原因',
  `report_url`          VARCHAR(500) DEFAULT NULL            COMMENT '体检报告 URL',
  `report_original_name` VARCHAR(255) DEFAULT NULL           COMMENT '体检报告原始文件名',
  `report_upload_time`  DATETIME     DEFAULT NULL            COMMENT '体检报告上传时间',
  `report_upload_admin` BIGINT       DEFAULT NULL            COMMENT '上传管理员用户 ID',
  `create_time`         DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`         DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `archived_at`         DATETIME     DEFAULT NULL            COMMENT '归档时间，NULL 表示未归档',
  `deleted`             TINYINT      DEFAULT 0               COMMENT '逻辑删除：0 未删除/1 已删除',
  `active_booking`      TINYINT GENERATED ALWAYS AS (CASE WHEN `deleted`=0 AND `status` IN ('PENDING','CONFIRMED') THEN 1 ELSE NULL END) STORED COMMENT '有效预约唯一约束辅助列',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_slot_id` (`slot_id`),
  KEY `idx_status` (`status`),
  UNIQUE KEY `uk_appointment_user_request` (`user_id`, `request_id`),
  UNIQUE KEY `uk_appointment_user_slot_active` (`user_id`, `slot_id`, `active_booking`),
  KEY `idx_appointment_user_create` (`user_id`, `create_time`, `id`),
  KEY `idx_appointment_archive` (`archived_at`, `status`, `id`),
  KEY `idx_dashboard_appointment_create` (`deleted`, `create_time`),
  KEY `idx_dashboard_appointment_status` (`deleted`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='体检预约表';

-- -------------------------------------------------------------
-- 12. 社区活动表
-- -------------------------------------------------------------
CREATE TABLE `community_activity` (
  `id`                   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '活动 ID',
  `title`                VARCHAR(200) NOT NULL                COMMENT '活动标题',
  `cover_url`            VARCHAR(500) DEFAULT NULL            COMMENT '封面图 URL',
  `content`              TEXT         DEFAULT NULL            COMMENT '活动内容',
  `location`             VARCHAR(255) DEFAULT NULL            COMMENT '活动地点',
  `registration_start`   DATETIME     DEFAULT NULL            COMMENT '报名开始时间',
  `registration_end`     DATETIME     DEFAULT NULL            COMMENT '报名结束时间',
  `activity_start`       DATETIME     DEFAULT NULL            COMMENT '活动开始时间',
  `activity_end`         DATETIME     DEFAULT NULL            COMMENT '活动结束时间',
  `max_participants`     INT          DEFAULT NULL            COMMENT '人数上限',
  `current_participants` INT          DEFAULT 0               COMMENT '当前报名人数',
  `status`               VARCHAR(20)  DEFAULT 'DRAFT'         COMMENT '状态：DRAFT 草稿/REGISTRATING 报名中/IN_PROGRESS 进行中/ENDED 已结束',
  `create_time`          DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`          DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`              TINYINT      DEFAULT 0               COMMENT '逻辑删除：0 未删除/1 已删除',
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`),
  KEY `idx_status_start` (`status`, `activity_start`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='社区活动表';

-- -------------------------------------------------------------
-- 13. 活动报名表
-- -------------------------------------------------------------
CREATE TABLE `activity_registration` (
  `id`              BIGINT      NOT NULL AUTO_INCREMENT COMMENT '报名 ID',
  `user_id`         BIGINT      NOT NULL                COMMENT '用户 ID',
  `activity_id`     BIGINT      NOT NULL                COMMENT '活动 ID',
  `registration_status` VARCHAR(20) NOT NULL DEFAULT 'REGISTERED' COMMENT '报名状态：REGISTERED 已报名/CANCELLED 已取消',
  `check_in_status` VARCHAR(20) DEFAULT 'NOT_CHECKED_IN' COMMENT '签到状态：NOT_CHECKED_IN 未签到/CHECKED_IN 已签到',
  `check_in_time`   DATETIME    DEFAULT NULL            COMMENT '签到时间',
  `cancel_time`     DATETIME    DEFAULT NULL            COMMENT '最近一次取消时间',
  `create_time`     DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '报名时间',
  `update_time`     DATETIME    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`         TINYINT     DEFAULT 0               COMMENT '逻辑删除：0 未删除/1 已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_activity` (`user_id`, `activity_id`),
  KEY `idx_activity_id` (`activity_id`),
  KEY `idx_user_create` (`user_id`, `create_time`, `id`),
  KEY `idx_activity_checkin` (`activity_id`, `check_in_status`, `create_time`, `id`),
  KEY `idx_dashboard_registration_create` (`deleted`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='活动报名表';

-- -------------------------------------------------------------
-- 14. 健康指导表
-- -------------------------------------------------------------
CREATE TABLE `health_guidance` (
  `id`               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '指导 ID',
  `user_id`          BIGINT       NOT NULL                COMMENT '用户 ID',
  `health_record_id` BIGINT       DEFAULT NULL            COMMENT '来源健康记录 ID',
  `indicator`        VARCHAR(30)  DEFAULT NULL            COMMENT '异常指标',
  `abnormal_date`    DATE         DEFAULT NULL            COMMENT '异常发生日期',
  `trigger_snapshot` JSON         DEFAULT NULL            COMMENT '异常指标最小化快照',
  `type`             VARCHAR(20)  NOT NULL                COMMENT 'DIET/EXERCISE/DAILY/DATA_SUMMARY',
  `content`          TEXT         DEFAULT NULL            COMMENT 'AI 健康指导，待生成时为空',
  `status`           VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/SUCCESS/FAILED',
  `last_error`       VARCHAR(500) DEFAULT NULL            COMMENT '最近一次 AI 失败摘要',
  `is_read`          TINYINT      DEFAULT 0               COMMENT '是否已读：0 未读/1 已读',
  `create_time`      DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '生成时间',
  `update_time`      DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`          TINYINT      DEFAULT 0               COMMENT '逻辑删除：0 未删除/1 已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_guidance_daily_indicator` (`user_id`, `indicator`, `abnormal_date`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_user_type` (`user_id`, `type`),
  KEY `idx_guidance_record` (`health_record_id`),
  KEY `idx_guidance_status` (`status`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='健康指导表';

-- -------------------------------------------------------------
-- 15. AI 会话表
-- -------------------------------------------------------------
CREATE TABLE `ai_conversation_session` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '会话 ID',
  `user_id`      BIGINT       NOT NULL                COMMENT '用户 ID',
  `session_name` VARCHAR(100) DEFAULT NULL            COMMENT '会话名称',
  `create_time`  DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`      TINYINT      DEFAULT 0               COMMENT '逻辑删除：0 未删除/1 已删除',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_ai_session_cleanup` (`deleted`, `update_time`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI 对话会话表';

-- -------------------------------------------------------------
-- 16. AI 对话消息表
-- -------------------------------------------------------------
CREATE TABLE `ai_conversation_message` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '消息 ID',
  `session_id`  BIGINT      NOT NULL                COMMENT '会话 ID',
  `user_id`     BIGINT      NOT NULL                COMMENT '用户 ID',
  `role`        VARCHAR(20) NOT NULL                COMMENT '角色：user 用户/assistant 助手',
  `message`     TEXT        NOT NULL                COMMENT '消息内容',
  `status`      VARCHAR(20) NOT NULL DEFAULT 'SUCCESS' COMMENT 'GENERATING/SUCCESS/INTERRUPTED/FAILED',
  `error_message` VARCHAR(500) DEFAULT NULL          COMMENT '失败或中断摘要',
  `first_token_ms` BIGINT   DEFAULT NULL             COMMENT 'AI 首字符耗时毫秒',
  `create_time` DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`     TINYINT     DEFAULT 0               COMMENT '逻辑删除：0 未删除/1 已删除',
  PRIMARY KEY (`id`),
  KEY `idx_session_id` (`session_id`),
  KEY `idx_user_session` (`user_id`, `session_id`),
  KEY `idx_session_message` (`session_id`, `id`),
  KEY `idx_ai_message_cleanup` (`create_time`, `status`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI 对话消息表';

-- -------------------------------------------------------------
-- 17. 消息表（站内消息）
-- -------------------------------------------------------------
CREATE TABLE `message` (
  `id`                   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '消息 ID',
  `notification_task_id` BIGINT       DEFAULT NULL            COMMENT '通知任务 ID，用于重试防重',
  `user_id`              BIGINT       NOT NULL                COMMENT '用户 ID',
  `title`                VARCHAR(200) NOT NULL                COMMENT '消息标题',
  `content`              TEXT         DEFAULT NULL            COMMENT '消息内容',
  `type`                 VARCHAR(20)  DEFAULT NULL            COMMENT '消息类型：APPOINTMENT 预约/ACTIVITY 活动/SYSTEM 系统/HEALTH_REMINDER 健康提醒',
  `is_read`              TINYINT      DEFAULT 0               COMMENT '是否已读：0 未读/1 已读',
  `create_time`          DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`          DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`              TINYINT      DEFAULT 0               COMMENT '逻辑删除：0 未删除/1 已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_notification_task` (`notification_task_id`),
  KEY `idx_user_read_time` (`user_id`, `is_read`, `create_time`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='站内消息表';

-- -------------------------------------------------------------
-- 18. 通知任务表（失败记录、重试和业务幂等）
-- -------------------------------------------------------------
CREATE TABLE `notification_task` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '通知任务 ID',
  `user_id`         BIGINT       NOT NULL                COMMENT '接收会员 ID',
  `type`            VARCHAR(20)  NOT NULL                COMMENT '站内消息类型',
  `title`           VARCHAR(200) NOT NULL                COMMENT '消息标题',
  `content`         TEXT         NOT NULL                COMMENT '消息内容',
  `biz_type`        VARCHAR(50)  DEFAULT NULL            COMMENT '来源业务类型',
  `biz_id`          BIGINT       DEFAULT NULL            COMMENT '来源业务 ID',
  `idempotency_key` VARCHAR(100) NOT NULL                COMMENT '用户维度幂等键',
  `status`          VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/SUCCESS/FAILED',
  `retry_count`     INT          NOT NULL DEFAULT 0      COMMENT '失败重试次数',
  `next_retry_time` DATETIME     DEFAULT NULL            COMMENT '下次允许重试时间',
  `last_error`      VARCHAR(1000) DEFAULT NULL           COMMENT '最近一次失败原因',
  `create_time`     DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`     DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_idempotency` (`user_id`, `idempotency_key`),
  KEY `idx_dispatch` (`status`, `next_retry_time`, `retry_count`, `id`),
  KEY `idx_user_create` (`user_id`, `create_time`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='统一通知任务表';

-- -------------------------------------------------------------
-- 19. AI 调用任务与失败补偿表
-- -------------------------------------------------------------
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

-- -------------------------------------------------------------
-- 20. 系统配置表
-- -------------------------------------------------------------
CREATE TABLE `sys_config` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '配置 ID',
  `config_key`   VARCHAR(100) NOT NULL                COMMENT '配置键',
  `config_value` TEXT         DEFAULT NULL            COMMENT '配置值',
  `description`  VARCHAR(500) DEFAULT NULL            COMMENT '配置描述',
  `create_time`  DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`      TINYINT      DEFAULT 0               COMMENT '逻辑删除：0 未删除/1 已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统配置表';

-- -------------------------------------------------------------
-- 20. 操作日志表
-- -------------------------------------------------------------
CREATE TABLE `log` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日志 ID',
  `module`      VARCHAR(50)  DEFAULT NULL            COMMENT '模块：user/member/health 等',
  `action`      VARCHAR(100) DEFAULT NULL            COMMENT '操作描述',
  `operator`    VARCHAR(50)  DEFAULT NULL            COMMENT '操作人',
  `method`      VARCHAR(200) DEFAULT NULL            COMMENT '类名.方法名',
  `target_id`   VARCHAR(50)  DEFAULT NULL            COMMENT '目标 ID',
  `args`        TEXT         DEFAULT NULL            COMMENT '入参 JSON',
  `result`      TEXT         DEFAULT NULL            COMMENT '返回值 JSON',
  `success`     TINYINT      DEFAULT 0               COMMENT '是否成功：0 失败/1 成功',
  `err_msg`     TEXT         DEFAULT NULL            COMMENT '错误信息',
  `cost_ms`     INT          DEFAULT 0               COMMENT '耗时（毫秒）',
  `create_time` DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `deleted`     TINYINT      DEFAULT 0               COMMENT '逻辑删除：0 未删除/1 已删除',
  PRIMARY KEY (`id`),
  KEY `idx_module` (`module`),
  KEY `idx_operator` (`operator`),
  KEY `idx_success` (`success`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='操作日志表';

SET FOREIGN_KEY_CHECKS = 1;

-- -------------------------------------------------------------
-- 初始化数据：系统配置
-- -------------------------------------------------------------
INSERT INTO sys_config (config_key, config_value, description) VALUES
('ai_chat_system_prompt', '你是一位专业的健康顾问，请用亲切、易懂的语言回答用户的健康问题。', 'AI 对话系统提示词'),
('register_bonus_points', '100', '注册赠送积分'),
('checkin_bonus_points', '50', '活动签到赠送积分'),
('assessment_bonus_points', '20', '完成健康评测赠送积分'),
('points_validity_days', '365', '积分有效期（天）'),
('health_assessment_min_score', '60', '健康评测及格分数线'),
('access_token_expire_hours', '2', 'Access Token 有效期（小时）'),
('refresh_token_expire_days', '7', 'Refresh Token 有效期（天）');

-- -------------------------------------------------------------
-- 初始化数据：默认账号
-- 管理员：13800000000 / Admin@123456
-- 测试会员：13800138000 / Test@123456
-- -------------------------------------------------------------
INSERT INTO `user` (phone, password, real_name, member_level, points, status, role) VALUES
('13800000000', 'MU3/zXr3qPpKG/mZZy/Q+UwEQ51zwksjDdmpCJ1b1sFz3Eqj4AGRLwnR567TbcfD', '系统管理员', 'PLATINUM', 99999, 'ENABLED', 'ADMIN'),
('13800138000', 'zSyoKVyHP6b6vFnUrMz6F1X12yJzaVzX9eOhddbKXHa8iJys0DHtSEMEDuSOADec', '测试用户', 'NORMAL', 1000, 'ENABLED', 'MEMBER');

-- 初始化脚本中的既有会员余额按已确认规则迁移为永不过期批次。
INSERT INTO points_ledger
    (user_id, change_amount, balance_after, type, biz_id, idempotency_key, reason)
SELECT id, points, points, 'MIGRATION_INITIAL', id,
       concat('MIGRATION_INITIAL:', id), '阶段十九历史积分迁移'
FROM user
WHERE role = 'MEMBER' AND deleted = 0 AND points > 0;

INSERT INTO points_batch
    (user_id, source_ledger_id, original_points, remaining_points, expires_at, status)
SELECT l.user_id, l.id, l.change_amount, l.change_amount, NULL, 'ACTIVE'
FROM points_ledger l
WHERE l.type = 'MIGRATION_INITIAL';

-- -------------------------------------------------------------
-- 初始化数据：示例健康评测问卷
-- -------------------------------------------------------------
INSERT INTO questionnaire (title, description, status) VALUES
('基础健康状况调查问卷', '通过简单的问题了解您的基本健康状况', 'PUBLISHED');

INSERT INTO question (questionnaire_id, content, type, options, sort_order) VALUES
(1, '您的年龄是？', 'SINGLE', '["18-30岁", "31-45岁", "46-60岁", "60岁以上"]', 1),
(1, '您的睡眠质量如何？', 'SINGLE', '["很好，每天睡 7-8 小时", "一般，偶尔失眠", "较差，经常失眠", "非常差，严重影响生活"]', 2),
(1, '您每周运动几次？', 'SINGLE', '["几乎不运动", "1-2 次", "3-4 次", "5 次以上"]', 3),
(1, '请简要描述您目前的健康状况', 'TEXT', NULL, 4);

-- -------------------------------------------------------------
-- 初始化数据：示例体检套餐
-- -------------------------------------------------------------
INSERT INTO appointment_package (name, description, price, suitable_people, items, status) VALUES
('基础体检套餐', '适合健康人群的基础体检，包含常规检查项目', 500, '所有人群',
 '["血常规", "尿常规", "肝功能", "肾功能", "心电图", "胸部 X 光"]', 'ENABLED'),
('中老年体检套餐', '针对中老年人的全面体检，包含心脑血管等专项检查', 1000, '45 岁以上人群',
 '["基础套餐全部项目", "肿瘤标志物", "颈动脉彩超", "骨密度检测", "甲状腺功能"]', 'ENABLED'),
('女性专属套餐', '针对女性健康特点设计的专项体检套餐', 800, '女性人群',
 '["基础套餐全部项目", "妇科检查", "乳腺彩超", "HPV 检测", "TCT 检查"]', 'ENABLED');
