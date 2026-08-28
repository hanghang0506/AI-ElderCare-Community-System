-- 阶段十九：积分流水、积分批次和历史余额迁移
-- 历史积分按用户确认设为永不过期（expires_at = NULL）。
USE eldercare;

CREATE TABLE IF NOT EXISTS `points_ledger` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '流水 ID',
  `user_id`         BIGINT       NOT NULL                COMMENT '会员用户 ID',
  `change_amount`   INT          NOT NULL                COMMENT '变动积分，增加为正、扣减为负',
  `balance_after`   INT          NOT NULL                COMMENT '本次变动后的积分余额',
  `type`            VARCHAR(40)  NOT NULL                COMMENT '积分业务类型',
  `biz_id`          BIGINT       DEFAULT NULL            COMMENT '关联业务记录 ID',
  `idempotency_key` VARCHAR(100) NOT NULL                COMMENT '业务幂等键',
  `reason`          VARCHAR(255) DEFAULT NULL            COMMENT '业务原因',
  `operator_id`     BIGINT       DEFAULT NULL            COMMENT '操作管理员 ID',
  `create_time`     DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_idempotency_key` (`idempotency_key`),
  KEY `idx_user_create` (`user_id`, `create_time`, `id`),
  KEY `idx_type_biz` (`type`, `biz_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='积分流水表';

CREATE TABLE IF NOT EXISTS `points_batch` (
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

-- 幂等迁移：只为尚无迁移流水的现有会员创建永不过期初始批次。
INSERT INTO points_ledger
    (user_id, change_amount, balance_after, type, biz_id, idempotency_key, reason)
SELECT u.id, u.points, u.points, 'MIGRATION_INITIAL', u.id,
       concat('MIGRATION_INITIAL:', u.id), '阶段十九历史积分迁移'
FROM user u
WHERE u.role = 'MEMBER'
  AND u.deleted = 0
  AND u.points > 0
  AND NOT EXISTS (
      SELECT 1 FROM points_ledger l
      WHERE l.idempotency_key = concat('MIGRATION_INITIAL:', u.id)
  );

INSERT INTO points_batch
    (user_id, source_ledger_id, original_points, remaining_points, expires_at, status)
SELECT l.user_id, l.id, l.change_amount, l.change_amount, NULL, 'ACTIVE'
FROM points_ledger l
WHERE l.type = 'MIGRATION_INITIAL'
  AND NOT EXISTS (
      SELECT 1 FROM points_batch b WHERE b.source_ledger_id = l.id
  );
