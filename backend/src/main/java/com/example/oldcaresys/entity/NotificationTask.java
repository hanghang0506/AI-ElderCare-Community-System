package com.example.oldcaresys.entity;

import lombok.Data;

import java.time.LocalDateTime;

/** 统一通知任务；记录待投递、成功和失败状态，作为补偿重试依据。 */
@Data
public class NotificationTask {
    private Long id;
    private Long userId;
    private String type;
    private String title;
    private String content;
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
