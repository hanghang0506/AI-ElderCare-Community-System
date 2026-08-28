-- =============================================================
-- 已存在数据库的增量脚本：新增操作日志表 log
-- 适用：已经执行过初始化 DDL 的数据库
-- =============================================================

CREATE TABLE IF NOT EXISTS `log` (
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
