package com.example.oldcaresys.entity;

import lombok.Data;

import java.time.LocalDateTime;

/** 外部 AI 调用任务；业务数据先落库，失败后依靠该任务重试。 */
@Data
public class AiTask {
    private Long id;
    private Long userId;
    private String bizType;
    private Long bizId;
    private String idempotencyKey;
    private String status;
    private Integer retryCount;
    private LocalDateTime nextRetryTime;
    private String lastError;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
